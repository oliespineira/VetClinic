package com.example.vetclinic.web;

import com.example.vetclinic.clientsandpatients.Species;
import com.example.vetclinic.common.exception.VetClinicException;
import com.example.vetclinic.medical.vaccination.VaccinationService;
import com.example.vetclinic.notification.NotificationService;
import com.example.vetclinic.notification.NotificationType;
import com.example.vetclinic.notification.ReminderService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.LocalDate;

/** Vaccination protocols, what is due soon, and the reminders sent to owners. */
@Controller
public class VaccinationWebController {

    /** How far ahead the "due soon" list looks. */
    static final int DUE_SOON_DAYS = 30;

    private final VaccinationService vaccinationService;
    private final NotificationService notificationService;
    private final ReminderService reminderService;
    private final Clock clock;

    public VaccinationWebController(VaccinationService vaccinationService, NotificationService notificationService,
                                    ReminderService reminderService, Clock clock) {
        this.vaccinationService = vaccinationService;
        this.notificationService = notificationService;
        this.reminderService = reminderService;
        this.clock = clock;
    }

    @GetMapping("/vaccinations")
    public String vaccinations(@RequestParam(name = "type", required = false) NotificationType type, Model model) {
        LocalDate today = LocalDate.now(clock);
        model.addAttribute("protocols", vaccinationService.getProtocols(null));
        // Overdue ones are included: the list starts far in the past.
        model.addAttribute("due", vaccinationService.getDueBetween(today.minusYears(20), today.plusDays(DUE_SOON_DAYS)));
        model.addAttribute("notifications", notificationService.findAll(type));
        model.addAttribute("notificationType", type);
        model.addAttribute("notificationTypes", NotificationType.values());
        model.addAttribute("species", Species.values());
        model.addAttribute("today", today);
        model.addAttribute("dueSoonDays", DUE_SOON_DAYS);
        return "vaccinations";
    }

    @PostMapping("/vaccinations/protocols")
    public String createProtocol(@RequestParam("vaccineName") String vaccineName,
                                 @RequestParam("species") Species species,
                                 @RequestParam("initialDoses") int initialDoses,
                                 @RequestParam("weeksBetweenDoses") int weeksBetweenDoses,
                                 @RequestParam("boosterIntervalMonths") int boosterIntervalMonths,
                                 RedirectAttributes redirect) {
        try {
            vaccinationService.createProtocol(vaccineName, species, initialDoses, weeksBetweenDoses, boosterIntervalMonths);
            redirect.addFlashAttribute("message", vaccineName + " protocol created.");
        } catch (VetClinicException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/vaccinations";
    }

    /** Runs the same job that the scheduler runs every morning at 08:00. */
    @PostMapping("/vaccinations/reminders")
    public String sendReminders(RedirectAttributes redirect) {
        int sent = reminderService.sendDueVaccinationReminders().size();
        redirect.addFlashAttribute("message", sent == 0
                ? "No reminders to send: every owner with a vaccine due in the next week has already been told."
                : sent + (sent == 1 ? " reminder sent." : " reminders sent."));
        return "redirect:/vaccinations";
    }
}
