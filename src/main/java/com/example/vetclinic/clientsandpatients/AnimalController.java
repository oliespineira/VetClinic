package com.example.vetclinic.clientsandpatients;

import com.example.vetclinic.clientsandpatients.dto.AnimalResponse;
import com.example.vetclinic.clientsandpatients.dto.WeightRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/animals")
public class AnimalController {

    private final AnimalService animalService;

    public AnimalController(AnimalService animalService) {
        this.animalService = animalService;
    }

    @GetMapping("/{id}")
    public AnimalResponse get(@PathVariable("id") String id) {
        return AnimalResponse.from(animalService.get(id));
    }

    @PutMapping("/{id}/weight")
    public AnimalResponse updateWeight(@PathVariable("id") String id,
                                       @Valid @RequestBody WeightRequest request) {
        return AnimalResponse.from(animalService.updateWeight(id, request.weightKg()));
    }
}