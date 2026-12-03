package com.example.vetclinic.clientsandpatients;

import com.example.vetclinic.common.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/** Business rules for clients (pet owners). */
@Service
@Transactional
public class ClientService {

    static final String PREFIX = "OWN";

    private final ClientRepository clientRepository;
    private final Clock clock;

    public ClientService(ClientRepository clientRepository, Clock clock) {
        this.clientRepository = clientRepository;
        this.clock = clock;
    }

    public Client register(String name, String email, String phone) {
        String id = IdGenerator.next(PREFIX,
                clientRepository.findTopByOrderByIdDesc().map(Client::getId));
        Client client = new Client(id, name, email, phone, LocalDate.now(clock));
        return clientRepository.save(client);
    }

    @Transactional(readOnly = true)
    public Client get(String id) {
        return clientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Client", id));
    }

    @Transactional(readOnly = true)
    public List<Client> search(String name) {
        if (name == null || name.isBlank()) {
            return clientRepository.findAll();
        }
        return clientRepository.findByNameContainingIgnoreCaseOrderByNameAsc(name);
    }

    public Client updateContactDetails(String id, String email, String phone) {
        Client client = get(id);
        client.updateContactDetails(email, phone);
        return client;
    }
}