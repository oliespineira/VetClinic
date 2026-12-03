package com.example.vetclinic.inventory;

import com.example.vetclinic.common.exception.ResourceNotFoundException;
import com.example.vetclinic.franchise.Location;
import com.example.vetclinic.franchise.LocationRepository;
import com.example.vetclinic.medical.treatment.StockService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Stock rules. Implements the StockService interface that the treatment slice
 * defined, so treatments use real stock without depending on this class.
 */
@Service
@Transactional
public class InventoryService implements StockService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    private final ProductRepository productRepository;
    private final BatchRepository batchRepository;
    private final LocationRepository locationRepository;
    private final Clock clock;

    public InventoryService(ProductRepository productRepository, BatchRepository batchRepository,
                            LocationRepository locationRepository, Clock clock) {
        this.productRepository = productRepository;
        this.batchRepository = batchRepository;
        this.locationRepository = locationRepository;
        this.clock = clock;
    }

    /**
     * Takes units from the batches that expire first, skipping expired ones.
     * If the batches together do not have enough, nothing is taken.
     */
    @Override
    public void consume(Long productId, Long locationId, int quantity) {
        if (quantity <= 0) {
            throw new InsufficientStockException("Quantity to use must be positive");
        }
        Product product = getProduct(productId);
        List<Batch> usable = usableBatches(productId, locationId);

        int available = usable.stream().mapToInt(Batch::getQuantity).sum();
        if (available < quantity) {
            throw new InsufficientStockException("Only " + available + " usable unit(s) of "
                    + product.getName() + " at this location, " + quantity + " needed");
        }

        int remaining = quantity;
        for (Batch batch : usable) {
            int take = Math.min(remaining, batch.getQuantity());
            batch.take(take);
            save(batch);
            remaining -= take;
            if (remaining == 0) {
                break;
            }
        }

        if (isLowStock(product, locationId)) {
            log.warn("LOW STOCK: {} at location {} is below the minimum of {}",
                    product.getName(), locationId, product.getMinimumStock());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public boolean requiresPrescription(Long productId) {
        return getProduct(productId).isPrescriptionRequired();
    }

    /** A new delivery arrives at a location. */
    public Batch receiveStock(Long productId, Long locationId, String batchNumber,
                              LocalDate expiryDate, int quantity) {
        Product product = getProduct(productId);
        Location location = locationRepository.findById(locationId)
                .orElseThrow(() -> new ResourceNotFoundException("Location", locationId));
        return batchRepository.save(new Batch(product, location, batchNumber, expiryDate, quantity));
    }

    public Product addProduct(Product product) {
        return productRepository.save(product);
    }

    @Transactional(readOnly = true)
    public List<Product> getProducts() {
        return productRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Product getProduct(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", productId));
    }

    @Transactional(readOnly = true)
    public List<Batch> getStock(Long locationId) {
        return batchRepository.findByLocationIdOrderByProductNameAscExpiryDateAsc(locationId);
    }

    /** Usable units (not expired) of a product at a location. */
    @Transactional(readOnly = true)
    public int usableQuantity(Long productId, Long locationId) {
        return usableBatches(productId, locationId).stream().mapToInt(Batch::getQuantity).sum();
    }

    @Transactional(readOnly = true)
    public boolean isLowStock(Product product, Long locationId) {
        return usableQuantity(product.getId(), locationId) < product.getMinimumStock();
    }

    /** Products below their minimum at a location, for the manager. */
    @Transactional(readOnly = true)
    public List<Product> getLowStock(Long locationId) {
        List<Product> low = new ArrayList<>();
        for (Product product : productRepository.findAll()) {
            if (isLowStock(product, locationId)) {
                low.add(product);
            }
        }
        return low;
    }

    private List<Batch> usableBatches(Long productId, Long locationId) {
        return batchRepository
                .findByProductIdAndLocationIdAndQuantityGreaterThanAndExpiryDateGreaterThanEqualOrderByExpiryDateAsc(
                        productId, locationId, 0, LocalDate.now(clock));
    }

    /** Saves at once so a concurrent change is detected here, not later. */
    private void save(Batch batch) {
        try {
            batchRepository.saveAndFlush(batch);
        } catch (ObjectOptimisticLockingFailureException e) {
            throw new StockConflictException("Batch " + batch.getBatchNumber()
                    + " was changed by someone else at the same time. Please try again.");
        }
    }
}