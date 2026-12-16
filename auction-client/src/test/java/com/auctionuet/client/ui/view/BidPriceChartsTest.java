package com.auctionuet.client.ui.view;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BidPriceChartsTest {

	@ParameterizedTest
	@CsvSource({
			"1000000, 1200000, 5000",
			"1000000, 50000000, 1225000",
			"0, 0, 5000",
			"100, 100, 5000"
	})
	void tickUnit_isMultipleOf5000Near40Intervals(double lower, double upper, double expected) {
		double tick = BidPriceCharts.tickUnit(lower, upper);
		assertEquals(expected, tick, 0.0);
		assertEquals(0, tick % BidPriceCharts.TICK_BASE, 0.0);
	}

	@ParameterizedTest
	@CsvSource({
			"1000000, 50000000",
			"1500000, 100500000"
	})
	void tickUnit_keepsAbout40Intervals(double lower, double upper) {
		double tick = BidPriceCharts.tickUnit(lower, upper);
		double intervals = (upper - lower) / tick;
		assertTrue(intervals <= 40.0001 && intervals >= 1);
		assertEquals(0, tick % BidPriceCharts.TICK_BASE, 0.0);
	}
}
