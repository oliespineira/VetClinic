package com.example.vetclinic.franchise;

import com.example.vetclinic.franchise.dto.EmployeeRequests;
import com.example.vetclinic.franchise.dto.EmployeeResponse;
import com.example.vetclinic.security.EmployeeUserDetails;
import jakarta.validation.Valid;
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

import java.util.List;

/**
 * The logged-in employee (/api/me) and account management (/api/employees,
 * clinic managers only). Thin: every rule is in EmployeeService.
 */
@RestController
@RequestMapping("/api")
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    // ------------------------------------------------------------ logged in

    /**
     * Who am I? 200 with name, role and location if the email and password are right,
     * 401 if not. A login screen calls this to check the credentials.
     */
    @GetMapping("/me")
    public EmployeeResponse me(@AuthenticationPrincipal EmployeeUserDetails me) {
        return EmployeeResponse.from(employeeService.getById(me.getEmployeeId()));
    }

    @PutMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changeOwnPassword(@AuthenticationPrincipal EmployeeUserDetails me,
                                  @Valid @RequestBody EmployeeRequests.ChangePassword request) {
        employeeService.changeOwnPassword(me.getEmployeeId(), request.currentPassword(), request.newPassword());
    }

    // ------------------------------------------------------- manager only

    @GetMapping("/employees")
    public List<EmployeeResponse> list(@AuthenticationPrincipal EmployeeUserDetails me) {
        return employeeService.getAll(me.getEmployeeId()).stream().map(EmployeeResponse::from).toList();
    }

    @PostMapping("/employees")
    @ResponseStatus(HttpStatus.CREATED)
    public EmployeeResponse hire(@AuthenticationPrincipal EmployeeUserDetails me,
                                 @Valid @RequestBody EmployeeRequests.Hire request) {
        return EmployeeResponse.from(employeeService.hire(me.getEmployeeId(), request.role(),
                request.name(), request.email(), request.password(), request.locationId()));
    }

    @PutMapping("/employees/{id}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@AuthenticationPrincipal EmployeeUserDetails me, @PathVariable Long id,
                              @Valid @RequestBody EmployeeRequests.ResetPassword request) {
        employeeService.resetPassword(me.getEmployeeId(), id, request.newPassword());
    }

    @PostMapping("/employees/{id}/deactivate")
    public EmployeeResponse deactivate(@AuthenticationPrincipal EmployeeUserDetails me, @PathVariable Long id) {
        return EmployeeResponse.from(employeeService.deactivate(me.getEmployeeId(), id));
    }
}
