package com.auctionuet.client.ui.view;

import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import com.auctionuet.protocol.dto.response.user.UserDTO;
import com.auctionuet.protocol.enums.AuctionStatus;
import com.auctionuet.protocol.enums.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BidderWonItemsTest {

	@Test
	void ofWinner_keepsWaitingAndPaid() {
		List<AuctionDTO> won = BidderWonItems.ofWinner(List.of(
				auction("a1", "u1", AuctionStatus.WAITING_PAYMENT, null, null),
				auction("a2", "u1", AuctionStatus.PAID, null, null),
				auction("a3", "u2", AuctionStatus.PAID, null, null),
				auction("a4", "u1", AuctionStatus.RUNNING, null, null)), "u1");
		assertEquals(2, won.size());
	}

	@ParameterizedTest
	@CsvSource({
			"WAITING_PAYMENT, , , PAY",
			"PAID, , , DELIVER",
			"PAID, Nguyen, , CONFIRM",
			"PAID, Nguyen, 2026-01-01T10:00:00, DELIVERED"
	})
	void actionOf_mapsStates(
			AuctionStatus status, String recipient, String deliveredAt, BidderWonItems.Action expected) {
		LocalDateTime at = blank(deliveredAt) ? null : LocalDateTime.parse(deliveredAt);
		assertEquals(expected, BidderWonItems.actionOf(
				auction("a", "u1", status, blank(recipient) ? null : recipient, at)));
	}

	@Test
	void matchesKeyword_titleOrItem() {
		AuctionDTO auction = auction("a", "u1", AuctionStatus.PAID, null, null);
		auction.setTitle("Đấu giá: iphone 15");
		assertTrue(BidderWonItems.matchesKeyword(auction, "iphone"));
		assertFalse(BidderWonItems.matchesKeyword(auction, "samsung"));
	}

	@Test
	void sortDeliveredLast_movesDeliveredToEnd() {
		AuctionDTO delivered = auction(
				"d", "u1", AuctionStatus.PAID, "A", LocalDateTime.parse("2026-01-01T10:00:00"));
		AuctionDTO pay = auction("p", "u1", AuctionStatus.WAITING_PAYMENT, null, null);
		AuctionDTO ship = auction("s", "u1", AuctionStatus.PAID, null, null);
		List<AuctionDTO> sorted = BidderWonItems.sortDeliveredLast(List.of(delivered, pay, ship));
		assertEquals(List.of("p", "s", "d"), sorted.stream().map(AuctionDTO::getId).toList());
	}

	@ParameterizedTest
	@CsvSource({
			"ALL, 4",
			"PAY, 1",
			"DELIVER, 1",
			"CONFIRM, 1",
			"DELIVERED, 1"
	})
	void filterAndSort_byStatus(BidderWonItems.Filter filter, int expected) {
		List<AuctionDTO> list = sampleWon();
		assertEquals(expected, BidderWonItems.filterAndSort(list, filter, "").size());
		assertEquals(expected, BidderWonItems.count(list, filter));
		assertEquals(filter.label() + " (" + expected + ")", filter.chipText(expected));
	}

	private static List<AuctionDTO> sampleWon() {
		return List.of(
				auction("d", "u1", AuctionStatus.PAID, "A", LocalDateTime.parse("2026-01-01T10:00:00")),
				auction("p", "u1", AuctionStatus.WAITING_PAYMENT, null, null),
				auction("s", "u1", AuctionStatus.PAID, null, null),
				auction("c", "u1", AuctionStatus.PAID, "B", null));
	}

	private static AuctionDTO auction(
			String id,
			String winnerId,
			AuctionStatus status,
			String recipient,
			LocalDateTime deliveredAt) {
		AuctionDTO dto = new AuctionDTO();
		dto.setId(id);
		dto.setStatus(status);
		dto.setDeliveryRecipientName(recipient);
		dto.setDeliveredAt(deliveredAt);
		dto.setWinner(new UserDTO(winnerId, "w", "Winner", "w@x.com", UserRole.BIDDER));
		return dto;
	}

	private static boolean blank(String value) {
		return value == null || value.isBlank();
	}
}
