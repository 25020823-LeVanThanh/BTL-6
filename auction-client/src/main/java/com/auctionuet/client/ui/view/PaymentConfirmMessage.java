package com.auctionuet.client.ui.view;

import com.auctionuet.protocol.dto.response.auction.AuctionDTO;

/** Nội dung xác nhận thanh toán bằng ví (giá thắng trừ cọc đã giữ). */
final class PaymentConfirmMessage {
    private PaymentConfirmMessage() {
    }

    static double remaining(AuctionDTO auction) {
        return Math.max(0, auction.getCurrentPrice() - auction.getDepositAmount());
    }

    static String of(AuctionDTO auction) {
        double remaining = remaining(auction);
        return "Bạn có chắc chắn muốn thanh toán phiên này?\n\n"
                + "• Tên phiên: " + auction.getTitle() + "\n"
                + "• Giá thắng thầu: " + CurrencyFormatter.format(auction.getCurrentPrice()) + "\n"
                + "• Tiền cọc đã giữ: " + CurrencyFormatter.format(auction.getDepositAmount()) + "\n"
                + "• Cần thanh toán thêm: " + CurrencyFormatter.format(remaining) + "\n\n"
                + "Số tiền " + CurrencyFormatter.format(remaining) + " sẽ được trừ từ ví của bạn.";
    }
}
