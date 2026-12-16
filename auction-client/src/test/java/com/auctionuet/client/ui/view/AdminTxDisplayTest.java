package com.auctionuet.client.ui.view;

import com.auctionuet.protocol.dto.response.transaction.TransactionDTO;
import com.auctionuet.protocol.enums.TransactionType;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminTxDisplayTest {

	@ParameterizedTest
	@CsvSource({
			"DEPOSIT, '', true",
			"REFUND, '', true",
			"WITHDRAW, '', false",
			"HOLD, '', false",
			"PAYMENT, 'tiền do bán vật phẩm \"A\"', true",
			"PAYMENT, 'tiền do mua vật phẩm \"A\"', false"
	})
	void isCredit_byTypeAndPaymentRole(TransactionType type, String description, boolean credit) {
		TransactionDTO tx = tx(type, 1000, "a1", "Title", description);
		assertEquals(credit, AdminTxDisplay.isCredit(tx));
		assertTrue(AdminTxDisplay.amountText(tx).startsWith(credit ? "+" : "-"));
	}

	@ParameterizedTest
	@CsvSource({
			"Tên phiên, a1, Tên phiên",
			"a1, a1, -",
			" , a1, -",
			" ,  , -"
	})
	void auctionText_neverShowsId(String title, String id, String expected) {
		TransactionDTO tx = tx(TransactionType.PAYMENT, 1, blankToNull(id), blankToNull(title), "x");
		assertEquals(expected, AdminTxDisplay.auctionText(tx));
	}

	private static TransactionDTO tx(
			TransactionType type, double amount, String auctionId, String title, String description) {
		TransactionDTO dto = new TransactionDTO();
		dto.setType(type);
		dto.setAmount(amount);
		dto.setAuctionId(auctionId);
		dto.setAuctionTitle(title);
		dto.setDescription(description);
		return dto;
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value;
	}
}
