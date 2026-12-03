package com.example.vetclinic.inventory;

import com.example.vetclinic.franchise.Location;
import com.example.vetclinic.franchise.LocationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InventoryServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 3);

    private ProductRepository productRepository;
    private BatchRepository batchRepository;
    private InventoryService service;
    private Product vaccine;
    private Location location;

    @BeforeEach
    void setUp() {
        productRepository = mock(ProductRepository.class);
        batchRepository = mock(BatchRepository.class);
        Clock clock = Clock.fixed(Instant.parse("2026-12-03T10:00:00Z"), ZoneId.of("Europe/Madrid"));
        service = new InventoryService(productRepository, batchRepository, mock(LocationRepository.class), clock);

        vaccine = new Product("Rabies vaccine", ProductType.VACCINE, new BigDecimal("18.50"), true, 0, 2);
        ReflectionTestUtils.setField(vaccine, "id", 1L);
        location = new Location(1L, "Main clinic", "1 High St");
        when(productRepository.findById(1L)).thenReturn(Optional.of(vaccine));
    }

    /** Makes the repository return these batches as the usable ones (already sorted by expiry). */
    private void usable(Batch... batches) {
        when(batchRepository
                .findByProductIdAndLocationIdAndQuantityGreaterThanAndExpiryDateGreaterThanEqualOrderByExpiryDateAsc(
                        eq(1L), eq(1L), anyInt(), eq(TODAY)))
                .thenReturn(List.of(batches));
    }

    @Test
    void consume_takesFromTheBatchThatExpiresFirst() {
        Batch soon = new Batch(vaccine, location, "RAB-1", TODAY.plusDays(10), 5);
        Batch later = new Batch(vaccine, location, "RAB-2", TODAY.plusMonths(6), 5);
        usable(soon, later);

        service.consume(1L, 1L, 2);

        assertEquals(3, soon.getQuantity());
        assertEquals(5, later.getQuantity());
    }

    @Test
    void consume_continuesWithTheNextBatchWhenTheFirstRunsOut() {
        Batch soon = new Batch(vaccine, location, "RAB-1", TODAY.plusDays(10), 1);
        Batch later = new Batch(vaccine, location, "RAB-2", TODAY.plusMonths(6), 5);
        usable(soon, later);

        service.consume(1L, 1L, 3);

        assertEquals(0, soon.getQuantity());
        assertEquals(3, later.getQuantity());
    }

    @Test
    void consume_throwsAndTakesNothingWhenNotEnoughStock() {
        Batch only = new Batch(vaccine, location, "RAB-1", TODAY.plusDays(10), 1);
        usable(only);

        assertThrows(InsufficientStockException.class, () -> service.consume(1L, 1L, 2));
        assertEquals(1, only.getQuantity());
        verify(batchRepository, never()).saveAndFlush(any());
    }

    @Test
    void consume_turnsAConcurrentUpdateIntoAConflict() {
        Batch last = new Batch(vaccine, location, "RAB-1", TODAY.plusDays(10), 1);
        usable(last);
        when(batchRepository.saveAndFlush(any()))
                .thenThrow(new ObjectOptimisticLockingFailureException(Batch.class, 1L));

        assertThrows(StockConflictException.class, () -> service.consume(1L, 1L, 1));
    }

    @Test
    void batch_isUsableOnItsExpiryDateButNotAfter() {
        Batch batch = new Batch(vaccine, location, "RAB-1", TODAY, 1);

        assertFalse(batch.isExpired(TODAY));
        assertTrue(batch.isExpired(TODAY.plusDays(1)));
    }

    @Test
    void lowStock_whenUsableUnitsAreBelowTheMinimum() {
        usable(new Batch(vaccine, location, "RAB-1", TODAY.plusDays(10), 1));

        assertTrue(service.isLowStock(vaccine, 1L));
    }

    @Test
    void requiresPrescription_comesFromTheProduct() {
        assertTrue(service.requiresPrescription(1L));
    }
}