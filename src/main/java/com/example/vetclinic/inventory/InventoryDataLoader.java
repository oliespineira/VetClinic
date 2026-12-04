package com.example.vetclinic.inventory;

import com.example.vetclinic.franchise.Location;
import com.example.vetclinic.franchise.LocationRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Invented sample products and batches for the demo. Runs once the application is
 * ready, so the locations from FranchiseDataLoader already exist.
 */
@Component
public class InventoryDataLoader {

    private final InventoryService inventoryService;
    private final LocationRepository locationRepository;
    private final Clock clock;

    public InventoryDataLoader(InventoryService inventoryService, LocationRepository locationRepository, Clock clock) {
        this.inventoryService = inventoryService;
        this.locationRepository = locationRepository;
        this.clock = clock;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void load() {
        List<Location> locations = locationRepository.findAll();
        if (locations.isEmpty() || !inventoryService.getProducts().isEmpty()) {
            return;
        }
        LocalDate today = LocalDate.now(clock);

        Product rabies = inventoryService.addProduct(
                new Product("Rabies vaccine", ProductType.VACCINE, new BigDecimal("18.50"), true, 0, 5));
        Product amoxicillin = inventoryService.addProduct(
                new Product("Amoxicillin 250 mg", ProductType.MEDICATION, new BigDecimal("0.80"), true, 14, 10));
        Product fleaCollar = inventoryService.addProduct(
                new Product("Flea and tick collar", ProductType.OTC, new BigDecimal("12.00"), false, 0, 3));

        Long centro = locations.get(0).getId();
        // Two rabies batches: the one expiring sooner is used first.
        inventoryService.receiveStock(rabies.getId(), centro, "RAB-2401", today.plusDays(20), 3);
        inventoryService.receiveStock(rabies.getId(), centro, "RAB-2412", today.plusMonths(8), 10);
        // Expired batch: never used, so amoxicillin is low on stock (4 usable, minimum 10).
        inventoryService.receiveStock(amoxicillin.getId(), centro, "AMX-2309", today.minusDays(5), 50);
        inventoryService.receiveStock(amoxicillin.getId(), centro, "AMX-2410", today.plusMonths(6), 4);
        inventoryService.receiveStock(fleaCollar.getId(), centro, "FLC-2405", today.plusYears(2), 8);

        if (locations.size() > 1) {
            inventoryService.receiveStock(rabies.getId(), locations.get(1).getId(), "RAB-2412", today.plusMonths(8), 6);
        }
    }
}