package com.auctionuet.protocol.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TransactionDescriptionsTest {

	@ParameterizedTest
	@CsvSource({
			"PAYMENT, true, iPhone, 'Tiền do bán vật phẩm \"iPhone\"'",
			"PAYMENT, false, iPhone, 'Tiền do mua vật phẩm \"iPhone\"'",
			"PAYMENT, false, , 'Tiền do mua vật phẩm \"Không rõ\"'",
			"DEPOSIT, false, , Nạp tiền vào ví",
			"WITHDRAW, false, , Rút tiền từ ví",
			"HOLD, false, Laptop, Đặt cọc phiên Laptop",
			"REFUND, false, Laptop, Hoàn cọc phiên Laptop"
	})
	void describe_paymentAndOthers(String type, boolean seller, String product, String expected) {
		assertEquals(expected, TransactionDescriptions.describe(type, "a1", blankToNull(product), seller));
	}

	@ParameterizedTest
	@CsvSource({
			"Phiên A, Laptop, Phiên A",
			" , Laptop, Laptop"
	})
	void auctionTitle_prefersTitleThenProduct(String title, String product, String expected) {
		assertEquals(expected, TransactionDescriptions.auctionTitle(blankToNull(title), blankToNull(product)));
	}

	@Test
	void auctionTitle_nullWhenNoName() {
		assertNull(TransactionDescriptions.auctionTitle(null, null));
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value;
	}
}
