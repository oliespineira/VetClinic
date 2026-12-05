package com.example.vetclinic.franchise;

import com.example.vetclinic.audit.AuditService;
import com.example.vetclinic.common.exception.BusinessRuleException;
import com.example.vetclinic.common.exception.NotFoundException;
import com.example.vetclinic.franchise.exception.EmailAlreadyInUseException;
import com.example.vetclinic.medical.treatment.exception.UnauthorizedActionException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock private EmployeeRepository employeeRepository;
    @Mock private LocationRepository locationRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuditService auditService;

    private EmployeeService employeeService;

    private Location centro;
    private ClinicManager manager;
    private VetGeneral vet;

    @BeforeEach
    void setUp() {
        employeeService = new EmployeeService(employeeRepository, locationRepository, passwordEncoder, auditService);
        Clinic clinic = new Clinic(1L, "PawCare Veterinary Group");
        centro = new Location(1L, "PawCare Madrid Centro", "Calle de Ejemplo 1", clinic);
        manager = new ClinicManager(1L, "Marta Gil", "manager@pawcare.example", clinic);
        vet = new VetGeneral(2L, "Dr. Carlos Ruiz", "vet@pawcare.example");
    }

    private void given(Employee employee) {
        when(employeeRepository.findById(employee.getId())).thenReturn(Optional.of(employee));
    }

    @Test
    void hire_byManager_createsTheSubclassForTheRole_withAHashedPassword_andAudits() {
        given(manager);
        when(locationRepository.findById(1L)).thenReturn(Optional.of(centro));
        when(passwordEncoder.encode("surgeon-secret")).thenReturn("hashed");
        when(employeeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Employee hired = employeeService.hire(manager.getId(), StaffRole.VET_SURGEON,
                "Dr. Elena Navarro", "  Surgeon2@PawCare.example ", "surgeon-secret", 1L);

        assertThat(hired).isInstanceOf(VetSurgeon.class);
        assertThat(hired.canPerformSurgery()).isTrue();
        assertThat(hired.getEmail()).isEqualTo("surgeon2@pawcare.example");
        assertThat(hired.getPasswordHash()).isEqualTo("hashed");
        assertThat(hired.getLocation()).isSameAs(centro);
        verify(auditService).record(manager, "Employee", hired.getId(), "hired", null, StaffRole.VET_SURGEON);
    }

    @Test
    void hire_byVet_isRejectedAsForbidden() {
        given(vet);

        UnauthorizedActionException e = assertThrows(UnauthorizedActionException.class,
                () -> employeeService.hire(vet.getId(), StaffRole.RECEPTIONIST,
                        "New Person", "new@pawcare.example", "long-enough", 1L));

        assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        verify(employeeRepository, never()).save(any());
    }

    @Test
    void hire_withAnEmailThatIsAlreadyUsed_isRejectedAsConflict() {
        given(manager);
        when(employeeRepository.findByEmail("vet@pawcare.example")).thenReturn(Optional.of(vet));

        EmailAlreadyInUseException e = assertThrows(EmailAlreadyInUseException.class,
                () -> employeeService.hire(manager.getId(), StaffRole.VET_GENERAL,
                        "Another Vet", "VET@pawcare.example", "long-enough", 1L));

        assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT);
        verify(employeeRepository, never()).save(any());
    }

    @Test
    void hire_withATooShortPassword_isRejected() {
        given(manager);

        assertThrows(BusinessRuleException.class, () -> employeeService.hire(manager.getId(),
                StaffRole.RECEPTIONIST, "New Person", "new@pawcare.example", "short", 1L));

        verifyNoInteractions(passwordEncoder);
        verify(employeeRepository, never()).save(any());
    }

    @Test
    void deactivate_ownAccount_isRejected() {
        given(manager);

        assertThrows(BusinessRuleException.class, () -> employeeService.deactivate(manager.getId(), manager.getId()));

        assertThat(manager.isActive()).isTrue();
    }

    @Test
    void deactivate_anotherEmployee_blocksTheLoginAndAudits() {
        given(manager);
        given(vet);
        when(employeeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        employeeService.deactivate(manager.getId(), vet.getId());

        assertThat(vet.isActive()).isFalse();
        verify(auditService).record(manager, "Employee", vet.getId(), "active", true, false);
    }

    @Test
    void changeOwnPassword_withWrongCurrentPassword_isRejected() {
        vet.changePasswordHash("stored-hash");
        given(vet);
        when(passwordEncoder.matches("wrong-password", "stored-hash")).thenReturn(false);

        assertThrows(BusinessRuleException.class,
                () -> employeeService.changeOwnPassword(vet.getId(), "wrong-password", "new-long-password"));

        assertThat(vet.getPasswordHash()).isEqualTo("stored-hash");
    }

    @Test
    void unknownEmployee_isNotFound() {
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

        NotFoundException e = assertThrows(NotFoundException.class, () -> employeeService.getById(99L));

        assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
