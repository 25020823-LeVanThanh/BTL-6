package com.auctionuet.client.ui.view;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

/** Vẽ pie chart + chú thích loại giao dịch trên UI admin. */
final class AdminTxTypeChart {
	private AdminTxTypeChart() {}

	static void render(PieChart pieChart, VBox legendBox, AdminTxTypeStats stats) {
		if (pieChart == null || legendBox == null) {
			return;
		}
		AdminTxTypeStats safe = stats != null ? stats : AdminTxTypeStats.from(null);
		fillPie(pieChart, safe);
		fillLegend(legendBox, safe);
	}

	private static void fillPie(PieChart pieChart, AdminTxTypeStats stats) {
		pieChart.setData(FXCollections.observableArrayList());
		pieChart.setLegendVisible(false);
		pieChart.setLabelsVisible(true);
		pieChart.setStartAngle(90);
		pieChart.setClockwise(true);
		for (AdminTxTypeStats.Slice slice : stats.slices()) {
			if (slice.count() <= 0) {
				continue;
			}
			String label = stats.percentOf(slice) + "%";
			PieChart.Data data = new PieChart.Data(label, slice.count());
			pieChart.getData().add(data);
			applySliceColor(data, slice.color());
		}
	}

	private static void applySliceColor(PieChart.Data data, Color color) {
		data.nodeProperty().addListener((obs, oldNode, node) -> {
			if (node != null) {
				node.setStyle("-fx-pie-color: " + toHex(color) + ";");
			}
		});
		if (data.getNode() != null) {
			data.getNode().setStyle("-fx-pie-color: " + toHex(color) + ";");
		}
	}

	private static void fillLegend(VBox legendBox, AdminTxTypeStats stats) {
		legendBox.getChildren().clear();
		legendBox.getChildren().add(headerRow());
		for (AdminTxTypeStats.Slice slice : stats.slices()) {
			legendBox.getChildren().add(dataRow(slice));
		}
		legendBox.getChildren().add(totalRow(stats.total()));
	}

	private static HBox headerRow() {
		HBox row = baseRow();
		row.getStyleClass().add("admin-tx-legend-header");
		row.getChildren().addAll(
				muted("Màu", 36),
				growMuted("Số lượng"),
				muted("Loại", 110)
		);

		return row;
	}

	private static HBox dataRow(AdminTxTypeStats.Slice slice) {
		HBox row = baseRow();
		Rectangle swatch = new Rectangle(14, 14, slice.color());
		swatch.setArcWidth(3);
		swatch.setArcHeight(3);
		Label count = primary(String.valueOf(slice.count()));
		HBox.setHgrow(count, Priority.ALWAYS);
		count.setMaxWidth(Double.MAX_VALUE);
		count.setAlignment(Pos.CENTER);
		row.getChildren().addAll(wrap(swatch, 36), count, primaryFixed(slice.label(), 110));
		return row;
	}

	private static HBox totalRow(int total) {
		HBox row = baseRow();
		row.getStyleClass().add("admin-tx-legend-total");
		row.getChildren().addAll(
				muted("", 36),
				growPrimary(String.valueOf(total)),
				primaryFixed("Tổng", 110)
		);

		return row;
	}

	private static HBox baseRow() {
		HBox row = new HBox(12);
		row.setAlignment(Pos.CENTER_LEFT);
		row.setPadding(new Insets(9, 4, 9, 4));

		row.getStyleClass().add("admin-tx-legend-row");

		return row;
	}

	private static Region wrap(Rectangle swatch, double width) {
		HBox box = new HBox(swatch);
		box.setAlignment(Pos.CENTER_LEFT);
		box.setPrefWidth(width);
		box.setMinWidth(width);
		return box;
	}

	private static Label muted(String text, double width) {
		Label label = new Label(text);
		label.getStyleClass().add("text-secondary");
		label.setPrefWidth(width);
		label.setMinWidth(width);
		return label;
	}

	private static Label growMuted(String text) {
		Label label = new Label(text);
		label.getStyleClass().add("text-secondary");
		label.setAlignment(Pos.CENTER);
		HBox.setHgrow(label, Priority.ALWAYS);
		label.setMaxWidth(Double.MAX_VALUE);
		return label;
	}

	private static Label primary(String text) {
		Label label = new Label(text);
		label.getStyleClass().add("text-primary");
		return label;
	}

	private static Label primaryFixed(String text, double width) {
		Label label = primary(text);
		label.setPrefWidth(width);
		label.setMinWidth(width);
		return label;
	}

	private static Label growPrimary(String text) {
		Label label = primary(text);
		label.setAlignment(Pos.CENTER);
		HBox.setHgrow(label, Priority.ALWAYS);
		label.setMaxWidth(Double.MAX_VALUE);
		return label;
	}

	private static String toHex(Color color) {
		return String.format("#%02X%02X%02X",
				(int) Math.round(color.getRed() * 255),
				(int) Math.round(color.getGreen() * 255),
				(int) Math.round(color.getBlue() * 255));
	}
}
