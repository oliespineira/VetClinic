package com.example.vetclinic.finance;

import com.example.vetclinic.inventory.InventoryService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:finance-test")
@AutoConfigureMockMvc
@Transactional
class FinanceFlowTest {
    private static final String CLIENT = "OWN-0001";
    private static final long CENTRO = 1L;

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private InventoryService inventory;

    @Test
    void invoicesTheFinalSurgeryCostAndKeepsThePriceWhenTheTreatmentChanges() throws Exception {
        long surgery = plannedSurgery(300);
        send(post("/api/surgeries/{id}/consent", surgery), "reception", Map.of("accepted", true))
                .andExpect(status().isOk());
        send(post("/api/surgeries/{id}/complete", surgery), "surgeon",
                Map.of("finalCost", 340, "followUpStart", LocalDate.now().plusDays(7) + "T10:00:00",
                        "followUpMinutes", 30))
                .andExpect(status().isOk());

        long invoice = read(send(post("/api/invoices"), "reception", invoiceRequest(List.of(surgery), List.of()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(340))).path("id").asLong();
        send(post("/api/invoices/{id}/payments", invoice), "reception",
                Map.of("amount", 250, "method", "CARD", "reference", UUID.randomUUID()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.payments[0].id").isNumber())
                .andExpect(jsonPath("$.outstanding").value(90));
        send(put("/api/treatments/{id}/cost", surgery), "surgeon", Map.of("newCost", 360))
                .andExpect(status().isOk());
        send(get("/api/invoices/{id}", invoice), "manager", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(340))
                .andExpect(jsonPath("$.paid").value(250));
        send(post("/api/invoices"), "reception", invoiceRequest(List.of(surgery), List.of()))
                .andExpect(status().isConflict());
    }

    @Test
    void rejectsAPlannedSurgeryForBillingAndCommission() throws Exception {
        long surgery = plannedSurgery(300);

        send(post("/api/invoices"), "reception", invoiceRequest(List.of(surgery), List.of()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Treatment " + surgery + " must be completed before billing"));
        send(post("/api/commissions"), "manager", commissionRequest(surgery, "FIXED_FEE", 30))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("A commission requires a completed treatment performed by a vet"));
    }

    @Test
    void warnsOnEstimateAndBlocksInvoiceUntilManagerRaisesBudget() throws Exception {
        long collar = product("Flea and tick collar");
        send(put("/api/budgets/{id}", CLIENT), "reception", Map.of("limit", 10))
                .andExpect(status().isForbidden());
        send(put("/api/budgets/{id}", CLIENT), "manager", Map.of("limit", 10))
                .andExpect(status().isOk());
        long estimate = read(send(post("/api/estimates"), "reception",
                Map.of("clientId", CLIENT, "description", "Flea collar", "amount", 12))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.overBudget").value(true))).path("id").asLong();

        int stockBefore = inventory.usableQuantity(collar, CENTRO);
        Map<String, Object> invoice = invoiceRequest(List.of(), List.of(sale(collar, 1)));
        send(post("/api/invoices"), "reception", invoice)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invoice total of €12.00 exceeds the approved budget of €10.00"));
        assertThat(inventory.usableQuantity(collar, CENTRO)).isEqualTo(stockBefore);

        send(put("/api/budgets/{id}", CLIENT), "manager", Map.of("limit", 12))
                .andExpect(status().isOk());
        send(get("/api/estimates/{id}", estimate), "manager", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.budgetAtIssue").value(10));
        send(post("/api/invoices"), "reception", invoice).andExpect(status().isCreated());
        assertThat(inventory.usableQuantity(collar, CENTRO)).isEqualTo(stockBefore - 1);
    }

    @Test
    void rejectsPrescriptionSalesAndPreventsRepeatedStockDeductions() throws Exception {
        long prescription = product("Amoxicillin 250 mg");
        long collar = product("Flea and tick collar");
        send(post("/api/invoices"), "reception", invoiceRequest(List.of(), List.of(sale(prescription, 1))))
                .andExpect(status().isForbidden());

        int stockBefore = inventory.usableQuantity(collar, CENTRO);
        Map<String, Object> invoice = invoiceRequest(List.of(), List.of(sale(collar, 2)));
        send(post("/api/invoices"), "reception", invoice)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(24));
        send(post("/api/invoices"), "reception", invoice).andExpect(status().isConflict());
        assertThat(inventory.usableQuantity(collar, CENTRO)).isEqualTo(stockBefore - 2);
    }

    @Test
    void includesActualCollectionsAndCostsInTheManagersReport() throws Exception {
        long record = openRecord();
        long vaccine = read(send(post("/api/medical-records/{id}/vaccines", record), "vet",
                Map.of("vaccineName", "Rabies", "doseNumber", 1, "cost", 100))
                .andExpect(status().isCreated())).path("id").asLong();
        long invoice = read(send(post("/api/invoices"), "reception", invoiceRequest(List.of(vaccine), List.of()))
                .andExpect(status().isCreated())).path("id").asLong();
        send(post("/api/invoices/{id}/payments", invoice), "reception",
                Map.of("amount", 40, "method", "CASH", "reference", UUID.randomUUID()))
                .andExpect(status().isCreated());
        send(post("/api/commissions"), "manager", commissionRequest(vaccine, "PERCENTAGE", 10))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(10));
        send(post("/api/commissions"), "manager", commissionRequest(vaccine, "FIXED_FEE", 10))
                .andExpect(status().isConflict());
        send(post("/api/expenses"), "manager", Map.of("locationId", CENTRO, "reference", UUID.randomUUID(),
                "description", "Cleaning", "amount", 5, "date", LocalDate.now().toString()))
                .andExpect(status().isCreated());

        String month = YearMonth.now().toString();
        send(get("/api/reports/monthly").param("month", month), "reception", null)
                .andExpect(status().isForbidden());
        send(get("/api/reports/monthly").param("month", month), "manager", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.invoiced").value(100))
                .andExpect(jsonPath("$.collected").value(40))
                .andExpect(jsonPath("$.commissionsPaid").value(10))
                .andExpect(jsonPath("$.otherExpenses").value(5))
                .andExpect(jsonPath("$.netCash").value(25));
        send(get("/api/reports/dashboard"), "manager", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outstanding").value(60));
    }

    @Test
    void rejectsMalformedInputWithABadRequest() throws Exception {
        send(post("/api/invoices"), "reception",
                Map.of("clientId", CLIENT, "reference", "not-a-uuid", "treatmentIds", List.of(1)))
                .andExpect(status().isBadRequest());
        send(get("/api/reports/monthly").param("month", "December"), "manager", null)
                .andExpect(status().isBadRequest());
    }

    private long plannedSurgery(int amount) throws Exception {
        long record = openRecord();
        // The vet who opened the visit holds Rex's record lock; they finish editing so the surgeon can plan.
        send(delete("/api/animals/{id}/record-lock", "PET-0001"), "vet", null).andExpect(status().isNoContent());
        return read(send(post("/api/medical-records/{id}/surgeries", record), "surgeon",
                Map.of("procedure", "Knee repair", "estimatedCost", amount))
                .andExpect(status().isCreated())).path("id").asLong();
    }

    private long openRecord() throws Exception {
        return read(send(post("/api/medical-records"), "vet", Map.of("animalId", "PET-0001", "weightKg", 12))
                .andExpect(status().isCreated())).path("id").asLong();
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String user, Object body) throws Exception {
        request.with(httpBasic(user + "@pawcare.example", user + "123"));
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return mvc.perform(request);
    }

    private JsonNode read(ResultActions actions) throws Exception {
        return json.readTree(actions.andReturn().getResponse().getContentAsByteArray());
    }

    private Map<String, Object> invoiceRequest(List<Long> treatments, List<Map<String, Object>> products) {
        return Map.of("clientId", CLIENT, "reference", UUID.randomUUID(), "treatmentIds", treatments, "products", products);
    }

    private Map<String, Object> sale(long product, int quantity) {
        return Map.of("productId", product, "quantity", quantity);
    }

    private Map<String, Object> commissionRequest(long treatment, String rule, int amount) {
        return Map.of("treatmentId", treatment, "ruleType", rule, "value", amount);
    }

    private long product(String name) {
        return inventory.getProducts().stream().filter(product -> product.getName().equals(name))
                .findFirst().orElseThrow().getId();
    }
}
