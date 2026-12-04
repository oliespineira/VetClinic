package com.example.vetclinic.finance;

import com.example.vetclinic.common.exception.ResourceNotFoundException;
import com.example.vetclinic.franchise.ClinicManager;
import com.example.vetclinic.franchise.Employee;
import com.example.vetclinic.franchise.EmployeeRepository;
import com.example.vetclinic.franchise.Location;
import com.example.vetclinic.franchise.StaffRole;
import com.example.vetclinic.medical.treatment.exception.UnauthorizedActionException;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
class FinanceAccess {
    private final EmployeeRepository employees;

    FinanceAccess(EmployeeRepository employees) {
        this.employees = employees;
    }

    Employee receptionist(Long actorId) {
        return requireReceptionist(employee(actorId));
    }

    Employee requireReceptionist(Employee actor) {
        if (actor.getRole() != StaffRole.RECEPTIONIST || actor.getLocation() == null) {
            throw new UnauthorizedActionException("This action requires a receptionist assigned to a location");
        }
        return actor;
    }

    ClinicManager manager(Long actorId) {
        Employee actor = employee(actorId);
        if (!(actor instanceof ClinicManager manager) || manager.getClinic() == null) {
            throw new UnauthorizedActionException("This action requires a manager assigned to a clinic");
        }
        return manager;
    }

    Employee employee(Long actorId) {
        return employees.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", actorId));
    }

    void requireLocation(Employee actor, Location location) {
        if (actor.getRole() == StaffRole.RECEPTIONIST && actor.getLocation() != null
                && Objects.equals(actor.getLocation().getId(), location.getId())) {
            return;
        }
        if (actor instanceof ClinicManager manager && manager.getClinic() != null
                && location.getClinic() != null
                && Objects.equals(manager.getClinic().getId(), location.getClinic().getId())) {
            return;
        }
        throw new UnauthorizedActionException("You do not have access to billing at this location");
    }
}
