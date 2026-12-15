package com.auctionuet.client.ui.view;

import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import com.auctionuet.protocol.dto.response.item.StockHistoryDTO;
import com.auctionuet.protocol.enums.AuctionStatus;
import com.auctionuet.protocol.enums.StockChangeType;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Lọc và sắp xếp dòng cho hai tab lịch sử vật phẩm. */
final class ItemHistoryRows {
    private ItemHistoryRows() {
    }

    /** Lần nhập mới nhất trước; lọc theo loại nếu type != null. */
    static List<StockHistoryDTO> stock(List<StockHistoryDTO> source, StockChangeType type) {
        if (source == null) {
            return List.of();
        }
        return source.stream()
                .filter(row -> type == null || resolvedType(row) == type)
                .sorted(Comparator.comparing(StockHistoryDTO::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    static List<StockHistoryDTO> stock(List<StockHistoryDTO> source) {
        return stock(source, null);
    }

    /** Chỉ phiên PAID (Đã bán), mới nhất trước; lọc theo tên phiên nếu có query. */
    static List<AuctionDTO> sold(List<AuctionDTO> source, String titleQuery) {
        if (source == null) {
            return List.of();
        }
        String q = normalize(titleQuery);
        return source.stream()
                .filter(a -> a.getStatus() == AuctionStatus.PAID)
                .filter(a -> q.isEmpty() || containsTitle(a, q))
                .sorted(Comparator.comparing(ItemHistoryRows::soldAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    static List<AuctionDTO> sold(List<AuctionDTO> source) {
        return sold(source, null);
    }

    static StockChangeType resolvedType(StockHistoryDTO row) {
        return row.getChangeType() == StockChangeType.OUT ? StockChangeType.OUT : StockChangeType.IN;
    }

    private static boolean containsTitle(AuctionDTO auction, String query) {
        String title = auction.getTitle();
        return title != null && normalize(title).contains(query);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static LocalDateTime soldAt(AuctionDTO auction) {
        return auction.getPaidAt() != null ? auction.getPaidAt() : auction.getEndTime();
    }
}
