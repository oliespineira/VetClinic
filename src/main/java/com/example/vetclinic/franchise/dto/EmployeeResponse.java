package com.example.vetclinic.franchise.dto;

import com.example.vetclinic.franchise.Employee;
import com.example.vetclinic.franchise.StaffRole;

/**
 * An employee as the API returns it. Never includes the password hash.
 * GET /api/me returns this for the logged-in employee, so a UI can show
 * their name and the menu for their role.
 */
public record EmployeeResponse(
        Long id,
        String name,
        String email,
        StaffRole role,
        Long locationId,
        String locationName,
        boolean active) {

    public static EmployeeResponse from(Employee employee) {
        return new EmployeeResponse(
                employee.getId(),
                employee.getName(),
                employee.getEmail(),
                employee.getRole(),
                employee.getLocation() == null ? null : employee.getLocation().getId(),
                employee.getLocation() == null ? null : employee.getLocation().getName(),
                employee.isActive());
    }
}
