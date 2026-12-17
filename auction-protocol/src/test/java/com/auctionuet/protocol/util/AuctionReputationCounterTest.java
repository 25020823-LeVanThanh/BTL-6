package com.auctionuet.protocol.util;

import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import com.auctionuet.protocol.dto.response.user.UserDTO;
import com.auctionuet.protocol.enums.AuctionStatus;
import com.auctionuet.protocol.enums.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AuctionReputationCounterTest {

	@ParameterizedTest
	@CsvSource({
			"WAITING_PAYMENT, 1, 0",
			"PAID, 1, 1",
			"RUNNING, 0, 0",
			"OPEN, 0, 0"
	})
	void countsWonAndSold(String status, int winnerExpected, int sellerExpected) {
		AuctionDTO auction = auction(AuctionStatus.valueOf(status), "w1", "s1");
		Map<String, Integer> counts = AuctionReputationCounter.count(List.of(auction));
		assertEquals(winnerExpected, counts.getOrDefault("w1", 0));
		assertEquals(sellerExpected, counts.getOrDefault("s1", 0));
	}

	@Test
	void sumsMultipleAuctions() {
		List<AuctionDTO> auctions = List.of(
				auction(AuctionStatus.PAID, "u1", "s1"),
				auction(AuctionStatus.WAITING_PAYMENT, "u1", "s2"),
				auction(AuctionStatus.PAID, "u2", "u1"));
		Map<String, Integer> counts = AuctionReputationCounter.count(auctions);
		assertEquals(3, counts.get("u1"));
		assertEquals(1, counts.get("u2"));
	}

	private static AuctionDTO auction(AuctionStatus status, String winnerId, String sellerId) {
		AuctionDTO dto = new AuctionDTO();
		dto.setStatus(status);
		dto.setWinner(user(winnerId));
		dto.setSeller(user(sellerId));
		return dto;
	}

	private static UserDTO user(String id) {
		return new UserDTO(id, id, null, null, UserRole.BIDDER);
	}
}
