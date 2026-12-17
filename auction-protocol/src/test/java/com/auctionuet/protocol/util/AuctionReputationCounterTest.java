package com.auctionuet.protocol.util;

import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import com.auctionuet.protocol.dto.response.user.UserDTO;
import com.auctionuet.protocol.enums.AuctionStatus;
import com.auctionuet.protocol.enums.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AuctionReputationCounterTest {

	@ParameterizedTest
	@CsvSource({
			"WAITING_PAYMENT, , 0, 1",
			"PAID, , 1, 0",
			"RUNNING, , 0, 0"
	})
	void bidderCountsPaidVsWaiting(String status, String unused, int success, int failure) {
		AuctionDTO auction = auction(AuctionStatus.valueOf(status), "w1", "s1", null, null);
		Map<String, ReputationCounts> counts = AuctionReputationCounter.bidderCounts(List.of(auction));
		ReputationCounts got = counts.getOrDefault("w1", new ReputationCounts(0, 0));
		assertEquals(success, got.success());
		assertEquals(failure, got.failure());
	}

	@ParameterizedTest
	@CsvSource({
			"PAID, , , 0, 0",
			"PAID, Nguyen, , 0, 1",
			"PAID, Nguyen, 2026-01-01T10:00:00, 1, 0"
	})
	void sellerCountsDeliveredVsPendingConfirm(
			String status, String recipient, String deliveredAt, int success, int failure) {
		LocalDateTime at = blankToNull(deliveredAt) == null ? null : LocalDateTime.parse(deliveredAt);
		AuctionDTO auction = auction(
				AuctionStatus.valueOf(status), "w1", "s1", blankToNull(recipient), at);
		Map<String, ReputationCounts> counts = AuctionReputationCounter.sellerCounts(List.of(auction));
		ReputationCounts got = counts.getOrDefault("s1", new ReputationCounts(0, 0));
		assertEquals(success, got.success());
		assertEquals(failure, got.failure());
	}

	@Test
	void starsFor_usesRoleFormula() {
		List<AuctionDTO> auctions = List.of(
				auction(AuctionStatus.PAID, "b1", "s1", "A", LocalDateTime.parse("2026-01-01T10:00:00")),
				auction(AuctionStatus.WAITING_PAYMENT, "b1", "s2", null, null));
		assertEquals(3, AuctionReputationCounter.starsFor(UserRole.BIDDER, "b1", auctions));
		assertEquals(5, AuctionReputationCounter.starsFor(UserRole.SELLER, "s1", auctions));
	}

	private static AuctionDTO auction(
			AuctionStatus status,
			String winnerId,
			String sellerId,
			String recipient,
			LocalDateTime deliveredAt) {
		AuctionDTO dto = new AuctionDTO();
		dto.setStatus(status);
		dto.setWinner(user(winnerId));
		dto.setSeller(user(sellerId));
		dto.setDeliveryRecipientName(recipient);
		dto.setDeliveredAt(deliveredAt);
		return dto;
	}

	private static UserDTO user(String id) {
		return new UserDTO(id, id, null, null, UserRole.BIDDER);
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value;
	}
}
