package com.auctionuet.protocol.util;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReputationCalculatorTest {

	@ParameterizedTest
	@CsvSource({
			"0, 1, ★☆☆☆☆",
			"1, 1, ★☆☆☆☆",
			"2, 2, ★★☆☆☆",
			"3, 2, ★★☆☆☆",
			"4, 3, ★★★☆☆",
			"8, 5, ★★★★★",
			"99, 5, ★★★★★",
			"-3, 1, ★☆☆☆☆"
	})
	void starsFromTransactionsAndFormat(int transactions, int expectedStars, String expectedFormat) {
		assertEquals(expectedStars, ReputationCalculator.starsFromTransactions(transactions));
		assertEquals(expectedFormat, ReputationCalculator.format(expectedStars));
	}
}
