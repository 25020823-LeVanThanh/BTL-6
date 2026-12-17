package com.auctionuet.server.util;

import com.auctionuet.server.model.Auction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReputationTransactionCounterTest {

	@ParameterizedTest
	@CsvSource({
			"WAITING_PAYMENT, winner1, seller1, winner1, 1",
			"PAID, winner1, seller1, winner1, 1",
			"PAID, winner1, seller1, seller1, 1",
			"RUNNING, winner1, seller1, winner1, 0",
			"OPEN, , seller1, seller1, 0"
	})
	void countsWonAndSoldPerStatus(String status, String winnerId, String sellerId,
			String userId, int expected) {
		Auction auction = auction(status, emptyToNull(winnerId), emptyToNull(sellerId));
		Map<String, Integer> counts = ReputationTransactionCounter.count(List.of(auction));
		assertEquals(expected, counts.getOrDefault(userId, 0));
	}

	@Test
	void sumsMultipleAuctionsForSameUser() {
		List<Auction> auctions = List.of(
				auction("PAID", "u1", "s1"),
				auction("WAITING_PAYMENT", "u1", "s2"),
				auction("PAID", "u2", "u1"));
		Map<String, Integer> counts = ReputationTransactionCounter.count(auctions);
		assertEquals(3, counts.get("u1"));
		assertEquals(1, counts.get("u2"));
		assertEquals(1, counts.get("s1"));
	}

	private static Auction auction(String status, String winnerId, String sellerId) {
		Auction auction = new Auction();
		auction.setStatus(status);
		auction.setWinnerId(winnerId);
		auction.setSellerId(sellerId);
		return auction;
	}

	private static String emptyToNull(String value) {
		return value == null || value.isBlank() ? null : value;
	}
}
