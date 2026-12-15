package com.auctionuet.client.ui.view;

import com.auctionuet.protocol.dto.response.bid.BidDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BidHistoryOrderTest {

    @ParameterizedTest
    @CsvSource({
            "0, 5000000",
            "1, 6000000",
            "2, 7000000",
            "3, 8000000"
    })
    void chronological_ordersByTimeThenAmount(int index, double expectedAmount) {
        List<BidDTO> ordered = BidHistoryOrder.chronological(shuffledBids());
        assertEquals(expectedAmount, ordered.get(index).getAmount());
    }

    @Test
    void newestFirst_putsLatestOnTop() {
        List<BidDTO> newest = BidHistoryOrder.newestFirst(shuffledBids());

        assertEquals(8_000_000d, newest.get(0).getAmount());
        assertEquals(5_000_000d, newest.get(newest.size() - 1).getAmount());
    }

    @Test
    void chronological_nullSafeEmpty() {
        assertEquals(List.of(), BidHistoryOrder.chronological(null));
        assertEquals(List.of(), BidHistoryOrder.newestFirst(List.of()));
    }

    private static List<BidDTO> shuffledBids() {
        return List.of(
                bid("b4", 8_000_000, "2026-12-15T20:19:40"),
                bid("b1", 5_000_000, "2026-12-15T20:18:10"),
                bid("b3", 7_000_000, "2026-12-15T20:19:30"),
                bid("b2", 6_000_000, "2026-12-15T20:19:20"));
    }

    private static BidDTO bid(String id, double amount, String time) {
        BidDTO dto = new BidDTO();
        dto.setId(id);
        dto.setAmount(amount);
        dto.setTimestamp(LocalDateTime.parse(time));
        return dto;
    }
}
