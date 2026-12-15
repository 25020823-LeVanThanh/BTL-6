package com.auctionuet.client.ui.view;

import com.auctionuet.client.model.ClientSession;
import com.auctionuet.client.network.AuctionClient;
import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import com.auctionuet.protocol.dto.response.user.UserDTO;
import com.auctionuet.protocol.enums.AuctionStatus;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import java.util.Optional;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Danh sách thanh toán của bidder thắng phiên.
 * Chờ thanh toán, đã trả trong 30 ngày, và quá hạn (phiên bị hủy vì không trả, không phải admin hủy).
 * Tiền trả thêm = giá thắng trừ tiền cọc đã giữ.
 */
public class PaymentController {
    private static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    /** Phiên đã trả hoặc quá hạn cũ hơn mốc này không hiện trên màn. */
    private static final int PAID_VISIBLE_DAYS = 30;
    private static final double CARD_GAP = 20.0;
    private static final int MAX_CARD_COLUMNS = 4;

    @FXML private VBox paymentContent;
    @FXML private TilePane paymentGrid;
    @FXML private ScrollPane paymentScrollPane;
    @FXML private Label statusLabel;
    @FXML private Button btnAllPayments, btnPendingPayments, btnPaidPayments;

    private final AuctionClient auctionClient = new AuctionClient();
    private List<AuctionDTO> pendingPayments = new ArrayList<>();
    private List<AuctionDTO> paidPayments = new ArrayList<>();
    private List<AuctionDTO> expiredPayments = new ArrayList<>();
    private PaymentFilter currentFilter = PaymentFilter.ALL;
    private double currentCardWidth = 260.0;

    /** Gắn bộ lọc, căn lưới theo viewport rồi tải dữ liệu thanh toán. */
    @FXML
    public void initialize() {
        setupFilterButtons();
        setupStableGridWidth();
        loadPaymentData();
    }

    /** TilePane không tự co đều khi cửa sổ đổi rộng, nên nghe viewport. */
    private void setupStableGridWidth() {
        paymentScrollPane.viewportBoundsProperty().addListener((obs, oldBounds, newBounds) ->
                syncGridWidth(newBounds));
        Platform.runLater(() -> syncGridWidth(paymentScrollPane.getViewportBounds()));
    }

    /** Khóa lưới theo chiều ngang viewport và chia tối đa 4 cột. */
    private void syncGridWidth(Bounds viewportBounds) {
        if (viewportBounds == null || viewportBounds.getWidth() <= 0) {
            return;
        }

        double width = viewportBounds.getWidth();
        paymentContent.setMinWidth(width);
        paymentContent.setPrefWidth(width);
        paymentContent.setMaxWidth(width);
        paymentGrid.setMinWidth(width);
        paymentGrid.setPrefWidth(width);
        paymentGrid.setMaxWidth(width);
        paymentGrid.setPrefColumns(MAX_CARD_COLUMNS);
        currentCardWidth = calculateCardWidth(width);
        paymentGrid.setPrefTileWidth(currentCardWidth);
        paymentGrid.getChildren().forEach(node -> {
            if (node instanceof Region region) {
                applyCardWidth(region);
            }
        });
    }

    /** Bề rộng một thẻ sau khi trừ khe hở giữa các cột. */
    private double calculateCardWidth(double availableWidth) {
        double width = Math.floor((availableWidth - ((MAX_CARD_COLUMNS - 1) * CARD_GAP) - 2) / MAX_CARD_COLUMNS);
        return Math.max(1, width);
    }

    /** Ép min/pref/max của thẻ bằng nhau. */
    private void applyCardWidth(Region card) {
        card.setMinWidth(currentCardWidth);
        card.setPrefWidth(currentCardWidth);
        card.setMaxWidth(currentCardWidth);
    }

    /** Ba nút: tất cả, chờ thanh toán, đã thanh toán. */
    private void setupFilterButtons() {
        btnAllPayments.setOnAction(e -> selectFilter(PaymentFilter.ALL));
        btnPendingPayments.setOnAction(e -> selectFilter(PaymentFilter.PENDING));
        btnPaidPayments.setOnAction(e -> selectFilter(PaymentFilter.PAID));
        updateFilterButtonStyles();
    }

    /** Đổi bộ lọc đang chọn và vẽ lại lưới, không gọi server. */
    private void selectFilter(PaymentFilter filter) {
        currentFilter = filter;
        updateFilterButtonStyles();
        renderPayments();
    }

    /** Chỉ nút khớp bộ lọc hiện tại mang class active. */
    private void updateFilterButtonStyles() {
        updateFilterButtonStyle(btnAllPayments, currentFilter == PaymentFilter.ALL);
        updateFilterButtonStyle(btnPendingPayments, currentFilter == PaymentFilter.PENDING);
        updateFilterButtonStyle(btnPaidPayments, currentFilter == PaymentFilter.PAID);
    }

    /** Thêm hoặc gỡ class CSS active của một nút lọc. */
    private void updateFilterButtonStyle(Button button, boolean active) {
        if (button == null) {
            return;
        }
        button.getStyleClass().remove("active");
        if (active) {
            button.getStyleClass().add("active");
        }
    }

    /** Tải chờ trả, đã trả 30 ngày và quá hạn 30 ngày rồi sắp xếp từng nhóm. */
    private void loadPaymentData() {
        String token = ClientSession.getInstance().getToken();
        if (token == null) {
            statusLabel.setText("Bạn chưa đăng nhập.");
            return;
        }

        new Thread(() -> {
            try {
                List<AuctionDTO> pending = auctionClient.getMyPendingPayments(token);
                List<AuctionDTO> allAuctions = auctionClient.getAuctions(token);
                List<AuctionDTO> paid = loadRecentPaidPayments(allAuctions);
                List<AuctionDTO> expired = loadRecentExpiredPayments(allAuctions);
                Platform.runLater(() -> {
                    pendingPayments = sortedPendingPayments(pending);
                    paidPayments = sortedPaidPayments(paid);
                    expiredPayments = sortedExpiredPayments(expired);
                    renderPayments();
                });
            } catch (Exception e) {
                Platform.runLater(() -> statusLabel.setText("Lỗi tải danh sách thanh toán: " + e.getMessage()));
            }
        }).start();
    }

    /** Phiên PAID mà user là người thắng, thanh toán trong 30 ngày gần nhất. */
    private List<AuctionDTO> loadRecentPaidPayments(List<AuctionDTO> auctions) {
        String currentUserId = currentUserId();
        if (currentUserId == null || currentUserId.isBlank()) {
            return List.of();
        }

        LocalDateTime threshold = LocalDateTime.now().minusDays(PAID_VISIBLE_DAYS);
        return auctions.stream()
                .filter(auction -> auction.getStatus() == AuctionStatus.PAID)
                .filter(auction -> auction.getWinner() != null
                        && currentUserId.equals(auction.getWinner().getId()))
                .filter(auction -> paidTimeOf(auction) != null && !paidTimeOf(auction).isBefore(threshold))
                .toList();
    }

    /** Phiên tự hủy vì quá hạn trả của chính user, trong 30 ngày gần nhất. */
    private List<AuctionDTO> loadRecentExpiredPayments(List<AuctionDTO> auctions) {
        String currentUserId = currentUserId();
        if (currentUserId == null || currentUserId.isBlank()) {
            return List.of();
        }

        LocalDateTime threshold = LocalDateTime.now().minusDays(PAID_VISIBLE_DAYS);
        return auctions.stream()
                .filter(auction -> isExpiredPaymentForWinner(auction, currentUserId))
                .filter(auction -> expiredTimeOf(auction) != null && !expiredTimeOf(auction).isBefore(threshold))
                .toList();
    }

    /**
     * Phiên CANCELED của người thắng, và không có người hủy,
     * là trường hợp hết hạn thanh toán (server tự hủy).
     */
    static boolean isExpiredPaymentForWinner(AuctionDTO auction, String currentUserId) {
        return auction != null
                && auction.getStatus() == AuctionStatus.CANCELED
                && auction.getCanceledByUserId() == null
                && auction.getWinner() != null
                && currentUserId != null
                && currentUserId.equals(auction.getWinner().getId());
    }

    /** Id user đang đăng nhập. */
    private String currentUserId() {
        UserDTO currentUser = ClientSession.getInstance().getCurrentUser();
        return currentUser != null ? currentUser.getId() : null;
    }

    /** Chờ trả: hạn gần nhất lên trước. */
    private List<AuctionDTO> sortedPendingPayments(List<AuctionDTO> auctions) {
        if (auctions == null) {
            return List.of();
        }
        return auctions.stream()
                .sorted(Comparator.comparing(
                        this::deadlineTimeOf,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    /** Đã trả: mới nhất lên trước. */
    private List<AuctionDTO> sortedPaidPayments(List<AuctionDTO> auctions) {
        if (auctions == null) {
            return List.of();
        }
        return auctions.stream()
                .sorted(Comparator.comparing(
                        this::paidTimeOf,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    /** Quá hạn: hạn mới nhất lên trước. */
    private List<AuctionDTO> sortedExpiredPayments(List<AuctionDTO> auctions) {
        if (auctions == null) {
            return List.of();
        }
        return auctions.stream()
                .sorted(Comparator.comparing(
                        this::expiredTimeOf,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    /** Vẽ thẻ theo bộ lọc; rỗng thì hiện câu tương ứng. */
    private void renderPayments() {
        List<AuctionDTO> auctions = visiblePayments();
        paymentGrid.getChildren().clear();
        if (auctions == null || auctions.isEmpty()) {
            statusLabel.setText(emptyMessage());
            syncGridWidth(paymentScrollPane.getViewportBounds());
            return;
        }

        statusLabel.setText(statusMessage(auctions.size()));
        for (AuctionDTO auction : auctions) {
            paymentGrid.getChildren().add(createPaymentCard(auction));
        }
        syncGridWidth(paymentScrollPane.getViewportBounds());
    }

    /** ALL gộp cả ba nhóm; PENDING và PAID chỉ lấy nhóm tương ứng. */
    private List<AuctionDTO> visiblePayments() {
        if (currentFilter == PaymentFilter.PENDING) {
            return pendingPayments;
        }
        if (currentFilter == PaymentFilter.PAID) {
            return paidPayments;
        }

        List<AuctionDTO> all = new ArrayList<>();
        all.addAll(pendingPayments);
        all.addAll(paidPayments);
        all.addAll(expiredPayments);
        return all;
    }

    /** Câu khi không có phiên nào trong bộ lọc đang chọn. */
    private String emptyMessage() {
        return switch (currentFilter) {
            case ALL -> "Không có phiên cần thanh toán, đã thanh toán hoặc quá hạn trong 30 ngày.";
            case PENDING -> "Không có phiên đấu giá nào đang chờ thanh toán.";
            case PAID -> "Không có phiên đấu giá nào đã thanh toán trong 30 ngày.";
        };
    }

    /** Câu đếm số phiên đang hiện. */
    private String statusMessage(int count) {
        return switch (currentFilter) {
            case ALL -> "Có " + count + " phiên trong danh sách thanh toán.";
            case PENDING -> "Có " + count + " phiên đang chờ thanh toán.";
            case PAID -> "Có " + count + " phiên đã thanh toán trong 30 ngày.";
        };
    }

    /**
     * Thẻ thanh toán: giá thắng, cọc, phần phải trả thêm và hạn.
     * WAITING_PAYMENT mới có nút trừ ví; đã trả hoặc quá hạn chỉ mở chi tiết.
     */
    private VBox createPaymentCard(AuctionDTO auction) {
        VBox card = new VBox(12);
        card.getStyleClass().add("auction-card");
        applyCardWidth(card);

        Label title = new Label(auction.getTitle());
        title.getStyleClass().add("text-primary");
        title.setStyle("-fx-font-size: 17px; -fx-font-weight: bold;");
        title.setWrapText(true);

        double deposit = auction.getDepositAmount();
        // Số phải trả thêm = giá thắng - cọc. Cọc đã nằm trong ví đóng băng.
        double remaining = Math.max(0, auction.getCurrentPrice() - deposit);
        boolean paid = auction.getStatus() == AuctionStatus.PAID;
        boolean expired = auction.getStatus() == AuctionStatus.CANCELED;
        Label price = new Label();
        CurrencyFormatter.setMoneyText(
                price,
                paid ? "Đã thanh toán: " : (expired ? "Quá hạn: " : "Phải trả: "),
                auction.getCurrentPrice());
        price.getStyleClass().add("text-accent");
        price.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");
        price.setWrapText(true);
        price.setMaxWidth(Double.MAX_VALUE);

        Label total = new Label(paid || expired
                ? "Giá thắng: " + CurrencyFormatter.format(auction.getCurrentPrice())
                        + " | Cọc: " + CurrencyFormatter.format(deposit)
                : "Đã gồm cọc: " + CurrencyFormatter.format(deposit)
                        + " | Trả thêm: " + CurrencyFormatter.format(remaining));
        total.getStyleClass().add("text-secondary");
        total.setWrapText(true);
        CurrencyFormatter.installTooltip(total, paid || expired
                ? "Giá thắng: " + CurrencyFormatter.formatFull(auction.getCurrentPrice())
                        + "\nCọc: " + CurrencyFormatter.formatFull(deposit)
                : "Đã gồm cọc: " + CurrencyFormatter.formatFull(deposit)
                        + "\nTrả thêm: " + CurrencyFormatter.formatFull(remaining));

        Label state = new Label(expired ? "Đã quá hạn thanh toán" : (paid ? "Đã thanh toán" : "Chưa thanh toán"));
        state.getStyleClass().add(expired ? "status-badge-canceled" : (paid ? "status-badge-finished" : "status-badge-open"));

        Label time = new Label(expired
                ? "Kết thúc: " + formatTime(auction.getEndTime())
                : "Hạn: " + formatTime(auction.getPaymentDeadlineAt()));

        time.getStyleClass().add("text-secondary");
        time.setWrapText(true);

        time.setVisible(!paid);
        time.setManaged(!paid);

        Button payButton = new Button(paid || expired ? "Xem chi tiết" : "Thanh toán");
        payButton.getStyleClass().add("button");

        if (paid || expired) {
            payButton.setStyle(
                    "-fx-font-size: 13px;" +
                            "-fx-padding: 7 12;" +
                            "-fx-font-weight: bold;"
            );
            payButton.setMinWidth(0);
            payButton.setPrefWidth(125);
            payButton.setMaxWidth(125);
        } else {
            payButton.setMaxWidth(Double.MAX_VALUE);
        }

        if (auction.getStatus() == AuctionStatus.WAITING_PAYMENT) {
            payButton.setOnAction(e -> payAuctionFromWallet(payButton, auction));
        } else {
            payButton.setOnAction(e -> openAuctionDetail(payButton, auction.getId()));
        }

        if (paid || expired) {
            HBox buttonBox = new HBox(payButton);
            buttonBox.setAlignment(javafx.geometry.Pos.CENTER);
            buttonBox.setMaxWidth(Double.MAX_VALUE);

            card.getChildren().addAll(title, price, state, total, buttonBox);
        } else {
            card.getChildren().addAll(title, price, state, total, time, payButton);
        }
        return card;
    }

    /** Hỏi xác nhận rồi trừ phần còn lại (giá thắng trừ cọc) từ ví. */
    private void payAuctionFromWallet(Button source, AuctionDTO auction) {
        String token = ClientSession.getInstance().getToken();
        if (token == null) {
            statusLabel.setText("Bạn chưa đăng nhập.");
            return;
        }

        double deposit = auction.getDepositAmount();
        double remaining = Math.max(0, auction.getCurrentPrice() - deposit);

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Xác nhận thanh toán");
        alert.setHeaderText("XÁC NHẬN THANH TOÁN PHIÊN ĐẤU GIÁ");
        alert.setContentText("Bạn có chắc chắn muốn thực hiện thanh toán cho phiên đấu giá này?\n\n"
                + "• Tên phiên: " + auction.getTitle() + "\n"
                + "• Giá thắng thầu: " + CurrencyFormatter.format(auction.getCurrentPrice()) + "\n"
                + "• Tiền cọc đã giữ: " + CurrencyFormatter.format(deposit) + "\n"
                + "• Số tiền cần thanh toán thêm: " + CurrencyFormatter.format(remaining) + "\n\n"
                + "Hệ thống sẽ khấu trừ số tiền thực tế phải trả (" + CurrencyFormatter.format(remaining) 
                + ") trực tiếp từ số dư ví tài khoản của bạn.");

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        source.setDisable(true);
        statusLabel.setText("Đang thanh toán bằng số dư ví...");
        new Thread(() -> {
            try {
                auctionClient.payAuction(token, auction.getId());
                Platform.runLater(() -> {
                    statusLabel.setText("Thanh toán thành công. Phiên đã được chuyển sang Đã thanh toán.");
                    loadPaymentData();
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    statusLabel.setText("Lỗi thanh toán: " + e.getMessage());
                    source.setDisable(false);
                });
            }
        }).start();
    }

    /** Mở chi tiết phiên trong vùng nội dung Dashboard. */
    private void openAuctionDetail(Button source, String auctionId) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/AuctionDetailView.fxml"));
            Parent root = loader.load();
            AuctionDetailController controller = loader.getController();
            controller.setAuctionData(auctionId);

            Parent currentRoot = source.getScene().getRoot();
            if (currentRoot instanceof HBox) {
                VBox mainCard = (VBox) ((HBox) currentRoot).getChildren().get(1);
                javafx.scene.layout.StackPane contentArea =
                        (javafx.scene.layout.StackPane) mainCard.getChildren().get(1);
                contentArea.getChildren().setAll(root);
            }
        } catch (Exception e) {
            statusLabel.setText("Lỗi mở chi tiết phiên đấu giá: " + e.getMessage());
        }
    }

    /** dd/MM/yyyy HH:mm hoặc "Chưa rõ". */
    private String formatTime(LocalDateTime time) {
        return time != null ? time.format(DISPLAY_TIME) : "Chưa rõ";
    }

    /** Hạn chót phải trả tiền. */
    private LocalDateTime deadlineTimeOf(AuctionDTO auction) {
        return auction != null ? auction.getPaymentDeadlineAt() : null;
    }

    /** Giờ đã trả; thiếu paidAt thì dùng giờ kết thúc phiên. */
    private LocalDateTime paidTimeOf(AuctionDTO auction) {
        if (auction == null) {
            return null;
        }
        return auction.getPaidAt() != null ? auction.getPaidAt() : auction.getEndTime();
    }

    /** Mốc quá hạn: hạn thanh toán, không có thì giờ kết thúc. */
    private LocalDateTime expiredTimeOf(AuctionDTO auction) {
        if (auction == null) {
            return null;
        }
        return auction.getPaymentDeadlineAt() != null ? auction.getPaymentDeadlineAt() : auction.getEndTime();
    }

    /** Ba chế độ lọc của màn thanh toán. */
    private enum PaymentFilter {
        ALL,
        PENDING,
        PAID
    }
}
