package com.example.vetclinic.finance;

import com.example.vetclinic.security.EmployeeUserDetails;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/commissions")
public class CommissionController {
    private final CommissionService commissions;

    CommissionController(CommissionService commissions) {
        this.commissions = commissions;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommissionService.CommissionResponse record(@AuthenticationPrincipal EmployeeUserDetails user,
                                                       @Valid @RequestBody CommissionRequest request) {
        return commissions.record(user.getEmployeeId(), request.treatmentId(), request.ruleType(), request.value());
    }

    @GetMapping("/{id}")
    public CommissionService.CommissionResponse get(@AuthenticationPrincipal EmployeeUserDetails user,
                                                    @PathVariable Long id) {
        return commissions.get(user.getEmployeeId(), id);
    }

    public record CommissionRequest(@NotNull @Positive Long treatmentId, @NotNull CommissionRuleType ruleType,
                                    @NotNull BigDecimal value) {
    }
}
