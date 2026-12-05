package com.example.vetclinic.medical.treatment;

import com.example.vetclinic.clientsandpatients.Client;
import com.example.vetclinic.clientsandpatients.Dog;
import com.example.vetclinic.common.exception.BusinessRuleException;
import com.example.vetclinic.franchise.VetGeneral;
import com.example.vetclinic.franchise.VetSurgeon;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Each record type checks its own fields when it is created. */
class TreatmentValidationTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 1);
    private static final BigDecimal COST = new BigDecimal("35.00");

    private final Client owner = new Client("OWN-0001", "Jane Doe", "jane@example.com", "600000000");
    private final VetGeneral vet = new VetGeneral(1L, "Dr Smith", "smith@clinic.com");
    private final VetSurgeon surgeon = new VetSurgeon(2L, "Dr Wilson", "wilson@clinic.com");

    @Test
    void vaccine_needsANameAndADoseNumberOfAtLeastOne() {
        assertThrows(BusinessRuleException.class, () -> new Vaccine(TODAY, COST, vet, " ", 1, null, null));
        assertThrows(BusinessRuleException.class, () -> new Vaccine(TODAY, COST, vet, "Rabies", 0, null, null));
    }

    @Test
    void anyTreatment_needsADateAPerformerAndANonNegativeCost() {
        assertThrows(BusinessRuleException.class, () -> new Vaccine(null, COST, vet, "Rabies", 1, null, null));
        assertThrows(BusinessRuleException.class, () -> new Vaccine(TODAY, COST, null, "Rabies", 1, null, null));
        assertThrows(BusinessRuleException.class,
                () -> new Vaccine(TODAY, new BigDecimal("-1"), vet, "Rabies", 1, null, null));
    }

    @Test
    void surgery_needsAProcedure_andStartsPlannedWithTheEstimateAsCost() {
        assertThrows(BusinessRuleException.class, () -> new Surgery(TODAY, COST, surgeon, ""));

        Surgery surgery = new Surgery(TODAY, new BigDecimal("300.00"), surgeon, "Knee ligament repair");
        assertThat(surgery.getStatus()).isEqualTo(SurgeryStatus.PLANNED);
        assertThat(surgery.getCost()).isEqualByComparingTo("300.00");
        assertThat(surgery.hasValidConsent()).isFalse();
    }

    @Test
    void consentForm_needsTheOwner_andIsOnlyValidWhenAccepted() {
        assertThrows(BusinessRuleException.class, () -> new ConsentForm(null, true, LocalDateTime.now()));

        assertThat(new ConsentForm(owner, true, LocalDateTime.of(2026, 12, 1, 9, 0)).isValid()).isTrue();
        assertThat(new ConsentForm(owner, false, LocalDateTime.of(2026, 12, 1, 9, 0)).isValid()).isFalse();
    }

    @Test
    void medicalRecord_needsAnAnimalAndAPositiveWeight() {
        Dog rex = new Dog("PET-0001", "Rex", owner);

        assertThrows(BusinessRuleException.class,
                () -> new MedicalRecord(null, null, TODAY, new BigDecimal("12.5"), "Check-up", null));
        assertThrows(BusinessRuleException.class,
                () -> new MedicalRecord(rex, null, TODAY, BigDecimal.ZERO, "Check-up", null));
    }
}
