package com.example.vetclinic.inventory;

import com.example.vetclinic.inventory.dto.BatchRequest;
import com.example.vetclinic.inventory.dto.BatchResponse;
import com.example.vetclinic.inventory.dto.ProductRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** REST endpoints for products and stock. Thin: every rule is in InventoryService. */
@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/products")
    public List<Product> products() {
        return inventoryService.getProducts();
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    public Product addProduct(@Valid @RequestBody ProductRequest r) {
        return inventoryService.addProduct(new Product(r.name(), r.type(), r.unitPrice(),
                r.prescriptionRequired(), r.withdrawalDays(), r.minimumStock()));
    }

    @PostMapping("/batches")
    @ResponseStatus(HttpStatus.CREATED)
    public BatchResponse receiveStock(@Valid @RequestBody BatchRequest r) {
        return BatchResponse.from(inventoryService.receiveStock(
                r.productId(), r.locationId(), r.batchNumber(), r.expiryDate(), r.quantity()));
    }

    @GetMapping("/locations/{locationId}/stock")
    public List<BatchResponse> stock(@PathVariable("locationId") Long locationId) {
        return inventoryService.getStock(locationId).stream().map(BatchResponse::from).toList();
    }

    @GetMapping("/locations/{locationId}/low-stock")
    public List<Product> lowStock(@PathVariable("locationId") Long locationId) {
        return inventoryService.getLowStock(locationId);
    }
}