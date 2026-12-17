package com.auctionuet.client.ui.view;

import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import com.auctionuet.protocol.enums.AuctionStatus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Lọc phiên thắng của bidder và trạng thái nút hành động trên thẻ. */
final class BidderWonItems {
    enum Action {
        PAY, DELIVER, CONFIRM, DELIVERED
    }

    enum Filter {
        ALL("Tất cả"),
        PAY("Thanh toán"),
        DELIVER("Giao hàng"),
        CONFIRM("Xác nhận"),
        DELIVERED("Đã giao");

        private final String label;

        Filter(String label) {
            this.label = label;
        }

        String label() {
            return label;
        }

        String chipText(int count) {
            return label + " (" + count + ")";
        }
    }

    static int count(List<AuctionDTO> auctions, Filter filter) {
        if (auctions == null || filter == null) {
            return 0;
        }
        int total = 0;
        for (AuctionDTO auction : auctions) {
            if (matchesFilter(auction, filter)) {
                total++;
            }
        }
        return total;
    }

    private BidderWonItems() {
    }

    static List<AuctionDTO> ofWinner(List<AuctionDTO> auctions, String userId) {
        List<AuctionDTO> won = new ArrayList<>();
        if (auctions == null || userId == null || userId.isBlank()) {
            return won;
        }
        for (AuctionDTO auction : auctions) {
            if (isWonBy(auction, userId)) {
                won.add(auction);
            }
        }
        return won;
    }

    static boolean isWonBy(AuctionDTO auction, String userId) {
        if (auction == null || auction.getWinner() == null || userId == null) {
            return false;
        }
        if (!userId.equals(auction.getWinner().getId())) {
            return false;
        }
        AuctionStatus status = auction.getStatus();
        return status == AuctionStatus.WAITING_PAYMENT || status == AuctionStatus.PAID;
    }

    /**
     * PAY → DELIVER (điền địa chỉ) → CONFIRM (xác nhận nhận hàng) → DELIVERED.
     */
    static Action actionOf(AuctionDTO auction) {
        if (auction == null) {
            return Action.DELIVERED;
        }
        if (auction.getStatus() == AuctionStatus.WAITING_PAYMENT) {
            return Action.PAY;
        }
        if (auction.getDeliveredAt() != null) {
            return Action.DELIVERED;
        }
        if (hasDeliveryRequest(auction)) {
            return Action.CONFIRM;
        }
        return Action.DELIVER;
    }

    static boolean hasDeliveryRequest(AuctionDTO auction) {
        if (auction == null) {
            return false;
        }
        String name = auction.getDeliveryRecipientName();
        return name != null && !name.isBlank();
    }

    static boolean matchesFilter(AuctionDTO auction, Filter filter) {
        if (filter == null || filter == Filter.ALL) {
            return true;
        }
        return actionOf(auction) == Action.valueOf(filter.name());
    }

    /** Đã giao xuống cuối; các trạng thái còn lại giữ thứ tự gốc. */
    static List<AuctionDTO> sortDeliveredLast(List<AuctionDTO> auctions) {
        if (auctions == null || auctions.isEmpty()) {
            return List.of();
        }
        List<AuctionDTO> sorted = new ArrayList<>(auctions);
        sorted.sort(Comparator.comparingInt(a -> actionOf(a) == Action.DELIVERED ? 1 : 0));
        return sorted;
    }

    static List<AuctionDTO> filterAndSort(List<AuctionDTO> auctions, Filter filter, String keyword) {
        List<AuctionDTO> out = new ArrayList<>();
        if (auctions == null) {
            return out;
        }
        for (AuctionDTO auction : auctions) {
            if (matchesFilter(auction, filter) && matchesKeyword(auction, keyword)) {
                out.add(auction);
            }
        }
        return sortDeliveredLast(out);
    }

    static boolean matchesKeyword(AuctionDTO auction, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return true;
        }
        if (auction == null) {
            return false;
        }
        String key = keyword.trim().toLowerCase(Locale.ROOT);
        String title = auction.getTitle() != null ? auction.getTitle().toLowerCase(Locale.ROOT) : "";
        String item = auction.getItem() != null && auction.getItem().getName() != null
                ? auction.getItem().getName().toLowerCase(Locale.ROOT)
                : "";
        return title.contains(key) || item.contains(key);
    }
}
