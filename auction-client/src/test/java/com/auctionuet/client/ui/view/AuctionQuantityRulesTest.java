package com.auctionuet.client.ui.view;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AuctionQuantityRulesTest {

	@ParameterizedTest
	@CsvSource({
			"1, 1,",
			"2, 5,",
			"5, 5,",
			"0, 3, Số lượng phiên không hợp lệ.",
			"-1, 3, Số lượng phiên không hợp lệ.",
			"4, 3, Số lượng tạo phiên vượt quá tồn kho (3).",
			"1, 0, Số lượng tạo phiên vượt quá tồn kho (0).",
	})
	void validate_checksTypedAgainstStock(int typed, int stock, String expected) {
		String actual = AuctionQuantityRules.validate(typed, stock);
		if (expected == null || expected.isBlank()) {
			assertNull(actual);
		} else {
			assertEquals(expected, actual);
		}
	}
}
