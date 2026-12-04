package com.example.vetclinic.franchise;

import com.example.vetclinic.audit.AuditService;
import com.example.vetclinic.common.exception.BusinessRuleException;
import com.example.vetclinic.common.exception.ResourceNotFoundException;
import com.example.vetclinic.franchise.exception.EmailAlreadyInUseException;
import com.example.vetclinic.medical.treatment.exception.UnauthorizedActionException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Employee accounts: who can log in and with which role. Only a clinic manager can
 * hire, deactivate or reset someone else's password; every employee can change their
 * own password. Account changes are written to the audit log.
 */
@Service
@Transactional
public class EmployeeService {

    static final int MIN_PASSWORD_LENGTH = 8;

    private final EmployeeRepository employeeRepository;
    private final LocationRepository locationRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public EmployeeService(EmployeeRepository employeeRepository, LocationRepository locationRepository,
                           PasswordEncoder passwordEncoder, AuditService auditService) {
        this.employeeRepository = employeeRepository;
        this.locationRepository = locationRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    /** The logged-in employee, for GET /api/me. */
    @Transactional(readOnly = true)
    public Employee getById(Long employeeId) {
        return employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", employeeId));
    }

    @Transactional(readOnly = true)
    public List<Employee> getAll(Long actorId) {
        requireManager(getById(actorId));
        return employeeRepository.findAll();
    }

    /** Creates an account with the subclass that matches the role. */
    public Employee hire(Long actorId, StaffRole role, String name, String email,
                         String rawPassword, Long locationId) {
        Employee manager = getById(actorId);
        requireManager(manager);
        String normalizedEmail = normalize(email);
        if (employeeRepository.findByEmail(normalizedEmail).isPresent()) {
            throw new EmailAlreadyInUseException(normalizedEmail);
        }
        requireStrongEnough(rawPassword);
        Location location = locationRepository.findById(locationId)
                .orElseThrow(() -> new ResourceNotFoundException("Location", locationId));

        Employee employee = create(role, name, normalizedEmail, location);
        employee.assignTo(location);
        employee.changePasswordHash(passwordEncoder.encode(rawPassword));
        Employee saved = employeeRepository.save(employee);
        auditService.record(manager, "Employee", saved.getId(), "hired", null, role);
        return saved;
    }

    /** Any employee can change their own password, if they know the current one. */
    public void changeOwnPassword(Long actorId, String currentPassword, String newPassword) {
        Employee employee = getById(actorId);
        if (currentPassword == null || !passwordEncoder.matches(currentPassword, employee.getPasswordHash())) {
            throw new BusinessRuleException("The current password is not correct");
        }
        requireStrongEnough(newPassword);
        employee.changePasswordHash(passwordEncoder.encode(newPassword));
        employeeRepository.save(employee);
    }

    /** A manager sets a new password for someone who forgot theirs. The audit entry never holds the password. */
    public void resetPassword(Long actorId, Long employeeId, String newPassword) {
        Employee manager = getById(actorId);
        requireManager(manager);
        Employee employee = getById(employeeId);
        requireStrongEnough(newPassword);
        employee.changePasswordHash(passwordEncoder.encode(newPassword));
        employeeRepository.save(employee);
        auditService.record(manager, "Employee", employee.getId(), "password", null, "reset by manager");
    }

    /** The employee can no longer log in; their records are kept. A manager cannot lock themselves out. */
    public Employee deactivate(Long actorId, Long employeeId) {
        Employee manager = getById(actorId);
        requireManager(manager);
        if (manager.getId().equals(employeeId)) {
            throw new BusinessRuleException("A manager cannot deactivate their own account");
        }
        Employee employee = getById(employeeId);
        auditService.record(manager, "Employee", employee.getId(), "active", employee.isActive(), false);
        employee.deactivate();
        return employeeRepository.save(employee);
    }

    private Employee create(StaffRole role, String name, String email, Location location) {
        if (role == null) {
            throw new BusinessRuleException("A role is required");
        }
        return switch (role) {
            case RECEPTIONIST -> new Receptionist(null, name, email);
            case VET_GENERAL -> new VetGeneral(null, name, email);
            case VET_SURGEON -> new VetSurgeon(null, name, email);
            case CLINIC_MANAGER -> new ClinicManager(null, name, email, location.getClinic());
        };
    }

    private void requireManager(Employee actor) {
        if (actor.getRole() != StaffRole.CLINIC_MANAGER) {
            throw new UnauthorizedActionException(
                    actor.getName() + " (" + actor.getRole() + ") cannot manage employee accounts");
        }
    }

    private void requireStrongEnough(String rawPassword) {
        if (rawPassword == null || rawPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new BusinessRuleException(
                    "The password must have at least " + MIN_PASSWORD_LENGTH + " characters");
        }
    }

    private static String normalize(String email) {
        if (email == null || email.isBlank()) {
            throw new BusinessRuleException("Employee email is required");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
