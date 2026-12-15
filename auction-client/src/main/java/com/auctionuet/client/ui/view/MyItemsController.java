package com.auctionuet.client.ui.view;

import com.auctionuet.client.model.ClientSession;
import com.auctionuet.client.network.ItemClient;
import com.auctionuet.client.util.ItemDtoLabels;
import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import com.auctionuet.protocol.dto.response.item.ItemDTO;
import com.auctionuet.protocol.enums.AuctionStatus;
import com.auctionuet.protocol.enums.ItemApprovalStatus;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.shape.SVGPath;
import javafx.scene.control.ContentDisplay;
import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.RotateTransition;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Vật phẩm của người đang đăng nhập.
 * Seller tạo mới, gỡ, hoặc mở form tạo phiên khi sản phẩm đã duyệt và chưa có phiên đang chiếm.
 * Mỗi thẻ hiện trạng thái duyệt và trạng thái phiên mới nhất của vật phẩm.
 */

public class MyItemsController {
    /** Vật phẩm chưa từng gắn phiên nào. */
    private static final String NO_AUCTION_STATUS = "NOT_AUCTIONS";

    @FXML private FlowPane itemGrid;
    @FXML private Label statusLabel;
    @FXML private Button btnToggleCreate;
    @FXML private Button btnRefresh;
    @FXML private VBox createItemHost;
    @FXML private VBox itemListBox;
    @FXML private TextField searchField;

    private final ItemClient itemClient = new ItemClient();
    private List<ItemCardData> allItems = new ArrayList<>();
    private SVGPath refreshIcon;
    private RotateTransition refreshAnimation;

    // Chuyển đổi giữa form đăng sản phẩm và danh sách vật phẩm
    private void setCreateFormVisible(boolean visible) {
        createItemHost.setVisible(visible);
        createItemHost.setManaged(visible);

        itemListBox.setVisible(!visible);
        itemListBox.setManaged(!visible);

        btnRefresh.setVisible(!visible);
        btnRefresh.setManaged(!visible);

        // Chỉ hiện nút New khi seller đang xem danh sách
        boolean showNew = !visible && ClientSession.getInstance().isSeller();

        btnToggleCreate.setVisible(showNew);
        btnToggleCreate.setManaged(showNew);
        btnToggleCreate.setText("+ New");
    }

    /** Chỉ seller thấy nút tạo mới. Mở màn là tải danh sách vật phẩm. */
    @FXML
    public void initialize() {
        boolean seller = ClientSession.getInstance().isSeller();

        btnToggleCreate.setVisible(seller);
        btnToggleCreate.setManaged(seller);
        btnToggleCreate.setOnAction(e -> toggleCreateItemForm());

        setupRefreshAnimation();
        btnRefresh.setOnAction(e -> loadMyItems(true));

        setupFilters();
        loadMyItems();
    }

    /** Gõ hoặc Enter đều lọc lưới ngay, không cần nút tìm riêng. */
    private void setupFilters() {
        searchField.textProperty().addListener((obs, oldValue, newValue) -> applyFilters());
        searchField.setOnAction(e -> applyFilters());
    }

    /** Lần đầu bấm thì nạp form tạo vật phẩm; các lần sau chỉ hiện hoặc ẩn. */
    private void toggleCreateItemForm() {
        if (createItemHost.getChildren().isEmpty()) {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/CreateItemView.fxml"));

                Parent form = loader.load();
                CreateItemController controller = loader.getController();
                controller.setSuccessCallback(this::handleItemCreated);
                controller.setCancelCallback(this::hideCreateItemForm);

                // Tránh lồng hai ScrollPane vào nhau
                if (form instanceof ScrollPane scrollPane) {
                    Node content = scrollPane.getContent();
                    scrollPane.setContent(null);
                    createItemHost.getChildren().setAll(content);
                }
                else {
                    createItemHost.getChildren().setAll(form);
                }

            } catch (Exception e) {
                statusLabel.setText("Lỗi mở form tạo vật phẩm: " + e.getMessage());
                return;
            }
        }
        boolean visible = !createItemHost.isVisible();
        setCreateFormVisible(visible);
    }

    /** Tạo xong thì đóng form và tải lại lưới. */
    private void handleItemCreated() {
        hideCreateItemForm();
        statusLabel.setText("Đăng sản phẩm thành công. Đang tải lại danh sách...");
        loadMyItems();
    }

    /** Ẩn form tạo và trả chữ nút về "+  New". */
    private void hideCreateItemForm() {
        setCreateFormVisible(false);
    }

    /** Lấy vật phẩm của user rồi gắn trạng thái phiên mới nhất cho từng thẻ. */
    private void loadMyItems() {
        loadMyItems(false);
    }

    private void loadMyItems(boolean animate) {
        String token = ClientSession.getInstance().getToken();

        if (token == null) {
            statusLabel.setText("Bạn chưa đăng nhập.");
            return;
        }

        if (animate) {
            startRefreshAnimation();
            statusLabel.setText("Đang tải danh sách...");
        }

        new Thread(() -> {
            try {
                List<ItemDTO> items = itemClient.getMyItems(token);
                List<ItemCardData> loadedItems = loadItemCardData(token, items);

                Platform.runLater(() -> {allItems = loadedItems;applyFilters();});
            }
            catch (Exception e) {
                Platform.runLater(() -> statusLabel.setText("Lỗi tải vật phẩm: " + e.getMessage()));

            } finally {
                if (animate) {
                    Platform.runLater(this::stopRefreshAnimation);
                }
            }
        }).start();
    }

    /** Ghép mỗi ItemDTO với trạng thái phiên đại diện. */
    private List<ItemCardData> loadItemCardData(String token, List<ItemDTO> items) {
        List<ItemCardData> result = new ArrayList<>();
        if (items == null) {
            return result;
        }

        for (ItemDTO item : items) {
            result.add(new ItemCardData(item, loadAuctionStatus(token, item)));
        }
        return result;
    }

    /** Lịch sử phiên rỗng hoặc lỗi thì coi là chưa từng đấu giá. */
    private String loadAuctionStatus(String token, ItemDTO item) {
        try {
            List<AuctionDTO> auctions = itemClient.getItemAuctionHistory(token, item.getId());
            if (auctions == null || auctions.isEmpty()) {
                return NO_AUCTION_STATUS;
            }
            AuctionDTO representative = AuctionViewFilter.representativeAuction(auctions);
            return representative != null && representative.getStatus() != null
                    ? representative.getStatus().name()
                    : NO_AUCTION_STATUS;
        } catch (Exception e) {
            return NO_AUCTION_STATUS;
        }
    }

    /** Nút tìm trên FXML gọi cùng bộ lọc với ô nhập. */
    @FXML
    private void handleSearch() {
        applyFilters();
    }

    /** Lọc theo từ khóa đã chuẩn hóa chữ thường. */
    private void applyFilters() {
        String keyword = searchField.getText() != null
                ? searchField.getText().trim().toLowerCase(Locale.ROOT)
                : "";
        List<ItemCardData> filteredItems = allItems.stream()
                .filter(item -> matchesKeyword(item, keyword))
                .toList();
        renderItems(filteredItems);
    }

    /** Khớp tên, loại, tình trạng, trạng thái duyệt, trạng thái phiên hoặc thông số phụ. */
    private boolean matchesKeyword(ItemCardData item, String keyword) {
        if (keyword.isEmpty()) {
            return true;
        }

        ItemDTO dto = item.item();
        return text(dto.getName()).contains(keyword)
                || text(String.valueOf(dto.getType())).contains(keyword)
                || text(String.valueOf(dto.getCondition())).contains(keyword)
                || text(formatApprovalStatus(dto.getApprovalStatus())).contains(keyword)
                || text(item.auctionStatus()).contains(keyword)
                || text(extraFieldsText(dto.getExtraFields())).contains(keyword);
    }

    /** Null thành chuỗi rỗng chữ thường để contains không ném lỗi. */
    private String text(String value) {
        return value != null ? value.toLowerCase(Locale.ROOT) : "";
    }

    /** Vẽ lưới; phân biệt "chưa có vật phẩm" và "không khớp từ khóa". */
    private void renderItems(List<ItemCardData> items) {
        itemGrid.getChildren().clear();
        if (items == null || items.isEmpty()) {
            statusLabel.setText(allItems.isEmpty() ? "Bạn chưa có vật phẩm nào." : "Không có vật phẩm phù hợp.");
            return;
        }

        statusLabel.setText("");
        for (ItemCardData item : items) {
            itemGrid.getChildren().add(createItemCard(item));
        }
    }

    /** Thẻ: tên, giá, badge duyệt, badge phiên, thông số và nút lịch sử / tạo phiên / gỡ. */
    private VBox createItemCard(ItemCardData data) {
        ItemDTO item = data.item();
        VBox card = new VBox(11);
        card.getStyleClass().addAll("auction-card", "my-item-card");
        card.setPrefWidth(300);

        Label title = new Label(item.getName());
        title.getStyleClass().add("text-primary");
        title.setStyle("-fx-font-size: 17px; -fx-font-weight: bold;");
        title.setWrapText(true);

        Label price = new Label();
        CurrencyFormatter.setMoneyText(price, item.getStartingPrice());
        price.getStyleClass().add("text-accent");
        price.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");

        Label type = new Label("Loại: " + ItemDtoLabels.type(item.getType()));
        type.getStyleClass().add("text-secondary");
        type.setWrapText(true);
        type.setStyle("-fx-font-size: 13px;");

        Label condition = new Label("Tình trạng: " + ItemDtoLabels.condition(item.getCondition()));
        condition.getStyleClass().add("text-secondary");
        condition.setWrapText(true);
        condition.setStyle("-fx-font-size: 13px;");

        Label auctionStatusBadge = new Label(formatAuctionStatusBadge(data.auctionStatus()));
        applyAuctionStatusStyle(auctionStatusBadge, data.auctionStatus());
        Label approvalBadge = new Label(formatApprovalStatus(item.getApprovalStatus()));
        applyApprovalStatusStyle(approvalBadge, item.getApprovalStatus());

        VBox details = new VBox(6);
        details.getChildren().addAll(type, condition);
        details.getChildren().addAll(createExtraFieldLabels(item.getExtraFields()));

        VBox actions = new VBox(8);
        Button historyButton = new Button("Lịch sử");
        historyButton.getStyleClass().add("button");
        historyButton.setMaxWidth(Double.MAX_VALUE);
        historyButton.setStyle("-fx-font-size: 13px;");
        historyButton.setOnAction(e -> openItemHistory(historyButton, item));
        actions.getChildren().add(historyButton);

        if (ClientSession.getInstance().isSeller()) {
            Button createAuctionButton = new Button("Tạo phiên");
            createAuctionButton.getStyleClass().add("button");
            createAuctionButton.setMaxWidth(Double.MAX_VALUE);
            createAuctionButton.setStyle("-fx-font-size: 13px;");
            // Chưa duyệt thì không tạo phiên. Đã duyệt nhưng phiên còn mở/đang chạy/chờ trả cũng khóa nút.
            if (item.getApprovalStatus() != ItemApprovalStatus.APPROVED) {
                createAuctionButton.setText(item.getApprovalStatus() == ItemApprovalStatus.PENDING
                        ? "Chờ duyệt"
                        : "Bị từ chối");
                createAuctionButton.setDisable(true);
            } else if (isBlockingAuctionStatus(data.auctionStatus())) {
                createAuctionButton.setText("Đã có phiên");
                createAuctionButton.setDisable(true);
            } else {
                createAuctionButton.setOnAction(e -> openCreateAuction(item));
            }

            Button deleteButton = new Button("Gỡ");
            deleteButton.getStyleClass().add("button");
            deleteButton.setMaxWidth(Double.MAX_VALUE);
            deleteButton.setStyle("-fx-background-color: #e94560; -fx-font-size: 13px;");
            deleteButton.setOnAction(e -> archiveItem(item));

            actions.getChildren().addAll(createAuctionButton, deleteButton);
        }

        card.getChildren().addAll(title, price, approvalBadge, auctionStatusBadge, details, actions);
        return card;
    }

    /** Nhãn tiếng Việt của trạng thái duyệt. */
    private String formatApprovalStatus(ItemApprovalStatus status) {
        return switch (status) {
            case PENDING -> "Chờ duyệt";
            case APPROVED -> "Đã duyệt";
            case REJECTED -> "Bị từ chối";
        };
    }

    /** Đổi màu huy hiệu theo trạng thái duyệt vật phẩm. */
    private void applyApprovalStatusStyle(Label badge, ItemApprovalStatus status) {
        if (status == ItemApprovalStatus.APPROVED) {
            badge.getStyleClass().add("status-badge-running");
        } else if (status == ItemApprovalStatus.REJECTED) {
            badge.getStyleClass().add("status-badge-canceled");
        } else {
            badge.getStyleClass().add("status-badge-open");
        }
    }

    /** Hiển thị trạng thái phiên bằng tiếng Việt. */
    private String formatAuctionStatusBadge(String auctionStatus) {
        if (NO_AUCTION_STATUS.equals(auctionStatus)) {
            return "Chưa có phiên đấu giá";
        }

        if (auctionStatus == null) {
            return "Chưa rõ";
        }

        try {
            return ItemDtoLabels.auctionStatus(
                    AuctionStatus.valueOf(auctionStatus));
        } catch (IllegalArgumentException e) {
            return "Chưa rõ";
        }
    }

    /** OPEN, RUNNING, WAITING_PAYMENT thì không cho tạo phiên mới. */
    private boolean isBlockingAuctionStatus(String auctionStatus) {
        try {
            return AuctionViewFilter.isBlockingStatus(AuctionStatus.valueOf(auctionStatus));
        } catch (Exception e) {
            return false;
        }
    }

    /** RUNNING nổi bật; FINISHED/PAID màu kết thúc; trạng thái còn lại màu chờ. */
    private void applyAuctionStatusStyle(Label badge, String auctionStatus) {
        if ("RUNNING".equals(auctionStatus)) {
            badge.getStyleClass().add("status-badge-running");
        } else if ("FINISHED".equals(auctionStatus) || "PAID".equals(auctionStatus)) {
            badge.getStyleClass().add("status-badge-finished");
        } else {
            badge.getStyleClass().add("status-badge-open");
        }
    }

    /** Mỗi extraField thành một nhãn nhỏ trên thẻ. */
    private List<Label> createExtraFieldLabels(Map<String, Object> extraFields) {
        List<Label> labels = new ArrayList<>();
        if (extraFields == null || extraFields.isEmpty()) {
            return labels;
        }

        for (Map.Entry<String, Object> entry : extraFields.entrySet()) {
            Label label = new Label(ItemDtoLabels.fieldLine(entry.getKey(), formatExtraFieldValue(entry.getValue())));
            label.getStyleClass().add("text-detail");
            label.setWrapText(true);
            label.setStyle("-fx-font-size: 12px;");
            labels.add(label);
        }
        return labels;
    }

    /** Số nguyên bỏ phần .0. */
    private String formatExtraFieldValue(Object value) {
        if (value instanceof Number number) {
            double doubleValue = number.doubleValue();
            if (doubleValue == Math.rint(doubleValue)) {
                return String.format("%.0f", doubleValue);
            }
        }
        return value != null ? value.toString() : "";
    }

    /** Nối key và value thành một chuỗi để ô tìm có thể khớp thông số phụ. */
    private String extraFieldsText(Map<String, Object> extraFields) {
        if (extraFields == null || extraFields.isEmpty()) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (Map.Entry<String, Object> entry : extraFields.entrySet()) {
            builder.append(entry.getKey()).append(' ').append(entry.getValue()).append(' ');
        }
        return builder.toString();
    }

    /** Gỡ vật phẩm trên server rồi tải lại danh sách. */
    private void archiveItem(ItemDTO item) {
        String token = ClientSession.getInstance().getToken();
        new Thread(() -> {
            try {
                itemClient.deleteItem(token, item.getId());
                Platform.runLater(() -> {
                    statusLabel.setText("Đã gỡ vật phẩm: " + item.getName());
                    loadMyItems();
                });
            } catch (Exception e) {
                Platform.runLater(() -> statusLabel.setText("Lỗi gỡ vật phẩm: " + e.getMessage()));
            }
        }).start();
    }

    /** Mở lịch sử phiên của vật phẩm trong vùng nội dung Dashboard. */
    private void openItemHistory(Button source, ItemDTO item) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/ItemHistoryView.fxml"));
            Parent root = loader.load();
            ItemHistoryController controller = loader.getController();
            controller.setItem(item);

            Parent currentRoot = source.getScene().getRoot();
            if (currentRoot instanceof HBox) {
                VBox mainCard = (VBox) ((HBox) currentRoot).getChildren().get(1);
                javafx.scene.layout.StackPane contentArea =
                        (javafx.scene.layout.StackPane) mainCard.getChildren().get(1);
                contentArea.getChildren().setAll(root);
            }
        } catch (Exception e) {
            statusLabel.setText("Lỗi mở lịch sử vật phẩm: " + e.getMessage());
        }
    }

    /** Mở form tạo phiên và chọn sẵn vật phẩm vừa bấm. */
    private void openCreateAuction(ItemDTO item) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/CreateAuctionView.fxml"));
            Parent root = loader.load();
            CreateAuctionController controller = loader.getController();
            controller.setInitialItemId(item.getId());

            Parent currentRoot = itemGrid.getScene().getRoot();
            if (currentRoot instanceof HBox) {
                VBox mainCard = (VBox) ((HBox) currentRoot).getChildren().get(1);
                javafx.scene.layout.StackPane contentArea =
                        (javafx.scene.layout.StackPane) mainCard.getChildren().get(1);
                contentArea.getChildren().setAll(root);
            }
        } catch (Exception e) {
            statusLabel.setText("Lỗi mở màn tạo phiên: " + e.getMessage());
        }
    }

    /** Dữ liệu một thẻ: vật phẩm và mã trạng thái phiên đại diện. */
    private record ItemCardData(ItemDTO item, String auctionStatus) {
    }

    // Thiết lập hiệu ứng xoay cho biểu tượng làm mới
    private void setupRefreshAnimation() {
        refreshIcon = new SVGPath();

        refreshIcon.setContent(
                "M 20 7 A 8 8 0 1 0 20 17 " +
                        "M 20 2 L 20 7 L 15 7"
        );

        refreshIcon.getStyleClass().add("refresh-icon");
        refreshIcon.setMouseTransparent(true);

        // Tách biểu tượng khỏi phần khung của nút
        btnRefresh.setText("");
        btnRefresh.setGraphic(refreshIcon);
        btnRefresh.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);

        refreshAnimation = new RotateTransition(
                Duration.millis(850),
                refreshIcon
        );

        refreshAnimation.setFromAngle(0);
        refreshAnimation.setToAngle(360);
        refreshAnimation.setInterpolator(Interpolator.LINEAR);
        refreshAnimation.setCycleCount(Animation.INDEFINITE);
    }
    // Bắt đầu hiệu ứng khi tải lại danh sách
    private void startRefreshAnimation() {
        btnRefresh.setDisable(true);
        refreshAnimation.playFromStart();
    }

    // Dừng hiệu ứng sau khi tải xong danh sách
    private void stopRefreshAnimation() {
        refreshAnimation.stop();
        refreshIcon.setRotate(0);
        btnRefresh.setDisable(false);
    }
}
