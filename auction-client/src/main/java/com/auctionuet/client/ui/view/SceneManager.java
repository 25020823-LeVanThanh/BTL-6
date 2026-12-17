package com.auctionuet.client.ui.view;

import com.auctionuet.client.util.VietnameseInput;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Quản lý cửa sổ chính: nạp file FXML và thay nội dung Scene.
 * Dùng singleton vì cả ứng dụng chỉ có một Stage.
 * Khi đã có Scene, chỉ đổi root để giữ kích thước và trạng thái phóng to.
 */
public class SceneManager {
    private static SceneManager instance;
    private Stage primaryStage;

    private SceneManager() {}

    /** Tạo đúng một SceneManager cho cả ứng dụng. */
    public static SceneManager getInstance() {
        if (instance == null) {
            instance = new SceneManager();
        }
        return instance;
    }

    /** Launcher gọi một lần với Stage chính trước khi đổi màn hình. */
    public void init(Stage stage) {
        this.primaryStage = stage;
    }

    /** Root hiện tại của Scene (để gắn overlay thông báo). */
    public Parent currentRoot() {
        if (primaryStage == null || primaryStage.getScene() == null) {
            return null;
        }
        return primaryStage.getScene().getRoot();
    }

    public void switchScene(String fxmlPath) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(fxmlPath));

            if (primaryStage.getScene() == null) {
                // Nếu chưa có Scene nào (lần đầu), tạo mới
                Scene scene = new Scene(root);
                VietnameseInput.watch(scene);
                ThemeManager.getInstance().applyTheme(scene);
                primaryStage.setScene(scene);
            } else {
                // Nếu đã có Scene, chỉ cần thay đổi "ruột" (Root)
                // Việc này giúp giữ nguyên trạng thái cửa sổ (Maximized, Width, Height) mà không bị giật
                Scene scene = primaryStage.getScene();
                scene.setRoot(root);
                ThemeManager.getInstance().applyTheme(scene);
            }

            // --- Tự động Resize cửa sổ theo màn hình ---
            if (fxmlPath.contains("DashboardView")) {
                // Nếu vào Dashboard -> Phóng to toàn màn hình cho "đã"
                primaryStage.setMaximized(true);
            } else if (fxmlPath.contains("MainView")) {
                // Nếu quay về Đăng nhập -> Thu nhỏ lại cho đẹp
                primaryStage.setMaximized(false);
                primaryStage.setWidth(1000);
                primaryStage.setHeight(650);
                // Căn giữa lại màn hình sau khi thu nhỏ
                primaryStage.centerOnScreen();
            }

            primaryStage.show();

        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("Lỗi đéo tìm thấy file FXML: " + fxmlPath);
        }
    }
}