package com.auctionuet.protocol.util;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReputationCalculatorTest {

	@ParameterizedTest
	@CsvSource({
			"0, 0, 1, ★☆☆☆☆",
			"0, 1, 1, ★☆☆☆☆",
			"1, 1, 5, ★★★★★",
			"1, 2, 3, ★★★☆☆",
			"3, 4, 4, ★★★★☆",
			"4, 5, 4, ★★★★☆",
			"2, 5, 3, ★★★☆☆"
	})
	void starsFromRatioAndFormat(int success, int total, int expectedStars, String expectedFormat) {
		assertEquals(expectedStars, ReputationCalculator.starsFromRatio(success, total));
		assertEquals(expectedFormat, ReputationCalculator.format(expectedStars));
	}
}
