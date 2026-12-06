package com.example.vetclinic.web;

import com.example.vetclinic.clientsandpatients.Animal;
import com.example.vetclinic.clientsandpatients.AnimalService;
import com.example.vetclinic.common.exception.BusinessRuleException;
import com.example.vetclinic.common.exception.VetClinicException;
import com.example.vetclinic.finance.CommissionRuleType;
import com.example.vetclinic.finance.CommissionService;
import com.example.vetclinic.franchise.Employee;
import com.example.vetclinic.franchise.StaffRole;
import com.example.vetclinic.inventory.InventoryService;
import com.example.vetclinic.inventory.Product;
import com.example.vetclinic.inventory.ProductType;
import com.example.vetclinic.medical.appointment.AppointmentService;
import com.example.vetclinic.medical.treatment.RecordLock;
import com.example.vetclinic.medical.treatment.RecordLockService;
import com.example.vetclinic.medical.treatment.TreatmentService;
import com.example.vetclinic.medical.treatment.dto.MedicalRecordResponse;
import com.example.vetclinic.medical.vaccination.VaccinationSchedule;
import com.example.vetclinic.medical.vaccination.VaccinationService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * The patient file: medical history, treatments, surgeries and vaccination schedules.
 * Every action calls the medical services; who may do what is decided there
 * (for example, only a surgeon can plan a surgery). The page only hides buttons
 * that would be refused anyway.
 *
 * While another employee holds the file's edit lock, the page is read-only for
 * everyone else: the history stays visible and the forms that change it are hidden.
 * RecordLockService still refuses the change if a stale page submits one.
 */
@Controller
public class MedicalWebController {

    private static final DateTimeFormatter HOUR_MINUTE = DateTimeFormatter.ofPattern("HH:mm");

    private final AnimalService animalService;
    private final TreatmentService treatmentService;
    private final VaccinationService vaccinationService;
    private final AppointmentService appointmentService;
    private final InventoryService inventoryService;
    private final CommissionService commissionService;
    private final RecordLockService recordLockService;
    private final Clock clock;

    public MedicalWebController(AnimalService animalService, TreatmentService treatmentService,
                                VaccinationService vaccinationService, AppointmentService appointmentService,
                                InventoryService inventoryService, CommissionService commissionService,
                                RecordLockService recordLockService, Clock clock) {
        this.animalService = animalService;
        this.treatmentService = treatmentService;
        this.vaccinationService = vaccinationService;
        this.appointmentService = appointmentService;
        this.inventoryService = inventoryService;
        this.commissionService = commissionService;
        this.recordLockService = recordLockService;
        this.clock = clock;
    }

    @GetMapping("/animals/{id}")
    public String animal(@PathVariable("id") String id, @ModelAttribute("me") Employee me, Model model) {
        Animal animal = animalService.get(id);
        List<MedicalRecordResponse> history = treatmentService.getHistory(id).stream()
                .map(MedicalRecordResponse::from).toList().reversed();   // newest first
        List<Product> products = inventoryService.getProducts();
        RecordLock lock = recordLockService.activeLock(id).orElse(null);
        boolean lockedByOther = lock != null && !lock.isHeldBy(me);
        model.addAttribute("animal", animal);
        model.addAttribute("history", history);
        model.addAttribute("schedules", vaccinationService.getSchedulesForAnimal(id));
        model.addAttribute("protocols", vaccinationService.getProtocols(animal.getSpecies()));
        model.addAttribute("appointments", appointmentService.findForAnimal(id));
        model.addAttribute("vaccineProducts", products.stream().filter(p -> p.getType() == ProductType.VACCINE).toList());
        model.addAttribute("medicineProducts", products.stream().filter(p -> p.getType() != ProductType.VACCINE).toList());
        // Read-only while someone else is editing: the forms that change the file are hidden.
        model.addAttribute("canTreat", me.canTreatAnimals() && !lockedByOther);
        model.addAttribute("isSurgeon", me.canPerformSurgery() && !lockedByOther);
        model.addAttribute("lock", lock);
        model.addAttribute("lockedByOther", lockedByOther);
        model.addAttribute("canStartEditing", lock == null && me.canTreatAnimals());
        model.addAttribute("lockMinutes", recordLockService.getTimeout().toMinutes());
        model.addAttribute("canChangeCost", me.getRole() != StaffRole.RECEPTIONIST);
        model.addAttribute("ruleTypes", CommissionRuleType.values());
        model.addAttribute("today", LocalDate.now(clock));
        return "animal";
    }

    // ----------------------------------------------------------- record lock

    @PostMapping("/animals/{id}/lock")
    public String startEditing(@PathVariable("id") String animalId, @ModelAttribute("me") Employee me,
                               RedirectAttributes redirect) {
        return run(animalId, redirect, () -> {
            RecordLock lock = recordLockService.startEditing(me.getId(), animalId);
            return "You are now editing this record, until " + lock.getExpiresAt().format(HOUR_MINUTE) + ".";
        });
    }

    @PostMapping("/animals/{id}/lock/release")
    public String finishEditing(@PathVariable("id") String animalId, @ModelAttribute("me") Employee me,
                                RedirectAttributes redirect) {
        return run(animalId, redirect, () -> {
            recordLockService.release(me.getId(), animalId);
            return "The record is free: other staff can edit it now.";
        });
    }

    // ------------------------------------------------------ medical records

    @PostMapping("/animals/{id}/records")
    public String openRecord(@PathVariable("id") String animalId, @ModelAttribute("me") Employee me,
                             @RequestParam("weightKg") BigDecimal weightKg,
                             @RequestParam(name = "diagnosis", required = false) String diagnosis,
                             @RequestParam(name = "notes", required = false) String notes,
                             @RequestParam(name = "appointmentReference", required = false) String appointmentReference,
                             RedirectAttributes redirect) {
        return run(animalId, redirect, () -> {
            var record = treatmentService.openRecord(me.getId(), animalId, blankToNull(appointmentReference),
                    weightKg, diagnosis, notes);
            return "Visit of " + record.getDate() + " opened.";
        });
    }

    @PostMapping("/records/{recordId}/vaccines")
    public String vaccine(@PathVariable("recordId") Long recordId, @ModelAttribute("me") Employee me,
                          @RequestParam("animalId") String animalId,
                          @RequestParam(name = "vaccinationScheduleId", required = false) Long scheduleId,
                          @RequestParam(name = "vaccineName", required = false) String vaccineName,
                          @RequestParam(name = "doseNumber", required = false) Integer doseNumber,
                          @RequestParam(name = "productId", required = false) Long productId,
                          @RequestParam("cost") BigDecimal cost,
                          RedirectAttributes redirect) {
        return run(animalId, redirect, () -> {
            // A vaccine given here always comes out of this clinic's stock.
            if (productId == null) {
                throw new BusinessRuleException("Choose the vaccine product: a dose given here is taken from stock.");
            }
            String name;
            int dose;
            if (scheduleId != null) {
                // On a schedule: the schedule already knows the vaccine and which dose this is.
                VaccinationSchedule schedule = vaccinationService.getSchedule(scheduleId);
                if (!schedule.getAnimal().getId().equals(animalId)) {
                    throw new BusinessRuleException("That vaccination schedule belongs to another patient.");
                }
                name = schedule.getProtocol().getVaccineName();
                dose = schedule.getDosesGiven() + 1;
            } else {
                if (vaccineName == null || vaccineName.isBlank() || doseNumber == null || doseNumber < 1) {
                    throw new BusinessRuleException("Enter the vaccine name and dose number, or choose a schedule.");
                }
                name = vaccineName.trim();
                dose = doseNumber;
            }
            treatmentService.recordVaccine(me.getId(), recordId, name, dose, scheduleId, productId, cost);
            return name + " (dose " + dose + ") recorded. One dose taken from stock."
                    + (scheduleId != null ? " Next due date updated." : "");
        });
    }

    @PostMapping("/records/{recordId}/medications")
    public String medication(@PathVariable("recordId") Long recordId, @ModelAttribute("me") Employee me,
                             @RequestParam("animalId") String animalId,
                             @RequestParam("medicineName") String medicineName,
                             @RequestParam("dosePerKgMg") BigDecimal dosePerKgMg,
                             @RequestParam("durationDays") int durationDays,
                             @RequestParam(name = "productId", required = false) Long productId,
                             @RequestParam("cost") BigDecimal cost,
                             RedirectAttributes redirect) {
        return run(animalId, redirect, () -> {
            var medication = treatmentService.recordMedication(me.getId(), recordId, medicineName, dosePerKgMg,
                    durationDays, productId, cost);
            return medication.getDescription() + " recorded.";
        });
    }

    @PostMapping("/records/{recordId}/surgeries")
    public String planSurgery(@PathVariable("recordId") Long recordId, @ModelAttribute("me") Employee me,
                              @RequestParam("animalId") String animalId,
                              @RequestParam("procedure") String procedure,
                              @RequestParam("estimatedCost") BigDecimal estimatedCost,
                              RedirectAttributes redirect) {
        return run(animalId, redirect, () -> {
            treatmentService.planSurgery(me.getId(), recordId, procedure, estimatedCost);
            return procedure + " planned. The owner's consent is needed before it can be completed.";
        });
    }

    @PostMapping("/surgeries/{id}/consent")
    public String consent(@PathVariable("id") Long surgeryId, @ModelAttribute("me") Employee me,
                          @RequestParam("animalId") String animalId,
                          @RequestParam("accepted") boolean accepted, RedirectAttributes redirect) {
        return run(animalId, redirect, () -> {
            treatmentService.signConsent(me.getId(), surgeryId, accepted);
            return accepted ? "Consent signed by the owner." : "The owner refused consent.";
        });
    }

    @PostMapping("/surgeries/{id}/complete")
    public String completeSurgery(@PathVariable("id") Long surgeryId, @ModelAttribute("me") Employee me,
                                  @RequestParam("animalId") String animalId,
                                  @RequestParam("finalCost") BigDecimal finalCost,
                                  @RequestParam("followUpStart") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                                  LocalDateTime followUpStart,
                                  @RequestParam("followUpMinutes") int followUpMinutes,
                                  RedirectAttributes redirect) {
        return run(animalId, redirect, () -> {
            var surgery = treatmentService.completeSurgery(me.getId(), surgeryId, finalCost, followUpStart, followUpMinutes);
            return "Surgery completed. Follow-up " + surgery.getFollowUp().getReference() + " booked.";
        });
    }

    @PostMapping("/surgeries/{id}/cancel")
    public String cancelSurgery(@PathVariable("id") Long surgeryId, @ModelAttribute("me") Employee me,
                                @RequestParam("animalId") String animalId, RedirectAttributes redirect) {
        return run(animalId, redirect, () -> {
            treatmentService.cancelSurgery(me.getId(), surgeryId);
            return "Surgery cancelled.";
        });
    }

    @PostMapping("/treatments/{id}/cost")
    public String changeCost(@PathVariable("id") Long treatmentId, @ModelAttribute("me") Employee me,
                             @RequestParam("animalId") String animalId, @RequestParam("newCost") BigDecimal newCost,
                             RedirectAttributes redirect) {
        return run(animalId, redirect, () -> {
            treatmentService.changeCost(me.getId(), treatmentId, newCost);
            return "Cost updated. The change is in the audit log.";
        });
    }

    @PostMapping("/treatments/{id}/commission")
    public String commission(@PathVariable("id") Long treatmentId, @ModelAttribute("me") Employee me,
                             @RequestParam("animalId") String animalId,
                             @RequestParam("ruleType") CommissionRuleType ruleType,
                             @RequestParam("value") BigDecimal value, RedirectAttributes redirect) {
        return run(animalId, redirect, () -> {
            var commission = commissionService.record(me.getId(), treatmentId, ruleType, value);
            return "Commission of " + commission.amount() + " € recorded for the vet.";
        });
    }

    // ----------------------------------------------------------- vaccination

    @PostMapping("/animals/{id}/schedules")
    public String addSchedule(@PathVariable("id") String animalId, @RequestParam("protocolId") Long protocolId,
                              @RequestParam("firstDueDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate firstDueDate,
                              RedirectAttributes redirect) {
        return run(animalId, redirect, () -> {
            var schedule = vaccinationService.createSchedule(animalId, protocolId, firstDueDate);
            return "Added to the " + schedule.getProtocol().getVaccineName() + " schedule.";
        });
    }

    @PostMapping("/animals/{id}/schedules/required")
    public String addRequiredSchedules(@PathVariable("id") String animalId,
                                       @RequestParam("firstDueDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate firstDueDate,
                                       RedirectAttributes redirect) {
        return run(animalId, redirect, () -> {
            int added = vaccinationService.createRequiredSchedules(animalId, firstDueDate).size();
            return added == 0 ? "Already on every vaccination protocol for this species."
                    : "Added to " + added + (added == 1 ? " vaccination schedule." : " vaccination schedules.");
        });
    }

    @PostMapping("/schedules/{id}/doses")
    public String recordDose(@PathVariable("id") Long scheduleId, @RequestParam("animalId") String animalId,
                             @RequestParam("doseDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate doseDate,
                             RedirectAttributes redirect) {
        return run(animalId, redirect, () -> {
            var schedule = vaccinationService.recordDose(scheduleId, doseDate);
            return "Dose given elsewhere recorded (no stock used, nothing billed). Next one due " + schedule.getNextDue() + ".";
        });
    }

    // ------------------------------------------------------------------ helpers

    /** Runs an action, shows its message or the business error, and goes back to the patient file. */
    private String run(String animalId, RedirectAttributes redirect, Action action) {
        try {
            redirect.addFlashAttribute("message", action.run());
        } catch (VetClinicException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/animals/" + animalId;
    }

    @FunctionalInterface
    private interface Action {
        String run();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
