package com.auctionuet.client.util;

import com.auctionuet.protocol.dto.response.item.ItemDTO;
import com.auctionuet.protocol.enums.ItemCondition;
import com.auctionuet.protocol.enums.ItemType;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ItemDtoLabelsTest {

    @ParameterizedTest
    @CsvSource({
            "iphone 15, máy mới seal, NEW, 'iphone 15 (mô tả: máy mới seal, tình trạng: New (100%))'",
            "'', '', GOOD, 'Không tên (mô tả: —, tình trạng: Good (75%))'"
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
}