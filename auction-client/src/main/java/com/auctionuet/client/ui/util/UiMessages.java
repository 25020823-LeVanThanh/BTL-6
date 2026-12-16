package com.auctionuet.client.ui.util;

import javafx.scene.control.Label;

public final class UiMessages {
    private UiMessages() {}
    public static void error(Label label, String message) {
        show(label, message, "ui-message-error");
    }
    public static void success(Label label, String message) {
        show(label, message, "ui-message-success");
    }
    public static void info(Label label, String message) {
        show(label, message, "ui-message-info");
    }
    public static void normal(Label label, String message) {
        show(label, message, null);
    }
    private static void show(Label label, String message, String styleClass) {
        label.getStyleClass().removeAll(
                "ui-message-error",
                "ui-message-success",
                "ui-message-info"
        );
        if (styleClass != null) {
            label.getStyleClass().add(styleClass);
        }
        label.setWrapText(true);
        label.setText(message);
    }
}