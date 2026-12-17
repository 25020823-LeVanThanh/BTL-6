package com.auctionuet.protocol.util;

import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import com.auctionuet.protocol.dto.response.user.UserDTO;
import com.auctionuet.protocol.enums.AuctionStatus;

import java.util.HashMap;
import java.util.Map;

/** Đếm giao dịch uy tín từ AuctionDTO: won + sold (cùng Profile). */
public final class AuctionReputationCounter {
	private AuctionReputationCounter() {}

	public static Map<String, Integer> count(Iterable<AuctionDTO> auctions) {
		Map<String, Integer> counts = new HashMap<>();
		for (AuctionDTO auction : auctions) {
			add(counts, auction);
		}
		return counts;
	}

	private static void add(Map<String, Integer> counts, AuctionDTO auction) {
		AuctionStatus status = auction.getStatus();
		boolean won = status == AuctionStatus.WAITING_PAYMENT || status == AuctionStatus.PAID;
		merge(counts, idOf(auction.getWinner()), won);
		merge(counts, idOf(auction.getSeller()), status == AuctionStatus.PAID);
	}

	private static void merge(Map<String, Integer> counts, String userId, boolean include) {
		if (include && userId != null) {
			counts.merge(userId, 1, Integer::sum);
		}
	}

	private static String idOf(UserDTO user) {
		return user == null ? null : user.getId();
	}
}
