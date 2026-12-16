package com.auctionuet.client;

import com.auctionuet.client.ui.view.SceneManager;
import com.auctionuet.client.ui.view.ThemeManager;
import javafx.application.Application;
import javafx.stage.Stage;
import javafx.scene.text.Font;

import java.io.InputStream;
import java.io.IOException;

public class ClientApp extends Application {
    public static final String APP_NAME = "AuctionUET";

    @Override
    public void start(Stage stage) {
        loadApplicationFonts();
        stage.setTitle(APP_NAME);
        ThemeManager.getInstance().setTheme(ThemeManager.Theme.DARK);
        SceneManager.getInstance().init(stage);
        SceneManager.getInstance().switchScene("/fxml/MainView.fxml");
    }

    private void loadApplicationFonts() {
        String[] fontFiles = {
                "BeVietnamPro-Regular.ttf",
                "BeVietnamPro-Medium.ttf",
                "BeVietnamPro-SemiBold.ttf",
                "BeVietnamPro-Bold.ttf",
                "BeVietnamPro-Italic.ttf",
                "BeVietnamPro-BoldItalic.ttf"
        };

        int loadedCount = 0;

        for (String fontFile : fontFiles) {
            try (InputStream stream = ClientApp.class.getResourceAsStream("/fonts/" + fontFile)) {
                if (stream == null) {
                    System.err.println("Không tìm thấy font: " + fontFile);
                    continue;
                }

                Font font = Font.loadFont(stream, 14);

                if (font != null) {
                    loadedCount++;
                    System.out.println("Đã tải font: " + font.getName());
                    System.out.println("Font family: " + font.getFamily());

                } else {
                    System.err.println("Không thể tải font: " + fontFile);
                }

            } catch (IOException e) {
                System.err.println("Lỗi đọc file font: " + fontFile);
                e.printStackTrace();
            }
        }
        System.out.println("Đã tải " + loadedCount + "/" + fontFiles.length + " font.");
        System.out.println("Be Vietnam Pro available: " + Font.getFamilies().contains("Be Vietnam Pro"));
    }

    public static void main(String[] args) {
        launch(args);
    }
}