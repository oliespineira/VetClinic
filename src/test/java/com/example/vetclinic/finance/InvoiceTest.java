package com.example.vetclinic.finance;

import com.example.vetclinic.clientsandpatients.Client;
import com.example.vetclinic.common.exception.BusinessRuleException;
import com.example.vetclinic.common.exception.ConflictException;
import com.example.vetclinic.franchise.Location;
import com.example.vetclinic.inventory.Product;
import com.example.vetclinic.inventory.ProductType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InvoiceTest {
    private static final LocalDate DATE = LocalDate.of(2026, 12, 4);

    @Test
    void calculatesTheBalanceFromAllLinesAndRecordedPayments() {
        Invoice invoice = newInvoice();
        invoice.addLine(new InvoiceLine(invoice, product("300.00"), 1));
        invoice.addLine(new InvoiceLine(invoice, product("150.00"), 1));

        invoice.recordPayment(UUID.randomUUID(), new BigDecimal("250.00"), PaymentMethod.CARD, DATE);

        assertThat(invoice.getTotal()).isEqualByComparingTo("450.00");
        assertThat(invoice.getPaid()).isEqualByComparingTo("250.00");
        assertThat(invoice.getOutstanding()).isEqualByComparingTo("200.00");
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.PARTIALLY_PAID);
    }

    @Test
    void marksInvoicePaidWhenPaymentsCoverTheTotal() {
        Invoice invoice = newInvoice();
        invoice.addLine(new InvoiceLine(invoice, product("0.10"), 3));
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.UNPAID);

        invoice.recordPayment(UUID.randomUUID(), new BigDecimal("0.10"), PaymentMethod.CASH, DATE);
        invoice.recordPayment(UUID.randomUUID(), new BigDecimal("0.20"), PaymentMethod.BANK_TRANSFER, DATE);

        assertThat(invoice.getOutstanding()).isEqualByComparingTo("0.00");
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.PAID);
    }

    @Test
    void rejectsOverpaymentAndFractionsOfACent() {
        Invoice invoice = newInvoice();
        invoice.addLine(new InvoiceLine(invoice, product("10.00"), 1));

        assertThatThrownBy(() -> invoice.recordPayment(UUID.randomUUID(), new BigDecimal("10.01"),
                PaymentMethod.CASH, DATE)).isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("outstanding");
        assertThatThrownBy(() -> invoice.recordPayment(UUID.randomUUID(), new BigDecimal("0.001"),
                PaymentMethod.CASH, DATE)).isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("decimal");
        assertThat(invoice.getPayments()).isEmpty();
    }

    @Test
    void rejectsARepeatedPaymentReference() {
        Invoice invoice = newInvoice();
        invoice.addLine(new InvoiceLine(invoice, product("10.00"), 1));
        UUID reference = UUID.randomUUID();
        invoice.recordPayment(reference, BigDecimal.ONE, PaymentMethod.CASH, DATE);

        assertThatThrownBy(() -> invoice.recordPayment(reference, BigDecimal.ONE, PaymentMethod.CASH, DATE))
                .isInstanceOf(ConflictException.class);
        assertThat(invoice.getPaid()).isEqualByComparingTo("1.00");
    }

    private Invoice newInvoice() {
        Client client = new Client("OWN-0001", "Jane Doe", "jane@example.com", null);
        Location location = new Location(1L, "Centro", "Madrid");
        return new Invoice(client, location, UUID.randomUUID(), DATE);
    }

    private Product product(String unitPrice) {
        return new Product("OTC product", ProductType.OTC, new BigDecimal(unitPrice), false, 0, 0);
    }
}
