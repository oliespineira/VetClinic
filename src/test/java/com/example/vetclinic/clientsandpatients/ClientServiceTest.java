package com.example.vetclinic.clientsandpatients;

import com.example.vetclinic.common.exception.BusinessRuleException;
import com.example.vetclinic.common.exception.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ClientServiceTest {

    private ClientRepository clientRepository;
    private ClientService service;

    @BeforeEach
    void setUp() {
        clientRepository = mock(ClientRepository.class);
        Clock clock = Clock.fixed(Instant.parse("2026-12-03T10:00:00Z"), ZoneId.of("Europe/Madrid"));
        service = new ClientService(clientRepository, clock);
        when(clientRepository.save(any(Client.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void register_givesFirstClientOwn0001AndTodaysDate() {
        when(clientRepository.findTopByOrderByIdDesc()).thenReturn(Optional.empty());

        Client client = service.register("Ana García", "ana@example.com", null);

        assertEquals("OWN-0001", client.getId());
        assertEquals(LocalDate.of(2026, 12, 3), client.getRegistrationDate());
    }

    @Test
    void register_rejectsClientWithoutEmailOrPhone() {
        when(clientRepository.findTopByOrderByIdDesc()).thenReturn(Optional.empty());

        assertThrows(BusinessRuleException.class, () -> service.register("Ana García", " ", null));
    }

    @Test
    void get_throwsNotFoundForUnknownId() {
        when(clientRepository.findById("OWN-9999")).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.get("OWN-9999"));
    }
}