package com.auctionuet.protocol.dto.request.item;

import com.auctionuet.protocol.ActionType;
import com.auctionuet.protocol.Request;
import com.auctionuet.protocol.enums.StockChangeType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RestockItemRequestDTOTest {

    @ParameterizedTest
    @CsvSource({"0", "-1", "-5"})
    void validate_rejectsNonPositiveQuantity(int quantity) {
        RestockItemRequestDTO dto = validDto();
        dto.setQuantity(quantity);
        assertThrows(IllegalArgumentException.class, dto::validate);
    }

    @Test
    void validate_rejectsBlankItemId() {
        RestockItemRequestDTO dto = validDto();
        dto.setItemId(" ");
        assertThrows(IllegalArgumentException.class, dto::validate);
    }

    @Test
    void validate_acceptsPositiveQuantity() {
        assertDoesNotThrow(validDto()::validate);
    }

    @Test
    void setWithdraw_setsChangeTypeOut() {
        RestockItemRequestDTO dto = validDto();
        assertFalse(dto.isWithdraw());
        dto.setWithdraw(true);
        assertTrue(dto.isWithdraw());
        assertEquals("OUT", dto.getChangeType());
    }

    @Test
    void mapRoundTrip_preservesOutChangeType() {
        Map<String, Object> data = new HashMap<>();
        data.put("itemId", "item-1");
        data.put("quantity", 2);
        data.put("changeType", StockChangeType.OUT.name());
        data.put("withdraw", true);

        Request request = new Request(ActionType.RESTOCK_ITEM, data, "token");
        RestockItemRequestDTO dto = request.getDataAs(RestockItemRequestDTO.class);

        assertTrue(dto.isWithdraw());
        assertEquals("OUT", dto.getChangeType());
        assertEquals(2, dto.getQuantity());
    }

    private static RestockItemRequestDTO validDto() {
        RestockItemRequestDTO dto = new RestockItemRequestDTO();
        dto.setItemId("item-1");
        dto.setQuantity(3);
        return dto;
    }
}
