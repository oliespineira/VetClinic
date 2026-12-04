package com.example.vetclinic.finance;

import com.example.vetclinic.security.EmployeeUserDetails;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/invoices")
public class BillingController {
    private final BillingService billing;

    BillingController(BillingService billing) {
        this.billing = billing;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InvoiceResponse issue(@AuthenticationPrincipal EmployeeUserDetails user,
                                 @Valid @RequestBody BillingRequests.Issue request) {
        return billing.issue(user.getEmployeeId(), request);
    }

    @GetMapping("/{id}")
    public InvoiceResponse get(@AuthenticationPrincipal EmployeeUserDetails user, @PathVariable Long id) {
        return billing.get(user.getEmployeeId(), id);
    }

    @GetMapping
    public List<InvoiceResponse> list(@AuthenticationPrincipal EmployeeUserDetails user,
                                      @RequestParam String clientId) {
        return billing.list(user.getEmployeeId(), clientId);
    }

    @PostMapping("/{id}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public InvoiceResponse pay(@AuthenticationPrincipal EmployeeUserDetails user, @PathVariable Long id,
                               @Valid @RequestBody BillingRequests.RecordPayment request) {
        return billing.recordPayment(user.getEmployeeId(), id, request);
    }
}
