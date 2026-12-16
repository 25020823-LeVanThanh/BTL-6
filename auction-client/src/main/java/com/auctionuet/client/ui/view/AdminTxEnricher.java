package com.auctionuet.client.ui.view;

import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import com.auctionuet.protocol.dto.response.item.ItemDTO;
import com.auctionuet.protocol.dto.response.transaction.TransactionDTO;
import com.auctionuet.protocol.dto.response.user.UserDTO;
import com.auctionuet.protocol.util.TransactionDescriptions;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Bổ sung tên phiên + mô tả trên UI (không đụng logic ví server). */
final class AdminTxEnricher {
	private AdminTxEnricher() {}

	static void enrich(List<TransactionDTO> transactions, List<AuctionDTO> auctions) {
		if (transactions == null || transactions.isEmpty()) {
			return;
		}
		Map<String, AuctionDTO> byId = index(auctions);
		for (TransactionDTO tx : transactions) {
			enrichOne(tx, byId.get(tx.getAuctionId()));
		}
	}

	private static void enrichOne(TransactionDTO tx, AuctionDTO auction) {
		String productName = productName(auction);
		boolean seller = isSeller(tx, auction);
		tx.setAuctionTitle(TransactionDescriptions.auctionTitle(
				auction != null ? auction.getTitle() : null, productName));
		String typeName = tx.getType() != null ? tx.getType().name() : null;
		tx.setDescription(TransactionDescriptions.describe(
				typeName, tx.getAuctionId(), productName, seller));
	}

	private static Map<String, AuctionDTO> index(List<AuctionDTO> auctions) {
		Map<String, AuctionDTO> byId = new HashMap<>();
		if (auctions == null) {
			return byId;
		}
		for (AuctionDTO auction : auctions) {
			if (auction != null && auction.getId() != null) {
				byId.put(auction.getId(), auction);
			}
		}
		return byId;
	}

	private static String productName(AuctionDTO auction) {
		if (auction == null) {
			return null;
		}
		ItemDTO item = auction.getItem();
		return item != null && notBlank(item.getName()) ? item.getName().trim() : null;
	}

	private static boolean isSeller(TransactionDTO tx, AuctionDTO auction) {
		if (tx == null || auction == null || tx.getUserId() == null) {
			return false;
		}
		UserDTO seller = auction.getSeller();
		return seller != null && tx.getUserId().equals(seller.getId());
	}

	private static boolean notBlank(String value) {
		return value != null && !value.isBlank();
	}
}
