package com.auctionuet.client.ui.util;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;

import java.util.function.Consumer;

/**
 * Hộp xác nhận/prompt đè lên tab hiện tại (giống modal Vật phẩm), không mở cửa sổ riêng.
 */
public final class InAppConfirm {
    private static final String OVERLAY_MARK = "in-app-dynamic-overlay";
    private static final double CARD_MIN_WIDTH = 360;
    private static final double CARD_PREF_WIDTH = 380;
    private static final double CARD_MAX_WIDTH = 440;
    private static final double BODY_MAX_WIDTH = 360;

    private InAppConfirm() {
    }

    public static void show(Node anchor, String title, String message, Runnable onYes) {
        show(anchor, title, messageLabel(message), "Chắc chắn", "Không", onYes);
    }

    public static void show(Node anchor, String title, Node body, Runnable onYes) {
        show(anchor, title, body, "Chắc chắn", "Không", onYes);
    }

    public static void show(
            Node anchor,
            String title,
            Node body,
            String yesText,
            String noText,
            Runnable onYes) {
        show(anchor, title, body, yesText, noText, onYes, null);
    }

    public static void show(
            Node anchor,
            String title,
            Node body,
            String yesText,
            String noText,
            Runnable onYes,
            Runnable onNo) {
        Button yes = styledButton(yesText, "confirm-btn-yes", buttonMinWidth(yesText, 110));
        Button no = styledButton(noText, "confirm-btn-cancel", buttonMinWidth(noText, 100));
        HBox actions = actionRow(no, yes);
        VBox card = cardOf(titleLabel(title), ensureBodyWidth(body), actions);
        StackPane overlay = buildOverlay(card);
        Pane host = attach(anchor, overlay);

        yes.setOnAction(e -> {
            host.getChildren().remove(overlay);
            if (onYes != null) {
                onYes.run();
            }
        });
        no.setOnAction(e -> {
            host.getChildren().remove(overlay);
            if (onNo != null) {
                onNo.run();
            }
        });
    }

    /** Thông báo một nút (vd. hết hàng). */
    public static void notice(Node anchor, String heading, String message, String buttonText) {
        notice(anchor, heading, message, buttonText, null);
    }

    /** Thông báo một nút; bấm xong chạy onOk. Click nền không đóng nếu onOk != null (ép xác nhận). */
    public static void notice(
            Node anchor, String heading, String message, String buttonText, Runnable onOk) {
        Label head = new Label(heading);
        head.getStyleClass().add("confirm-notice-title");
        configureLabel(head);

        Label body = new Label(message);
        body.getStyleClass().add("confirm-notice-message");
        configureLabel(body);

        Button ok = styledButton(buttonText, "confirm-btn-danger", buttonMinWidth(buttonText, 120));
        HBox actions = new HBox(ok);
        actions.setAlignment(Pos.CENTER);
        actions.setMaxHeight(Double.NEGATIVE_INFINITY);

        VBox card = cardOf(head, body, actions);
        boolean forced = onOk != null;
        StackPane overlay = forced ? buildForcedOverlay(card) : buildOverlay(card);
        Pane host = attach(anchor, overlay);
        ok.setOnAction(e -> {
            host.getChildren().remove(overlay);
            if (onOk != null) {
                onOk.run();
            }
        });
    }

    public static void prompt(Node anchor, String title, String hint, Consumer<String> onSubmit) {
        prompt(anchor, title, hint, "", onSubmit);
    }

    public static void prompt(Node anchor, String title, String hint, String initial, Consumer<String> onSubmit) {
        Label hintLabel = messageLabel(hint != null ? hint : "");
        TextField input = new TextField(initial != null ? initial : "");
        input.setPromptText("Nhập nội dung...");
        input.getStyleClass().add("text-field");
        input.setMinWidth(280);
        input.setPrefWidth(320);
        input.setMaxWidth(BODY_MAX_WIDTH);

        VBox body = new VBox(10, hintLabel, input);
        body.setAlignment(Pos.CENTER);
        body.setMinWidth(BODY_MAX_WIDTH);
        body.setMaxWidth(BODY_MAX_WIDTH);

        Button yes = styledButton("Xác nhận", "confirm-btn-yes", 110);
        Button no = styledButton("Hủy", "confirm-btn-cancel", 100);
        HBox actions = actionRow(no, yes);
        VBox card = cardOf(titleLabel(title), body, actions);
        StackPane overlay = buildOverlay(card);
        Pane host = attach(anchor, overlay);

        yes.setOnAction(e -> {
            String value = input.getText() == null ? "" : input.getText().trim();
            host.getChildren().remove(overlay);
            if (onSubmit != null) {
                onSubmit.accept(value);
            }
        });
        no.setOnAction(e -> host.getChildren().remove(overlay));
        input.requestFocus();
    }

    /** Nhập số lượng: trái Hủy đỏ, phải Tiếp tục vàng. */
    public static void promptQuantity(
            Node anchor,
            String title,
            String hint,
            int defaultValue,
            Consumer<Integer> onSubmit) {
        Label hintLabel = messageLabel(hint != null ? hint : "");
        TextField input = new TextField(String.valueOf(Math.max(1, defaultValue)));
        input.setPromptText("Số lượng");
        input.getStyleClass().add("text-field");
        input.setMinWidth(280);
        input.setPrefWidth(320);
        input.setMaxWidth(BODY_MAX_WIDTH);

        Label error = new Label();
        error.getStyleClass().add("error-label");
        error.setWrapText(true);
        error.setMaxWidth(BODY_MAX_WIDTH);
        error.setVisible(false);
        error.setManaged(false);

        VBox body = new VBox(10, hintLabel, input, error);
        body.setAlignment(Pos.CENTER);
        body.setMinWidth(BODY_MAX_WIDTH);
        body.setMaxWidth(BODY_MAX_WIDTH);

        Button continueBtn = styledButton("Tiếp tục", "confirm-btn-gold", 110);
        Button cancelBtn = styledButton("Hủy", "confirm-btn-danger", 100);
        HBox actions = actionRow(cancelBtn, continueBtn);
        VBox card = cardOf(titleLabel(title), body, actions);
        StackPane overlay = buildOverlay(card);
        Pane host = attach(anchor, overlay);

        continueBtn.setOnAction(e -> {
            try {
                int value = Integer.parseInt(input.getText() == null ? "" : input.getText().trim());
                if (value < 1) {
                    throw new NumberFormatException();
                }
                host.getChildren().remove(overlay);
                if (onSubmit != null) {
                    onSubmit.accept(value);
                }
            } catch (NumberFormatException ex) {
                error.setText("Vui lòng nhập số nguyên lớn hơn 0.");
                error.setVisible(true);
                error.setManaged(true);
            }
        });
        cancelBtn.setOnAction(e -> host.getChildren().remove(overlay));
        input.requestFocus();
    }

    private static Pane attach(Node anchor, StackPane overlay) {
        Pane host = resolveHost(anchor);
        clearExisting(host);
        host.getChildren().add(overlay);
        if (host instanceof StackPane) {
            StackPane.setAlignment(overlay, Pos.CENTER);
        }
        overlay.prefWidthProperty().bind(host.widthProperty());
        overlay.prefHeightProperty().bind(host.heightProperty());
        overlay.toFront();
        return host;
    }

    private static StackPane buildOverlay(VBox card) {
        StackPane overlay = baseOverlay(card);
        overlay.setOnMouseClicked(e -> {
            if (e.getTarget() == overlay) {
                Pane parent = (Pane) overlay.getParent();
                if (parent != null) {
                    parent.getChildren().remove(overlay);
                }
            }
        });
        return overlay;
    }

    /** Overlay không đóng khi click nền — phải bấm nút. */
    private static StackPane buildForcedOverlay(VBox card) {
        return baseOverlay(card);
    }

    private static StackPane baseOverlay(VBox card) {
        StackPane overlay = new StackPane(card);
        overlay.getStyleClass().addAll("confirm-overlay", OVERLAY_MARK);
        overlay.setMinSize(0, 0);
        overlay.setPrefSize(Double.MAX_VALUE, Double.MAX_VALUE);
        overlay.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        overlay.setAlignment(Pos.CENTER);
        StackPane.setAlignment(card, Pos.CENTER);
        overlay.setPickOnBounds(true);
        return overlay;
    }

    private static VBox cardOf(Node... nodes) {
        VBox card = new VBox(14);
        card.getChildren().addAll(nodes);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(20, 28, 20, 28));
        card.setMinWidth(CARD_MIN_WIDTH);
        card.setPrefWidth(CARD_PREF_WIDTH);
        card.setMaxWidth(CARD_MAX_WIDTH);
        card.setMinHeight(Region.USE_PREF_SIZE);
        card.setMaxHeight(Double.NEGATIVE_INFINITY);
        card.getStyleClass().add("confirm-card");
        return card;
    }

    private static Label titleLabel(String title) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("confirm-title");
        configureLabel(titleLabel);
        return titleLabel;
    }

    private static Label messageLabel(String message) {
        Label body = new Label(message != null ? message : "");
        body.getStyleClass().add("confirm-message");
        configureLabel(body);
        return body;
    }

    private static void configureLabel(Label label) {
        label.setWrapText(true);
        label.setMaxWidth(BODY_MAX_WIDTH);
        label.setMinWidth(0);
        label.setAlignment(Pos.CENTER);
        label.setTextAlignment(TextAlignment.CENTER);
    }

    private static Node ensureBodyWidth(Node body) {
        if (body instanceof Region region) {
            if (region.getMinWidth() <= 0) {
                region.setMinWidth(BODY_MAX_WIDTH);
            }
            region.setMaxWidth(BODY_MAX_WIDTH);
        }
        return body;
    }

    private static HBox actionRow(Button left, Button right) {
        HBox actions = new HBox(12, left, right);
        actions.setAlignment(Pos.CENTER);
        actions.setMaxHeight(Double.NEGATIVE_INFINITY);
        return actions;
    }

    private static Button styledButton(String text, String styleClass, double minWidth) {
        Button button = new Button(text);
        button.getStyleClass().add(styleClass);
        button.setMinWidth(minWidth);
        button.setMaxHeight(Double.NEGATIVE_INFINITY);
        button.setWrapText(false);
        return button;
    }

    private static double buttonMinWidth(String text, double fallback) {
        if (text == null || text.isBlank()) {
            return fallback;
        }
        return Math.max(fallback, 12 + text.length() * 8);
    }

    private static void clearExisting(Pane host) {
        host.getChildren().removeIf(n -> n.getStyleClass().contains(OVERLAY_MARK));
    }

    /** Ưu tiên vùng nội dung Dashboard; tránh gắn nhầm StackPane nhỏ trong trang con. */
    private static Pane resolveHost(Node anchor) {
        if (anchor != null && anchor.getScene() != null) {
            Node found = anchor.getScene().lookup(".dashboard-content-area");
            if (found instanceof Pane pane) {
                return pane;
            }
        }

        StackPane contentArea = null;
        StackPane outermost = null;
        Parent current = anchor instanceof Parent ? (Parent) anchor : anchor.getParent();
        while (current != null) {
            if (current instanceof StackPane stackPane) {
                outermost = stackPane;
                if (stackPane.getStyleClass().contains("dashboard-content-area")) {
                    contentArea = stackPane;
                }
            }
            current = current.getParent();
        }
        if (contentArea != null) {
            return contentArea;
        }
        if (outermost != null) {
            return outermost;
        }
        if (anchor.getScene() != null && anchor.getScene().getRoot() instanceof Pane pane) {
            return pane;
        }
        throw new IllegalStateException("Không tìm thấy vùng gắn overlay xác nhận");
    }
}
