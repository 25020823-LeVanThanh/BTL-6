package com.auctionuet.server.util;

import com.auctionuet.protocol.util.ReputationCounts;
import com.auctionuet.server.model.Auction;
import com.auctionuet.server.model.Role;

import java.util.HashMap;
import java.util.Map;

/**
 * Bidder: PAID success, WAITING_PAYMENT failure.
 * Seller: deliveredAt success; có địa chỉ chưa confirm = failure.
 */
public final class ReputationTransactionCounter {
	private ReputationTransactionCounter() {}

	/**
	 * Tương thích caller cũ (IDE/hot-reload). Cộng success theo role-agnostic:
	 * winner PAID/WAITING + seller đã giao.
	 */
	public static Map<String, Integer> count(Iterable<Auction> auctions) {
		Map<String, Integer> out = new HashMap<>();
		addInt(out, bidderCounts(auctions));
		addInt(out, sellerCounts(auctions));
		return out;
	}

	private static void addInt(Map<String, Integer> out, Map<String, ReputationCounts> counts) {
		for (var e : counts.entrySet()) {
			out.merge(e.getKey(), e.getValue().total(), Integer::sum);
		}
	}

	public static Map<String, ReputationCounts> bidderCounts(Iterable<Auction> auctions) {
		Map<String, ReputationCounts> counts = new HashMap<>();
		for (Auction auction : auctions) {
			addBidder(counts, auction);
		}
		return counts;
	}

	public static Map<String, ReputationCounts> sellerCounts(Iterable<Auction> auctions) {
		Map<String, ReputationCounts> counts = new HashMap<>();
		for (Auction auction : auctions) {
			addSeller(counts, auction);
		}
		return counts;
	}

	public static ReputationCounts forUser(Role role, String userId, Iterable<Auction> auctions) {
		Map<String, ReputationCounts> map = role == Role.SELLER
				? sellerCounts(auctions)
				: bidderCounts(auctions);
		return map.getOrDefault(userId, new ReputationCounts(0, 0));
	}

	private static void addBidder(Map<String, ReputationCounts> counts, Auction auction) {
		String winnerId = auction.getWinnerId();
		if (winnerId == null) {
			return;
		}
		String status = auction.getStatus();
		if ("PAID".equals(status)) {
			mergeSuccess(counts, winnerId);
		} else if ("WAITING_PAYMENT".equals(status)) {
			mergeFailure(counts, winnerId);
		}
	}

	private static void addSeller(Map<String, ReputationCounts> counts, Auction auction) {
		String sellerId = auction.getSellerId();
		if (sellerId == null || !"PAID".equals(auction.getStatus())) {
			return;
		}
		if (auction.getDeliveredAt() != null) {
			mergeSuccess(counts, sellerId);
		} else if (hasDeliveryRequest(auction)) {
			mergeFailure(counts, sellerId);
		}
	}

	private static boolean hasDeliveryRequest(Auction auction) {
		String name = auction.getDeliveryRecipientName();
		return name != null && !name.isBlank();
	}

	private static void mergeSuccess(Map<String, ReputationCounts> counts, String userId) {
		counts.merge(userId, new ReputationCounts(1, 0), (a, b) -> a.plusSuccess());
	}

	private static void mergeFailure(Map<String, ReputationCounts> counts, String userId) {
		counts.merge(userId, new ReputationCounts(0, 1), (a, b) -> a.plusFailure());
	}
}
