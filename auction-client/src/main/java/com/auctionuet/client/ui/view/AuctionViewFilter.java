package com.auctionuet.client.ui.view;

import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import com.auctionuet.protocol.enums.AuctionStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Gom nhiều phiên của cùng một vật phẩm thành một phiên đại diện.
 * Ưu tiên phiên còn hiệu lực (chờ thanh toán, đang chạy, sắp mở),
 * rồi lấy phiên có mốc thời gian mới nhất.
 */
final class AuctionViewFilter {

    private AuctionViewFilter() {
    }

    /** Mỗi itemId chỉ giữ một phiên đáng xem nhất, thứ tự lần xuất hiện được giữ. */
    static List<AuctionDTO> representativeAuctions(List<AuctionDTO> auctions) {
        Map<String, AuctionDTO> byItemId = new LinkedHashMap<>();
        if (auctions == null) {
            return new ArrayList<>();
        }

        for (AuctionDTO auction : auctions) {
            if (auction == null) {
                continue;
            }

            String key = auction.getItem() != null ? auction.getItem().getId() : auction.getId();
            AuctionDTO current = byItemId.get(key);
            if (current == null || isBetterRepresentative(auction, current)) {
                byItemId.put(key, auction);
            }
        }
        return new ArrayList<>(byItemId.values());
    }

    /** Phiên còn chiếm vật phẩm (OPEN/RUNNING). WAITING_PAYMENT không chặn nếu còn tồn kho. */
    static boolean isBlockingStatus(AuctionStatus status) {
        return status == AuctionStatus.OPEN || status == AuctionStatus.RUNNING;
    }

    /** Phiên còn “nổi” trên danh sách: live hoặc chờ thanh toán. */
    static boolean isActiveStatus(AuctionStatus status) {
        return isBlockingStatus(status) || status == AuctionStatus.WAITING_PAYMENT;
    }

    static AuctionDTO representativeAuction(List<AuctionDTO> auctions) {
        AuctionDTO selected = null;
        if (auctions == null) {
            return null;
        }
        for (AuctionDTO auction : auctions) {
            if (auction == null) {
                continue;
            }
            if (selected == null || isBetterRepresentative(auction, selected)) {
                selected = auction;
            }
        }
        return selected;
    }

    /**
     * So hai phiên của cùng vật phẩm.
     * Phiên đang nổi (live / chờ TT) thắng phiên đã xong.
     * Cùng nổi thì WAITING_PAYMENT > RUNNING > OPEN.
     * Hòa nhau thì phiên có thời điểm mới hơn thắng.
     */
    private static boolean isBetterRepresentative(AuctionDTO candidate, AuctionDTO current) {
        boolean candidateActive = isActiveStatus(candidate.getStatus());
        boolean currentActive = isActiveStatus(current.getStatus());
        if (candidateActive != currentActive) {
            return candidateActive;
        }

        if (candidateActive) {
            int candidateRank = activeStatusRank(candidate.getStatus());
            int currentRank = activeStatusRank(current.getStatus());
            if (candidateRank != currentRank) {
                return candidateRank > currentRank;
            }
        }

        return representativeTime(candidate).isAfter(representativeTime(current));
    }

    private static int activeStatusRank(AuctionStatus status) {
        if (status == AuctionStatus.WAITING_PAYMENT) {
            return 3;
        }
        if (status == AuctionStatus.RUNNING) {
            return 2;
        }
        if (status == AuctionStatus.OPEN) {
            return 1;
        }
        return 0;
    }

    /** Chọn mốc thời gian "mới nhất" có sẵn trên phiên để so sánh. */
    private static LocalDateTime representativeTime(AuctionDTO auction) {
        if (auction.getPaidAt() != null) {
            return auction.getPaidAt();
        }
        if (auction.getPaymentDeadlineAt() != null) {
            return auction.getPaymentDeadlineAt();
        }
        if (auction.getEndTime() != null) {
            return auction.getEndTime();
        }
        if (auction.getStartTime() != null) {
            return auction.getStartTime();
        }
        return LocalDateTime.MIN;
    }
}
