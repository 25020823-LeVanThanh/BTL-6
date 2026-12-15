package com.auctionuet.client.ui.view;

import javafx.scene.layout.StackPane;

/** Bật/tắt overlay FXML trong MyItemsView. */
final class MyItemsOverlays {
    private MyItemsOverlays() {
    }

    static void show(StackPane overlay) {
        overlay.setVisible(true);
        overlay.setManaged(true);
        overlay.toFront();
    }

    static void hide(StackPane overlay) {
        overlay.setVisible(false);
        overlay.setManaged(false);
    }
}
