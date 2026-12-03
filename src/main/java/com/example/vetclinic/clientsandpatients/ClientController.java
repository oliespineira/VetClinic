package com.example.vetclinic.clientsandpatients;

import com.example.vetclinic.clientsandpatients.dto.AnimalRequest;
import com.example.vetclinic.clientsandpatients.dto.AnimalResponse;
import com.example.vetclinic.clientsandpatients.dto.ClientRequest;
import com.example.vetclinic.clientsandpatients.dto.ClientResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** REST endpoints for clients and their animals. Thin: every rule is in the services. */
@RestController
@RequestMapping("/api/clients")
public class ClientController {

    private final ClientService clientService;
    private final AnimalService animalService;

    public ClientController(ClientService clientService, AnimalService animalService) {
        this.clientService = clientService;
        this.animalService = animalService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClientResponse register(@Valid @RequestBody ClientRequest request) {
        return ClientResponse.from(clientService.register(request.name(), request.email(), request.phone()));
    }

    @GetMapping
    public List<ClientResponse> search(@RequestParam(name = "name", required = false) String name) {
        return clientService.search(name).stream().map(ClientResponse::from).toList();
    }

    @GetMapping("/{id}")
    public ClientResponse get(@PathVariable("id") String id) {
        return ClientResponse.from(clientService.get(id));
    }

    @PutMapping("/{id}/contact")
    public ClientResponse updateContact(@PathVariable("id") String id,
                                        @Valid @RequestBody ClientRequest request) {
        return ClientResponse.from(clientService.updateContactDetails(id, request.email(), request.phone()));
    }

    @PostMapping("/{id}/animals")
    @ResponseStatus(HttpStatus.CREATED)
    public AnimalResponse registerAnimal(@PathVariable("id") String clientId,
                                         @Valid @RequestBody AnimalRequest r) {
        return AnimalResponse.from(animalService.register(clientId, r.kind(), r.name(), r.dateOfBirth(),
                r.breed(), r.speciesName(), r.livestockType(), r.earTagNumber(), r.microchipNumber()));
    }

    @GetMapping("/{id}/animals")
    public List<AnimalResponse> animalsOfClient(@PathVariable("id") String clientId) {
        return animalService.getAnimalsOfClient(clientId).stream().map(AnimalResponse::from).toList();
    }
}