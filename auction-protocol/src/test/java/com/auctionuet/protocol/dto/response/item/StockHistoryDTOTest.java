package com.auctionuet.protocol.dto.response.item;

import com.auctionuet.protocol.enums.StockChangeType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StockHistoryDTOTest {

    @ParameterizedTest
    @EnumSource(StockChangeType.class)
    void storesQuantityTypeAndTime(StockChangeType type) {
        LocalDateTime at = LocalDateTime.of(2026, 12, 14, 15, 5);
        StockHistoryDTO dto = new StockHistoryDTO("H1", "P1", 3, type, at);

        assertEquals("H1", dto.getId());
        assertEquals("P1", dto.getItemId());
        assertEquals(3, dto.getQuantity());
        assertEquals(type, dto.getChangeType());
        assertEquals(at, dto.getCreatedAt());
    }

    @Test
    void defaultsAllowNullTypeForLegacyRows() {
        StockHistoryDTO dto = new StockHistoryDTO();
        dto.setQuantity(2);
        assertEquals(2, dto.getQuantity());
    }
}
