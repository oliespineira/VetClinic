package com.example.vetclinic.web;

import com.example.vetclinic.clientsandpatients.Animal;
import com.example.vetclinic.clientsandpatients.AnimalKind;
import com.example.vetclinic.clientsandpatients.AnimalRepository;
import com.example.vetclinic.clientsandpatients.AnimalService;
import com.example.vetclinic.clientsandpatients.Client;
import com.example.vetclinic.clientsandpatients.ClientService;
import com.example.vetclinic.clientsandpatients.Species;
import com.example.vetclinic.common.exception.ResourceNotFoundException;
import com.example.vetclinic.common.exception.VetClinicException;
import com.example.vetclinic.medical.treatment.exception.UnauthorizedActionException;
import com.example.vetclinic.finance.BillingService;
import com.example.vetclinic.finance.EstimateService;
import com.example.vetclinic.finance.InvoiceResponse;
import com.example.vetclinic.finance.PaymentMethod;
import com.example.vetclinic.inventory.ProductType;
import com.example.vetclinic.medical.treatment.MedicalRecord;
import com.example.vetclinic.medical.treatment.Treatment;
import com.example.vetclinic.medical.treatment.TreatmentService;
import com.example.vetclinic.finance.FinanceReportService;
import com.example.vetclinic.franchise.ClinicManager;
import com.example.vetclinic.franchise.Employee;
import com.example.vetclinic.franchise.EmployeeRepository;
import com.example.vetclinic.franchise.Location;
import com.example.vetclinic.franchise.LocationRepository;
import com.example.vetclinic.franchise.StaffRole;
import com.example.vetclinic.inventory.Batch;
import com.example.vetclinic.inventory.InventoryService;
import com.example.vetclinic.inventory.Product;
import com.example.vetclinic.medical.appointment.Appointment;
import com.example.vetclinic.medical.appointment.AppointmentService;
import com.example.vetclinic.medical.appointment.AppointmentType;
import com.example.vetclinic.reporting.ClinicOverviewService;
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
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The web pages (Thymeleaf). Like the REST controllers it stays thin: it reads the form,
 * calls the same services the REST API uses, and chooses a page. No business rule lives here,
 * so the UI and the API can never disagree.
 */
@Controller
public class WebController {

    private final ClinicOverviewService overviewService;
    private final FinanceReportService financeReportService;
    private final BillingService billingService;
    private final EstimateService estimateService;
    private final TreatmentService treatmentService;
    private final ClientService clientService;
    private final AnimalService animalService;
    private final AnimalRepository animalRepository;
    private final AppointmentService appointmentService;
    private final InventoryService inventoryService;
    private final EmployeeRepository employeeRepository;
    private final LocationRepository locationRepository;
    private final Clock clock;

    public WebController(ClinicOverviewService overviewService, FinanceReportService financeReportService,
                         BillingService billingService, EstimateService estimateService,
                         TreatmentService treatmentService, ClientService clientService,
                         AnimalService animalService, AnimalRepository animalRepository,
                         AppointmentService appointmentService, InventoryService inventoryService,
                         EmployeeRepository employeeRepository, LocationRepository locationRepository,
                         Clock clock) {
        this.overviewService = overviewService;
        this.financeReportService = financeReportService;
        this.billingService = billingService;
        this.estimateService = estimateService;
        this.treatmentService = treatmentService;
        this.clientService = clientService;
        this.animalService = animalService;
        this.animalRepository = animalRepository;
        this.appointmentService = appointmentService;
        this.inventoryService = inventoryService;
        this.employeeRepository = employeeRepository;
        this.locationRepository = locationRepository;
        this.clock = clock;
    }

    // ------------------------------------------------------------ dashboard

    @GetMapping("/")
    public String dashboard(@RequestParam(name = "locationId", required = false) Long locationId,
                            @ModelAttribute("me") Employee me, Model model) {
        List<Location> locations = locationRepository.findAll();
        Long selected = selectedLocation(locationId, me, locations);
        model.addAttribute("locations", locations);
        model.addAttribute("selectedLocation", selected);
        model.addAttribute("overview", overviewService.overview(selected));
        model.addAttribute("today", LocalDate.now(clock));
        if (me instanceof ClinicManager) {
            model.addAttribute("finance", financeReportService.dashboard(me.getId()));
        }
        return "dashboard";
    }

    // -------------------------------------------------------------- clients

    @GetMapping("/clients")
    public String clients(@RequestParam(name = "name", required = false) String name, Model model) {
        model.addAttribute("clients", clientService.search(name));
        model.addAttribute("name", name);
        return "clients";
    }

    @PostMapping("/clients")
    public String registerClient(@RequestParam("name") String name,
                                 @RequestParam(name = "email", required = false) String email,
                                 @RequestParam(name = "phone", required = false) String phone,
                                 RedirectAttributes redirect) {
        try {
            Client client = clientService.register(name, email, phone);
            redirect.addFlashAttribute("message", client.getName() + " is now a client (" + client.getId() + ").");
            return "redirect:/clients/" + client.getId();
        } catch (VetClinicException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/clients";
        }
    }

    @GetMapping("/clients/{id}")
    public String client(@PathVariable("id") String id, @ModelAttribute("me") Employee me, Model model) {
        model.addAttribute("client", clientService.get(id));
        model.addAttribute("animals", animalService.getAnimalsOfClient(id));
        model.addAttribute("kinds", AnimalKind.values());
        model.addAttribute("livestockTypes", List.of(Species.CATTLE, Species.SHEEP, Species.PIG, Species.HORSE));
        model.addAttribute("isReceptionist", me.getRole() == StaffRole.RECEPTIONIST);
        // Billing is for the front desk and managers; the finance services check the location.
        if (me.getRole() == StaffRole.RECEPTIONIST || me.getRole() == StaffRole.CLINIC_MANAGER) {
            List<InvoiceResponse> invoices = billingService.list(me.getId(), id);
            model.addAttribute("invoices", invoices);
            model.addAttribute("estimates", estimateService.listForClient(me.getId(), id));
            model.addAttribute("paymentMethods", PaymentMethod.values());
            model.addAttribute("newReference", UUID.randomUUID());
            if (me.getRole() == StaffRole.RECEPTIONIST) {
                model.addAttribute("unbilled", unbilledTreatments(id, me, invoices));
                model.addAttribute("otcProducts", inventoryService.getProducts().stream()
                        .filter(p -> p.getType() == ProductType.OTC && !p.isPrescriptionRequired()).toList());
            }
            if (me instanceof ClinicManager) {
                model.addAttribute("budget", budgetOrNull(me.getId(), id));
            }
        }
        return "client";
    }

    @PostMapping("/clients/{id}/animals")
    public String registerAnimal(@PathVariable("id") String clientId,
                                 @RequestParam("kind") AnimalKind kind,
                                 @RequestParam("name") String name,
                                 @RequestParam(name = "dateOfBirth", required = false)
                                 @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateOfBirth,
                                 @RequestParam(name = "breed", required = false) String breed,
                                 @RequestParam(name = "speciesName", required = false) String speciesName,
                                 @RequestParam(name = "livestockType", required = false) Species livestockType,
                                 @RequestParam(name = "earTagNumber", required = false) String earTagNumber,
                                 @RequestParam(name = "microchipNumber", required = false) String microchipNumber,
                                 RedirectAttributes redirect) {
        try {
            Animal animal = animalService.register(clientId, kind, name, dateOfBirth, breed, speciesName,
                    livestockType, earTagNumber, microchipNumber);
            redirect.addFlashAttribute("message", animal.getName() + " joined the clinic as " + animal.getId() + ".");
        } catch (VetClinicException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/clients/" + clientId;
    }

    @PostMapping("/animals/{id}/weight")
    public String updateWeight(@PathVariable("id") String animalId, @RequestParam("weightKg") BigDecimal weightKg,
                               RedirectAttributes redirect) {
        Animal animal = animalService.get(animalId);
        try {
            animalService.updateWeight(animalId, weightKg);
            redirect.addFlashAttribute("message", animal.getName() + " now weighs " + weightKg + " kg.");
        } catch (VetClinicException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/clients/" + animal.getOwner().getId();
    }

    /** A completed treatment of one of the client's animals that is not on an invoice yet. */
    public record UnbilledTreatment(Long id, String animalName, String description, LocalDate date, BigDecimal cost) {
    }

    /**
     * Completed treatments at the receptionist's branch that are not invoiced yet. The billing
     * service checks all of this again when the invoice is issued; this only fills the form.
     */
    private List<UnbilledTreatment> unbilledTreatments(String clientId, Employee me, List<InvoiceResponse> invoices) {
        Set<Long> billed = new HashSet<>();
        invoices.forEach(i -> i.lines().forEach(l -> { if (l.treatmentId() != null) billed.add(l.treatmentId()); }));
        List<UnbilledTreatment> result = new ArrayList<>();
        for (Animal animal : animalService.getAnimalsOfClient(clientId)) {
            for (MedicalRecord record : treatmentService.getHistory(animal.getId())) {
                for (Treatment t : record.getTreatments()) {
                    boolean sameBranch = t.getLocation() != null && me.getLocation() != null
                            && t.getLocation().getId().equals(me.getLocation().getId());
                    if (t.isCompleted() && sameBranch && !billed.contains(t.getId())) {
                        result.add(new UnbilledTreatment(t.getId(), animal.getName(), t.getDescription(),
                                t.getDate(), t.getCost()));
                    }
                }
            }
        }
        return result;
    }

    private EstimateService.BudgetResponse budgetOrNull(Long managerId, String clientId) {
        try {
            return estimateService.getBudget(managerId, clientId);
        } catch (VetClinicException noBudgetYet) {
            return null;
        }
    }

    @PostMapping("/clients/{id}/contact")
    public String updateContact(@PathVariable("id") String clientId,
                                @RequestParam(name = "email", required = false) String email,
                                @RequestParam(name = "phone", required = false) String phone,
                                RedirectAttributes redirect) {
        try {
            clientService.updateContactDetails(clientId, email, phone);
            redirect.addFlashAttribute("message", "Contact details updated.");
        } catch (VetClinicException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/clients/" + clientId;
    }

    // --------------------------------------------------------- appointments

    @GetMapping("/appointments")
    public String appointments(@ModelAttribute("me") Employee me, Model model) {
        LocalDate today = LocalDate.now(clock);
        List<Appointment> week = appointmentService
                .findBetween(today.atStartOfDay(), today.plusDays(7).atStartOfDay()).stream()
                .sorted(Comparator.comparing(Appointment::getStart))
                .toList();
        Map<LocalDate, List<Appointment>> byDay = new LinkedHashMap<>();
        for (Appointment a : week) {
            byDay.computeIfAbsent(a.getStart().toLocalDate(), d -> new ArrayList<>()).add(a);
        }
        model.addAttribute("days", byDay);
        model.addAttribute("today", today);
        model.addAttribute("animals", animalRepository.findAll(
                org.springframework.data.domain.Sort.by("name")));
        model.addAttribute("vets", employeeRepository.findAll().stream()
                .filter(e -> e.isActive() && e.canTreatAnimals()).toList());
        model.addAttribute("locations", locationRepository.findAll());
        model.addAttribute("types", AppointmentType.values());
        // After a refused booking the form comes back filled in (see book()); otherwise suggest tomorrow at 09:00.
        if (!model.containsAttribute("booking")) {
            Long location = me.getLocation() == null ? null : me.getLocation().getId();
            model.addAttribute("booking", new BookingForm(null, null, location, today.plusDays(1),
                    DayAvailability.OPENS, 30, AppointmentType.CHECKUP));
        }
        return "appointments";
    }

    /** What the receptionist typed in the booking form, kept so a refused booking need not be retyped. */
    public record BookingForm(String animalId, Long vetId, Long locationId, LocalDate date, LocalTime time,
                              int durationMinutes, AppointmentType type) {
    }

    /**
     * The vet's day, shown inside the booking form while the receptionist picks a time.
     * Returns only a piece of the page, which the browser puts into the form (see app.js).
     */
    @GetMapping("/appointments/availability")
    public String availability(@RequestParam("vetId") Long vetId,
                               @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                               @RequestParam(name = "animalId", required = false) String animalId,
                               @RequestParam(name = "durationMinutes", defaultValue = "30") int durationMinutes,
                               Model model) {
        // Start the search earlier so a long appointment from the previous evening is not missed.
        List<Appointment> around = appointmentService.findBetween(
                date.atStartOfDay().minusMinutes(AppointmentService.MAX_DURATION_MINUTES),
                date.plusDays(1).atStartOfDay());
        model.addAttribute("slots", DayAvailability.of(date, around, vetId, blankToNull(animalId),
                durationMinutes, LocalDateTime.now(clock)));
        model.addAttribute("vetId", vetId);
        model.addAttribute("vetName", employeeRepository.findById(vetId).map(Employee::getName).orElse("This vet"));
        return "appointments :: availability";
    }

    @PostMapping("/appointments")
    public String book(@RequestParam("animalId") String animalId,
                       @RequestParam("vetId") Long vetId,
                       @RequestParam("locationId") Long locationId,
                       @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                       @RequestParam("time") @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime time,
                       @RequestParam("durationMinutes") int durationMinutes,
                       @RequestParam("type") AppointmentType type,
                       RedirectAttributes redirect) {
        try {
            Appointment a = appointmentService.book(animalId, vetId, locationId, date.atTime(time), durationMinutes, type);
            redirect.addFlashAttribute("message", "Booked " + a.getReference() + " for " + a.getAnimal().getName()
                    + " on " + date + " at " + time + ".");
        } catch (VetClinicException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            redirect.addFlashAttribute("booking",
                    new BookingForm(animalId, vetId, locationId, date, time, durationMinutes, type));
        }
        return "redirect:/appointments";
    }

    @PostMapping("/appointments/{reference}/reschedule")
    public String reschedule(@PathVariable("reference") String reference,
                             @RequestParam("start") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
                             @RequestParam("durationMinutes") int durationMinutes,
                             RedirectAttributes redirect) {
        try {
            Appointment a = appointmentService.reschedule(reference, start, durationMinutes);
            redirect.addFlashAttribute("message", a.getReference() + " moved to "
                    + a.getStart().toLocalDate() + " at " + a.getStart().toLocalTime() + ".");
        } catch (VetClinicException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/appointments";
    }

    @PostMapping("/appointments/{reference}/{action}")
    public String changeStatus(@PathVariable("reference") String reference, @PathVariable("action") String action,
                               RedirectAttributes redirect) {
        try {
            Appointment a = switch (action) {
                case "complete" -> appointmentService.complete(reference);
                case "cancel" -> appointmentService.cancel(reference);
                case "no-show" -> appointmentService.markNoShow(reference);
                default -> throw new ResourceNotFoundException("Action", action);
            };
            redirect.addFlashAttribute("message", a.getReference() + " is now " + a.getStatus().name().toLowerCase() + ".");
        } catch (VetClinicException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/appointments";
    }

    // ---------------------------------------------------------------- stock

    /** One product at one location, with its batches, for the stock page. */
    public record StockRow(Product product, int usable, boolean low, List<Batch> batches) {
    }

    @GetMapping("/stock")
    public String stock(@RequestParam(name = "locationId", required = false) Long locationId,
                        @ModelAttribute("me") Employee me, Model model) {
        List<Location> locations = locationRepository.findAll();
        Long selected = selectedLocation(locationId, me, locations);
        Map<Product, List<Batch>> byProduct = new LinkedHashMap<>();
        if (selected != null) {
            for (Batch b : inventoryService.getStock(selected)) {
                byProduct.computeIfAbsent(b.getProduct(), p -> new ArrayList<>()).add(b);
            }
        }
        if (selected != null) {
            for (Product p : inventoryService.getProducts()) {
                byProduct.putIfAbsent(p, new ArrayList<>());
            }
        }
        List<StockRow> rows = new ArrayList<>();
        for (Map.Entry<Product, List<Batch>> e : byProduct.entrySet()) {
            Product p = e.getKey();
            rows.add(new StockRow(p, inventoryService.usableQuantity(p.getId(), selected),
                    inventoryService.isLowStock(p, selected), e.getValue()));
        }
        model.addAttribute("locations", locations);
        model.addAttribute("selectedLocation", selected);
        model.addAttribute("rows", rows);
        model.addAttribute("today", LocalDate.now(clock));
        model.addAttribute("canReceive", canReceiveStock(me));
        model.addAttribute("productTypes", ProductType.values());
        model.addAttribute("isManager", me instanceof ClinicManager);
        return "stock";
    }

    /**
     * Records a delivery: a new batch with its own number and expiry date. For a manager, the
     * delivery cost is also recorded as an expense, so it appears in the monthly finance report.
     */
    @PostMapping("/stock/receive")
    public String receiveStock(@ModelAttribute("me") Employee me,
                               @RequestParam("productId") Long productId,
                               @RequestParam("locationId") Long locationId,
                               @RequestParam("batchNumber") String batchNumber,
                               @RequestParam("expiryDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expiryDate,
                               @RequestParam("quantity") int quantity,
                               @RequestParam(name = "totalCost", required = false) BigDecimal totalCost,
                               RedirectAttributes redirect) {
        try {
            if (!canReceiveStock(me)) {
                throw new UnauthorizedActionException("Only reception and managers can record deliveries");
            }
            Batch batch = inventoryService.receiveStock(productId, locationId, batchNumber, expiryDate, quantity);
            String message = quantity + " units of " + batch.getProduct().getName() + " added (batch " + batchNumber + ").";
            if (totalCost != null && totalCost.signum() > 0 && me instanceof ClinicManager) {
                financeReportService.recordExpense(me.getId(), locationId, UUID.randomUUID(),
                        "Stock delivery: " + batch.getProduct().getName() + " (" + batchNumber + ")",
                        totalCost, LocalDate.now(clock));
                message += " Cost recorded as an expense.";
            }
            redirect.addFlashAttribute("message", message);
        } catch (VetClinicException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/stock?locationId=" + locationId;
    }

    /** A new product in the catalogue. Only the clinic manager decides what the clinic stocks. */
    @PostMapping("/stock/products")
    public String addProduct(@ModelAttribute("me") Employee me,
                             @RequestParam("name") String name,
                             @RequestParam("type") ProductType type,
                             @RequestParam("unitPrice") BigDecimal unitPrice,
                             @RequestParam(name = "prescriptionRequired", defaultValue = "false") boolean prescriptionRequired,
                             @RequestParam(name = "withdrawalDays", defaultValue = "0") int withdrawalDays,
                             @RequestParam("minimumStock") int minimumStock,
                             @RequestParam(name = "locationId", required = false) Long locationId,
                             RedirectAttributes redirect) {
        try {
            if (!(me instanceof ClinicManager)) {
                throw new UnauthorizedActionException("Only the clinic manager can add products to the catalogue");
            }
            Product product = inventoryService.addProduct(new Product(name, type, unitPrice, prescriptionRequired,
                    withdrawalDays, minimumStock));
            redirect.addFlashAttribute("message", product.getName() + " added to the catalogue. Record a delivery to stock it.");
        } catch (VetClinicException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/stock" + (locationId == null ? "" : "?locationId=" + locationId);
    }

    private static boolean canReceiveStock(Employee me) {
        return me.getRole() == StaffRole.RECEPTIONIST || me.getRole() == StaffRole.CLINIC_MANAGER;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private static Long selectedLocation(Long requested, Employee me, List<Location> locations) {
        if (requested != null) {
            return requested;
        }
        if (me.getLocation() != null) {
            return me.getLocation().getId();
        }
        return locations.isEmpty() ? null : locations.get(0).getId();
    }
}
