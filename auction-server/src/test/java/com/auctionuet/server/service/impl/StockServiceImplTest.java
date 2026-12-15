package com.auctionuet.server.service.impl;

import com.auctionuet.protocol.enums.ItemCondition;
import com.auctionuet.server.model.Category;
import com.auctionuet.server.model.Electronics;
import com.auctionuet.server.model.Product;
import com.auctionuet.server.model.ProductStatus;
import com.auctionuet.server.model.StockHistory;
import com.auctionuet.server.model.User;
import com.auctionuet.server.repository.ProductRepository;
import com.auctionuet.server.repository.StockHistoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StockServiceImplTest {
    private ProductRepository products;
    private StockHistoryRepository histories;
    private StockServiceImpl service;
    private Product product;

    @BeforeEach
    void setUp() {
        products = mock(ProductRepository.class);
        histories = mock(StockHistoryRepository.class);
        service = new StockServiceImpl(products, histories);
        product = productWithStock(2);
        when(products.findById("P1")).thenReturn(Optional.of(product));
        when(products.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @ParameterizedTest
    @CsvSource({"1, 3", "5, 7", "100, 102"})
    void restock_addsQuantityAndRecordsHistory(int added, int expected) {
        Product saved = service.restock("P1", "S1", added);

        assertEquals(expected, saved.getQuantity());
        verify(products).updateQuantity("P1", expected);
        verify(histories).save(any(StockHistory.class));
    }

    @ParameterizedTest
    @CsvSource({"1, 1", "2, 0"})
    void withdraw_deductsQuantityAndRecordsHistory(int taken, int expected) {
        Product saved = service.withdraw("P1", "S1", taken);

        assertEquals(expected, saved.getQuantity());
        verify(products).updateQuantity("P1", expected);
        verify(histories).save(any(StockHistory.class));
    }

    @ParameterizedTest
    @CsvSource({"0", "-1"})
    void restock_rejectsNonPositive(int quantity) {
        assertThrows(IllegalArgumentException.class, () -> service.restock("P1", "S1", quantity));
        verify(histories, never()).save(any());
    }

    @Test
    void withdraw_rejectsOverStock() {
        assertThrows(IllegalStateException.class, () -> service.withdraw("P1", "S1", 3));
        verify(products, never()).updateQuantity(any(), any(Integer.class));
        verify(histories, never()).save(any());
    }

    @Test
    void restock_rejectsNonOwner() {
        assertThrows(SecurityException.class, () -> service.restock("P1", "OTHER", 1));
        verify(histories, never()).save(any());
    }

    @Test
    void withdraw_rejectsNonOwner() {
        assertThrows(SecurityException.class, () -> service.withdraw("P1", "OTHER", 1));
        verify(histories, never()).save(any());
    }

    @ParameterizedTest
    @CsvSource({
            "0, 1, true",
            "2, 3, true",
            "2, 2, false",
            "5, 1, false"
    })
    void requireAvailable_checksStock(int stock, int wanted, boolean fails) {
        Product item = productWithStock(stock);
        if (fails) {
            assertThrows(IllegalStateException.class, () -> service.requireAvailable(item, wanted));
        } else {
            service.requireAvailable(item, wanted);
        }
    }

    @Test
    void consume_decrementsStock() {
        service.consume(product, 2);

        assertEquals(0, product.getQuantity());
        verify(products).save(product);
    }

    @ParameterizedTest
    @CsvSource({"1, 3", "2, 4", "0, 3"})
    void restore_addsAtLeastOne(int qty, int expected) {
        service.restore(product, qty);

        assertEquals(expected, product.getQuantity());
        verify(products).save(product);
        verify(histories, never()).save(any());
    }

    @Test
    void recordInitial_savesCurrentQuantity() {
        service.recordInitial(product);
        verify(histories).save(any(StockHistory.class));
    }

    @Test
    void history_delegatesToRepository() {
        List<StockHistory> rows = List.of(new StockHistory("P1", 2));
        when(histories.findByProductId("P1")).thenReturn(rows);

        assertEquals(rows, service.history("P1"));
    }

    private Product productWithStock(int quantity) {
        User seller = mock(User.class);
        when(seller.getId()).thenReturn("S1");
        Product p = new Product(
                new Electronics("Laptop", "desc", "Dell", 12),
                mock(Category.class), seller, ProductStatus.ACTIVE,
                BigDecimal.valueOf(1_000_000), ItemCondition.GOOD, null);
        p.setId("P1");
        p.setQuantity(quantity);
        return p;
    }
}
