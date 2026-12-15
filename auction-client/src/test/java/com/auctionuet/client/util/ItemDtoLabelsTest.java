package com.auctionuet.client.util;

import com.auctionuet.protocol.dto.response.item.ItemDTO;
import com.auctionuet.protocol.enums.ItemCondition;
import com.auctionuet.protocol.enums.ItemType;
import com.auctionuet.protocol.enums.AccountStatus;
import com.auctionuet.protocol.enums.AuctionStatus;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ItemDtoLabelsTest {

    @ParameterizedTest
    @CsvSource({
            "iphone 15, máy mới seal, NEW, 'iphone 15 (mô tả: máy mới seal, tình trạng: Mới (100%))'",
            "'', '', GOOD, 'Không tên (mô tả: —, tình trạng: Tốt (75%))'"
    })
    void auctionComboLabel_includesNameDescriptionCondition(String name, String desc, ItemCondition cond,
                                                             String expected) {
        ItemDTO item = new ItemDTO();
        item.setName(name);
        item.setDescription(desc);
        item.setCondition(cond);
        item.setType(ItemType.ELECTRONICS);
        assertEquals(expected, ItemDtoLabels.auctionComboLabel(item));
    }

    @ParameterizedTest
    @CsvSource({
            "ELECTRONICS, Điện tử",
            "ART, Nghệ thuật",
            "VEHICLE, Xe cộ"
    })
    void type_vietnamese(ItemType type, String expected) {
        assertEquals(expected, ItemDtoLabels.type(type));
    }

    @ParameterizedTest
    @CsvSource({
            "brand, Thương hiệu",
            "warrantyMonths, Bảo hành",
            "warranty, Bảo hành",
            "artist, Nghệ sĩ",
            "yearCreated, Năm sáng tác",
            "medium, Chất liệu",
            "manufactureYear, Năm sản xuất",
            "odo, Số km đã đi"
    })
    void fieldName_vietnamese(String key, String expected) {
        assertEquals(expected, ItemDtoLabels.fieldName(key));
    }

    @ParameterizedTest
    @CsvSource({
            "NEW, Mới (100%)",
            "LIKE_NEW, Như mới (90%)",
            "GOOD, Tốt (75%)",
            "FAIR, Khá (50%)",
            "POOR, Kém (< 25%)"
    })
    void condition_vietnamese(ItemCondition condition, String expected) {
        assertEquals(expected, ItemDtoLabels.condition(condition));
    }

    @ParameterizedTest
    @CsvSource({
            "OPEN, Sắp diễn ra",
            "RUNNING, Đang diễn ra",
            "WAITING_PAYMENT, Chờ thanh toán",
            "FINISHED, Đã kết thúc",
            "PAID, Đã bán",
            "CANCELED, Đã hủy"
    })
    void auctionStatus_vietnamese(AuctionStatus status, String expected) {
        assertEquals(expected, ItemDtoLabels.auctionStatus(status));
    }

    @ParameterizedTest
    @CsvSource({
            "ACTIVE, Hoạt động",
            "BLOCKED, Bị khóa"
    })
    void accountStatus_vietnamese(AccountStatus status, String expected) {
        assertEquals(expected, ItemDtoLabels.accountStatus(status));
    }
}
