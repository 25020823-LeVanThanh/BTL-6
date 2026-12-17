package com.auctionuet.protocol.util;

/**
 * Uy tín 1–5 sao theo tỉ lệ thành công.
 * Bidder: thanh toán / (thanh toán + chưa thanh toán).
 * Seller: đã giao (bidder xác nhận) / (đã giao + chờ xác nhận).
 */
public final class ReputationCalculator {
	private ReputationCalculator() {}

	/** total &lt;= 0 → 1 sao; còn lại map tỉ lệ success/total → 1–5. */
	public static int starsFromRatio(int success, int total) {
		if (total <= 0) {
			return 1;
		}
		double ratio = (double) Math.max(0, success) / total;
		return Math.min(5, Math.max(1, (int) Math.round(ratio * 4) + 1));
	}

	/** Tương thích caller cũ: map số giao dịch → sao. */
	public static int starsFromTransactions(int totalTransactions) {
		int safe = Math.max(0, totalTransactions);
		return Math.min(5, Math.max(1, (safe / 2) + 1));
	}

	public static int starsFromCounts(ReputationCounts counts) {
		if (counts == null) {
			return 1;
		}
		return starsFromRatio(counts.success(), counts.total());
	}

	/** Chuỗi ★ đầy + ☆ trống, luôn đủ 5 ký tự. */
	public static String format(int stars) {
		int filled = clampStars(stars);
		return "★".repeat(filled) + "☆".repeat(5 - filled);
	}

	private static int clampStars(int stars) {
		return Math.min(5, Math.max(1, stars));
	}
}
