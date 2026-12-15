package com.auctionuet.client.ui.view;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Nội dung banner gia hạn anti-sniping (đỏ trên nền vàng). */
final class AntiSnipingNotice {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private AntiSnipingNotice() {
    }

    static String format(int extensionSeconds, LocalDateTime newEndTime) {
        return "THÔNG BÁO GIA HẠN THÊM THỜI GIAN: Đã có người đặt giá sát giờ quy định nên phiên sẽ được kéo dài thêm "
                + Math.max(0, extensionSeconds)
                + " giây và kết thúc lúc "
                + formatTime(newEndTime)
                + " ngày "
                + formatDate(newEndTime)
                + ".";
    }

    private static String formatTime(LocalDateTime time) {
        return time != null ? time.format(TIME) : "--:--:--";
    }

    private static String formatDate(LocalDateTime time) {
        return time != null ? time.format(DATE) : "--/--/----";
    }
}
