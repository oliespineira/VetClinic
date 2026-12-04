package com.example.vetclinic.reporting;

import com.example.vetclinic.inventory.Product;
import com.example.vetclinic.medical.appointment.Appointment;

import java.util.List;

/** What everyone sees on the dashboard. Calculated from existing data, never stored. */
public record ClinicOverview(
        long clients,
        long animals,
        long newAnimalsThisMonth,
        List<Appointment> appointmentsToday,
        List<Product> lowStock) {
}
