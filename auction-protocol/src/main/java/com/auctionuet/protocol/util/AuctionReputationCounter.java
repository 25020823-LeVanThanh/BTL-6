package com.auctionuet.protocol.util;

import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import com.auctionuet.protocol.dto.response.user.UserDTO;
import com.auctionuet.protocol.enums.AuctionStatus;
import com.auctionuet.protocol.enums.UserRole;

import java.util.HashMap;
import java.util.Map;

/**
 * Đếm uy tín theo role:
 * Bidder — PAID = success, WAITING_PAYMENT = failure.
 * Seller — deliveredAt = success; đã gửi địa chỉ chưa confirm = failure.
 */
public final class AuctionReputationCounter {
	private AuctionReputationCounter() {}

	public static Map<String, ReputationCounts> bidderCounts(Iterable<AuctionDTO> auctions) {
		Map<String, ReputationCounts> counts = new HashMap<>();
		for (AuctionDTO auction : auctions) {
			addBidder(counts, auction);
		}
		return counts;
	}

	public static Map<String, ReputationCounts> sellerCounts(Iterable<AuctionDTO> auctions) {
		Map<String, ReputationCounts> counts = new HashMap<>();
		for (AuctionDTO auction : auctions) {
			addSeller(counts, auction);
		}
		return counts;
	}

	public static int starsFor(UserRole role, String userId, Iterable<AuctionDTO> auctions) {
		if (role == UserRole.SELLER) {
			return ReputationCalculator.starsFromCounts(
					sellerCounts(auctions).get(userId));
		}
		return ReputationCalculator.starsFromCounts(bidderCounts(auctions).get(userId));
	}

	private static void addBidder(Map<String, ReputationCounts> counts, AuctionDTO auction) {
		String winnerId = idOf(auction.getWinner());
		if (winnerId == null) {
			return;
		}
		AuctionStatus status = auction.getStatus();
		if (status == AuctionStatus.PAID) {
			mergeSuccess(counts, winnerId);
		} else if (status == AuctionStatus.WAITING_PAYMENT) {
			mergeFailure(counts, winnerId);
		}
	}

	private static void addSeller(Map<String, ReputationCounts> counts, AuctionDTO auction) {
		String sellerId = idOf(auction.getSeller());
		if (sellerId == null || auction.getStatus() != AuctionStatus.PAID) {
			return;
		}
		if (auction.getDeliveredAt() != null) {
			mergeSuccess(counts, sellerId);
		} else if (hasDeliveryRequest(auction)) {
			mergeFailure(counts, sellerId);
		}
	}

	private static boolean hasDeliveryRequest(AuctionDTO auction) {
		String name = auction.getDeliveryRecipientName();
		return name != null && !name.isBlank();
	}

	private static void mergeSuccess(Map<String, ReputationCounts> counts, String userId) {
		counts.merge(userId, new ReputationCounts(1, 0), (a, b) -> a.plusSuccess());
	}

	private static void mergeFailure(Map<String, ReputationCounts> counts, String userId) {
		counts.merge(userId, new ReputationCounts(0, 1), (a, b) -> a.plusFailure());
	}

	private static String idOf(UserDTO user) {
		return user == null ? null : user.getId();
	}
}
