package com.example.vetclinic.web;

import com.example.vetclinic.medical.appointment.Appointment;
import com.example.vetclinic.medical.appointment.AppointmentStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * What the booking form shows before an appointment is booked: the appointments that
 * already take up the vet's (or the patient's) day, and the free gaps that are long
 * enough for the new appointment.
 * <p>
 * This is only a guide for the receptionist. The real check is still
 * {@code AppointmentService.checkForConflicts}, which runs when the booking is saved.
 */
public record DayAvailability(LocalDate date, boolean past, List<Appointment> busy, List<FreeSlot> free) {

    /** Opening hours used to suggest free times. */
    public static final LocalTime OPENS = LocalTime.of(9, 0);
    public static final LocalTime CLOSES = LocalTime.of(20, 0);

    /** A free gap in the day, from one time to another. */
    public record FreeSlot(LocalTime from, LocalTime to) {
    }

    /**
     * @param appointments every appointment around that day (any vet, any animal)
     * @param vetId        the vet being booked
     * @param animalId     the patient being booked, or null if not chosen yet
     * @param minutes      length of the new appointment
     * @param now          current time, so free times already in the past are not offered
     */
    public static DayAvailability of(LocalDate date, List<Appointment> appointments, Long vetId,
                                     String animalId, int minutes, LocalDateTime now) {
        LocalDateTime dayOpens = date.atTime(OPENS);
        LocalDateTime dayCloses = date.atTime(CLOSES);

        // Same rule as AppointmentService: cancelled and no-show slots are free again.
        List<Appointment> busy = appointments.stream()
                .filter(a -> a.getStatus() == AppointmentStatus.SCHEDULED
                        || a.getStatus() == AppointmentStatus.COMPLETED)
                .filter(a -> Objects.equals(a.getVet().getId(), vetId)
                        || (animalId != null && Objects.equals(a.getAnimal().getId(), animalId)))
                .filter(a -> a.overlaps(date.atStartOfDay(), date.plusDays(1).atStartOfDay()))
                .sorted(Comparator.comparing(Appointment::getStart))
                .toList();

        boolean past = date.isBefore(now.toLocalDate());
        List<FreeSlot> free = new ArrayList<>();
        if (!past && minutes > 0) {
            // Walk through the day: every gap between two busy blocks is a free slot.
            LocalDateTime cursor = later(dayOpens, roundUpToQuarter(now));
            for (Appointment a : busy) {
                addIfLongEnough(free, cursor, earlier(a.getStart(), dayCloses), minutes);
                cursor = later(cursor, a.getEnd());
            }
            addIfLongEnough(free, cursor, dayCloses, minutes);
        }
        return new DayAvailability(date, past, busy, free);
    }

    private static void addIfLongEnough(List<FreeSlot> free, LocalDateTime from, LocalDateTime to, int minutes) {
        if (!from.plusMinutes(minutes).isAfter(to)) {
            free.add(new FreeSlot(from.toLocalTime(), to.toLocalTime()));
        }
    }

    private static LocalDateTime roundUpToQuarter(LocalDateTime time) {
        LocalDateTime whole = time.withSecond(0).withNano(0);
        int extra = (15 - whole.getMinute() % 15) % 15;
        if (extra == 0 && whole.isBefore(time)) {
            extra = 15;
        }
        return whole.plusMinutes(extra);
    }

    private static LocalDateTime later(LocalDateTime a, LocalDateTime b) {
        return a.isAfter(b) ? a : b;
    }

    private static LocalDateTime earlier(LocalDateTime a, LocalDateTime b) {
        return a.isBefore(b) ? a : b;
    }
}
