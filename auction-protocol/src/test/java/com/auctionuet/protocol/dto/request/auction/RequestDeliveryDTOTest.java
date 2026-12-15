package com.auctionuet.protocol.dto.request.auction;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RequestDeliveryDTOTest {

	@Test
	void validate_acceptsFilledFields() {
		RequestDeliveryDTO dto = sample("A1", "Nguyen Van A", "Ha Noi", "0901234567");
		assertDoesNotThrow(dto::validate);
	}

	@ParameterizedTest
	@CsvSource({
			"'', name, addr, phone",
			"A1, '', addr, phone",
			"A1, name, '', phone",
			"A1, name, addr, ''"
	})
	void validate_rejectsBlank(String auctionId, String name, String addr, String phone) {
		RequestDeliveryDTO dto = sample(auctionId, name, addr, phone);
		assertThrows(IllegalArgumentException.class, dto::validate);
	}

	private static RequestDeliveryDTO sample(String id, String name, String addr, String phone) {
		RequestDeliveryDTO dto = new RequestDeliveryDTO();
		dto.setAuctionId(id);
		dto.setRecipientName(name);
		dto.setAddress(addr);
		dto.setPhone(phone);
		return dto;
	}
}
