package com.auctionuet.protocol.util;

/** success / failure cho một user; total = success + failure. */
public record ReputationCounts(int success, int failure) {
	public int total() {
		return Math.max(0, success) + Math.max(0, failure);
	}

	public ReputationCounts plusSuccess() {
		return new ReputationCounts(success + 1, failure);
	}

	public ReputationCounts plusFailure() {
		return new ReputationCounts(success, failure + 1);
	}
}
