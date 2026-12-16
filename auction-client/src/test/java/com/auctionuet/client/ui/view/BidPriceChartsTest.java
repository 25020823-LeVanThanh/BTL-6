package com.auctionuet.client.ui.view;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BidPriceChartsTest {

	@ParameterizedTest
	@CsvSource({
			"1000000, 1200000, 50000",
			"1000000, 50000000, 10000000",
			"0, 0, 5000",
			"100, 100, 5000"
	})
	void tickUnit_isNiceMultipleOf5000(double lower, double upper, double expected) {
		double tick = BidPriceCharts.tickUnit(lower, upper);
		assertEquals(expected, tick, 0.0);
		assertEquals(0, tick % BidPriceCharts.TICK_BASE, 0.0);
		assertTrue(isNiceStep(tick));
	}

	@ParameterizedTest
	@CsvSource({
			"1000000, 50000000",
			"1500000, 100500000"
	})
	void tickUnit_keepsAboutTargetIntervals(double lower, double upper) {
		double tick = BidPriceCharts.tickUnit(lower, upper);
		double intervals = (upper - lower) / tick;
		assertTrue(intervals <= BidPriceCharts.TARGET_INTERVALS + 0.0001);
		assertTrue(intervals >= 1);
		assertEquals(0, tick % BidPriceCharts.TICK_BASE, 0.0);
	}

	@Test
	void liveYBounds_emptyUsesFallbackPlusPadSnapped() {
		double[] y = BidPriceCharts.liveYBounds(List.of(), 0, 0, 1_000_000, 50_000);
		assertTrue(y[0] >= 0);
		assertTrue(y[0] <= 1_000_000);
		assertTrue(y[1] >= 1_000_000 + 150_000);
		assertEquals(0, y[0] % BidPriceCharts.TICK_BASE, 0.0);
	}

	@Test
	void liveYBounds_neverNegative() {
		List<Double> amounts = List.of(50_000d, 80_000d, 100_000d);
		double[] y = BidPriceCharts.liveYBounds(amounts, 0, 3, 0, 100_000);
		assertTrue(y[0] >= 0);
		assertTrue(y[1] > y[0]);
	}

	@Test
	void padY_clampsFloorAtZeroAndSnaps() {
		double[] y = BidPriceCharts.padY(100_000, 120_000, 100_000);
		assertEquals(0, y[0], 0.0);
		assertTrue(y[1] >= 120_000);
		assertEquals(0, y[0] % BidPriceCharts.TICK_BASE, 0.0);
		assertEquals(0, y[1] % BidPriceCharts.tickUnit(y[0], y[1]), 0.0);
	}

	@Test
	void snapYBounds_producesTickAlignedNonNegative() {
		double[] y = BidPriceCharts.snapYBounds(1_234_567, 9_876_543);
		assertTrue(y[0] >= 0);
		double tick = BidPriceCharts.tickUnit(y[0], y[1]);
		assertEquals(0, y[0] % tick, 0.0);
		assertEquals(0, y[1] % tick, 0.0);
	}

	@Test
	void niceStep_uses125Pattern() {
		assertEquals(5_000, BidPriceCharts.niceStep(1_000), 0.0);
		assertEquals(5_000_000, BidPriceCharts.niceStep(4_000_000), 0.0);
		assertEquals(10_000_000, BidPriceCharts.niceStep(6_000_000), 0.0);
	}

	private static boolean isNiceStep(double tick) {
		double normalized = tick;
		while (normalized >= 10) {
			normalized /= 10;
		}
		while (normalized < 1) {
			normalized *= 10;
		}
		return Math.abs(normalized - 1) < 1e-9
				|| Math.abs(normalized - 2) < 1e-9
				|| Math.abs(normalized - 5) < 1e-9;
	}
}
