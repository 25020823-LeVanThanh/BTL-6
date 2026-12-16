package com.auctionuet.client.ui.view;

import com.auctionuet.client.model.ClientSession;
import com.auctionuet.client.network.AuctionClient;
import com.auctionuet.client.util.ItemDtoLabels;
import com.auctionuet.client.util.UserDisplayNames;
import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import com.auctionuet.protocol.enums.AuctionStatus;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Lưới thẻ phiên đấu giá công khai.
 * Tìm theo tiêu đề, tên vật phẩm hoặc seller. Seller có thêm bộ lọc "phiên của tôi".
 * Số cột thẻ tự co theo chiều rộng vùng cuộn, tối đa 4 cột.
 */
public class AuctionListController {
    private static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final double CARD_GAP = 20.0;
    private static final double MIN_CARD_WIDTH = 250.0;
    private static final int MAX_CARD_COLUMNS = 4;

    @FXML private FlowPane auctionGrid;
    @FXML private FlowPane statusFilterBar;
    @FXML private ScrollPane auctionScrollPane;
    @FXML private TextField searchField;
    @FXML private Button btnMyAuctions;

    private List<AuctionDTO> allAuctions = new ArrayList<>();
    private double currentCardWidth = 300.0;
    private boolean myAuctionsOnly;
    private AuctionListStatusFilter statusFilter = AuctionListStatusFilter.ALL;
    private final Map<AuctionListStatusFilter, Button> statusButtons = new LinkedHashMap<>();

    /** Lắng nghe ô tìm, hiện nút "phiên của tôi" nếu là seller, rồi tải danh sách. */
    @FXML
    public void initialize() {
        searchField.textProperty().addListener((obs, oldValue, newValue) -> applyFilters());
        searchField.setOnAction(e -> applyFilters());
        boolean seller = ClientSession.getInstance().isSeller();
        btnMyAuctions.setVisible(seller);
        btnMyAuctions.setManaged(seller);
        if (seller) {
            btnMyAuctions.setOnAction(e -> toggleMyAuctionsFilter());
            updateMyAuctionsButtonStyle();
        }
        setupStatusFilters();
        setupStableGridWidth();

        loadAuctionsFromServer();
    }

    private void setupStatusFilters() {
        statusFilterBar.getChildren().clear();
        statusButtons.clear();
        for (AuctionListStatusFilter filter : AuctionListStatusFilter.VALUES) {
            Button chip = new Button(filter.chipText(0));
            chip.getStyleClass().add("payment-filter-chip");
            chip.setOnAction(e -> selectStatusFilter(filter));
            statusButtons.put(filter, chip);
            statusFilterBar.getChildren().add(chip);
        }
        updateStatusFilterStyles();
    }

    private void selectStatusFilter(AuctionListStatusFilter filter) {
        statusFilter = filter;
        updateStatusFilterStyles();
        applyFilters();
    }

    private void updateStatusFilterStyles() {
        statusButtons.forEach((filter, button) -> {
            button.getStyleClass().remove("active");
            if (filter == statusFilter) {
                button.getStyleClass().add("active");
            }
        });
    }

    private void refreshStatusChipCounts(List<AuctionDTO> scoped) {
        statusButtons.forEach((filter, button) ->
                button.setText(filter.chipText(AuctionListStatusFilter.count(scoped, filter))));
    }

    /** Nghe kích thước viewport vì FlowPane không tự chia đều thẻ khi cửa sổ đổi rộng. */
    private void setupStableGridWidth() {
        auctionScrollPane.viewportBoundsProperty().addListener((obs, oldBounds, newBounds) ->
                syncGridWidth(newBounds));
        Platform.runLater(() -> syncGridWidth(auctionScrollPane.getViewportBounds()));
    }

    /** Khóa chiều ngang lưới bằng viewport và tính lại bề rộng từng thẻ. */
    private void syncGridWidth(Bounds viewportBounds) {
        if (viewportBounds == null || viewportBounds.getWidth() <= 0) {
            return;
        }

        double width = viewportBounds.getWidth();

        // Trừ khoảng đệm hai bên trước khi tính chiều rộng thẻ
        double availableWidth = Math.max(3, width
                - auctionGrid.getPadding().getLeft()
                - auctionGrid.getPadding().getRight());

        auctionGrid.setMinWidth(width);
        auctionGrid.setPrefWidth(width);
        auctionGrid.setMaxWidth(width);
        auctionGrid.setPrefWrapLength(availableWidth);

        currentCardWidth = calculateCardWidth(availableWidth);

        auctionGrid.getChildren().forEach(node -> {
            if (node instanceof Region region) {
                applyCardWidth(region);
            }
        });
    }

    /** Chọn số cột sao cho mỗi thẻ vẫn rộng hơn MIN_CARD_WIDTH. */
    private double calculateCardWidth(double availableWidth) {
        int columns = (int) ((availableWidth + CARD_GAP) / (MIN_CARD_WIDTH + CARD_GAP));
        columns = Math.max(1, Math.min(MAX_CARD_COLUMNS, columns));
        return UiLayout.cardWidth(availableWidth, CARD_GAP, columns);
    }

    /** Ép min/pref/max của thẻ bằng nhau để FlowPane không kéo giãn lệch. */
    private void applyCardWidth(Region card) {
        card.setMinWidth(currentCardWidth);
        card.setPrefWidth(currentCardWidth);
        card.setMaxWidth(currentCardWidth);
    }

    /** Tải mọi phiên trên luồng nền, gom về một phiên đại diện mỗi vật phẩm rồi lọc. */
    private void loadAuctionsFromServer() {
        String currentToken = ClientSession.getInstance().getToken();
        if (currentToken == null) return;

        new Thread(() -> {
            try {
                AuctionClient client = new AuctionClient();
                List<AuctionDTO> list = client.getAuctions(currentToken);
                Platform.runLater(() -> {
                    // Một vật phẩm có thể có nhiều phiên cũ; lưới chỉ hiện phiên đại diện.
                    allAuctions = AuctionViewFilter.representativeAuctions(list);
                    applyFilters();
                });
            } catch (Exception e) {
                Platform.runLater(() -> System.out.println("Lỗi tải danh sách đấu giá: " + e.getMessage()));
            }
        }).start();
    }

    /** Enter trên ô tìm cũng chạy cùng bộ lọc với listener text. */
    @FXML
    private void handleSearch() {
        applyFilters();
    }

    /** Lọc theo seller / từ khóa / trạng thái; cập nhật số lượng trên từng chip. */
    private void applyFilters() {
        String keyword = searchField.getText() != null
                ? searchField.getText().trim().toLowerCase(Locale.ROOT)
                : "";

        List<AuctionDTO> scoped = allAuctions.stream()
                .filter(auction -> !myAuctionsOnly || matchesCurrentUser(auction))
                .filter(auction -> matchesKeyword(auction, keyword))
                .toList();
        refreshStatusChipCounts(scoped);
        List<AuctionDTO> filtered = scoped.stream()
                .filter(statusFilter::matches)
                .toList();
        renderGrid(filtered);
    }

    /** Bật hoặc tắt chế độ chỉ xem phiên do chính seller này tạo. */
    private void toggleMyAuctionsFilter() {
        myAuctionsOnly = !myAuctionsOnly;
        updateMyAuctionsButtonStyle();
        applyFilters();
    }

    /** Thêm class CSS active khi bộ lọc "phiên của tôi" đang bật. */
    private void updateMyAuctionsButtonStyle() {
        if (btnMyAuctions == null) {
            return;
        }
        btnMyAuctions.getStyleClass().remove("active");
        if (myAuctionsOnly) {
            btnMyAuctions.getStyleClass().add("active");
        }
    }

    /** Khớp không phân biệt hoa thường trên tiêu đề, tên vật phẩm hoặc họ tên seller. */
    private boolean matchesKeyword(AuctionDTO auction, String keyword) {
        if (keyword.isEmpty()) {
            return true;
        }

        String title = auction.getTitle() != null ? auction.getTitle() : "";
        String itemName = auction.getItem() != null && auction.getItem().getName() != null
                ? auction.getItem().getName()
                : "";
        String seller = UserDisplayNames.of(auction.getSeller());
        return title.toLowerCase(Locale.ROOT).contains(keyword)
                || itemName.toLowerCase(Locale.ROOT).contains(keyword)
                || seller.toLowerCase(Locale.ROOT).contains(keyword);
    }

    /** Phiên thuộc seller đang đăng nhập. */
    private boolean matchesCurrentUser(AuctionDTO auction) {
        String currentUserId = currentUserId();
        if (auction == null || currentUserId == null || currentUserId.isBlank()) {
            return false;
        }
        return ClientSession.getInstance().isSeller()
                && auction.getSeller() != null
                && currentUserId.equals(auction.getSeller().getId());
    }

    /** Id user trong session; chưa đăng nhập thì null. */
    private String currentUserId() {
        return ClientSession.getInstance().getCurrentUser() != null
                ? ClientSession.getInstance().getCurrentUser().getId()
                : null;
    }

    /** Xóa lưới cũ, dựng lại thẻ rồi căn lại bề rộng theo viewport hiện tại. */
    private void renderGrid(List<AuctionDTO> auctions) {
        auctionGrid.getChildren().clear();
        for (AuctionDTO item : auctions) {
            auctionGrid.getChildren().add(createAuctionCard(item));
        }
        syncGridWidth(auctionScrollPane.getViewportBounds());
    }

    /**
     * Thẻ phiên: tiêu đề, giá, badge trạng thái, giờ và seller.
     * Phiên OPEN thêm giờ bắt đầu. Bidder có nút đăng ký; vai trò khác chỉ xem chi tiết.
     */
    private VBox createAuctionCard(AuctionDTO item) {
        VBox card = new VBox(12);
        card.getStyleClass().add("auction-card");
        applyCardWidth(card);

        Label title = new Label(item.getTitle());
        title.setStyle("-fx-font-size: 17px; -fx-font-weight: bold;");
        title.getStyleClass().add("text-primary");
        title.setWrapText(true);

        Label price = new Label();
        CurrencyFormatter.setMoneyText(price, item.getCurrentPrice());
        price.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");
        price.getStyleClass().add("auction-list-price");

        AuctionStatus status = item.getStatus();
        Label statusBadge = new Label(ItemDtoLabels.auctionStatus(status));

        if (status == AuctionStatus.RUNNING) {
            statusBadge.getStyleClass().add("status-badge-running");
        } else if (status == AuctionStatus.FINISHED || status == AuctionStatus.PAID) {
            statusBadge.getStyleClass().add("status-badge-finished");
        } else {
            statusBadge.getStyleClass().add("status-badge-open");
        }

        statusBadge.setWrapText(true);
        VBox infoBox = new VBox(5);
        Label timeLabel = new Label("Kết thúc: " + formatTime(item.getEndTime()));
        Label sellerLabel = new Label("Người bán: " + UserDisplayNames.of(item.getSeller()));

        String subStyle = "-fx-font-size: 13px;";
        timeLabel.setStyle(subStyle);
        timeLabel.getStyleClass().add("text-secondary");
        sellerLabel.setStyle(subStyle);
        sellerLabel.getStyleClass().add("text-secondary");

        if (status == AuctionStatus.OPEN) {
            Label startTimeLabel = new Label("Bắt đầu: " + formatTime(item.getStartTime()));
            startTimeLabel.setStyle(subStyle);
            startTimeLabel.getStyleClass().add("text-secondary");
            UiLayout.wrap(startTimeLabel);
            infoBox.getChildren().addAll(startTimeLabel, timeLabel, sellerLabel);
        } else {
            infoBox.getChildren().addAll(timeLabel, sellerLabel);
        }

        UiLayout.wrap(title, price, timeLabel, sellerLabel);
        card.getChildren().addAll(title, price, statusBadge, infoBox);
        if (ClientSession.getInstance().isBidder()) {
            card.getChildren().add(createBidderActions(item, status));
        } else {
            Button btnDetail = new Button("Xem chi tiết");
            UiLayout.compactButton(btnDetail);
            btnDetail.setMaxWidth(Double.MAX_VALUE);
            btnDetail.setOnAction(e -> openAuctionDetail(btnDetail, item));
            card.getChildren().add(btnDetail);
        }
        return card;
    }

    /** Nút vào phòng đặt giá (chỉ RUNNING) và link xem chi tiết. */
    private VBox createBidderActions(AuctionDTO item, AuctionStatus status) {
        VBox actions = new VBox(6);

        Button registerButton = new Button("Đăng ký đấu giá");
        UiLayout.compactButton(registerButton);
        registerButton.setMaxWidth(Double.MAX_VALUE);
        // Chỉ phiên đang chạy mới cho vào màn đặt giá.
        registerButton.setDisable(status != AuctionStatus.RUNNING);
        registerButton.setOnAction(e -> openBiddingView(registerButton, item));

        Hyperlink detailLink = new Hyperlink("Xem chi tiết thông tin");
        detailLink.getStyleClass().add("auction-detail-link");
        detailLink.setWrapText(true);
        detailLink.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        detailLink.setOnAction(e -> openAuctionDetail(detailLink, item));

        HBox detailLinkBox = new HBox(detailLink);
        detailLinkBox.setAlignment(javafx.geometry.Pos.CENTER);
        detailLinkBox.setMaxWidth(Double.MAX_VALUE);

        actions.getChildren().addAll(registerButton, detailLinkBox);
        return actions;
    }

    /** Thay vùng giữa Dashboard bằng BiddingView của phiên được chọn. */
    private void openBiddingView(Node source, AuctionDTO item) {
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource("/fxml/BiddingView.fxml"));
            javafx.scene.Parent root = loader.load();

            BiddingController biddingController = loader.getController();
            biddingController.setAuctionId(item.getId());

            replaceContent(source, root);
        } catch (Exception ex) {
            System.out.println("Lỗi chuyển màn hình: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    /** Thay vùng giữa Dashboard bằng chi tiết phiên. */
    private void openAuctionDetail(Node source, AuctionDTO item) {
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource("/fxml/AuctionDetailView.fxml"));
            javafx.scene.Parent root = loader.load();

            AuctionDetailController detailController = loader.getController();
            detailController.setAuctionData(item.getId());

            replaceContent(source, root);
        } catch (Exception ex) {
            System.out.println("Lỗi chuyển màn hình: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    /**
     * Layout mới: HBox (sidebar + thẻ chính), nội dung nằm ở StackPane con thứ hai.
     * Layout cũ: BorderPane, nội dung là center.
     */
    private void replaceContent(Node source, javafx.scene.Parent root) {
        javafx.scene.Parent currentRoot = source.getScene().getRoot();
        if (currentRoot instanceof javafx.scene.layout.HBox) {
            javafx.scene.layout.VBox mainCard =
                    (javafx.scene.layout.VBox) ((javafx.scene.layout.HBox) currentRoot).getChildren().get(1);
            javafx.scene.layout.StackPane contentArea =
                    (javafx.scene.layout.StackPane) mainCard.getChildren().get(1);
            contentArea.getChildren().setAll(root);
        } else if (currentRoot instanceof javafx.scene.layout.BorderPane) {
            ((javafx.scene.layout.BorderPane) currentRoot).setCenter(root);
        } else {
            System.out.println("Dashboard layout khong khop.");
        }
    }

    /** dd/MM/yyyy HH:mm, hoặc "Chưa rõ" nếu server không gửi mốc thời gian. */
    private String formatTime(LocalDateTime time) {
        return time != null ? time.format(DISPLAY_TIME) : "Chưa rõ";
    }

    /** Null thành "Chưa rõ". */
    private String valueOrUnknown(String value) {
        return value != null ? value : "Chưa rõ";
    }
}
