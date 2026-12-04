package com.example.vetclinic.web;

import com.example.vetclinic.clientsandpatients.Animal;
import com.example.vetclinic.clientsandpatients.Cat;
import com.example.vetclinic.clientsandpatients.Client;
import com.example.vetclinic.clientsandpatients.Dog;
import com.example.vetclinic.franchise.Employee;
import com.example.vetclinic.franchise.Location;
import com.example.vetclinic.franchise.VetGeneral;
import com.example.vetclinic.medical.appointment.Appointment;
import com.example.vetclinic.medical.appointment.AppointmentType;
import com.example.vetclinic.web.DayAvailability.FreeSlot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** The free times the booking form suggests (no Spring, no database). */
class DayAvailabilityTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 10);
    private static final LocalDateTime DAY_BEFORE = DAY.minusDays(1).atTime(12, 0);

    private Animal rex;
    private Animal milo;
    private Employee vet;
    private Employee otherVet;
    private Location location;

    @BeforeEach
    void setUp() {
        Client owner = new Client("OWN-0001", "Jane Doe", "jane@example.com", "0123");
        rex = new Dog("PET-0001", "Rex", owner);
        milo = new Cat("PET-0002", "Milo", owner);
        vet = new VetGeneral(1L, "Dr Smith", "smith@clinic.com");
        otherVet = new VetGeneral(2L, "Dr Jones", "jones@clinic.com");
        location = new Location(1L, "Main clinic", "1 High St");
    }

    private Appointment at(Animal animal, Employee staff, int hour, int minute, int minutes) {
        Appointment a = new Appointment(animal, staff, location, DAY.atTime(hour, minute), minutes, AppointmentType.CHECKUP);
        ReflectionTestUtils.setField(a, "id", (long) (hour * 100 + minute));
        return a;
    }

    @Test
    void emptyDayIsFreeFromOpeningToClosing() {
        DayAvailability day = DayAvailability.of(DAY, List.of(), 1L, null, 30, DAY_BEFORE);

        assertThat(day.busy()).isEmpty();
        assertThat(day.free()).containsExactly(new FreeSlot(LocalTime.of(9, 0), LocalTime.of(20, 0)));
    }

    @Test
    void bookingsSplitTheDayIntoGaps() {
        List<Appointment> appointments = List.of(at(milo, vet, 10, 0, 30), at(milo, vet, 12, 0, 60));

        DayAvailability day = DayAvailability.of(DAY, appointments, 1L, null, 30, DAY_BEFORE);

        assertThat(day.free()).containsExactly(
                new FreeSlot(LocalTime.of(9, 0), LocalTime.of(10, 0)),
                new FreeSlot(LocalTime.of(10, 30), LocalTime.of(12, 0)),
                new FreeSlot(LocalTime.of(13, 0), LocalTime.of(20, 0)));
    }

    @Test
    void gapsShorterThanTheNewAppointmentAreNotOffered() {
        List<Appointment> appointments = List.of(at(milo, vet, 9, 20, 40));   // leaves 09:00–09:20

        DayAvailability day = DayAvailability.of(DAY, appointments, 1L, null, 30, DAY_BEFORE);

        assertThat(day.free()).containsExactly(new FreeSlot(LocalTime.of(10, 0), LocalTime.of(20, 0)));
    }

    @Test
    void otherVetsAppointmentsOnlyCountWhenTheyAreForThisPatient() {
        Appointment otherVetOtherPet = at(milo, otherVet, 9, 0, 60);
        Appointment otherVetSamePet = at(rex, otherVet, 15, 0, 60);

        DayAvailability day = DayAvailability.of(DAY, List.of(otherVetOtherPet, otherVetSamePet),
                1L, rex.getId(), 30, DAY_BEFORE);

        assertThat(day.busy()).containsExactly(otherVetSamePet);
        assertThat(day.free()).containsExactly(
                new FreeSlot(LocalTime.of(9, 0), LocalTime.of(15, 0)),
                new FreeSlot(LocalTime.of(16, 0), LocalTime.of(20, 0)));
    }

    @Test
    void cancelledAppointmentsFreeTheirSlot() {
        Appointment cancelled = at(milo, vet, 10, 0, 60);
        ReflectionTestUtils.setField(cancelled, "status",
                com.example.vetclinic.medical.appointment.AppointmentStatus.CANCELLED);

        DayAvailability day = DayAvailability.of(DAY, List.of(cancelled), 1L, null, 30, DAY_BEFORE);

        assertThat(day.busy()).isEmpty();
        assertThat(day.free()).hasSize(1);
    }

    @Test
    void todayStartsFromTheNextQuarterHourAndPastDaysOfferNothing() {
        DayAvailability today = DayAvailability.of(DAY, List.of(), 1L, null, 30, DAY.atTime(14, 7));
        DayAvailability yesterday = DayAvailability.of(DAY.minusDays(1), List.of(), 1L, null, 30, DAY.atTime(14, 7));

        assertThat(today.free()).containsExactly(new FreeSlot(LocalTime.of(14, 15), LocalTime.of(20, 0)));
        assertThat(yesterday.past()).isTrue();
        assertThat(yesterday.free()).isEmpty();
    }
}
