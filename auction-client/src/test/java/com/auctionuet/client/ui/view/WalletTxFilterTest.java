package com.auctionuet.client.ui.view;

import com.auctionuet.protocol.dto.response.transaction.TransactionDTO;
import com.auctionuet.protocol.enums.TransactionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WalletTxFilterTest {

	@ParameterizedTest
	@CsvSource({
			"DEPOSIT, true",
			"WITHDRAW, false",
			"PAYMENT, false"
	})
	void matchesType_depositFilter(TransactionType type, boolean expected) {
		assertEquals(expected, filterOf(TransactionType.DEPOSIT).matchesType(tx(type, "a1", "nạp")));
	}

	@Test
	void count_andSum() {
		List<TransactionDTO> list = List.of(
				tx(TransactionType.DEPOSIT, null, "nạp"),
				tx(TransactionType.DEPOSIT, null, "nạp 2"),
				tx(TransactionType.PAYMENT, "a1", "trả iphone"));
		list.get(0).setAmount(100);
		list.get(1).setAmount(50);
		list.get(2).setAmount(200);
		assertEquals(3, WalletTxFilter.count(list, WalletTxFilter.ALL));
		assertEquals(2, WalletTxFilter.count(list, filterOf(TransactionType.DEPOSIT)));
		assertEquals(150, WalletTxFilter.sumAmount(list, TransactionType.DEPOSIT), 0.01);
		assertEquals("Tất cả (3)", WalletTxFilter.ALL.chipText(3));
	}

	@ParameterizedTest
	@CsvSource({
			"iphone, true",
			"samsung, false",
			"'', true"
	})
	void matchesAuctionKeyword(String keyword, boolean expected) {
		TransactionDTO payment = tx(TransactionType.PAYMENT, "a1", "Thanh toán phiên");
		Map<String, String> titles = Map.of("a1", "Đấu giá: iphone 15");
		assertEquals(expected, WalletTxFilter.matchesAuctionKeyword(payment, keyword, titles));
	}

	@Test
	void matchesAuctionKeyword_fallsBackToDescription() {
		TransactionDTO payment = tx(TransactionType.PAYMENT, "a1", "Phiên: iphone kupi");
		assertTrue(WalletTxFilter.matchesAuctionKeyword(payment, "kupi", Map.of()));
		assertFalse(WalletTxFilter.matchesAuctionKeyword(payment, "xyz", Map.of()));
	}

	private static WalletTxFilter filterOf(TransactionType type) {
		for (WalletTxFilter filter : WalletTxFilter.VALUES) {
			if (filter.matchesType(tx(type, null, "")) && filter != WalletTxFilter.ALL) {
				return filter;
			}
		}
		throw new AssertionError("missing " + type);
	}

	private static TransactionDTO tx(TransactionType type, String auctionId, String description) {
		TransactionDTO dto = new TransactionDTO();
		dto.setType(type);
		dto.setAuctionId(auctionId);
		dto.setDescription(description);
		return dto;
	}
}
