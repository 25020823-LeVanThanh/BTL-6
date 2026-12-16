package com.auctionuet.client.ui.view;

import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;

/** Biểu đồ giá bid (chỉ dùng khi phiên đã kết thúc): đáy = giá khởi điểm, đỉnh = giá thắng. */
public final class BidPriceCharts {
    /** Số khoảng mong muốn giữa đáy và đỉnh (~40). */
    static final int TARGET_INTERVALS = 40;
    /** Mốc trục Y phải chia hết cho 5.000 VND. */
    static final double TICK_BASE = 5_000d;
    private static final double CHART_MIN_HEIGHT = 420;
    private static final double CHART_PREF_HEIGHT = 520;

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

    /** Trục Y: [giá khởi điểm .. giá thắng], ~40 khoảng, bước chia hết cho 5000. */
    public static void refreshBounds(
            LineChart<Number, Number> chart,
            XYChart.Series<Number, Number> series,
            double startingPrice,
            double winningPrice) {
        NumberAxis xAxis = (NumberAxis) chart.getXAxis();
        NumberAxis yAxis = (NumberAxis) chart.getYAxis();

        int points = series.getData() != null ? series.getData().size() : 0;
        int xMax = Math.max(5, points + 1);
        xAxis.setAutoRanging(false);
        xAxis.setLowerBound(0);
        xAxis.setUpperBound(xMax);
        xAxis.setTickUnit(Math.max(1, Math.ceil(xMax / 10.0)));
        xAxis.setMinorTickCount(0);
        xAxis.setForceZeroInRange(true);

        double lower = Math.min(startingPrice, winningPrice);
        double upper = Math.max(startingPrice, winningPrice);
        if (upper <= lower) {
            upper = lower + TICK_BASE;
        }
        double tick = tickUnit(lower, upper);
        yAxis.setAutoRanging(false);
        yAxis.setLowerBound(lower);
        yAxis.setUpperBound(upper);
        yAxis.setTickUnit(tick);
        yAxis.setMinorTickCount(0);
        yAxis.setForceZeroInRange(false);
    }

    /** Bước Y ≈ range/40, làm tròn lên bội số của 5.000. */
    static double tickUnit(double lower, double upper) {
        double range = Math.max(0, upper - lower);
        if (range <= 0) {
            return TICK_BASE;
        }
        double raw = range / TARGET_INTERVALS;
        return Math.max(TICK_BASE, Math.ceil(raw / TICK_BASE) * TICK_BASE);
    }

    private static void configureAxes(LineChart<Number, Number> chart) {
        NumberAxis xAxis = (NumberAxis) chart.getXAxis();
        NumberAxis yAxis = (NumberAxis) chart.getYAxis();
        xAxis.setLabel("Lượt đặt giá");
        yAxis.setLabel("Giá (VNĐ)");
        yAxis.setTickLabelFormatter(new NumberAxis.DefaultFormatter(yAxis) {
            @Override
            public String toString(Number object) {
                return CurrencyFormatter.format(object.doubleValue());
            }
        });
    }
}
