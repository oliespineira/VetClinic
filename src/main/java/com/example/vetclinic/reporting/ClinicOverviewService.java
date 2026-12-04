package com.example.vetclinic.reporting;

import com.example.vetclinic.clientsandpatients.AnimalRepository;
import com.example.vetclinic.clientsandpatients.ClientRepository;
import com.example.vetclinic.inventory.InventoryService;
import com.example.vetclinic.inventory.Product;
import com.example.vetclinic.medical.appointment.Appointment;
import com.example.vetclinic.medical.appointment.AppointmentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * Builds the overview on the dashboard from existing data. Money figures for managers
 * come from the finance slice (FinanceReportService), so nothing is calculated twice.
 */
@Service
@Transactional(readOnly = true)
public class ClinicOverviewService {

    private final ClientRepository clientRepository;
    private final AnimalRepository animalRepository;
    private final AppointmentService appointmentService;
    private final InventoryService inventoryService;
    private final Clock clock;

    public ClinicOverviewService(ClientRepository clientRepository, AnimalRepository animalRepository,
                                 AppointmentService appointmentService, InventoryService inventoryService,
                                 Clock clock) {
        this.clientRepository = clientRepository;
        this.animalRepository = animalRepository;
        this.appointmentService = appointmentService;
        this.inventoryService = inventoryService;
        this.clock = clock;
    }

    public ClinicOverview overview(Long locationId) {
        LocalDate today = LocalDate.now(clock);
        List<Appointment> todays = appointmentService
                .findBetween(today.atStartOfDay(), today.plusDays(1).atStartOfDay()).stream()
                .filter(a -> locationId == null || a.getLocation().getId().equals(locationId))
                .sorted(Comparator.comparing(Appointment::getStart))
                .toList();
        List<Product> lowStock = locationId == null ? List.of() : inventoryService.getLowStock(locationId);
        return new ClinicOverview(
                clientRepository.count(),
                animalRepository.count(),
                animalRepository.countByRegistrationDateGreaterThanEqual(today.withDayOfMonth(1)),
                todays,
                lowStock);
    }
}
