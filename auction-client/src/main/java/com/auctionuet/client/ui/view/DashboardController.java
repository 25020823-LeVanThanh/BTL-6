package com.auctionuet.client.ui.view;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import com.auctionuet.client.model.ClientSession;
import com.auctionuet.client.ui.util.InAppConfirm;
import com.auctionuet.client.util.UserDisplayNames;
import com.auctionuet.protocol.dto.response.user.UserDTO;

import java.util.function.Consumer;

/**
 * Khung sau khi đăng nhập: sidebar bên trái và vùng nội dung bên phải.
 * Nút menu được ẩn theo vai trò. Mỗi lần đổi trang, màn hình cũ được cleanup
 * nếu controller đó đăng ký push hoặc timer.
 */
public class DashboardController {
    @FXML private Label userNameLabel;
    @FXML private Label userRoleLabel;
    @FXML private StackPane contentArea;

    // Các nút trên Sidebar
    @FXML private Button btnHome, btnMyItems, btnCreateAuction, btnAuctionList, btnPayments, btnProfile, btnLogout, btnWallet;
    @FXML private Button btnAdminUsers, btnAdminItems, btnAdminFinancial, btnAdminSystemMonitor;
    @FXML private Button btnToggleTheme;
    /** Controller đang hiện ở giữa, để gọi cleanup khi rời trang. */
    private DashboardContentLifecycle activeContentLifecycle;
    private final Consumer<UserDTO> userChangeListener = user ->
            Platform.runLater(() -> renderUserHeader(user));

    @FXML
    public void initialize() {
        UiLayout.wrap(userNameLabel);
        userNameLabel.setMaxWidth(240);
        userNameLabel.setTextAlignment(javafx.scene.text.TextAlignment.RIGHT);
        userNameLabel.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);
        ClientSession.getInstance().addUserChangeListener(userChangeListener);
        renderUserHeader(ClientSession.getInstance().getCurrentUser());

        // 2. Phân quyền: Ẩn các nút dựa trên Role (Test D.1, D.2)
        setupPermissions();

        // 3. Tài khoản dùng mật khẩu mặc định phải đổi mật khẩu trước.
        loadView(ClientSession.getInstance().isMustChangePassword()
                ? "/fxml/ProfileView.fxml"
                : "/fxml/HomeView.fxml");

        // 4. Gắn sự kiện cho các nút (Bấm vào đâu thì sáng nút đó)
        btnHome.setOnAction(e -> {
            loadView("/fxml/HomeView.fxml");
            setActiveButton(btnHome);
        });

        btnMyItems.setOnAction(e -> {
            loadView("/fxml/MyItemsView.fxml");
            setActiveButton(btnMyItems);
        });

        btnCreateAuction.setOnAction(e -> {
            loadView("/fxml/CreateAuctionView.fxml");
            setActiveButton(btnCreateAuction);
        });

        btnAuctionList.setOnAction(e -> {
            loadView("/fxml/AuctionListView.fxml");
            setActiveButton(btnAuctionList);
        });

        if (btnPayments != null) {
            btnPayments.setOnAction(e -> {
                loadView("/fxml/PaymentView.fxml");
                setActiveButton(btnPayments);
            });
        }

        if (btnWallet != null) {
            btnWallet.setOnAction(e -> {
                loadView("/fxml/WalletView.fxml");
                setActiveButton(btnWallet);
            });
        }

        if (btnAdminUsers != null) {
            btnAdminUsers.setOnAction(e -> {
                loadView("/fxml/AdminUsersView.fxml");
                setActiveButton(btnAdminUsers);
            });
        }
        if (btnAdminItems != null) {
            btnAdminItems.setOnAction(e -> {
                loadView("/fxml/AdminItemsView.fxml");
                setActiveButton(btnAdminItems);
            });
        }
        if (btnAdminFinancial != null) {
            btnAdminFinancial.setOnAction(e -> {
                loadView("/fxml/AdminFinancialView.fxml");
                setActiveButton(btnAdminFinancial);
            });
        }
        if (btnAdminSystemMonitor != null) {
            btnAdminSystemMonitor.setOnAction(e -> {
                loadView("/fxml/AdminSystemMonitorView.fxml");
                setActiveButton(btnAdminSystemMonitor);
            });
        }

        btnProfile.setOnAction(e -> {
            loadView("/fxml/ProfileView.fxml");
            setActiveButton(btnProfile);
        });

        btnLogout.setOnAction(e -> confirmLogout());

        setActiveButton(ClientSession.getInstance().isMustChangePassword() ? btnProfile : btnHome);

        // 5. Cập nhật icon nút toggle theme theo trạng thái hiện tại
        if (btnToggleTheme != null) {
            btnToggleTheme.setText(ThemeManager.getInstance().isDarkMode() ? "T" : "S");
        }
    }

    /** Hiện vai trò và họ tên của người dùng trên Header. */
    private void renderUserHeader(UserDTO currentUser) {
        if (currentUser != null) {
            String roleName = currentUser.getRole() != null
                    ? currentUser.getRole().name()
                    : "UNKNOWN";

            userRoleLabel.setText(roleName);
            String displayName = currentUser.getUsername();
            if (displayName == null || displayName.isBlank()) {
                displayName = UserDisplayNames.of(currentUser);
            }
            userNameLabel.setText(displayName);
        } else {
            userRoleLabel.setText("GUEST");
            userNameLabel.setText("Chưa đăng nhập");
        }
    }

    /**
     * Ẩn menu theo vai trò.
     * Seller mới thấy tạo phiên; bidder mới thấy thanh toán; admin thấy menu quản trị
     * và không thấy "vật phẩm của tôi" hay ví cá nhân.
     * Đang buộc đổi mật khẩu thì chỉ còn trang hồ sơ.
     */
    private void setupPermissions() {
        // Sử dụng hàm isSeller() siêu tiện lợi trong ClientSession
        boolean isSeller = ClientSession.getInstance().isSeller();
        boolean isBidder = ClientSession.getInstance().isBidder();
        boolean isAdmin = ClientSession.getInstance().isAdmin();

        // Mật khẩu mặc định: chỉ cho vào trang hồ sơ cho đến khi đổi xong.
        if (ClientSession.getInstance().isMustChangePassword()) {
            hideButton(btnHome);
            hideButton(btnMyItems);
            hideButton(btnCreateAuction);
            hideButton(btnAuctionList);
            hideButton(btnPayments);
            hideButton(btnWallet);
            hideButton(btnAdminUsers);
            hideButton(btnAdminItems);
            hideButton(btnAdminFinancial);
            hideButton(btnAdminSystemMonitor);
            return;
        }

        if (!isSeller) {
            // Nếu KHÔNG phải Seller (tức là BIDDER hoặc GUEST) -> Ẩn các nút tạo hàng
            hideButton(btnCreateAuction);
        }
        if (!isBidder) {
            hideButton(btnPayments);
        }
        if (!isAdmin) {
            hideButton(btnAdminUsers);
            hideButton(btnAdminItems);
            hideButton(btnAdminFinancial);
            hideButton(btnAdminSystemMonitor);
        } else {
            hideButton(btnMyItems);
            hideButton(btnWallet);
        }
        // Nếu là Seller -> Các nút vẫn hiển thị bình thường (do FXML mặc định là visible)
    }

    /** Ẩn nút khỏi sidebar và bỏ luôn chỗ trống của nó. */
    private void hideButton(Button btn) {
        if (btn != null) {
            btn.setVisible(false);
            btn.setManaged(false);
        }
    }

    /** Nạp FXML vào vùng giữa. Controller có cleanup thì giữ lại để gọi khi đổi trang. */
    private void loadView(String fxmlPath) {
        cleanupActiveContent();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent root = loader.load();
            Object controller = loader.getController();
            activeContentLifecycle = controller instanceof DashboardContentLifecycle lifecycle
                    ? lifecycle
                    : null;
            contentArea.getChildren().setAll(root);
        } catch (Exception e) {
            System.err.println("Lỗi load màn hình: " + fxmlPath);
            e.printStackTrace();
            Label errorLabel = new Label("Không thể mở màn hình này: " + e.getMessage());
            errorLabel.getStyleClass().add("error-label");
            errorLabel.setWrapText(true);
            contentArea.getChildren().setAll(errorLabel);
        }
    }

    /** Bỏ class CSS "active" của mọi nút, rồi gắn cho nút vừa chọn. */
    private void setActiveButton(Button clickedButton) {
        // Lột sạch áo "active" của tất cả các nút
        if (btnHome != null) btnHome.getStyleClass().remove("active");
        if (btnMyItems != null) btnMyItems.getStyleClass().remove("active");
        if (btnCreateAuction != null) btnCreateAuction.getStyleClass().remove("active");
        if (btnAuctionList != null) btnAuctionList.getStyleClass().remove("active");
        if (btnPayments != null) btnPayments.getStyleClass().remove("active");
        if (btnWallet != null) btnWallet.getStyleClass().remove("active");
        if (btnProfile != null) btnProfile.getStyleClass().remove("active");
        if (btnAdminUsers != null) btnAdminUsers.getStyleClass().remove("active");
        if (btnAdminItems != null) btnAdminItems.getStyleClass().remove("active");
        if (btnAdminFinancial != null) btnAdminFinancial.getStyleClass().remove("active");
        if (btnAdminSystemMonitor != null) btnAdminSystemMonitor.getStyleClass().remove("active");
        // Khoác áo "active" cho cái nút vừa được bấm
        if (clickedButton != null && !clickedButton.getStyleClass().contains("active")) {
            clickedButton.getStyleClass().add("active");
        }
    }

    /** Hộp xác nhận đăng xuất đè lên vùng nội dung (không mở cửa sổ riêng). */
    private void confirmLogout() {
        InAppConfirm.show(
                contentArea,
                "Xác nhận đăng xuất",
                "Bạn có chắc chắn muốn đăng xuất khỏi tài khoản?",
                this::handleLogout);
    }

    /** Dọn màn hình đang mở, xóa token/user trong session rồi quay về màn đăng nhập. */
    private void handleLogout() {
        cleanupActiveContent();
        ClientSession.getInstance().clearSession();
        SceneManager.getInstance().switchScene("/fxml/MainView.fxml");
    }

    /** Nếu trang hiện tại có timer hoặc push listener thì dừng chúng trước khi thay nội dung. */
    private void cleanupActiveContent() {
        if (activeContentLifecycle != null) {
            activeContentLifecycle.cleanup();
            activeContentLifecycle = null;
        }
    }

    /** Đổi Light/Dark, áp CSS lên scene hiện tại và đổi chữ nút T (tối) / S (sáng). */
    @FXML
    private void handleToggleTheme() {
        ThemeManager.getInstance().toggleTheme();
        ThemeManager.getInstance().applyTheme(btnToggleTheme.getScene());
        btnToggleTheme.setText(ThemeManager.getInstance().isDarkMode() ? "T" : "S");
    }
}
