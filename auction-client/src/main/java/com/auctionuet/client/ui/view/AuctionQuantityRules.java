package com.auctionuet.client.ui.view;

/** Kiểm tra số lượng phiên so với tồn kho (không tự kẹp). */
public final class AuctionQuantityRules {
    private AuctionQuantityRules() {
    }

    /** null nếu hợp lệ; ngược lại thông báo lỗi. */
    public static String validate(int typed, int stock) {
        if (typed < 1) {
            return "Số lượng phiên không hợp lệ.";
        }
        if (typed > Math.max(0, stock)) {
            return "Số lượng tạo phiên vượt quá tồn kho (" + Math.max(0, stock) + ").";
        }
        return null;
    }
}
