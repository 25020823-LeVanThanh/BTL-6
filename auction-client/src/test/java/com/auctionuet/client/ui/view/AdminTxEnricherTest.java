package com.auctionuet.client.ui.view;

import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import com.auctionuet.protocol.dto.response.item.ItemDTO;
import com.auctionuet.protocol.dto.response.transaction.TransactionDTO;
import com.auctionuet.protocol.dto.response.user.UserDTO;
import com.auctionuet.protocol.enums.TransactionType;
import com.auctionuet.protocol.enums.UserRole;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminTxEnricherTest {

	@Test
	void enrich_paymentSellerAndBidder() {
		AuctionDTO auction = auction("a1", "Phiên iPhone", "iPhone 15", "seller-1");
		TransactionDTO sellerPay = tx(TransactionType.PAYMENT, "seller-1", "a1", "PAYMENT");
		TransactionDTO bidderPay = tx(TransactionType.PAYMENT, "bidder-1", "a1", "PAYMENT");

		AdminTxEnricher.enrich(List.of(sellerPay, bidderPay), List.of(auction));

		assertEquals("Phiên iPhone", sellerPay.getAuctionTitle());
		assertEquals("Phiên iPhone", bidderPay.getAuctionTitle());
		assertTrue(sellerPay.getDescription().contains("bán vật phẩm"));
		assertTrue(sellerPay.getDescription().contains("iPhone 15"));
		assertTrue(bidderPay.getDescription().contains("mua vật phẩm"));
	}

	@Test
	void enrich_holdUsesProductWhenTitleMissing() {
		AuctionDTO auction = auction("a2", null, "Laptop", "seller-1");
		TransactionDTO hold = tx(TransactionType.HOLD, "bidder-1", "a2", "HOLD");
		AdminTxEnricher.enrich(List.of(hold), List.of(auction));
		assertEquals("Laptop", hold.getAuctionTitle());
		assertEquals("Đặt cọc phiên Laptop", hold.getDescription());
	}

	private static TransactionDTO tx(TransactionType type, String userId, String auctionId, String description) {
		TransactionDTO dto = new TransactionDTO();
		dto.setType(type);
		dto.setUserId(userId);
		dto.setAuctionId(auctionId);
		dto.setDescription(description);
		dto.setAmount(100);
		return dto;
	}

	private static AuctionDTO auction(String id, String title, String itemName, String sellerId) {
		AuctionDTO auction = new AuctionDTO();
		auction.setId(id);
		auction.setTitle(title);
		ItemDTO item = new ItemDTO();
		item.setName(itemName);
		auction.setItem(item);
		auction.setSeller(new UserDTO(sellerId, "seller", null, null, UserRole.SELLER));
		return auction;
	}
}
