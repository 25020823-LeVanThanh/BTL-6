package com.auctionuet.client.util;

import com.auctionuet.protocol.dto.response.item.ItemDTO;
import com.auctionuet.protocol.enums.ItemCondition;

public final class ItemDtoLabels {
    private ItemDtoLabels() {
    }

    public static String auctionComboLabel(ItemDTO item) {
        if (item == null) {
            return "";
        }
        String name = blankTo(item.getName(), "Không tên");
        String desc = blankTo(item.getDescription(), "—");
        String condition = formatCondition(item.getCondition());
        return name + " (mô tả: " + desc + ", " + condition + ")";
    }

    private static String formatCondition(ItemCondition condition) {
        if (condition == null) {
            return "tình trạng: —";
        }
        return "tình trạng: " + condition;
    }

    private static String blankTo(String value, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return value.trim();
    }
}