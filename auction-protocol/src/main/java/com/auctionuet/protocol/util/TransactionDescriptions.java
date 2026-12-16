package com.auctionuet.protocol.util;

import com.auctionuet.protocol.enums.TransactionType;

/** Mô tả / tên phiên cho dòng tiền ví — dùng chung server + client. */
public final class TransactionDescriptions {
	private TransactionDescriptions() {}

	public static String describe(
			TransactionType type,
			String auctionId,
			String productName,
			boolean userIsSeller) {
		return type == null ? "" : describe(type.name(), auctionId, productName, userIsSeller);
	}

	public static String describe(
			String type,
			String auctionId,
			String productName,
			boolean userIsSeller) {
		if (type == null || type.isBlank()) {
			return "";
		}
		String item = quotedName(productName);
		return switch (type.trim().toUpperCase()) {
			case "DEPOSIT" -> "Nạp tiền vào ví";
			case "WITHDRAW" -> "Rút tiền từ ví";
			case "HOLD" -> "Đặt cọc phiên " + displayName(productName, auctionId);
			case "REFUND" -> "Hoàn cọc phiên " + displayName(productName, auctionId);
			case "PAYMENT" -> paymentText(userIsSeller, item);
			default -> type;
		};
	}

	/** Tên phiên: title → tên SP; không trả UUID. */
	public static String auctionTitle(String auctionTitle, String productName) {
		if (notBlank(auctionTitle)) {
			return auctionTitle.trim();
		}
		if (notBlank(productName)) {
			return productName.trim();
		}
		return null;
	}

	private static String paymentText(boolean userIsSeller, String item) {
		return userIsSeller
				? "tiền do bán vật phẩm " + item
				: "tiền do mua vật phẩm " + item;
	}

	private static String displayName(String productName, String auctionId) {
		if (notBlank(productName)) {
			return productName.trim();
		}
		return notBlank(auctionId) ? auctionId : "";
	}

	private static String quotedName(String productName) {
		String name = notBlank(productName) ? productName.trim() : "không rõ";
		return "\"" + name + "\"";
	}

	private static boolean notBlank(String value) {
		return value != null && !value.isBlank();
	}
}
