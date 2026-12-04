package com.example.vetclinic.finance;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record InvoiceResponse(Long id, String clientId, Long locationId, UUID reference, LocalDate issueDate,
                              InvoiceStatus status, BigDecimal total, BigDecimal paid, BigDecimal outstanding,
                              List<Line> lines, List<PaymentEntry> payments) {
    static InvoiceResponse from(Invoice invoice) {
        return new InvoiceResponse(invoice.getId(), invoice.getClient().getId(), invoice.getLocation().getId(),
                invoice.getReference(), invoice.getIssueDate(), invoice.getStatus(), invoice.getTotal(),
                invoice.getPaid(), invoice.getOutstanding(), invoice.getLines().stream().map(Line::from).toList(),
                invoice.getPayments().stream().map(PaymentEntry::from).toList());
    }

    public record Line(Long treatmentId, Long productId, String description, int quantity,
                       BigDecimal unitPrice, BigDecimal total) {
        static Line from(InvoiceLine line) {
            return new Line(line.getTreatmentId(), line.getProductId(), line.getDescription(),
                    line.getQuantity(), line.getUnitPrice(), line.getTotal());
        }
    }

    public record PaymentEntry(Long id, UUID reference, BigDecimal amount, PaymentMethod method, LocalDate date) {
        static PaymentEntry from(Payment payment) {
            return new PaymentEntry(payment.getId(), payment.getReference(), payment.getAmount(),
                    payment.getMethod(), payment.getPaymentDate());
        }
    }
}
