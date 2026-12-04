package com.example.vetclinic.finance;

import com.example.vetclinic.common.exception.ConflictException;
import com.example.vetclinic.common.exception.ResourceNotFoundException;
import com.example.vetclinic.franchise.Clinic;
import com.example.vetclinic.franchise.ClinicManager;
import com.example.vetclinic.franchise.Location;
import com.example.vetclinic.franchise.LocationRepository;
import com.example.vetclinic.inventory.InventoryService;
import com.example.vetclinic.inventory.Product;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class FinanceReportService {
    private final InvoiceRepository invoices;
    private final PaymentRepository payments;
    private final CommissionRepository commissions;
    private final ExpenseRepository expenses;
    private final LocationRepository locations;
    private final InventoryService inventory;
    private final FinanceAccess access;
    private final Clock clock;

    FinanceReportService(InvoiceRepository invoices, PaymentRepository payments, CommissionRepository commissions,
                         ExpenseRepository expenses, LocationRepository locations, InventoryService inventory,
                         FinanceAccess access, Clock clock) {
        this.invoices = invoices;
        this.payments = payments;
        this.commissions = commissions;
        this.expenses = expenses;
        this.locations = locations;
        this.inventory = inventory;
        this.access = access;
        this.clock = clock;
    }

    public MonthlyReport monthly(Long actorId, YearMonth month) {
        Clinic clinic = access.manager(actorId).getClinic();
        return summarizeMonth(clinic.getId(), month);
    }

    public Dashboard dashboard(Long actorId) {
        Clinic clinic = access.manager(actorId).getClinic();
        Long clinicId = clinic.getId();
        BigDecimal outstanding = invoices.findByLocationClinicId(clinicId).stream()
                .map(Invoice::getOutstanding)
                .reduce(Money.ZERO, BigDecimal::add);

        List<LowStock> lowStock = new ArrayList<>();
        for (Location location : clinic.getLocations()) {
            List<String> products = inventory.getLowStock(location.getId()).stream().map(Product::getName).toList();
            if (!products.isEmpty()) {
                lowStock.add(new LowStock(location.getId(), location.getName(), products));
            }
        }
        return new Dashboard(summarizeMonth(clinicId, YearMonth.now(clock)), outstanding, lowStock);
    }

    @Transactional
    public ExpenseResponse recordExpense(Long actorId, Long locationId, UUID reference,
                                         String description, BigDecimal amount, LocalDate date) {
        ClinicManager manager = access.manager(actorId);
        Location location = locations.findById(locationId)
                .orElseThrow(() -> new ResourceNotFoundException("Location", locationId));
        access.requireLocation(manager, location);
        Expense expense = new Expense(location, reference, description, amount, date);
        try {
            expenses.saveAndFlush(expense);
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException("This expense reference is already used at the location");
        }
        return new ExpenseResponse(expense.getId(), expense.getLocation().getId(), expense.getReference(),
                expense.getDescription(), expense.getAmount(), expense.getExpenseDate());
    }

    /** The expenses recorded in a month across the manager's clinic, newest first. */
    @Transactional(readOnly = true)
    public List<ExpenseResponse> expensesForMonth(Long actorId, YearMonth month) {
        Clinic clinic = access.manager(actorId).getClinic();
        return expenses.findByLocationClinicIdAndExpenseDateBetween(clinic.getId(), month.atDay(1), month.atEndOfMonth())
                .stream()
                .sorted(Comparator.comparing(Expense::getExpenseDate).reversed())
                .map(e -> new ExpenseResponse(e.getId(), e.getLocation().getId(), e.getReference(),
                        e.getDescription(), e.getAmount(), e.getExpenseDate()))
                .toList();
    }

    private MonthlyReport summarizeMonth(Long clinicId, YearMonth month) {
        LocalDate start = month.atDay(1);
        LocalDate end = month.atEndOfMonth();
        BigDecimal invoiced = invoices.findByLocationClinicIdAndIssueDateBetween(clinicId, start, end).stream()
                .map(Invoice::getTotal).reduce(Money.ZERO, BigDecimal::add);
        BigDecimal collected = payments.findByInvoiceLocationClinicIdAndPaymentDateBetween(clinicId, start, end).stream()
                .map(Payment::getAmount).reduce(Money.ZERO, BigDecimal::add);
        BigDecimal commissionPaid = commissions.findByLocationClinicIdAndPaymentDateBetween(clinicId, start, end).stream()
                .map(Commission::getAmount).reduce(Money.ZERO, BigDecimal::add);
        BigDecimal otherExpenses = expenses.findByLocationClinicIdAndExpenseDateBetween(clinicId, start, end).stream()
                .map(Expense::getAmount).reduce(Money.ZERO, BigDecimal::add);
        BigDecimal netCash = collected.subtract(commissionPaid).subtract(otherExpenses);
        return new MonthlyReport(clinicId, month.toString(), invoiced, collected, commissionPaid, otherExpenses, netCash);
    }

    public record MonthlyReport(Long clinicId, String month, BigDecimal invoiced, BigDecimal collected,
                                BigDecimal commissionsPaid, BigDecimal otherExpenses, BigDecimal netCash) {
    }

    public record Dashboard(MonthlyReport currentMonth, BigDecimal outstanding, List<LowStock> lowStock) {
    }

    public record LowStock(Long locationId, String locationName, List<String> products) {
    }

    public record ExpenseResponse(Long id, Long locationId, UUID reference, String description,
                                  BigDecimal amount, LocalDate date) {
    }
}
