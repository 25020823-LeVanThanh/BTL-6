package com.auctionuet.client.ui.view;

import com.auctionuet.protocol.dto.response.bid.BidDTO;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Sắp xếp lịch sử bid: thời gian → giá → id (ổn định khi trùng phút). */
final class BidHistoryOrder {
    private static final Comparator<BidDTO> CHRONOLOGICAL = Comparator
            .comparing(BidHistoryOrder::timestampOrMin)
            .thenComparingDouble(BidDTO::getAmount)
            .thenComparing(BidHistoryOrder::idOrEmpty);

    private BidHistoryOrder() {
    }

    /** Cũ → mới (để vẽ biểu đồ đi lên). */
    static List<BidDTO> chronological(List<BidDTO> bids) {
        List<BidDTO> out = copyOf(bids);
        out.sort(CHRONOLOGICAL);
        return out;
    }

    /** Mới → cũ (đặt sau hiện trên). */
    static List<BidDTO> newestFirst(List<BidDTO> bids) {
        List<BidDTO> out = chronological(bids);
        java.util.Collections.reverse(out);
        return out;
    }

    private static List<BidDTO> copyOf(List<BidDTO> bids) {
        return bids == null ? new ArrayList<>() : new ArrayList<>(bids);
    }

    private static LocalDateTime timestampOrMin(BidDTO bid) {
        return bid.getTimestamp() != null ? bid.getTimestamp() : LocalDateTime.MIN;
    }

    private static String idOrEmpty(BidDTO bid) {
        return bid.getId() != null ? bid.getId() : "";
    }
}
