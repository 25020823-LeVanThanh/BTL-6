package com.auctionuet.client.ui.view;

import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import com.auctionuet.protocol.enums.AuctionStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuctionListStatusFilterTest {

	@ParameterizedTest
	@CsvSource({
			"OPEN, true",
			"RUNNING, false",
			"CANCELED, false"
	})
	void matches_openFilter(AuctionStatus status, boolean expected) {
		assertEquals(expected, filterOf(AuctionStatus.OPEN).matches(auction(status)));
	}

	@Test
	void all_matchesAny() {
		assertTrue(AuctionListStatusFilter.ALL.matches(auction(AuctionStatus.CANCELED)));
		assertTrue(AuctionListStatusFilter.ALL.matches(null));
	}

	@Test
	void count_andChipText() {
		List<AuctionDTO> list = List.of(
				auction(AuctionStatus.FINISHED),
				auction(AuctionStatus.FINISHED),
				auction(AuctionStatus.CANCELED));
		assertEquals(3, AuctionListStatusFilter.count(list, AuctionListStatusFilter.ALL));
		assertEquals(2, AuctionListStatusFilter.count(list, filterOf(AuctionStatus.FINISHED)));
		assertEquals(1, AuctionListStatusFilter.count(list, filterOf(AuctionStatus.CANCELED)));
		assertEquals("Tất cả (3)", AuctionListStatusFilter.ALL.chipText(3));
		assertFalse(filterOf(AuctionStatus.RUNNING).matches(auction(AuctionStatus.OPEN)));
	}

	private static AuctionListStatusFilter filterOf(AuctionStatus status) {
		for (AuctionListStatusFilter filter : AuctionListStatusFilter.VALUES) {
			if (filter.matches(auction(status)) && filter != AuctionListStatusFilter.ALL) {
				return filter;
			}
		}
		throw new AssertionError("missing filter " + status);
	}

	private static AuctionDTO auction(AuctionStatus status) {
		AuctionDTO dto = new AuctionDTO();
		dto.setStatus(status);
		return dto;
	}
}
