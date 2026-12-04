package com.example.vetclinic.web;

import com.example.vetclinic.common.exception.VetClinicException;
import com.example.vetclinic.finance.BillingRequests;
import com.example.vetclinic.finance.BillingService;
import com.example.vetclinic.finance.CommissionService;
import com.example.vetclinic.finance.EstimateService;
import com.example.vetclinic.finance.FinanceReportService;
import com.example.vetclinic.finance.PaymentMethod;
import com.example.vetclinic.franchise.Employee;
import com.example.vetclinic.franchise.LocationRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

/**
 * Billing and finance pages. Every rule (only reception issues invoices and takes payments,
 * only the manager sets budgets, a cost over budget is refused, payments cannot exceed what
 * is owed) lives in the finance services; this controller only passes the form along.
 */
@Controller
public class FinanceWebController {

    private final BillingService billingService;
    private final EstimateService estimateService;
    private final CommissionService commissionService;
    private final FinanceReportService financeReportService;
    private final LocationRepository locationRepository;
    private final Ui ui;
    private final Clock clock;

    public FinanceWebController(BillingService billingService, EstimateService estimateService,
                                CommissionService commissionService, FinanceReportService financeReportService,
                                LocationRepository locationRepository, Ui ui, Clock clock) {
        this.billingService = billingService;
        this.estimateService = estimateService;
        this.commissionService = commissionService;
        this.financeReportService = financeReportService;
        this.locationRepository = locationRepository;
        this.ui = ui;
        this.clock = clock;
    }

    // ------------------------------------------------------ client billing

    /**
     * Issues an invoice. The reference is created when the form is shown, so pressing the
     * button twice cannot create two invoices: the second one is refused as a duplicate.
     */
    @PostMapping("/clients/{id}/invoices")
    public String issueInvoice(@PathVariable("id") String clientId, @ModelAttribute("me") Employee me,
                               @RequestParam("reference") UUID reference,
                               @RequestParam(name = "treatmentIds", required = false) List<Long> treatmentIds,
                               @RequestParam(name = "productId", required = false) Long productId,
                               @RequestParam(name = "quantity", defaultValue = "1") int quantity,
                               RedirectAttributes redirect) {
        List<BillingRequests.ProductSale> products = productId == null
                ? List.of() : List.of(new BillingRequests.ProductSale(productId, quantity));
        return run(clientId, redirect, () -> {
            var invoice = billingService.issue(me.getId(),
                    new BillingRequests.Issue(clientId, reference, treatmentIds, products));
            return "Invoice #" + invoice.id() + " issued for " + money(invoice.total()) + ".";
        });
    }

    @PostMapping("/invoices/{id}/payments")
    public String recordPayment(@PathVariable("id") Long invoiceId, @ModelAttribute("me") Employee me,
                                @RequestParam("clientId") String clientId,
                                @RequestParam("reference") UUID reference,
                                @RequestParam("amount") BigDecimal amount,
                                @RequestParam("method") PaymentMethod method,
                                RedirectAttributes redirect) {
        return run(clientId, redirect, () -> {
            var invoice = billingService.recordPayment(me.getId(), invoiceId,
                    new BillingRequests.RecordPayment(reference, amount, method));
            return "Payment of " + money(amount) + " recorded. Still owed on invoice #" + invoice.id()
                    + ": " + money(invoice.outstanding()) + ".";
        });
    }

    @PostMapping("/clients/{id}/estimates")
    public String createEstimate(@PathVariable("id") String clientId, @ModelAttribute("me") Employee me,
                                 @RequestParam("description") String description,
                                 @RequestParam("amount") BigDecimal amount,
                                 RedirectAttributes redirect) {
        return run(clientId, redirect, () -> {
            var estimate = estimateService.create(me.getId(), clientId, description, amount);
            return estimate.overBudget()
                    ? "Estimate saved, but it is over the client's budget of " + money(estimate.budgetAtIssue()) + "."
                    : "Estimate saved.";
        });
    }

    @PostMapping("/clients/{id}/budget")
    public String setBudget(@PathVariable("id") String clientId, @ModelAttribute("me") Employee me,
                            @RequestParam("amount") BigDecimal amount, RedirectAttributes redirect) {
        return run(clientId, redirect, () -> {
            estimateService.setBudget(me.getId(), clientId, amount);
            return "Spending limit set to " + money(amount) + ". The change is in the audit log.";
        });
    }

    // ------------------------------------------------------- finance page

    @GetMapping("/finance")
    public String finance(@ModelAttribute("me") Employee me,
                          @RequestParam(name = "month", required = false) @DateTimeFormat(pattern = "uuuu-MM") YearMonth month,
                          Model model) {
        YearMonth selected = month == null ? YearMonth.now(clock) : month;
        model.addAttribute("month", selected);
        model.addAttribute("report", financeReportService.monthly(me.getId(), selected));
        model.addAttribute("outstanding", financeReportService.dashboard(me.getId()).outstanding());
        model.addAttribute("commissions", commissionService.listForMonth(me.getId(), selected));
        model.addAttribute("expenses", financeReportService.expensesForMonth(me.getId(), selected));
        model.addAttribute("locations", locationRepository.findAll());
        model.addAttribute("today", LocalDate.now(clock));
        model.addAttribute("newReference", UUID.randomUUID());
        return "finance";
    }

    @PostMapping("/finance/expenses")
    public String recordExpense(@ModelAttribute("me") Employee me,
                                @RequestParam("reference") UUID reference,
                                @RequestParam("locationId") Long locationId,
                                @RequestParam("description") String description,
                                @RequestParam("amount") BigDecimal amount,
                                @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                RedirectAttributes redirect) {
        try {
            financeReportService.recordExpense(me.getId(), locationId, reference, description, amount, date);
            redirect.addFlashAttribute("message", "Expense of " + money(amount) + " recorded.");
        } catch (VetClinicException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/finance?month=" + YearMonth.from(date);
    }

    // ------------------------------------------------------------- helpers

    private String run(String clientId, RedirectAttributes redirect, Action action) {
        try {
            redirect.addFlashAttribute("message", action.run());
        } catch (VetClinicException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/clients/" + clientId + "#billing";
    }

    @FunctionalInterface
    private interface Action {
        String run();
    }

    private String money(BigDecimal amount) {
        return ui.money(amount);
    }
}
