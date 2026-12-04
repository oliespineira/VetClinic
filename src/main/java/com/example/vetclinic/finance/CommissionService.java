package com.example.vetclinic.finance;

import com.example.vetclinic.audit.AuditService;
import com.example.vetclinic.clientsandpatients.ClientRepository;
import com.example.vetclinic.common.exception.ConflictException;
import com.example.vetclinic.common.exception.ResourceNotFoundException;
import com.example.vetclinic.franchise.ClinicManager;
import com.example.vetclinic.franchise.Location;
import com.example.vetclinic.medical.treatment.Treatment;
import com.example.vetclinic.medical.treatment.TreatmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;

@Service
@Transactional
public class CommissionService {
    private final CommissionRepository commissions;
    private final TreatmentRepository treatments;
    private final ClientRepository clients;
    private final FinanceAccess access;
    private final AuditService audit;
    private final Clock clock;

    CommissionService(CommissionRepository commissions, TreatmentRepository treatments, ClientRepository clients,
                      FinanceAccess access, AuditService audit, Clock clock) {
        this.commissions = commissions;
        this.treatments = treatments;
        this.clients = clients;
        this.access = access;
        this.audit = audit;
        this.clock = clock;
    }

    public CommissionResponse record(Long actorId, Long treatmentId, CommissionRuleType type, BigDecimal value) {
        ClinicManager manager = access.manager(actorId);
        Treatment treatment = treatments.findById(treatmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Treatment", treatmentId));
        Location location = treatment.getLocation();
        if (location == null) {
            throw new CaseNotEligibleException("A commission requires a treatment with a clinic location");
        }
        access.requireLocation(manager, location);
        if (!treatment.isCompleted() || !treatment.getPerformedBy().canTreatAnimals()) {
            throw new CaseNotEligibleException("A commission requires a completed treatment performed by a vet");
        }
        String clientId = treatment.getMedicalRecord().getAnimal().getOwner().getId();
        clients.findForBilling(clientId).orElseThrow(() -> new ResourceNotFoundException("Client", clientId));
        if (commissions.existsByTreatmentId(treatmentId)) {
            throw new ConflictException("A commission has already been recorded for treatment " + treatmentId);
        }

        Commission commission = commissions.save(new Commission(treatment, location, type, value, LocalDate.now(clock)));
        audit.record(manager, "Commission", commission.getId(), "amount", null, commission.getAmount());
        return CommissionResponse.from(commission);
    }

    @Transactional(readOnly = true)
    public CommissionResponse get(Long actorId, Long id) {
        ClinicManager manager = access.manager(actorId);
        Commission commission = commissions.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Commission", id));
        access.requireLocation(manager, commission.getLocation());
        return CommissionResponse.from(commission);
    }

    /** The commissions paid in a month across the manager's clinic, newest first. */
    @Transactional(readOnly = true)
    public List<CommissionResponse> listForMonth(Long actorId, YearMonth month) {
        ClinicManager manager = access.manager(actorId);
        return commissions.findByLocationClinicIdAndPaymentDateBetween(manager.getClinic().getId(),
                        month.atDay(1), month.atEndOfMonth()).stream()
                .sorted(Comparator.comparing(Commission::getPaymentDate).reversed())
                .map(CommissionResponse::from)
                .toList();
    }

    public record CommissionResponse(Long id, Long treatmentId, Long vetId, Long locationId, CommissionRuleType ruleType,
                                     BigDecimal ruleValue, BigDecimal treatmentCost, BigDecimal amount,
                                     LocalDate paymentDate) {
        static CommissionResponse from(Commission commission) {
            Treatment treatment = commission.getTreatment();
            return new CommissionResponse(commission.getId(), treatment.getId(), treatment.getPerformedBy().getId(),
                    commission.getLocation().getId(), commission.getRuleType(), commission.getRuleValue(),
                    commission.getTreatmentCost(), commission.getAmount(), commission.getPaymentDate());
        }
    }
}
