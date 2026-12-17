package com.auctionuet.protocol.dto.request.auction;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CreateAuctionRequestDTOTest {

	@ParameterizedTest
	@CsvSource({
			"0",
			"-1",
			"-1000"
	})
	void validate_rejectsNonPositiveDeposit(double deposit) {
		CreateAuctionRequestDTO dto = validDto();
		dto.setDepositAmount(deposit);
		assertThrows(IllegalArgumentException.class, dto::validate);
	}

	@Test
	void validate_acceptsPositiveDeposit() {
		CreateAuctionRequestDTO dto = validDto();
		dto.setDepositAmount(150_000);
		assertDoesNotThrow(dto::validate);
	}

	@ParameterizedTest
	@CsvSource({"0", "-1"})
	void validate_rejectsNonPositiveQuantity(int quantity) {
		CreateAuctionRequestDTO dto = validDto();
		dto.setQuantity(quantity);
		assertThrows(IllegalArgumentException.class, dto::validate);
	}

	@Test
	void validate_acceptsDefaultQuantity() {
		assertDoesNotThrow(validDto()::validate);
	}

	@ParameterizedTest
	@CsvSource({"0", "-1", "-1000"})
	void validate_rejectsNonPositiveBidIncrement(double increment) {
		CreateAuctionRequestDTO dto = validDto();
		dto.setBidIncrement(increment);
		assertThrows(IllegalArgumentException.class, dto::validate);
	}

	@Test
	void validate_acceptsPositiveBidIncrement() {
		CreateAuctionRequestDTO dto = validDto();
		dto.setBidIncrement(25_000);
		assertDoesNotThrow(dto::validate);
	}

	private static CreateAuctionRequestDTO validDto() {
		CreateAuctionRequestDTO dto = new CreateAuctionRequestDTO();
		dto.setItemId("item-1");
		dto.setTitle("title");
		dto.setStartTime(LocalDateTime.now().plusMinutes(1));
		dto.setEndTime(LocalDateTime.now().plusHours(1));
		dto.setDepositAmount(1);
		dto.setBidIncrement(10_000);
		dto.setQuantity(1);
		dto.setAntiSnipingWindowSeconds(60);
		dto.setAntiSnipingExtensionSeconds(120);
		return dto;
	}
}
