package com.example.vetclinic.finance;

import com.example.vetclinic.audit.AuditService;
import com.example.vetclinic.clientsandpatients.Client;
import com.example.vetclinic.clientsandpatients.ClientRepository;
import com.example.vetclinic.common.exception.ResourceNotFoundException;
import com.example.vetclinic.franchise.ClinicManager;
import com.example.vetclinic.franchise.Employee;
import com.example.vetclinic.franchise.Location;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class EstimateService {
    private final EstimateRepository estimates;
    private final BudgetRepository budgets;
    private final ClientRepository clients;
    private final FinanceAccess access;
    private final AuditService audit;
    private final Clock clock;

    EstimateService(EstimateRepository estimates, BudgetRepository budgets, ClientRepository clients,
                    FinanceAccess access, AuditService audit, Clock clock) {
        this.estimates = estimates;
        this.budgets = budgets;
        this.clients = clients;
        this.access = access;
        this.audit = audit;
        this.clock = clock;
    }

    public EstimateResponse create(Long actorId, String clientId, String description, BigDecimal amount) {
        Employee actor = access.receptionist(actorId);
        Client client = clients.findForBilling(clientId)
                .orElseThrow(() -> new ResourceNotFoundException("Client", clientId));
        Location location = actor.getLocation();
        BigDecimal limit = limitFor(clientId, location);
        Estimate estimate = new Estimate(client, location, LocalDate.now(clock), description, amount, limit);
        return EstimateResponse.from(estimates.save(estimate));
    }

    @Transactional(readOnly = true)
    public EstimateResponse get(Long actorId, Long id) {
        Employee actor = access.employee(actorId);
        Estimate estimate = estimates.findById(id).orElseThrow(() -> new ResourceNotFoundException("Estimate", id));
        access.requireLocation(actor, estimate.getLocation());
        return EstimateResponse.from(estimate);
    }

    /**
     * A client's estimates that the actor may see: a receptionist sees those of their own
     * location, a manager those of the whole clinic (the same rule as invoices).
     */
    @Transactional(readOnly = true)
    public List<EstimateResponse> listForClient(Long actorId, String clientId) {
        Employee actor = access.employee(actorId);
        List<Estimate> results;
        if (actor instanceof ClinicManager manager && manager.getClinic() != null) {
            results = estimates.findByClientIdAndLocationClinicIdOrderByIdDesc(clientId, manager.getClinic().getId());
        } else {
            Location location = access.requireReceptionist(actor).getLocation();
            results = estimates.findByClientIdAndLocationIdOrderByIdDesc(clientId, location.getId());
        }
        return results.stream().map(EstimateResponse::from).toList();
    }

    public BudgetResponse setBudget(Long actorId, String clientId, BigDecimal amount) {
        ClinicManager manager = access.manager(actorId);
        Client client = clients.findForBilling(clientId)
                .orElseThrow(() -> new ResourceNotFoundException("Client", clientId));
        Long clinicId = manager.getClinic().getId();
        Budget budget = budgets.findByClientIdAndClinicId(clientId, clinicId).orElse(null);
        BigDecimal previousLimit = null;
        if (budget == null) {
            budget = new Budget(client, manager.getClinic(), amount);
        } else {
            previousLimit = budget.getSpendingLimit();
            budget.changeLimit(amount);
        }
        budgets.save(budget);
        audit.record(manager, "Budget", budget.getId(), "spendingLimit", previousLimit, budget.getSpendingLimit());
        return new BudgetResponse(clientId, clinicId, budget.getSpendingLimit());
    }

    @Transactional(readOnly = true)
    public BudgetResponse getBudget(Long actorId, String clientId) {
        ClinicManager manager = access.manager(actorId);
        Long clinicId = manager.getClinic().getId();
        Budget budget = budgets.findByClientIdAndClinicId(clientId, clinicId)
                .orElseThrow(() -> new ResourceNotFoundException("Budget for client", clientId));
        return new BudgetResponse(clientId, clinicId, budget.getSpendingLimit());
    }

    void checkBudget(String clientId, Location location, BigDecimal total) {
        BigDecimal limit = limitFor(clientId, location);
        if (limit != null && total.compareTo(limit) > 0) {
            throw new BudgetExceededException(total, limit);
        }
    }

    private BigDecimal limitFor(String clientId, Location location) {
        if (location.getClinic() == null) {
            return null;
        }
        return budgets.findByClientIdAndClinicId(clientId, location.getClinic().getId())
                .map(Budget::getSpendingLimit)
                .orElse(null);
    }

    public record EstimateResponse(Long id, String clientId, Long locationId, LocalDate issueDate,
                                   String description, BigDecimal amount, BigDecimal budgetAtIssue,
                                   boolean overBudget) {
        static EstimateResponse from(Estimate estimate) {
            return new EstimateResponse(estimate.getId(), estimate.getClient().getId(),
                    estimate.getLocation().getId(), estimate.getIssueDate(), estimate.getDescription(),
                    estimate.getAmount(), estimate.getBudgetAtIssue(), estimate.isOverBudget());
        }
    }

    public record BudgetResponse(String clientId, Long clinicId, BigDecimal limit) {
    }
}
