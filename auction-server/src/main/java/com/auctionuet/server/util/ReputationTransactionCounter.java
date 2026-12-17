package com.auctionuet.server.util;

import com.auctionuet.server.model.Auction;

import java.util.HashMap;
import java.util.Map;

/** Đếm giao dịch uy tín: won (WAITING_PAYMENT/PAID) + sold (PAID). */
public final class ReputationTransactionCounter {
	private ReputationTransactionCounter() {}

	public static Map<String, Integer> count(Iterable<Auction> auctions) {
		Map<String, Integer> counts = new HashMap<>();
		for (Auction auction : auctions) {
			add(counts, auction);
		}
		return counts;
	}

	private static void add(Map<String, Integer> counts, Auction auction) {
		String status = auction.getStatus();
		boolean won = "WAITING_PAYMENT".equals(status) || "PAID".equals(status);
		if (won && auction.getWinnerId() != null) {
			counts.merge(auction.getWinnerId(), 1, Integer::sum);
		}
		if ("PAID".equals(status) && auction.getSellerId() != null) {
			counts.merge(auction.getSellerId(), 1, Integer::sum);
		}
	}
}
