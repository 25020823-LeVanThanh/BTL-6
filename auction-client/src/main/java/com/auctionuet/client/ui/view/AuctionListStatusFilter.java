package com.auctionuet.client.ui.view;

import com.auctionuet.client.util.ItemDtoLabels;
import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import com.auctionuet.protocol.enums.AuctionStatus;

import java.util.List;

/** Bộ lọc trạng thái trên danh sách phiên + đếm số lượng. */
final class AuctionListStatusFilter {
    static final AuctionListStatusFilter ALL = new AuctionListStatusFilter(null, "Tất cả");
    static final AuctionListStatusFilter[] VALUES = {
            ALL,
            of(AuctionStatus.OPEN),
            of(AuctionStatus.RUNNING),
            of(AuctionStatus.WAITING_PAYMENT),
            of(AuctionStatus.FINISHED),
            of(AuctionStatus.PAID),
            of(AuctionStatus.CANCELED)
    };

    private final AuctionStatus status;
    private final String label;

    private AuctionListStatusFilter(AuctionStatus status, String label) {
        this.status = status;
        this.label = label;
    }

    private static AuctionListStatusFilter of(AuctionStatus status) {
        return new AuctionListStatusFilter(status, ItemDtoLabels.auctionStatus(status));
    }

    boolean matches(AuctionDTO auction) {
        return status == null || (auction != null && auction.getStatus() == status);
    }

    String chipText(int count) {
        return label + " (" + count + ")";
    }

    static int count(List<AuctionDTO> auctions, AuctionListStatusFilter filter) {
        if (auctions == null || filter == null) {
            return 0;
        }
        int total = 0;
        for (AuctionDTO auction : auctions) {
            if (filter.matches(auction)) {
                total++;
            }
        }
        return total;
    }
}
