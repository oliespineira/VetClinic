package com.example.vetclinic.web;

import com.example.vetclinic.common.exception.ResourceNotFoundException;
import com.example.vetclinic.common.exception.VetClinicException;
import com.example.vetclinic.franchise.ClinicManager;
import com.example.vetclinic.franchise.Employee;
import com.example.vetclinic.franchise.EmployeeRepository;
import com.example.vetclinic.franchise.StaffRole;
import com.example.vetclinic.security.EmployeeUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import org.hibernate.Hibernate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Shared by every web page controller in this package (not by the REST API):
 * puts the logged-in employee and the current path in every page, and turns
 * business errors into a friendly page instead of the JSON body the API returns.
 * Highest precedence, so it wins over the global REST exception handler for these pages.
 */
@ControllerAdvice(basePackageClasses = WebPageAdvice.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class WebPageAdvice {

    private static final Logger log = LoggerFactory.getLogger(WebPageAdvice.class);

    private final EmployeeRepository employeeRepository;

    public WebPageAdvice(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    /** The logged-in employee, for the top bar and for role-dependent buttons. */
    @ModelAttribute("me")
    public Employee me(@AuthenticationPrincipal EmployeeUserDetails user) {
        if (user == null) {
            return null;
        }
        Employee employee = employeeRepository.findById(user.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee", user.getEmployeeId()));
        // Load the branch (and a manager's clinic) now: the top bar shows it, and a service call
        // that rolls back later in the request would otherwise leave it impossible to load.
        Hibernate.initialize(employee.getLocation());
        if (employee instanceof ClinicManager manager) {
            Hibernate.initialize(manager.getClinic());
        }
        return employee;
    }

    /** Whether the logged-in employee is the clinic manager, for the manager-only menu items. */
    @ModelAttribute("isManager")
    public boolean isManager(@AuthenticationPrincipal EmployeeUserDetails user) {
        return user != null && user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + StaffRole.CLINIC_MANAGER.name()));
    }

    /** The current path, so the menu can highlight the page you are on. */
    @ModelAttribute("path")
    public String path(HttpServletRequest request) {
        return request.getRequestURI();
    }

    @ExceptionHandler(VetClinicException.class)
    public String problem(VetClinicException e, Model model) {
        model.addAttribute("status", e.getStatus().value());
        model.addAttribute("message", e.getMessage());
        return "problem";
    }

    /**
     * Anything unexpected on a page: log the details and show the normal error page.
     * Without this the global REST handler would answer, and the browser would show its JSON.
     */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String unexpected(Exception e, HttpServletRequest request, Model model) {
        log.error("Unexpected error on page {}", request.getRequestURI(), e);
        model.addAttribute("status", HttpStatus.INTERNAL_SERVER_ERROR.value());
        return "error";
    }
}
