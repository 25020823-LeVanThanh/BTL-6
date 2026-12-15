package com.auctionuet.client.ui.util;

import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;

/** Spinner số lượng: cho gõ tay; min/max chỉ giới hạn mũi tên (qua ValueFactory). */
public final class QuantitySpinners {
    private QuantitySpinners() {
    }

    public static void setup(Spinner<Integer> spinner, int min, int max, int initial) {
        int safeMax = Math.max(min, max);
        int safeInitial = Math.min(Math.max(initial, min), safeMax);
        spinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(min, safeMax, safeInitial, 1));
        spinner.setEditable(true);
        spinner.getEditor().setText(String.valueOf(safeInitial));
    }

    /** Parse số trên ô gõ; lỗi → -1. Không kẹp min/max. */
    public static int parseEditor(Spinner<Integer> spinner) {
        try {
            return Integer.parseInt(spinner.getEditor().getText().trim());
        } catch (RuntimeException e) {
            return -1;
        }
    }

    public static int read(Spinner<Integer> spinner) {
        var factory = (SpinnerValueFactory.IntegerSpinnerValueFactory) spinner.getValueFactory();
        if (factory == null) {
            return 1;
        }
        int typed = parseEditor(spinner);
        int value = typed < factory.getMin()
                ? (spinner.getValue() != null ? spinner.getValue() : factory.getMin())
                : Math.min(Math.max(typed, factory.getMin()), factory.getMax());
        factory.setValue(value);
        spinner.getEditor().setText(String.valueOf(value));
        return value;
    }

    public static void setMax(Spinner<Integer> spinner, int max) {
        var factory = (SpinnerValueFactory.IntegerSpinnerValueFactory) spinner.getValueFactory();
        factory.setMax(Math.max(1, max));
        if (spinner.getValue() > factory.getMax()) {
            factory.setValue(factory.getMax());
        }
        spinner.getEditor().setText(String.valueOf(spinner.getValue()));
    }
}
