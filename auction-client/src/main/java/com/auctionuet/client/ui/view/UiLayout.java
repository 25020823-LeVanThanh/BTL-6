package com.auctionuet.client.ui.view;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Region;

/** Display-only helpers; do not change data, actions or currency formatting. */
final class UiLayout {
    private UiLayout() {}

    static void wrap(Label... labels) {
        for (Label label : labels) {
            label.setWrapText(true);
            label.setMinWidth(0);
            label.setMaxWidth(Double.MAX_VALUE);
            label.setMinHeight(Region.USE_PREF_SIZE);
        }
    }

    static void compactButton(Button button) {
        button.getStyleClass().add("card-action-button");
        button.setMinWidth(0);
        button.setWrapText(true);
        button.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
    }

    static int columns(double width, double gap, double minWidth, int maxColumns) {
        return Math.max(1, Math.min(maxColumns,
                (int) Math.floor((width + gap) / (minWidth + gap))));
    }

    static double cardWidth(double width, double gap, int columns) {
        return Math.max(1, Math.floor((width - gap * (columns - 1) - 2) / columns));
    }

    @SafeVarargs
    static <S> void tableTooltips(TableColumn<S, String>... columns) {
        for (TableColumn<S, String> column : columns) {
            column.setCellFactory(c -> new TableCell<S, String>() {
                @Override
                protected void updateItem(String value, boolean empty) {
                    super.updateItem(value, empty);
                    String text = empty ? null : value;
                    setText(text);
                    setTooltip(tooltip(text));
                }
            });
        }
    }

    static void listTooltips(ListView<String> list) {
        list.setCellFactory(v -> new ListCell<String>() {
            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                String text = empty ? null : value;
                setText(text);
                setTooltip(tooltip(text));
            }
        });
    }

    private static Tooltip tooltip(String value) {
        if (value == null || value.isBlank()) return null;
        Tooltip tooltip = new Tooltip(value);
        tooltip.setWrapText(true);
        tooltip.setMaxWidth(420);
        return tooltip;
    }
}
