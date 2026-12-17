package com.auctionuet.client.ui.view;

import com.auctionuet.client.model.ClientSession;
import com.auctionuet.client.network.AuctionClient;
import com.auctionuet.client.util.UserDisplayNames;
import com.auctionuet.client.network.BidClient;
import com.auctionuet.client.network.ProfileClient;
import com.auctionuet.client.network.WalletClient;
import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import com.auctionuet.protocol.dto.response.bid.BidDTO;
import com.auctionuet.protocol.dto.response.user.UserDTO;
import com.auctionuet.protocol.dto.response.wallet.WalletResponseDTO;
import com.auctionuet.protocol.enums.AuctionStatus;
import com.auctionuet.protocol.enums.UserRole;
import com.auctionuet.protocol.util.AuctionReputationCounter;
import com.auctionuet.protocol.util.ReputationCalculator;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.layout.GridPane;
import javafx.scene.image.Image;
import javafx.scene.paint.ImagePattern;
import javafx.scene.shape.Circle;

import java.util.List;

/**
 * Hồ sơ người dùng: avatar, số dư, thống kê và form đổi tên hoặc mật khẩu.
 * Tài khoản mật khẩu mặc định bị khóa ở form đổi mật khẩu cho đến khi đổi xong.
 * Admin không hiện ví. Ô thống kê thứ hai đổi nghĩa theo vai trò: seller là đã bán, bidder là đã tham gia.
 */
public class ProfileController {

    @FXML private Circle avatarCircle;
    @FXML private Label usernameLabel;
    @FXML private Label roleLabel;
    @FXML private Label balanceLabel;
    @FXML private HBox balanceSummaryBox;
    @FXML private Button btnToggleEditProfile;
    @FXML private Button btnSaveProfile;
    @FXML private Button btnChooseUsernameEdit;
    @FXML private Button btnChoosePasswordEdit;
    @FXML private Button btnTopUp;
    @FXML private VBox editProfileBox;
    @FXML private VBox usernameEditBox;
    @FXML private VBox passwordEditBox;
    @FXML private VBox adminInfoBox;
    @FXML private TextField editUsernameField;
    @FXML private PasswordField currentPasswordField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Label profileMessageLabel;
    @FXML private Label activityTitleLabel;
    @FXML private Label statWonLabel;
    @FXML private Label statSoldLabel;
    @FXML private Label statSecondTitleLabel;
    @FXML private Label statReputationLabel;
    @FXML private Label statActiveLabel;
    @FXML private Label adminUsernameLabel;
    @FXML private Label adminEmailLabel;
    @FXML private GridPane activityStatsGrid;

    /** Điền tên, vai trò, avatar; admin ẩn ví; mật khẩu mặc định thì khóa form đổi mật khẩu. */
    @FXML
    public void initialize() {
        UserDTO currentUser = ClientSession.getInstance().getCurrentUser();
        boolean requiredPasswordChange = ClientSession.getInstance().isMustChangePassword();
        boolean admin = ClientSession.getInstance().isAdmin();

        if (currentUser != null) {
            usernameLabel.setText(profileDisplayName(currentUser));
            editUsernameField.setText(currentUser.getUsername());
            loadUserAvatar(UserDisplayNames.fullName(currentUser));

            String role = currentUser.getRole() != null ? currentUser.getRole().name() : "GUEST";
            roleLabel.setText(role);

            roleLabel.setStyle("");

            roleLabel.getStyleClass().removeAll(
                    "admin-role-badge",
                    "bidder-role-badge"
            );

            if ("ADMIN".equals(role)) {
                roleLabel.getStyleClass().add("admin-role-badge");

            } else if ("SELLER".equals(role)) {
                roleLabel.setStyle("-fx-background-color: #d6ae58; -fx-text-fill: #1a1000; -fx-background-radius: 10; -fx-padding: 6 18;");

            } else if ("BIDDER".equals(role)) {
                roleLabel.getStyleClass().add("bidder-role-badge");
            }
            statSecondTitleLabel.setText(getSecondStatTitle(currentUser));

            balanceLabel.setText("Đang tải...");
        } else {
            usernameLabel.setText("Chưa đăng nhập");
            roleLabel.setText("N/A");
            balanceLabel.setText("0 VND");
        }

        if (admin) {
            hideAdminWallet();
            hideAdminActivityStats();
        }

        if (requiredPasswordChange) {
            configureRequiredPasswordChange();
        } else if (!admin) {
            loadProfileStats();
            loadWalletBalance();
        }
        refreshProfileFromServer();
    }

    /** Admin không có ví cá nhân trên hồ sơ. */
    private void hideAdminWallet() {
        balanceSummaryBox.setVisible(false);
        balanceSummaryBox.setManaged(false);
        btnTopUp.setVisible(false);
        btnTopUp.setManaged(false);
    }

    // Ẩn thống kê đấu giá đối với Admin
    private void hideAdminActivityStats() {
        activityTitleLabel.setVisible(false);
        activityTitleLabel.setManaged(false);

        activityStatsGrid.setVisible(false);
        activityStatsGrid.setManaged(false);
    }

    /** Bắt buộc đổi mật khẩu: ẩn thống kê, ví và nút đổi tên. */
    private void configureRequiredPasswordChange() {
        editProfileBox.setVisible(true);
        editProfileBox.setManaged(true);
        btnToggleEditProfile.setVisible(false);
        btnToggleEditProfile.setManaged(false);
        btnChooseUsernameEdit.setVisible(false);
        btnChooseUsernameEdit.setManaged(false);
        btnTopUp.setVisible(false);
        btnTopUp.setManaged(false);
        showUsernameEdit(false);
        showPasswordEdit(true);
        balanceLabel.setText("--");
        setStatsDefault();
        showProfileMessage("Bạn phải đổi mật khẩu mặc định trước khi sử dụng hệ thống.", false);
    }

    /** Lấy số dư khả dụng và hiện trên nhãn, kèm tooltip số đầy đủ. */
    private void loadWalletBalance() {
        String token = ClientSession.getInstance().getToken();
        if (token == null) return;

        new Thread(() -> {
            try {
                WalletClient walletClient = new WalletClient();
                WalletResponseDTO walletInfo = walletClient.getWallet(token);
                double balance = walletInfo != null ? walletInfo.getBalance() : 0.0;
                Platform.runLater(() -> {
                    balanceLabel.setText(CurrencyFormatter.formatFull(balance));
                    CurrencyFormatter.installTooltip(balanceLabel, balance);
                });
            } catch (Exception e) {
                Platform.runLater(() -> balanceLabel.setText("Lỗi"));
            }
        }).start();
    }

    /** Mở hoặc đóng khối sửa profile; mở thì chưa chọn đổi tên hay đổi mật khẩu. */
    @FXML
    private void handleToggleEditProfile() {
        boolean shouldShow = !editProfileBox.isVisible();
        editProfileBox.setVisible(shouldShow);
        editProfileBox.setManaged(shouldShow);
        btnToggleEditProfile.setText(shouldShow ? "Ẩn chỉnh sửa" : "Chỉnh sửa Profile");
        if (shouldShow) {
            UserDTO currentUser = ClientSession.getInstance().getCurrentUser();
            editUsernameField.setText(currentUser != null ? currentUser.getUsername() : "");
            clearPasswordFields();
            profileMessageLabel.setText("");
            showUsernameEdit(false);
            showPasswordEdit(false);
        }
    }

    /** Chỉ hiện ô đổi tên. */
    @FXML
    private void handleChooseUsernameEdit() {
        showUsernameEdit(true);
        showPasswordEdit(false);
        clearPasswordFields();
        profileMessageLabel.setText("");
    }

    /** Chỉ hiện ba ô mật khẩu. */
    @FXML
    private void handleChoosePasswordEdit() {
        showUsernameEdit(false);
        showPasswordEdit(true);
        UserDTO currentUser = ClientSession.getInstance().getCurrentUser();
        editUsernameField.setText(currentUser != null ? currentUser.getUsername() : "");
        profileMessageLabel.setText("");
    }

    /**
     * Gửi tên mới và/hoặc mật khẩu mới.
     * Đổi mật khẩu bắt buộc thành công thì đánh dấu xong và tải lại Dashboard để mở menu.
     */
    @FXML
    private void handleSaveProfile() {
        String token = ClientSession.getInstance().getToken();
        UserDTO currentUser = ClientSession.getInstance().getCurrentUser();
        if (token == null || currentUser == null) {
            showProfileMessage("Bạn cần đăng nhập để cập nhật profile.", true);
            return;
        }

        String username = editUsernameField.getText() != null ? editUsernameField.getText().trim() : "";
        String currentPassword = currentPasswordField.getText();
        String newPassword = newPasswordField.getText();
        String confirmPassword = confirmPasswordField.getText();

        boolean editingUsername = usernameEditBox.isVisible();
        boolean editingPassword = passwordEditBox.isVisible();
        boolean usernameChanged = editingUsername && !username.isBlank() && !username.equals(currentUser.getUsername());
        boolean passwordTouched = editingPassword;

        if (!editingUsername && !editingPassword) {
            showProfileMessage("Vui lòng chọn Đổi tên hoặc Đổi mật khẩu.", true);
            return;
        }
        if (!usernameChanged && !passwordTouched) {
            showProfileMessage("Chưa có thay đổi nào để lưu.", true);
            return;
        }
        if (passwordTouched && (isBlank(currentPassword) || isBlank(newPassword) || isBlank(confirmPassword))) {
            showProfileMessage("Vui lòng nhập đủ các trường mật khẩu.", true);
            return;
        }
        if (passwordTouched && !newPassword.equals(confirmPassword)) {
            showProfileMessage("Xác nhận mật khẩu mới không khớp.", true);
            return;
        }

        btnSaveProfile.setDisable(true);
        showProfileMessage("Đang cập nhật...", false);
        String requestedUsername = usernameChanged ? username : null;
        String requestedCurrentPassword = passwordTouched ? currentPassword : null;
        String requestedNewPassword = passwordTouched ? newPassword : null;

        new Thread(() -> {
            try {
                UserDTO updatedUser = new ProfileClient().updateProfile(
                        token,
                        requestedUsername,
                        requestedCurrentPassword,
                        requestedNewPassword);
                Platform.runLater(() -> {
                    ClientSession.getInstance().updateCurrentUser(updatedUser);
                    renderCurrentUser(updatedUser);
                    clearPasswordFields();
                    showProfileMessage("Cập nhật profile thành công.", false);
                    if (requestedUsername != null) {
                        showUsernameEdit(false);
                    }
                    if (requestedNewPassword != null) {
                        showPasswordEdit(false);
                        // Đổi mật khẩu bắt buộc xong thì tải lại Dashboard để mở các menu.
                        if (ClientSession.getInstance().isMustChangePassword()) {
                            ClientSession.getInstance().completeRequiredPasswordChange();
                            SceneManager.getInstance().switchScene("/fxml/DashboardView.fxml");
                        }
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> showProfileMessage("Lỗi: " + e.getMessage(), true));
            } finally {
                Platform.runLater(() -> btnSaveProfile.setDisable(false));
            }
        }).start();
    }

    /** Chuyển vùng giữa Dashboard sang màn ví để nạp tiền. */
    @FXML
    private void handleTopUp() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/WalletView.fxml"));
            Parent root = loader.load();

            Parent currentRoot = balanceLabel.getScene().getRoot();
            if (currentRoot instanceof HBox) {
                VBox mainCard = (VBox) ((HBox) currentRoot).getChildren().get(1);
                StackPane contentArea = (StackPane) mainCard.getChildren().get(1);
                contentArea.getChildren().setAll(root);
            } else if (currentRoot instanceof javafx.scene.layout.BorderPane) {
                ((javafx.scene.layout.BorderPane) currentRoot).setCenter(root);
            }
        } catch (Exception e) {
            System.err.println("Lỗi chuyển sang ví: " + e.getMessage());
        }
    }

    /**
     * Đếm thắng, bán/tham gia và phiên đang gắn với user.
     * Seller: ô thứ hai là số phiên đã thanh toán của mình.
     * Bidder: ô thứ hai là số phiên đã đặt giá, đã cọc, đang dẫn hoặc đã thắng.
     */
    private void loadProfileStats() {
        String token = ClientSession.getInstance().getToken();
        UserDTO currentUser = ClientSession.getInstance().getCurrentUser();

        if (token == null || currentUser == null) {
            setStatsDefault();
            return;
        }

        String myUserId = currentUser.getId();
        boolean isSeller = isSeller(currentUser);

        new Thread(() -> {
            try {
                AuctionClient client = new AuctionClient();
                List<AuctionDTO> allAuctions = client.getAuctions(token);

                long wonCount = allAuctions.stream()
                        .filter(this::isWonAuction)
                        .filter(a -> a.getWinner() != null && myUserId.equals(a.getWinner().getId()))
                        .count();

                long soldCount = allAuctions.stream()
                        .filter(a -> a.getStatus() == AuctionStatus.PAID)
                        .filter(a -> a.getSeller() != null && myUserId.equals(a.getSeller().getId()))
                        .count();

                long activeCount = allAuctions.stream()
                        .filter(a -> isActiveForCurrentUser(a, myUserId))
                        .count();

                long secondStatCount = isSeller
                        ? soldCount
                        : countParticipatedAuctions(token, myUserId, allAuctions);

                int reputationTx = AuctionReputationCounter.count(allAuctions)
                        .getOrDefault(myUserId, 0);
                String reputation = calculateReputation(reputationTx);

                Platform.runLater(() -> {
                    statWonLabel.setText(String.valueOf(wonCount));
                    statSoldLabel.setText(String.valueOf(secondStatCount));
                    statSecondTitleLabel.setText(isSeller ? "Sản phẩm đã bán" : "Phiên đã tham gia");
                    statActiveLabel.setText(String.valueOf(activeCount));
                    statReputationLabel.setText(reputation);
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    System.out.println("Lỗi tải thống kê Profile: " + e.getMessage());
                    setStatsDefault();
                });
            }
        }).start();
    }

    /** Đồng bộ username/role từ server vào session, lỗi thì giữ dữ liệu đang có. */
    private void refreshProfileFromServer() {
        String token = ClientSession.getInstance().getToken();
        if (token == null) {
            return;
        }

        new Thread(() -> {
            try {
                UserDTO user = new ProfileClient().getProfile(token);
                Platform.runLater(() -> {
                    ClientSession.getInstance().updateCurrentUser(user);
                    renderCurrentUser(user);
                });
            } catch (Exception ignored) {
            }
        }).start();
    }

    /** Cập nhật nhãn tên, vai trò, ô sửa tên và avatar sau khi profile đổi. */
    private void renderCurrentUser(UserDTO user) {
        if (user == null) {
            return;
        }

        usernameLabel.setText(profileDisplayName(user));
        roleLabel.setText(user.getRole() != null
                ? user.getRole().name()
                : "GUEST");

        editUsernameField.setText(user.getUsername());
        loadUserAvatar(UserDisplayNames.fullName(user));

        showAdminInfo(user);
    }


    /** Xóa ba ô mật khẩu sau khi lưu hoặc khi đổi sang sửa tên. */
    private void clearPasswordFields() {
        currentPasswordField.clear();
        newPasswordField.clear();
        confirmPasswordField.clear();
    }

    /** Thông báo xanh khi thành công, đỏ khi lỗi. */
    private void showProfileMessage(String message, boolean error) {
        profileMessageLabel.setText(message);
        profileMessageLabel.setTextFill(javafx.scene.paint.Color.web(error ? "#ff4757" : "#22c55e"));
    }

    /** Hiện/ẩn ô username và tô nút lựa chọn tương ứng. */
    private void showUsernameEdit(boolean visible) {
        usernameEditBox.setVisible(visible);
        usernameEditBox.setManaged(visible);
        setChoiceButtonActive(btnChooseUsernameEdit, visible);
    }

    /** Hiện/ẩn khối mật khẩu và tô nút lựa chọn tương ứng. */
    private void showPasswordEdit(boolean visible) {
        passwordEditBox.setVisible(visible);
        passwordEditBox.setManaged(visible);
        setChoiceButtonActive(btnChoosePasswordEdit, visible);
    }

    /** Nút đang chọn nền vàng kim, nút kia chỉ viền. */
    private void setChoiceButtonActive(Button button, boolean active) {
        String color = active
                ? "#d6ae58"
                : "transparent";

        String textColor = active ? "#1a1000" : "#d6ae58";

        button.setStyle("-fx-background-color: " + color
                + "; -fx-border-color: #d6ae58;"
                + " -fx-border-width: 1;"
                + " -fx-border-radius: 8;"
                + " -fx-background-radius: 8;"
                + " -fx-text-fill: " + textColor + ";"
                + " -fx-font-size: 14px;"
                + " -fx-padding: 0 8;"
                + " -fx-font-weight: bold;");
    }

    /** Null hoặc toàn khoảng trắng. */
    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    /** Đếm phiên bidder đã tham gia, kể cả phiên chỉ biết qua lịch sử bid. */
    private long countParticipatedAuctions(String token, String userId, List<AuctionDTO> auctions) {
        BidClient bidClient = new BidClient();
        return auctions.stream()
                .filter(auction -> hasParticipation(token, userId, auction, bidClient))
                .count();
    }

    /** Đã cọc/thắng/đang dẫn thì không cần gọi lịch sử bid; không thì quét danh sách bid. */
    private boolean hasParticipation(
            String token, String userId, AuctionDTO auction, BidClient bidClient) {
        if (isCurrentUserKnownParticipant(auction, userId)) {
            return true;
        }

        try {
            List<BidDTO> bids = bidClient.getBidHistory(token, auction.getId());
            return bids != null && bids.stream()
                    .anyMatch(bid -> bid.getBidder() != null && userId.equals(bid.getBidder().getId()));
        } catch (Exception ignored) {
            return false;
        }
    }

    /** Tiêu đề ô thống kê thứ hai: seller là đã bán, còn lại là đã tham gia. */
    private String getSecondStatTitle(UserDTO user) {
        return isSeller(user) ? "Sản phẩm đã bán" : "Phiên đã tham gia";
    }

    /** True khi role của user là SELLER. */
    private boolean isSeller(UserDTO user) {
        return user != null && user.getRole() == UserRole.SELLER;
    }

    /** User đã cọc, là người thắng, hoặc đang giữ giá cao nhất. */
    private boolean isCurrentUserKnownParticipant(AuctionDTO auction, String userId) {
        boolean isWinner = auction.getWinner() != null && userId.equals(auction.getWinner().getId());
        boolean isHighestBidder = auction.getCurrentHighestBid() != null
                && auction.getCurrentHighestBid().getBidder() != null
                && userId.equals(auction.getCurrentHighestBid().getBidder().getId());
        return auction.isCurrentUserDeposited() || isWinner || isHighestBidder;
    }

    /** Thắng khi phiên đang chờ thanh toán hoặc đã trả. */
    private boolean isWonAuction(AuctionDTO auction) {
        return auction.getStatus() == AuctionStatus.WAITING_PAYMENT
                || auction.getStatus() == AuctionStatus.PAID;
    }

    /**
     * Phiên còn "đang hoạt động" với user:
     * seller có phiên OPEN/RUNNING/WAITING_PAYMENT, winner đang chờ trả, hoặc bidder đã cọc ở phiên RUNNING.
     */
    private boolean isActiveForCurrentUser(AuctionDTO auction, String userId) {
        AuctionStatus status = auction.getStatus();
        boolean isSeller = auction.getSeller() != null && userId.equals(auction.getSeller().getId());
        boolean isWinnerWaitingPayment = status == AuctionStatus.WAITING_PAYMENT
                && auction.getWinner() != null
                && userId.equals(auction.getWinner().getId());
        boolean isRunningBidder = status == AuctionStatus.RUNNING && auction.isCurrentUserDeposited();

        return (isSeller && isBlockingSellerStatus(status))
                || isWinnerWaitingPayment
                || isRunningBidder;
    }

    /** Phiên seller chưa kết thúc hẳn: sắp mở, đang chạy, hoặc chờ người thắng trả tiền. */
    private boolean isBlockingSellerStatus(AuctionStatus status) {
        return status == AuctionStatus.OPEN
                || status == AuctionStatus.RUNNING
                || status == AuctionStatus.WAITING_PAYMENT;
    }

    /** 0–1 giao dịch = 1 sao, mỗi 2 giao dịch thêm 1 sao, tối đa 5. */
    private String calculateReputation(int totalTransactions) {
        return ReputationCalculator.format(ReputationCalculator.starsFromTransactions(totalTransactions));
    }

    /** Đưa bốn ô thống kê về 0 và một sao khi chưa tải được. */
    private void setStatsDefault() {
        statWonLabel.setText("0");
        statSoldLabel.setText("0");
        statSecondTitleLabel.setText(getSecondStatTitle(ClientSession.getInstance().getCurrentUser()));
        statActiveLabel.setText("0");
        statReputationLabel.setText("★☆☆☆☆");
    }

    /**
     * Tải ảnh đại diện (avatar) bất đồng bộ từ API Dicebear Shapes và lấp đầy hình tròn.
     */
    private void loadUserAvatar(String username) {
        if (username == null || username.isBlank()) {
            return;
        }

        // Tải ảnh bất đồng bộ sử dụng luồng nền có sẵn của JavaFX Image (tham số thứ hai là backgroundLoading = true)
        String avatarUrl = "https://api.dicebear.com/9.x/shapes/png?seed=" + username;
        Image image = new Image(avatarUrl, true);

        image.progressProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue.doubleValue() == 1.0 && !image.isError()) {
                Platform.runLater(() -> {
                    avatarCircle.setFill(new ImagePattern(image));
                });
            }
        });

        // Đề phòng trường hợp ảnh được tải hoàn tất ngay lập tức (ví dụ: lấy từ bộ nhớ đệm cache)
        if (!image.isBackgroundLoading() && !image.isError()) {
            avatarCircle.setFill(new ImagePattern(image));
        }
    }

    // Hiển thị thông tin tài khoản quản trị viên
    private void showAdminInfo(UserDTO user) {
        if (user == null || user.getRole() != UserRole.ADMIN) {
            return;
        }

        adminInfoBox.setVisible(true);
        adminInfoBox.setManaged(true);

        adminUsernameLabel.setText(profileUsername(user));

        String email = user.getEmail();

        adminEmailLabel.setText(
                email != null && !email.isBlank()
                        ? email
                        : "Chưa cập nhật"
        );
    }
    private String profileUsername(UserDTO user) {
        if (user == null) {
            return "Chưa đăng nhập";
        }
        String username = user.getUsername();
        if (username != null && !username.isBlank()) {
            return username.trim();
        }
        return UserDisplayNames.fullName(user);
    }

    private String profileDisplayName(UserDTO user) {
        String username = profileUsername(user);
        if (user != null && user.getRole() == UserRole.BIDDER && user.getId() != null && !user.getId().isBlank()) {
            return username + "\n(" + user.getId() + ")";
        }
        return username;
    }
}
