package com.example.vetclinic.medical.treatment;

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

import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The record lock through the real API, security and database: the vet who opens Rex's
 * visit holds his file, the surgeon is refused with 409 until the vet finishes editing.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RecordLockFlowTest {

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;

    @Test
    void onlyOneEmployeeCanEditAPatientRecordAtATime() throws Exception {
        long record = json.readTree(send(post("/api/medical-records"), "vet",
                        Map.of("animalId", "PET-0001", "weightKg", 12))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsByteArray()).path("id").asLong();

        send(get("/api/animals/PET-0001/record-lock"), "reception", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lockedBy").value("Dr. Carlos Ruiz"));

        send(post("/api/medical-records/{id}/surgeries", record), "surgeon",
                Map.of("procedure", "Knee repair", "estimatedCost", 300))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("currently being edited by Dr. Carlos Ruiz")));
        send(delete("/api/animals/PET-0001/record-lock"), "surgeon", null)
                .andExpect(status().isForbidden());

        send(delete("/api/animals/PET-0001/record-lock"), "vet", null)
                .andExpect(status().isNoContent());
        send(get("/api/animals/PET-0001/record-lock"), "reception", null)
                .andExpect(status().isNoContent());
        send(post("/api/medical-records/{id}/surgeries", record), "surgeon",
                Map.of("procedure", "Knee repair", "estimatedCost", 300))
                .andExpect(status().isCreated());
    }

    @Test
    void clinicManagerCanReleaseALockSomeoneLeftBehind() throws Exception {
        send(post("/api/animals/PET-0001/record-lock"), "vet", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.animalName").value("Rex"));

        send(delete("/api/animals/PET-0001/record-lock"), "manager", null)
                .andExpect(status().isNoContent());
        send(post("/api/animals/PET-0001/record-lock"), "surgeon", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lockedBy").value("Dr. Elena Navarro"));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String user, Object body) throws Exception {
        request.with(httpBasic(user + "@pawcare.example", user + "123"));
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return mvc.perform(request);
    }
}
