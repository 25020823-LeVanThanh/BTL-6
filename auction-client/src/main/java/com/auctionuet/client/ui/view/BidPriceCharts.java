package com.auctionuet.client.ui.view;

import javafx.geometry.Side;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;

/**
 * Biểu đồ giá bid: ended = full [start..win]; live = cửa sổ N lượt gần nhất.
 * Trục Y: mốc đẹp (1/2/5×10ⁿ, ≥ 5.000), không âm.
 */
public final class BidPriceCharts {
	/** Số khoảng mong muốn trên trục Y (~8 mốc đẹp). */
	static final int TARGET_INTERVALS = 8;
	/** Mốc tiền tối thiểu chia hết cho 5.000 VND. */
	static final double TICK_BASE = 5_000d;
	/** Số lượt gần nhất hiện trên chart live. */
	public static final int LIVE_WINDOW = 25;
	private static final double LIVE_PAD_RATIO = 0.08;
	private static final double CHART_MIN_HEIGHT = 420;
	private static final double CHART_PREF_HEIGHT = 520;
	/** Dành thêm bề ngang cho trục Y để nhãn tiền không chèn nhau. */
	private static final double Y_AXIS_WIDTH = 165;
	private static final DecimalFormat AXIS_NUMBER_FORMAT =
			new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.US));

	private BidPriceCharts() {
	}

	public static void setup(LineChart<Number, Number> chart, XYChart.Series<Number, Number> series) {
		series.setName("Giá bid");
		chart.setAnimated(false);
		chart.setCreateSymbols(true);
		chart.setLegendVisible(false);
		chart.setHorizontalGridLinesVisible(true);
		chart.setVerticalGridLinesVisible(true);
		chart.setHorizontalZeroLineVisible(false);
		chart.setMinHeight(CHART_MIN_HEIGHT);
		chart.setPrefHeight(CHART_PREF_HEIGHT);
		chart.setMaxWidth(Double.MAX_VALUE);
		chart.getStyleClass().add("bid-price-chart");
		chart.getData().clear();
		chart.getData().add(series);
		configureAxes(chart);
	}

	/** Trục Y: [giá khởi điểm .. giá thắng], snap mốc đẹp, không âm. */
	public static void refreshBounds(
			LineChart<Number, Number> chart,
			XYChart.Series<Number, Number> series,
			double startingPrice,
			double winningPrice) {
		applyXBounds(chart, 0, seriesSize(series));
		double lower = Math.min(startingPrice, winningPrice);
		double upper = Math.max(startingPrice, winningPrice);
		applyYBounds(chart, snapYBounds(lower, upper));
	}

	/**
	 * Live: chỉ giữ N lượt cuối (X = chỉ số tuyệt đối), Y theo min/max cửa sổ + padding.
	 */
	public static void refreshLiveWindow(
			LineChart<Number, Number> chart,
			XYChart.Series<Number, Number> series,
			List<Double> chronologicalAmounts,
			double fallbackPrice,
			double bidIncrement) {
		List<Double> amounts = chronologicalAmounts != null ? chronologicalAmounts : List.of();
		fillLiveSeries(series, amounts, LIVE_WINDOW);
		int size = amounts.size();
		int from = Math.max(0, size - LIVE_WINDOW);
		applyXBounds(chart, from, size);
		applyYBounds(chart, liveYBounds(amounts, from, size, fallbackPrice, bidIncrement));
	}

	/**
	 * Bước Y đẹp: 1/2/5 × 10ⁿ, tối thiểu 5.000, khoảng ~TARGET_INTERVALS.
	 */
	static double tickUnit(double lower, double upper) {
		double range = Math.max(0, upper - lower);
		if (range <= 0) {
			return TICK_BASE;
		}
		return niceStep(range / TARGET_INTERVALS);
	}

	/** Cửa sổ [from, to); rỗng → quanh fallback; luôn ≥ 0 và snap đẹp. */
	static double[] liveYBounds(
			List<Double> amounts,
			int from,
			int to,
			double fallbackPrice,
			double bidIncrement) {
		if (amounts == null || from >= to) {
			double pad = Math.max(Math.max(0, bidIncrement) * 3, TICK_BASE);
			double base = Math.max(0, fallbackPrice);
			return snapYBounds(base, base + pad);
		}
		double min = amounts.get(from);
		double max = amounts.get(from);
		for (int i = from + 1; i < to; i++) {
			double v = amounts.get(i);
			if (v < min) {
				min = v;
			}
			if (v > max) {
				max = v;
			}
		}
		return padY(min, max, bidIncrement);
	}

	/** Pad quanh min/max, đáy ≥ 0, rồi snap về bội số tick. */
	static double[] padY(double min, double max, double bidIncrement) {
		double range = Math.max(0, max - min);
		double pad = Math.max(range * LIVE_PAD_RATIO, Math.max(Math.max(0, bidIncrement) * 2, TICK_BASE));
		double lower = Math.max(0, min - pad);
		double upper = Math.max(lower + TICK_BASE, max + pad);
		return snapYBounds(lower, upper);
	}

	/** Hạ/nâng biên về bội số tick; lower không âm. Trả [lower, upper]. */
	static double[] snapYBounds(double lower, double upper) {
		double lo = Math.max(0, lower);
		double hi = Math.max(lo + TICK_BASE, upper);
		double tick = tickUnit(lo, hi);
		lo = Math.floor(lo / tick) * tick;
		if (lo < 0) {
			lo = 0;
		}
		hi = Math.ceil(hi / tick) * tick;
		if (hi <= lo) {
			hi = lo + tick;
		}
		return new double[] { lo, hi };
	}

	/** Làm tròn bước thô về 1/2/5 × 10ⁿ, tối thiểu TICK_BASE. */
	static double niceStep(double raw) {
		double safe = Math.max(raw, TICK_BASE);
		double exp = Math.pow(10, Math.floor(Math.log10(safe)));
		double fraction = safe / exp;
		double nice = fraction <= 1 ? 1 : fraction <= 2 ? 2 : fraction <= 5 ? 5 : 10;
		return Math.max(TICK_BASE, nice * exp);
	}

	static void fillLiveSeries(
			XYChart.Series<Number, Number> series,
			List<Double> amounts,
			int window) {
		series.getData().clear();
		int size = amounts.size();
		int from = Math.max(0, size - Math.max(1, window));
		for (int i = from; i < size; i++) {
			series.getData().add(new XYChart.Data<>(i + 1, amounts.get(i)));
		}
	}

	private static void applyXBounds(LineChart<Number, Number> chart, int fromExclusiveLower, int pointCount) {
		NumberAxis xAxis = (NumberAxis) chart.getXAxis();
		int xMin = Math.max(0, fromExclusiveLower);
		int xMax = Math.max(xMin + 5, pointCount + 1);
		xAxis.setAutoRanging(false);
		xAxis.setLowerBound(xMin);
		xAxis.setUpperBound(xMax);
		xAxis.setTickUnit(Math.max(1, Math.ceil((xMax - xMin) / 10.0)));
		xAxis.setMinorTickCount(0);
		xAxis.setForceZeroInRange(xMin == 0);
	}

	private static void applyYBounds(LineChart<Number, Number> chart, double[] bounds) {
		NumberAxis yAxis = (NumberAxis) chart.getYAxis();
		double lower = bounds[0];
		double upper = bounds[1];
		double tick = tickUnit(lower, upper);
		yAxis.setAutoRanging(false);
		yAxis.setLowerBound(lower);
		yAxis.setUpperBound(upper);
		yAxis.setTickUnit(tick);
		yAxis.setMinorTickCount(0);
		yAxis.setForceZeroInRange(false);
	}

	private static int seriesSize(XYChart.Series<Number, Number> series) {
		return series.getData() != null ? series.getData().size() : 0;
	}

	private static void configureAxes(LineChart<Number, Number> chart) {
		NumberAxis xAxis = (NumberAxis) chart.getXAxis();
		NumberAxis yAxis = (NumberAxis) chart.getYAxis();
		xAxis.setLabel("Lượt đặt giá");
		yAxis.setLabel("Giá (VNĐ)");
		yAxis.setSide(Side.LEFT);
		yAxis.setMinWidth(Y_AXIS_WIDTH);
		yAxis.setPrefWidth(Y_AXIS_WIDTH);
		yAxis.setMaxWidth(Y_AXIS_WIDTH);
		yAxis.setTickLabelGap(10);
		yAxis.setTickLabelFormatter(new NumberAxis.DefaultFormatter(yAxis) {
			@Override
			public String toString(Number object) {
				return AXIS_NUMBER_FORMAT.format(object.doubleValue());
			}
		});
	}
}
