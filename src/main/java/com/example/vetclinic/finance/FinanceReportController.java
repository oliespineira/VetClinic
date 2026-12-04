package com.example.vetclinic.finance;

import com.example.vetclinic.security.EmployeeUserDetails;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class FinanceReportController {
    private final FinanceReportService reports;

    FinanceReportController(FinanceReportService reports) {
        this.reports = reports;
    }

    @GetMapping("/reports/monthly")
    public FinanceReportService.MonthlyReport monthly(@AuthenticationPrincipal EmployeeUserDetails user,
            @RequestParam @DateTimeFormat(pattern = "uuuu-MM") YearMonth month) {
        return reports.monthly(user.getEmployeeId(), month);
    }

    @GetMapping("/reports/dashboard")
    public FinanceReportService.Dashboard dashboard(@AuthenticationPrincipal EmployeeUserDetails user) {
        return reports.dashboard(user.getEmployeeId());
    }

    @PostMapping("/expenses")
    @ResponseStatus(HttpStatus.CREATED)
    public FinanceReportService.ExpenseResponse expense(@AuthenticationPrincipal EmployeeUserDetails user,
                                                        @Valid @RequestBody ExpenseRequest request) {
        return reports.recordExpense(user.getEmployeeId(), request.locationId(), request.reference(),
                request.description(), request.amount(), request.date());
    }

    public record ExpenseRequest(@NotNull @Positive Long locationId, @NotNull UUID reference,
                                 @NotBlank @Size(max = 255) String description,
                                 @NotNull @Positive BigDecimal amount, @NotNull @PastOrPresent LocalDate date) {
    }
}
