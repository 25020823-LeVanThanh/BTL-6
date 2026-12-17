package com.auctionuet.protocol.util;

/**
 * Uy tín 1–5 sao theo số giao dịch hoàn tất (won + sold), cùng công thức Profile.
 */
public final class ReputationCalculator {
	private ReputationCalculator() {}

	/** 0–1 giao dịch = 1 sao; mỗi +2 giao dịch thêm 1 sao; tối đa 5. */
	public static int starsFromTransactions(int totalTransactions) {
		int safe = Math.max(0, totalTransactions);
		return Math.min(5, Math.max(1, (safe / 2) + 1));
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
