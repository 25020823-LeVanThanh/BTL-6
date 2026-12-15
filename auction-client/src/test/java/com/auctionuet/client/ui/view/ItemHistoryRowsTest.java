package com.auctionuet.client.ui.view;

import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import com.auctionuet.protocol.dto.response.item.StockHistoryDTO;
import com.auctionuet.protocol.enums.AuctionStatus;
import com.auctionuet.protocol.enums.StockChangeType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ItemHistoryRowsTest {

    @ParameterizedTest
    @CsvSource({
            "OPEN, 0",
            "RUNNING, 0",
            "WAITING_PAYMENT, 0",
            "FINISHED, 0",
            "CANCELED, 0",
            "PAID, 1"
    })
    void sold_keepsOnlyPaid(AuctionStatus status, int expected) {
        List<AuctionDTO> rows = ItemHistoryRows.sold(List.of(auction("A", status, null, "Phiên A")));
        assertEquals(expected, rows.size());
    }

    @Test
    void sold_sortsNewestFirst() {
        AuctionDTO older = auction("old", AuctionStatus.PAID, LocalDateTime.of(2026, 1, 1, 8, 0), "Old");
        AuctionDTO newer = auction("new", AuctionStatus.PAID, LocalDateTime.of(2026, 2, 1, 8, 0), "New");

        assertEquals("new", ItemHistoryRows.sold(List.of(older, newer)).get(0).getId());
    }

    @Test
    void sold_filtersByTitle() {
        AuctionDTO match = auction("1", AuctionStatus.PAID, LocalDateTime.now(), "Đồng hồ Rolex");
        AuctionDTO other = auction("2", AuctionStatus.PAID, LocalDateTime.now(), "Laptop Dell");

        assertEquals(1, ItemHistoryRows.sold(List.of(match, other), "rolex").size());
        assertEquals("1", ItemHistoryRows.sold(List.of(match, other), "rolex").get(0).getId());
    }

    @Test
    void stock_sortsNewestFirst() {
        StockHistoryDTO first = stock("1", 1, StockChangeType.IN, LocalDateTime.of(2026, 1, 1, 8, 0));
        StockHistoryDTO second = stock("2", 4, StockChangeType.OUT, LocalDateTime.of(2026, 3, 1, 8, 0));

        assertEquals("2", ItemHistoryRows.stock(List.of(first, second)).get(0).getId());
    }

    @Test
    void stock_filtersByType() {
        StockHistoryDTO in = stock("1", 2, StockChangeType.IN, LocalDateTime.now());
        StockHistoryDTO out = stock("2", 1, StockChangeType.OUT, LocalDateTime.now());
        List<StockHistoryDTO> all = List.of(in, out);

        assertEquals(2, ItemHistoryRows.stock(all, null).size());
        assertEquals(1, ItemHistoryRows.stock(all, StockChangeType.IN).size());
        assertEquals(1, ItemHistoryRows.stock(all, StockChangeType.OUT).size());
    }

    @Test
    void nullInputs_returnEmpty() {
        assertEquals(0, ItemHistoryRows.sold(null).size());
        assertEquals(0, ItemHistoryRows.stock(null).size());
    }

    private static AuctionDTO auction(String id, AuctionStatus status, LocalDateTime paidAt, String title) {
        AuctionDTO dto = new AuctionDTO();
        dto.setId(id);
        dto.setStatus(status);
        dto.setPaidAt(paidAt);
        dto.setTitle(title);
        return dto;
    }

    private static StockHistoryDTO stock(String id, int qty, StockChangeType type, LocalDateTime at) {
        return new StockHistoryDTO(id, "P", qty, type, at);
    }
}
