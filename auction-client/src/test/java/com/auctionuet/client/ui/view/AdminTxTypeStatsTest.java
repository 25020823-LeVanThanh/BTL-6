package com.auctionuet.client.ui.view;

import com.auctionuet.protocol.dto.response.transaction.TransactionDTO;
import com.auctionuet.protocol.enums.TransactionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AdminTxTypeStatsTest {

	@Test
	void from_countsEachTypeAndTotal() {
		AdminTxTypeStats stats = AdminTxTypeStats.from(List.of(
				tx(TransactionType.DEPOSIT),
				tx(TransactionType.DEPOSIT),
				tx(TransactionType.PAYMENT),
				tx(TransactionType.HOLD)));
		assertEquals(4, stats.total());
		assertEquals(2, countOf(stats, TransactionType.DEPOSIT));
		assertEquals(1, countOf(stats, TransactionType.PAYMENT));
		assertEquals(1, countOf(stats, TransactionType.HOLD));
		assertEquals(0, countOf(stats, TransactionType.WITHDRAW));
	}

	@ParameterizedTest
	@CsvSource({
			"2, 4, 50",
			"1, 4, 25",
			"0, 4, 0",
			"1, 0, 0"
	})
	void percentOf_roundsToNearest(int count, int total, int expected) {
		AdminTxTypeStats stats = AdminTxTypeStats.from(repeat(TransactionType.DEPOSIT, total));
		AdminTxTypeStats.Slice slice = new AdminTxTypeStats.Slice(
				TransactionType.DEPOSIT, "DEPOSIT", count, null);
		assertEquals(expected, stats.percentOf(slice));
	}

	@Test
	void from_nullList_isEmpty() {
		AdminTxTypeStats stats = AdminTxTypeStats.from(null);
		assertEquals(0, stats.total());
		assertEquals(5, stats.slices().size());
	}

	private static int countOf(AdminTxTypeStats stats, TransactionType type) {
		return stats.slices().stream()
				.filter(slice -> slice.type() == type)
				.mapToInt(AdminTxTypeStats.Slice::count)
				.findFirst()
				.orElse(0);
	}

	private static List<TransactionDTO> repeat(TransactionType type, int times) {
		return java.util.Collections.nCopies(times, tx(type));
	}

	private static TransactionDTO tx(TransactionType type) {
		TransactionDTO dto = new TransactionDTO();
		dto.setType(type);
		dto.setAmount(1);
		return dto;
	}
}
