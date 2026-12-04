package com.example.vetclinic.web;

import com.example.vetclinic.clientsandpatients.Species;
import com.example.vetclinic.franchise.StaffRole;
import com.example.vetclinic.inventory.ProductType;
import com.example.vetclinic.medical.appointment.AppointmentStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Period;
import java.util.Locale;
import java.util.UUID;

/**
 * Small display helpers for the templates, called as ${@ui.emoji(animal.species)}.
 * Only formatting lives here: no business rules.
 */
@Component("ui")
public class Ui {

    private static final NumberFormat EUR = NumberFormat.getCurrencyInstance(Locale.of("es", "ES"));

    /** The icon (from static/img/icons.svg) that represents a species. */
    public String icon(Species species) {
        if (species == null) {
            return "paw";
        }
        return switch (species) {
            case DOG -> "dog";
            case CAT -> "cat";
            case EXOTIC -> "rabbit";
            case CATTLE -> "cow";
            case HORSE -> "horse";
            case PIG -> "pig";
            case SHEEP -> "paw";
        };
    }

    public String productIcon(ProductType type) {
        return switch (type) {
            case VACCINE -> "syringe";
            case MEDICATION -> "first-aid";
            case OTC -> "tag";
        };
    }

    public String species(Species species) {
        if (species == null) {
            return "";
        }
        String name = species.name().toLowerCase();
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    public String initials(String name) {
        if (name == null || name.isBlank()) {
            return "?";
        }
        String[] parts = name.replace("Dr. ", "").trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String last = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (first + last).toUpperCase();
    }

    public String role(StaffRole role) {
        return switch (role) {
            case RECEPTIONIST -> "Receptionist";
            case VET_GENERAL -> "Veterinarian";
            case VET_SURGEON -> "Veterinary surgeon";
            case CLINIC_MANAGER -> "Clinic manager";
        };
    }

    public String productType(ProductType type) {
        return switch (type) {
            case VACCINE -> "Vaccine";
            case MEDICATION -> "Medication";
            case OTC -> "Over the counter";
        };
    }

    public String money(BigDecimal amount) {
        return amount == null ? EUR.format(0) : EUR.format(amount.setScale(2, RoundingMode.HALF_UP));
    }

    /**
     * A fresh reference for a form that creates money records (payments, expenses).
     * Made when the page is shown, so pressing the button twice is recognised as the same request.
     */
    public String newReference() {
        return UUID.randomUUID().toString();
    }

    public String greeting() {
        int hour = LocalTime.now().getHour();
        return hour < 12 ? "Good morning" : hour < 20 ? "Good afternoon" : "Good evening";
    }

    public String firstName(String name) {
        if (name == null) {
            return "";
        }
        String[] parts = name.replace("Dr. ", "Dr. ").split("\\s+");
        return name.startsWith("Dr. ") && parts.length > 2 ? "Dr. " + parts[parts.length - 1] : parts[0];
    }

    /** "FOLLOW_UP" becomes "Follow up": for enum values shown to people. */
    public String label(Enum<?> value) {
        if (value == null) {
            return "";
        }
        String text = value.name().replace('_', ' ').toLowerCase();
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    /** The same as label(...), for values that arrive as text, such as "PLANNED". */
    public String labelText(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        String text = value.replace('_', ' ').toLowerCase();
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    public String statusClass(AppointmentStatus status) {
        return switch (status) {
            case SCHEDULED -> "s-info";
            case COMPLETED -> "s-ok";
            case CANCELLED, NO_SHOW -> "s-muted";
        };
    }

    /** "3 yrs", "5 mos" or "2 wks": the animal's age today. */
    public String age(LocalDate dateOfBirth) {
        if (dateOfBirth == null) {
            return "Age unknown";
        }
        Period p = Period.between(dateOfBirth, LocalDate.now());
        if (p.getYears() > 0) {
            return p.getYears() + (p.getYears() == 1 ? " yr" : " yrs");
        }
        if (p.getMonths() > 0) {
            return p.getMonths() + (p.getMonths() == 1 ? " mo" : " mos");
        }
        return Math.max(1, p.getDays() / 7) + " wks";
    }

    /** Usable units as a percentage of twice the minimum, for the stock bars (0 to 100). */
    public int stockLevel(int usable, int minimum) {
        if (minimum <= 0) {
            return 100;
        }
        return Math.min(100, usable * 50 / minimum);
    }
}
