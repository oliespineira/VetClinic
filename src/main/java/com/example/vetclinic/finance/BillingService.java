package com.example.vetclinic.finance;

import com.example.vetclinic.clientsandpatients.Client;
import com.example.vetclinic.clientsandpatients.ClientRepository;
import com.example.vetclinic.common.exception.BusinessRuleException;
import com.example.vetclinic.common.exception.ConflictException;
import com.example.vetclinic.common.exception.ResourceNotFoundException;
import com.example.vetclinic.franchise.ClinicManager;
import com.example.vetclinic.franchise.Employee;
import com.example.vetclinic.franchise.Location;
import com.example.vetclinic.inventory.InventoryService;
import com.example.vetclinic.inventory.Product;
import com.example.vetclinic.inventory.ProductType;
import com.example.vetclinic.medical.treatment.MedicalRecord;
import com.example.vetclinic.medical.treatment.Treatment;
import com.example.vetclinic.medical.treatment.TreatmentRepository;
import com.example.vetclinic.medical.treatment.exception.UnauthorizedActionException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class BillingService {
    private final InvoiceRepository invoices;
    private final InvoiceLineRepository invoiceLines;
    private final ClientRepository clients;
    private final TreatmentRepository treatments;
    private final InventoryService inventory;
    private final FinanceAccess access;
    private final EstimateService estimates;
    private final Clock clock;

    BillingService(InvoiceRepository invoices, InvoiceLineRepository invoiceLines, ClientRepository clients,
                   TreatmentRepository treatments, InventoryService inventory, FinanceAccess access,
                   EstimateService estimates, Clock clock) {
        this.invoices = invoices;
        this.invoiceLines = invoiceLines;
        this.clients = clients;
        this.treatments = treatments;
        this.inventory = inventory;
        this.access = access;
        this.estimates = estimates;
        this.clock = clock;
    }

    public InvoiceResponse issue(Long actorId, BillingRequests.Issue request) {
        Employee actor = access.receptionist(actorId);
        Location location = actor.getLocation();
        Client client = clients.findForBilling(request.clientId())
                .orElseThrow(() -> new ResourceNotFoundException("Client", request.clientId()));
        if (request.treatmentIds().isEmpty() && request.products().isEmpty()) {
            throw new BusinessRuleException("An invoice must have at least one line");
        }
        if (invoices.existsByClientIdAndReference(client.getId(), request.reference())) {
            throw new ConflictException("An invoice with this reference already exists for the client");
        }

        Invoice invoice = new Invoice(client, location, request.reference(), LocalDate.now(clock));
        Set<Long> treatmentIds = new HashSet<>();
        for (Long treatmentId : request.treatmentIds()) {
            if (!treatmentIds.add(treatmentId) || invoiceLines.existsByTreatment_Id(treatmentId)) {
                throw new ConflictException("Treatment " + treatmentId + " has already been included");
            }
            Treatment treatment = treatments.findById(treatmentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Treatment", treatmentId));
            MedicalRecord record = treatment.getMedicalRecord();
            if (!client.getId().equals(record.getAnimal().getOwner().getId())) {
                throw new CaseNotEligibleException("Treatment " + treatmentId + " belongs to another client");
            }
            if (!treatment.isCompleted()) {
                throw new CaseNotEligibleException("Treatment " + treatmentId + " must be completed before billing");
            }
            Location treatmentLocation = treatment.getLocation();
            if (treatmentLocation == null || !location.getId().equals(treatmentLocation.getId())) {
                throw new CaseNotEligibleException("Treatment " + treatmentId + " belongs to a different location");
            }
            invoice.addLine(new InvoiceLine(invoice, treatment));
        }
        for (BillingRequests.ProductSale sale : request.products()) {
            Product product = inventory.getProduct(sale.productId());
            if (product.getType() != ProductType.OTC || product.isPrescriptionRequired()) {
                throw new UnauthorizedActionException("Only over-the-counter products can be sold on an invoice");
            }
            invoice.addLine(new InvoiceLine(invoice, product, sale.quantity()));
        }

        estimates.checkBudget(client.getId(), location, invoice.getTotal());
        for (BillingRequests.ProductSale sale : request.products()) {
            inventory.consume(sale.productId(), location.getId(), sale.quantity());
        }
        return InvoiceResponse.from(invoices.saveAndFlush(invoice));
    }

    public InvoiceResponse recordPayment(Long actorId, Long invoiceId, BillingRequests.RecordPayment request) {
        Employee actor = access.receptionist(actorId);
        Invoice invoice = invoices.findForPayment(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice", invoiceId));
        access.requireLocation(actor, invoice.getLocation());
        invoice.recordPayment(request.reference(), request.amount(), request.method(), LocalDate.now(clock));
        return InvoiceResponse.from(invoices.saveAndFlush(invoice));
    }

    @Transactional(readOnly = true)
    public InvoiceResponse get(Long actorId, Long invoiceId) {
        Employee actor = access.employee(actorId);
        Invoice invoice = invoices.findById(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice", invoiceId));
        access.requireLocation(actor, invoice.getLocation());
        return InvoiceResponse.from(invoice);
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> list(Long actorId, String clientId) {
        Employee actor = access.employee(actorId);
        List<Invoice> results;
        if (actor instanceof ClinicManager manager && manager.getClinic() != null) {
            results = invoices.findByClientIdAndLocationClinicIdOrderByIdDesc(clientId, manager.getClinic().getId());
        } else {
            Location location = access.requireReceptionist(actor).getLocation();
            results = invoices.findByClientIdAndLocationIdOrderByIdDesc(clientId, location.getId());
        }
        return results.stream().map(InvoiceResponse::from).toList();
    }
}
