package com.auctionuet.client.util;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.InputMethodEvent;
import javafx.scene.input.KeyEvent;

/** Gắn Telex vào ô chữ, trừ mật khẩu và ô link/email. */
public final class VietnameseInput {
    private static final String MARK = "vi-telex";

    private VietnameseInput() {
    }

    public static void watch(Scene scene) {
        scene.focusOwnerProperty().addListener((obs, previous, owner) -> {
            if (owner instanceof TextInputControl input) {
                attach(input);
            }
        });
    }

    public static void install(Parent root) {
        if (root == null) {
            return;
        }
        for (Node node : root.lookupAll(".text-field, .text-area")) {
            if (node instanceof TextInputControl input) {
                attach(input);
            }
        }
    }

    public static void attach(TextInputControl input) {
        if (input instanceof PasswordField || input.getProperties().containsKey(MARK) || skips(input)) {
            return;
        }
        input.getProperties().put(MARK, Boolean.TRUE);
        input.addEventFilter(KeyEvent.KEY_TYPED, event -> onKeyTyped(input, event));
        input.addEventFilter(InputMethodEvent.ANY, event -> {
            if (InputLanguage.vietnamese()) {
                event.consume();
            }
        });
    }

    private static void onKeyTyped(TextInputControl input, KeyEvent event) {
        if (!InputLanguage.vietnamese() || event.isShortcutDown() || event.isAltDown()) {
            return;
        }
        String typed = event.getCharacter();
        if (typed == null || typed.length() != 1 || Character.isISOControl(typed.charAt(0))) {
            return;
        }
        event.consume();
        replaceSelection(input, typed.charAt(0));
    }

    private static void replaceSelection(TextInputControl input, char key) {
        String text = input.getText() == null ? "" : input.getText();
        int start = Math.min(input.getAnchor(), input.getCaretPosition());
        int end = Math.max(input.getAnchor(), input.getCaretPosition());
        start = Math.max(0, Math.min(start, text.length()));
        end = Math.max(0, Math.min(end, text.length()));
        String next = Telex.type(text.substring(0, start), key);
        input.setText(next + text.substring(end));
        input.positionCaret(next.length());
    }

    private static boolean skips(TextInputControl input) {
        String prompt = input.getPromptText();
        if (prompt == null) {
            return false;
        }
        String value = prompt.toLowerCase();
        return value.contains("http") || value.contains("url") || value.contains("email") || value.contains("@");
    }
}
