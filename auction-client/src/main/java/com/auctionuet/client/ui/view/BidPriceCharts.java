package com.auctionuet.client.ui.view;

import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;

/** Biểu đồ giá bid: Y mốc 2,5 triệu đến 200 triệu; X lượt 1..50. */
public final class BidPriceCharts {
    private static final double PRICE_TICK = 2_500_000d;
    private static final double PRICE_MAX = 200_000_000d;
    private static final int ROUND_MAX = 50;
    private static final double CHART_MIN_HEIGHT = 840;
    private static final double CHART_PREF_HEIGHT = 960;

    private BidPriceCharts() {
    }

    public static void setup(LineChart<Number, Number> chart, XYChart.Series<Number, Number> series) {
        series.setName("Giá bid");
        chart.setAnimated(false);
        chart.setCreateSymbols(true);
        chart.setLegendVisible(false);
        chart.setHorizontalGridLinesVisible(true);
        chart.setVerticalGridLinesVisible(true);
        chart.setHorizontalZeroLineVisible(true);
        chart.setMinHeight(CHART_MIN_HEIGHT);
        chart.setPrefHeight(CHART_PREF_HEIGHT);
        chart.setMaxWidth(Double.MAX_VALUE);
        chart.getStyleClass().add("bid-price-chart");
        chart.getData().clear();
        chart.getData().add(series);
        configureAxes(chart);
        refreshBounds(chart, series);
    }

    public static void refreshBounds(LineChart<Number, Number> chart, XYChart.Series<Number, Number> series) {
        NumberAxis xAxis = (NumberAxis) chart.getXAxis();
        NumberAxis yAxis = (NumberAxis) chart.getYAxis();

        xAxis.setAutoRanging(false);
        xAxis.setLowerBound(0);
        xAxis.setUpperBound(ROUND_MAX);
        xAxis.setTickUnit(1);
        xAxis.setMinorTickCount(0);
        xAxis.setTickMarkVisible(true);
        xAxis.setTickLength(8);
        xAxis.setForceZeroInRange(true);

        yAxis.setAutoRanging(false);
        yAxis.setLowerBound(0);
        yAxis.setUpperBound(PRICE_MAX);
        yAxis.setTickUnit(PRICE_TICK);
        yAxis.setMinorTickCount(0);
        yAxis.setTickMarkVisible(true);
        yAxis.setTickLength(10);
        yAxis.setForceZeroInRange(true);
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
