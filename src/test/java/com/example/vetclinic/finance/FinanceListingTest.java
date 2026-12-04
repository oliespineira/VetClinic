package com.example.vetclinic.finance;

import com.example.vetclinic.franchise.EmployeeRepository;
import com.example.vetclinic.medical.treatment.TreatmentService;
import com.example.vetclinic.medical.treatment.exception.UnauthorizedActionException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The read-only lists the web pages show: a client's estimates, a month's commissions
 * and a month's expenses. Runs on the sample data (one client OWN-0001 with Rex, PET-0001).
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:finance-listing-test")
@Transactional
class FinanceListingTest {

    private static final String CLIENT = "OWN-0001";

    @Autowired private EstimateService estimates;
    @Autowired private CommissionService commissions;
    @Autowired private FinanceReportService reports;
    @Autowired private TreatmentService treatments;
    @Autowired private EmployeeRepository employees;

    private Long reception;
    private Long vet;
    private Long manager;

    @BeforeEach
    void setUp() {
        reception = employees.findByEmail("reception@pawcare.example").orElseThrow().getId();
        vet = employees.findByEmail("vet@pawcare.example").orElseThrow().getId();
        manager = employees.findByEmail("manager@pawcare.example").orElseThrow().getId();
    }

    @Test
    void listForClient_showsEstimatesToReceptionAndManager() {
        estimates.create(reception, CLIENT, "Dental cleaning", new BigDecimal("120.00"));

        assertThat(estimates.listForClient(reception, CLIENT))
                .extracting(EstimateService.EstimateResponse::description).containsExactly("Dental cleaning");
        assertThat(estimates.listForClient(manager, CLIENT)).hasSize(1);
    }

    @Test
    void listForClient_isRefusedForVets() {
        assertThrows(UnauthorizedActionException.class, () -> estimates.listForClient(vet, CLIENT));
    }

    @Test
    void listForMonth_returnsTheCommissionsPaidThisMonth() {
        Long recordId = treatments.openRecord(vet, "PET-0001", null, new BigDecimal("12.0"), "Check-up", null).getId();
        Long treatmentId = treatments.recordVaccine(vet, recordId, "Rabies", 1, null, null, new BigDecimal("40.00")).getId();
        commissions.record(manager, treatmentId, CommissionRuleType.PERCENTAGE, new BigDecimal("10"));

        assertThat(commissions.listForMonth(manager, YearMonth.now()))
                .singleElement()
                .satisfies(c -> assertThat(c.amount()).isEqualByComparingTo("4.00"));
        assertThat(commissions.listForMonth(manager, YearMonth.now().minusMonths(1))).isEmpty();
    }

    @Test
    void expensesForMonth_onlyReturnsThatMonth() {
        Long location = employees.findById(manager).orElseThrow().getLocation().getId();
        reports.recordExpense(manager, location, UUID.randomUUID(), "Electricity", new BigDecimal("80.00"), LocalDate.now());

        assertThat(reports.expensesForMonth(manager, YearMonth.now()))
                .extracting(FinanceReportService.ExpenseResponse::description).containsExactly("Electricity");
        assertThat(reports.expensesForMonth(manager, YearMonth.now().minusMonths(1))).isEmpty();
    }

    @Test
    void listsForTheWholeClinicNeedAManager() {
        assertThrows(UnauthorizedActionException.class, () -> commissions.listForMonth(reception, YearMonth.now()));
        assertThrows(UnauthorizedActionException.class, () -> reports.expensesForMonth(vet, YearMonth.now()));
    }
}
