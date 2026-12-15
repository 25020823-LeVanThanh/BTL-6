package com.auctionuet.client.ui.util;

import javafx.animation.PauseTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.util.Duration;

/**
 * Banner gia hạn anti-sniping: thanh nhỏ bên phải nút Quay lại, chữ đỏ nền vàng, 5 giây.
 */
public final class AntiSnipingBanner {
    private static final String MARK = "anti-sniping-banner";
    private static final double BAR_HEIGHT = 42;
    private static final Duration VISIBLE_FOR = Duration.seconds(5);

    private AntiSnipingBanner() {
    }

    /** Gắn vào slot cạnh nút Quay lại (HBox phía trên). */
    public static void show(Pane slot, String message) {
        if (slot == null || message == null || message.isBlank()) {
            return;
        }
        clearExisting(slot);
        HBox bar = buildBar(message);
        slot.getChildren().add(bar);
        HBox.setHgrow(bar, Priority.ALWAYS);
        scheduleHide(slot, bar);
    }

    private static HBox buildBar(String message) {
        Label label = new Label(message);
        label.getStyleClass().add("anti-sniping-banner-label");
        label.setWrapText(true);
        label.setMaxWidth(Double.MAX_VALUE);

        HBox bar = new HBox(label);
        bar.getStyleClass().addAll("anti-sniping-banner", MARK);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setMinHeight(BAR_HEIGHT);
        bar.setMaxHeight(56);
        bar.setMaxWidth(Double.MAX_VALUE);
        bar.setPadding(new Insets(4, 12, 4, 12));
        HBox.setHgrow(label, Priority.ALWAYS);
        return bar;
    }

    private static void scheduleHide(Pane slot, HBox bar) {
        PauseTransition hide = new PauseTransition(VISIBLE_FOR);
        hide.setOnFinished(e -> slot.getChildren().remove(bar));
        hide.play();
    }

    private static void clearExisting(Pane slot) {
        slot.getChildren().removeIf(n -> n.getStyleClass().contains(MARK));
    }
}
