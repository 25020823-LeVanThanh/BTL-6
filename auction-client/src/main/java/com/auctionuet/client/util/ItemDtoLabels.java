package com.auctionuet.client.util;

import com.auctionuet.protocol.dto.response.item.ItemDTO;
import com.auctionuet.protocol.enums.ItemCondition;
import com.auctionuet.protocol.enums.ItemType;
import com.auctionuet.protocol.enums.AccountStatus;
import com.auctionuet.protocol.enums.AuctionStatus;

import java.util.Map;

/** Nhãn tiếng Việt chỉ dùng để hiển thị trên UI. */
public final class ItemDtoLabels {
    private ItemDtoLabels() {
    }

    public static String auctionComboLabel(ItemDTO item) {
        if (item == null) {
            return "";
        }

        String name = blankTo(item.getName(), "Không tên");
        String conditionText = condition(item.getCondition());
        int quantity = Math.max(0, item.getQuantity());

        return name + " • " + conditionText + " • Còn " + quantity + " sản phẩm";
    }

    public static String type(ItemType type) {
        if (type == null) {
            return "—";
        }
        return switch (type) {
            case ELECTRONICS -> "Điện tử";
            case ART -> "Nghệ thuật";
            case VEHICLE -> "Xe cộ";
        };
    }

    public static String type(Object type) {
        if (type instanceof ItemType itemType) {
            return type(itemType);
        }
        if (type == null) {
            return "—";
        }
        try {
            return type(ItemType.valueOf(String.valueOf(type)));
        } catch (IllegalArgumentException ignored) {
            return String.valueOf(type);
        }
    }

    public static String condition(ItemCondition condition) {
        if (condition == null) {
            return "—";
        }
        return switch (condition) {
            case NEW -> "Mới (100%)";
            case LIKE_NEW -> "Như mới (90%)";
            case GOOD -> "Tốt (75%)";
            case FAIR -> "Khá (50%)";
            case POOR -> "Kém (< 25%)";
        };
    }

    public static String condition(Object condition) {
        if (condition instanceof ItemCondition itemCondition) {
            return condition(itemCondition);
        }
        if (condition == null) {
            return "—";
        }
        try {
            return condition(ItemCondition.valueOf(String.valueOf(condition)));
        } catch (IllegalArgumentException ignored) {
            return String.valueOf(condition);
        }
    }

    public static String fieldName(String key) {
        if (key == null || key.isBlank()) {
            return "—";
        }
        return switch (key) {
            case "brand" -> "Thương hiệu";
            case "warrantyMonths", "warranty" -> "Bảo hành";
            case "artist" -> "Nghệ sĩ";
            case "yearCreated" -> "Năm sáng tác";
            case "medium" -> "Chất liệu";
            case "manufactureYear" -> "Năm sản xuất";
            case "odo" -> "Số km đã đi";
            default -> splitCamel(key);
        };
    }

    /** Nhãn tiếng Việt của trạng thái phiên đấu giá. */
    public static String auctionStatus(AuctionStatus status) {
        if (status == null) {
            return "Chưa rõ";
        }

        return switch (status) {
            case OPEN -> "Sắp diễn ra";
            case RUNNING -> "Đang diễn ra";
            case WAITING_PAYMENT -> "Chờ thanh toán";
            case FINISHED -> "Đã kết thúc";
            case PAID -> "Đã bán";
            case CANCELED -> "Đã hủy";
        };
    }

    /** Nhãn hiển thị của trạng thái tài khoản. */
    public static String accountStatus(AccountStatus status) {
        if (status == null) {
            return "—";
        }
        return status == AccountStatus.ACTIVE ? "Hoạt động" : "Bị khóa";
    }

    public static String fieldLine(String key, Object value) {
        return fieldName(key) + ": " + (value == null ? "—" : String.valueOf(value));
    }

    public static String extraFieldsBlock(Map<String, Object> fields, String emptyText, String separator) {
        if (fields == null || fields.isEmpty()) {
            return emptyText;
        }
        StringBuilder text = new StringBuilder();
        for (Map.Entry<String, Object> entry : fields.entrySet()) {
            if (!text.isEmpty()) {
                text.append(separator);
            }
            text.append(fieldLine(entry.getKey(), entry.getValue()));
        }
        return text.toString();
    }

    private static String splitCamel(String key) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < key.length(); i++) {
            char ch = key.charAt(i);
            if (i > 0 && Character.isUpperCase(ch)) {
                text.append(' ');
            }
            text.append(i == 0 ? Character.toUpperCase(ch) : ch);
        }
        return text.toString();
    }

    private static String blankTo(String value, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return value.trim();
    }
}
