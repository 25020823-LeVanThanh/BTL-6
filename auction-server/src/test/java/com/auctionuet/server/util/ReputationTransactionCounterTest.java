package com.auctionuet.server.util;

import com.auctionuet.protocol.util.ReputationCounts;
import com.auctionuet.server.model.Auction;
import com.auctionuet.server.model.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReputationTransactionCounterTest {

	@ParameterizedTest
	@CsvSource({
			"WAITING_PAYMENT, winner1, seller1, , , winner1, 0, 1",
			"PAID, winner1, seller1, , , winner1, 1, 0",
			"PAID, winner1, seller1, A, , seller1, 0, 1",
			"PAID, winner1, seller1, A, 2026-01-01T10:00:00, seller1, 1, 0",
			"RUNNING, winner1, seller1, , , winner1, 0, 0"
	})
	void countsByRoleOutcome(
			String status,
			String winnerId,
			String sellerId,
			String recipient,
			String deliveredAt,
			String userId,
			int success,
			int failure) {
		Auction auction = auction(
				status,
				emptyToNull(winnerId),
				emptyToNull(sellerId),
				emptyToNull(recipient),
				parseTime(deliveredAt));
		boolean seller = userId.equals(sellerId);
		Map<String, ReputationCounts> map = seller
				? ReputationTransactionCounter.sellerCounts(List.of(auction))
				: ReputationTransactionCounter.bidderCounts(List.of(auction));
		ReputationCounts got = map.getOrDefault(userId, new ReputationCounts(0, 0));
		assertEquals(success, got.success());
		assertEquals(failure, got.failure());
	}

	@Test
	void forUser_picksSellerOrBidderMap() {
		List<Auction> auctions = List.of(
				auction("PAID", "b1", "s1", "A", LocalDateTime.parse("2026-01-01T10:00:00")),
				auction("WAITING_PAYMENT", "b1", "s2", null, null));
		assertEquals(1, ReputationTransactionCounter.forUser(Role.BIDDER, "b1", auctions).success());
		assertEquals(1, ReputationTransactionCounter.forUser(Role.BIDDER, "b1", auctions).failure());
		assertEquals(1, ReputationTransactionCounter.forUser(Role.SELLER, "s1", auctions).success());
	}

	private static Auction auction(
			String status,
			String winnerId,
			String sellerId,
			String recipient,
			LocalDateTime deliveredAt) {
		Auction auction = new Auction();
		auction.setStatus(status);
		auction.setWinnerId(winnerId);
		auction.setSellerId(sellerId);
		auction.setDeliveryRecipientName(recipient);
		auction.setDeliveredAt(deliveredAt);
		return auction;
	}

	private static String emptyToNull(String value) {
		return value == null || value.isBlank() ? null : value;
	}

	private static LocalDateTime parseTime(String value) {
		return emptyToNull(value) == null ? null : LocalDateTime.parse(value);
	}
}
