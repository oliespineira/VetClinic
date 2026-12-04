package com.example.vetclinic.finance;

import com.example.vetclinic.security.EmployeeUserDetails;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api")
public class EstimateController {
    private final EstimateService estimates;

    EstimateController(EstimateService estimates) {
        this.estimates = estimates;
    }

    @PostMapping("/estimates")
    @ResponseStatus(HttpStatus.CREATED)
    public EstimateService.EstimateResponse create(@AuthenticationPrincipal EmployeeUserDetails user,
                                                   @Valid @RequestBody EstimateRequest request) {
        return estimates.create(user.getEmployeeId(), request.clientId(), request.description(), request.amount());
    }

    @GetMapping("/estimates/{id}")
    public EstimateService.EstimateResponse get(@AuthenticationPrincipal EmployeeUserDetails user,
                                                @PathVariable Long id) {
        return estimates.get(user.getEmployeeId(), id);
    }

    @GetMapping("/budgets/{clientId}")
    public EstimateService.BudgetResponse getBudget(@AuthenticationPrincipal EmployeeUserDetails user,
                                                    @PathVariable String clientId) {
        return estimates.getBudget(user.getEmployeeId(), clientId);
    }

    @PutMapping("/budgets/{clientId}")
    public EstimateService.BudgetResponse setBudget(@AuthenticationPrincipal EmployeeUserDetails user,
                                                    @PathVariable String clientId,
                                                    @Valid @RequestBody BudgetRequest request) {
        return estimates.setBudget(user.getEmployeeId(), clientId, request.limit());
    }

    public record EstimateRequest(@NotBlank String clientId, @NotBlank @Size(max = 255) String description,
                                  @NotNull @PositiveOrZero BigDecimal amount) {
    }

    public record BudgetRequest(@NotNull @PositiveOrZero BigDecimal limit) {
    }
}
