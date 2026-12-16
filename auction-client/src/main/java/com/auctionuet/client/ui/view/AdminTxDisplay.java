package com.auctionuet.client.ui.view;

import com.auctionuet.protocol.dto.response.transaction.TransactionDTO;
import com.auctionuet.protocol.enums.TransactionType;

/** Format cột số tiền / phiên trên bảng kiểm toán admin. */
final class AdminTxDisplay {
	private AdminTxDisplay() {}
	static String typeText(TransactionType type) {
		if (type == null) {
			return "-";
		}
		return switch (type) {
			case DEPOSIT -> "Nạp tiền";
			case WITHDRAW -> "Rút tiền";
			case HOLD -> "Đặt cọc";
			case REFUND -> "Hoàn cọc";
			case PAYMENT -> "Thanh toán";
		};
	}

	static String amountText(TransactionDTO tx) {
		if (tx == null) {
			return "-";
		}
		String money = CurrencyFormatter.format(Math.abs(tx.getAmount()));
		return (isCredit(tx) ? "+" : "-") + money;
	}

	/** Chỉ hiện tên; không hiện UUID. */
	static String auctionText(TransactionDTO tx) {
		if (tx == null || !notBlank(tx.getAuctionTitle())) {
			return "-";
		}
		String title = tx.getAuctionTitle().trim();
		if (tx.getAuctionId() != null && title.equals(tx.getAuctionId())) {
			return "-";
		}
		return title;
	}

	static boolean isCredit(TransactionDTO tx) {
		TransactionType type = tx != null ? tx.getType() : null;
		if (type == null) {
			return true;
		}
		return switch (type) {
			case DEPOSIT, REFUND -> true;
			case WITHDRAW, HOLD -> false;
			case PAYMENT -> isSellerPayment(tx.getDescription());
		};
	}

	private static boolean isSellerPayment(String description) {
		return description != null && description.contains("bán vật phẩm");
	}

	private static boolean notBlank(String value) {
		return value != null && !value.isBlank();
	}
}
