package com.auctionuet.client.ui.view;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AntiSnipingNoticeTest {

    @ParameterizedTest
    @CsvSource({
            "120, 2026-12-15T14:30:00, 120 giây, 14:30:00, 15/12/2026",
            "30, 2026-01-02T09:05:07, 30 giây, 09:05:07, 02/01/2026"
    })
    void format_includesExtensionAndEndMoment(
            int extensionSeconds,
            LocalDateTime newEndTime,
            String expectedSeconds,
            String expectedTime,
            String expectedDate) {
        String text = AntiSnipingNotice.format(extensionSeconds, newEndTime);

        assertTrue(text.startsWith("THÔNG BÁO GIA HẠN THÊM THỜI GIAN:"));
        assertTrue(text.contains(expectedSeconds));
        assertTrue(text.contains("kết thúc lúc " + expectedTime));
        assertTrue(text.contains("ngày " + expectedDate));
    }

    @Test
    void format_nullEndTime_usesPlaceholders() {
        String text = AntiSnipingNotice.format(60, null);

        assertEquals(
                "THÔNG BÁO GIA HẠN THÊM THỜI GIAN: Đã có người đặt giá sát giờ quy định nên phiên sẽ được kéo dài thêm 60 giây và kết thúc lúc --:--:-- ngày --/--/----.",
                text);
    }

    @Test
    void format_negativeExtension_clampedToZero() {
        String text = AntiSnipingNotice.format(-5, LocalDateTime.of(2026, 12, 15, 10, 0, 0));

        assertTrue(text.contains("thêm 0 giây"));
    }
}
