package com.example.vetclinic.web;

import com.example.vetclinic.audit.AuditService;
import com.example.vetclinic.common.exception.VetClinicException;
import com.example.vetclinic.franchise.Employee;
import com.example.vetclinic.franchise.EmployeeService;
import com.example.vetclinic.franchise.LocationRepository;
import com.example.vetclinic.franchise.StaffRole;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Staff accounts (manager only), each employee's own account, and the audit log.
 * There is no public sign-up: the clinic manager creates every account and chooses its role.
 * The rules (unique email, 8+ character passwords, a manager cannot deactivate themselves)
 * live in EmployeeService.
 */
@Controller
public class StaffWebController {

    private final EmployeeService employeeService;
    private final AuditService auditService;
    private final LocationRepository locationRepository;

    public StaffWebController(EmployeeService employeeService, AuditService auditService,
                              LocationRepository locationRepository) {
        this.employeeService = employeeService;
        this.auditService = auditService;
        this.locationRepository = locationRepository;
    }

    // ------------------------------------------------------------- staff

    @GetMapping("/staff")
    public String staff(@ModelAttribute("me") Employee me, Model model) {
        model.addAttribute("staff", employeeService.getAll(me.getId()));
        model.addAttribute("roles", StaffRole.values());
        model.addAttribute("locations", locationRepository.findAll());
        return "staff";
    }

    @PostMapping("/staff")
    public String hire(@ModelAttribute("me") Employee me,
                       @RequestParam("name") String name,
                       @RequestParam("email") String email,
                       @RequestParam("role") StaffRole role,
                       @RequestParam("locationId") Long locationId,
                       @RequestParam("password") String password,
                       RedirectAttributes redirect) {
        try {
            Employee hired = employeeService.hire(me.getId(), role, name, email, password, locationId);
            redirect.addFlashAttribute("message", hired.getName() + " can now sign in as " + hired.getEmail() + ".");
        } catch (VetClinicException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/staff";
    }

    @PostMapping("/staff/{id}/password")
    public String resetPassword(@ModelAttribute("me") Employee me, @PathVariable("id") Long employeeId,
                                @RequestParam("newPassword") String newPassword, RedirectAttributes redirect) {
        try {
            employeeService.resetPassword(me.getId(), employeeId, newPassword);
            redirect.addFlashAttribute("message", "Password reset. Give the new password to the employee in person.");
        } catch (VetClinicException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/staff";
    }

    @PostMapping("/staff/{id}/deactivate")
    public String deactivate(@ModelAttribute("me") Employee me, @PathVariable("id") Long employeeId,
                             RedirectAttributes redirect) {
        try {
            Employee employee = employeeService.deactivate(me.getId(), employeeId);
            redirect.addFlashAttribute("message", employee.getName() + " can no longer sign in.");
        } catch (VetClinicException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/staff";
    }

    // ---------------------------------------------------------- my account

    @GetMapping("/account")
    public String account() {
        return "account";
    }

    @PostMapping("/account/password")
    public String changePassword(@ModelAttribute("me") Employee me,
                                 @RequestParam("currentPassword") String currentPassword,
                                 @RequestParam("newPassword") String newPassword,
                                 @RequestParam("confirmPassword") String confirmPassword,
                                 RedirectAttributes redirect) {
        try {
            if (!newPassword.equals(confirmPassword)) {
                redirect.addFlashAttribute("error", "The two new passwords do not match.");
                return "redirect:/account";
            }
            employeeService.changeOwnPassword(me.getId(), currentPassword, newPassword);
            redirect.addFlashAttribute("message", "Password changed. Use the new one next time you sign in.");
        } catch (VetClinicException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/account";
    }

    // ----------------------------------------------------------- audit log

    @GetMapping("/audit")
    public String audit(@RequestParam(name = "entityType", required = false) String entityType,
                        @RequestParam(name = "entityId", required = false) Long entityId, Model model) {
        boolean filtered = entityType != null && !entityType.isBlank() && entityId != null;
        model.addAttribute("entries", filtered ? auditService.historyOf(entityType, entityId) : auditService.latest());
        model.addAttribute("entityType", entityType);
        model.addAttribute("entityId", entityId);
        model.addAttribute("filtered", filtered);
        return "audit";
    }
}
