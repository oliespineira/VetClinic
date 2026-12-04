package com.example.vetclinic.franchise.dto;

import com.example.vetclinic.franchise.StaffRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Request bodies for the employee account endpoints. */
public final class EmployeeRequests {

    private EmployeeRequests() {
    }

    public record Hire(
            @NotNull StaffRole role,
            @NotBlank String name,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8) String password,
            @NotNull Long locationId) {
    }

    public record ChangePassword(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 8) String newPassword) {
    }

    public record ResetPassword(@NotBlank @Size(min = 8) String newPassword) {
    }
}
