package com.auctionuet.client.ui.view;

import com.auctionuet.client.model.ClientSession;
import com.auctionuet.client.network.AuctionClient;
import com.auctionuet.client.network.ImageLoader;
import com.auctionuet.client.network.ItemClient;
import com.auctionuet.client.util.ItemDtoLabels;
import com.auctionuet.client.util.UserDisplayNames;
import com.auctionuet.client.ui.util.UiMessages;
import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import com.auctionuet.protocol.dto.response.item.ItemDTO;
import com.auctionuet.protocol.enums.AuctionStatus;
import com.auctionuet.protocol.enums.ItemApprovalStatus;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.layout.StackPane;
import com.auctionuet.client.ui.util.QuantitySpinners;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.MouseEvent;
import javafx.scene.shape.SVGPath;
import javafx.scene.control.ContentDisplay;
import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.RotateTransition;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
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
    @FXML private FlowPane bidderFilterBar;

    // Overlay (đen - vàng) thay cho cửa sổ xác nhận
    @FXML private StackPane archiveOverlay, outOfStockOverlay, restockOverlay, deliveryOverlay;
    @FXML private Label archiveMessage, outOfStockMessage, restockTitle, restockMessage, restockError;
    @FXML private Label deliveryAuctionLabel, deliveryError;
    @FXML private TextField deliveryNameField, deliveryAddressField, deliveryPhoneField;
    @FXML private Button archiveYesBtn;
    @FXML private Button restockYesBtn;
    @FXML private Button deliveryYesBtn;
    @FXML private Spinner<Integer> restockSpinner;

    private final ItemClient itemClient = new ItemClient();
    private final AuctionClient auctionClient = new AuctionClient();
    private List<ItemCardData> allItems = new ArrayList<>();
    private List<AuctionDTO> allWonAuctions = new ArrayList<>();
    private AuctionDTO deliveryTarget;
    private BidderWonItems.Filter bidderFilter = BidderWonItems.Filter.ALL;
    private final Map<BidderWonItems.Filter, Button> bidderFilterButtons = new LinkedHashMap<>();
    private SVGPath refreshIcon;
    private RotateTransition refreshAnimation;
    /** Số lượng đang nhập ở overlay thêm/rút (ghi nhận khi gõ, không bị kẹp). */
    private int stockTypedQty = 1;
    private int withdrawStockCap = 1;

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
        UiLayout.wrap(statusLabel);
        boolean seller = ClientSession.getInstance().isSeller();

        btnToggleCreate.setVisible(seller);
        btnToggleCreate.setManaged(seller);
        btnToggleCreate.setOnAction(e -> toggleCreateItemForm());

        setupRefreshAnimation();
        btnRefresh.setOnAction(e -> loadMyItems(true));

        setupFilters();
        QuantitySpinners.setup(restockSpinner, 1, 100_000, 1);
        loadMyItems();
    }

    /** Gõ hoặc Enter đều lọc lưới ngay; bidder thêm chip trạng thái bên trái ô tìm. */
    private void setupFilters() {
        searchField.textProperty().addListener((obs, oldValue, newValue) -> applyFilters());
        searchField.setOnAction(e -> applyFilters());
        setupBidderFilters();
    }

    private void setupBidderFilters() {
        boolean bidder = ClientSession.getInstance().isBidder();
        if (bidderFilterBar == null) {
            return;
        }
        bidderFilterBar.setVisible(bidder);
        bidderFilterBar.setManaged(bidder);
        if (!bidder) {
            return;
        }
        bidderFilterBar.getChildren().clear();
        bidderFilterButtons.clear();
        for (BidderWonItems.Filter filter : BidderWonItems.Filter.values()) {
            Button chip = new Button(filter.chipText(0));
            chip.getStyleClass().add("payment-filter-chip");
            chip.setOnAction(e -> selectBidderFilter(filter));
            bidderFilterButtons.put(filter, chip);
            bidderFilterBar.getChildren().add(chip);
        }
        updateBidderFilterStyles();
    }

    private void selectBidderFilter(BidderWonItems.Filter filter) {
        bidderFilter = filter;
        updateBidderFilterStyles();
        applyFilters();
    }

    private void updateBidderFilterStyles() {
        bidderFilterButtons.forEach((filter, button) -> {
            button.getStyleClass().remove("active");
            if (filter == bidderFilter) {
                button.getStyleClass().add("active");
            }
        });
    }

    /** Đếm theo từ khóa hiện tại (trước khi lọc chip trạng thái). */
    private void refreshBidderFilterCounts(String keyword) {
        List<AuctionDTO> scoped = allWonAuctions.stream()
                .filter(auction -> BidderWonItems.matchesKeyword(auction, keyword))
                .toList();
        bidderFilterButtons.forEach((filter, button) ->
                button.setText(filter.chipText(BidderWonItems.count(scoped, filter))));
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

        if (ClientSession.getInstance().isBidder()) {
            loadWonAuctions(token, animate);
            return;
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

    /** Bidder: các phiên đã thắng (chờ thanh toán hoặc đã trả). */
    private void loadWonAuctions(String token, boolean animate) {
        new Thread(() -> {
            try {
                String userId = ClientSession.getInstance().getCurrentUser().getId();
                List<AuctionDTO> won = BidderWonItems.ofWinner(auctionClient.getAuctions(token), userId);
                Platform.runLater(() -> {
                    allWonAuctions = won;
                    allItems = List.of();
                    applyFilters();
                });
            } catch (Exception e) {
                Platform.runLater(() -> statusLabel.setText("Lỗi tải vật phẩm thắng: " + e.getMessage()));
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
        if (ClientSession.getInstance().isBidder()) {
            refreshBidderFilterCounts(keyword);
            renderWonItems(BidderWonItems.filterAndSort(allWonAuctions, bidderFilter, keyword));
            return;
        }
        List<ItemCardData> filteredItems = allItems.stream()
                .filter(item -> matchesKeyword(item, keyword))
                .toList();
        renderItems(filteredItems);
    }

    private void renderWonItems(List<AuctionDTO> auctions) {
        itemGrid.getChildren().clear();
        if (auctions == null || auctions.isEmpty()) {
            statusLabel.setText(allWonAuctions.isEmpty()
                    ? "Bạn chưa thắng vật phẩm nào."
                    : "Không có vật phẩm phù hợp.");
            return;
        }
        statusLabel.setText("");
        for (AuctionDTO auction : auctions) {
            itemGrid.getChildren().add(createWonItemCard(auction));
        }
    }

    /** Thẻ bidder: Thanh toán → Giao hàng → Xác nhận → Đã giao. */
    private VBox createWonItemCard(AuctionDTO auction) {
        VBox card = new VBox(12);
        card.getStyleClass().addAll("auction-card", "my-item-card");
        card.setPrefWidth(280);
        card.getChildren().addAll(wonImageBlock(auction), wonInfoBlock(auction), wonActionButton(auction));
        return card;
    }

    private StackPane wonImageBlock(AuctionDTO auction) {
        StackPane box = new StackPane();
        box.setPrefHeight(160);
        box.setMinHeight(160);
        box.setMaxHeight(160);
        box.setStyle("-fx-background-color: rgba(0,0,0,0.35); -fx-background-radius: 10;");
        ImageView image = new ImageView();
        image.setFitWidth(260);
        image.setFitHeight(150);
        image.setPreserveRatio(true);
        Label placeholder = new Label("Không có ảnh");
        placeholder.getStyleClass().add("text-secondary");
        box.getChildren().addAll(placeholder, image);
        String url = auction.getItem() != null ? auction.getItem().getImageUrl() : null;
        ImageLoader.loadImage(image, placeholder, url);
        return box;
    }

    private VBox wonInfoBlock(AuctionDTO auction) {
        VBox info = new VBox(6);
        Label title = new Label(auction.getTitle() != null ? auction.getTitle() : "Phiên đấu giá");
        title.getStyleClass().add("text-primary");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        title.setWrapText(true);
        Label price = new Label();
        CurrencyFormatter.setMoneyText(price, "Giá thắng: ", auction.getCurrentPrice());
        price.getStyleClass().add("text-accent");
        price.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");
        Label quantity = wonQuantityLabel(auction);
        Label status = new Label(ItemDtoLabels.auctionStatus(auction.getStatus()));
        status.getStyleClass().add(auction.getStatus() == AuctionStatus.PAID
                ? "status-badge-finished"
                : "status-badge-open");
        Label seller = new Label("Người bán: " + UserDisplayNames.of(auction.getSeller()));
        seller.getStyleClass().add("text-secondary");
        seller.setStyle("-fx-font-size: 13px;");
        UiLayout.wrap(title, price, quantity, seller);
        status.setWrapText(true);
        info.getChildren().addAll(title, price, quantity, status, seller);
        VBox.setVgrow(info, Priority.ALWAYS);
        return info;
    }

    private Label wonQuantityLabel(AuctionDTO auction) {
        Label quantity = new Label("Số lượng: " + Math.max(1, auction.getQuantity()));
        quantity.getStyleClass().add("text-secondary");
        quantity.setStyle("-fx-font-size: 13px;");
        return quantity;
    }

    private Button wonActionButton(AuctionDTO auction) {
        BidderWonItems.Action action = BidderWonItems.actionOf(auction);
        Button button = new Button();
        button.setMaxWidth(Double.MAX_VALUE);
        UiLayout.compactButton(button);
        button.setContentDisplay(ContentDisplay.LEFT);
        button.setAlignment(Pos.CENTER);
        button.setGraphicTextGap(10);
        applyWonActionStyle(button, action);
        bindWonAction(button, auction, action);
        return button;
    }

    private void bindWonAction(Button button, AuctionDTO auction, BidderWonItems.Action action) {
        if (action == BidderWonItems.Action.PAY) {
            button.setOnAction(e -> openPaymentsPage(button));
        } else if (action == BidderWonItems.Action.DELIVER) {
            button.setOnAction(e -> showDeliveryForm(auction));
        } else if (action == BidderWonItems.Action.CONFIRM) {
            button.setOnAction(e -> confirmDelivery(auction, button));
        } else {
            button.setDisable(true);
            button.setOpacity(0.55);
        }
    }

    private void applyWonActionStyle(Button button, BidderWonItems.Action action) {
        Label icon = new Label(wonActionIcon(action));
        icon.getStyleClass().add("icon-font");
        icon.setStyle("-fx-font-size: 14px;");
        button.setGraphic(icon);
        button.setText(wonActionText(action));
        button.setStyle("-fx-background-color: #d6ae58; -fx-text-fill: #1a1000; -fx-font-weight: bold;");
    }

    private static String wonActionIcon(BidderWonItems.Action action) {
        return switch (action) {
            case PAY -> "💳";
            case DELIVER -> "🚚";
            case CONFIRM -> "📦";
            case DELIVERED -> "✓";
        };
    }

    private static String wonActionText(BidderWonItems.Action action) {
        return switch (action) {
            case PAY -> "Thanh toán";
            case DELIVER -> "Giao hàng";
            case CONFIRM -> "Xác nhận đơn hàng";
            case DELIVERED -> "Đã giao";
        };
    }

    private void confirmDelivery(AuctionDTO auction, Button button) {
        String token = ClientSession.getInstance().getToken();
        button.setDisable(true);
        new Thread(() -> {
            try {
                auctionClient.confirmDelivery(token, auction.getId());
                Platform.runLater(this::loadMyItems);
            } catch (Exception e) {
                Platform.runLater(() -> {
                    button.setDisable(false);
                    statusLabel.setText(e.getMessage());
                });
            }
        }, "confirm-delivery").start();
    }

    private void openPaymentsPage(Node source) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/fxml/PaymentView.fxml"));
            replaceDashboardContent(source, root);
        } catch (Exception e) {
            statusLabel.setText("Lỗi mở trang thanh toán: " + e.getMessage());
        }
    }

    private void showDeliveryForm(AuctionDTO auction) {
        deliveryTarget = auction;
        deliveryAuctionLabel.setText("Phiên: " + (auction.getTitle() != null ? auction.getTitle() : auction.getId()));
        deliveryNameField.clear();
        deliveryAddressField.clear();
        deliveryPhoneField.clear();
        deliveryError.setText("");
        deliveryYesBtn.setOnAction(e -> submitDelivery());
        MyItemsOverlays.show(deliveryOverlay);
    }

    private void submitDelivery() {
        if (deliveryTarget == null) {
            return;
        }
        String name = deliveryNameField.getText() != null ? deliveryNameField.getText().trim() : "";
        String address = deliveryAddressField.getText() != null ? deliveryAddressField.getText().trim() : "";
        String phone = deliveryPhoneField.getText() != null ? deliveryPhoneField.getText().trim() : "";
        if (name.isEmpty() || address.isEmpty() || phone.isEmpty()) {
            deliveryError.setText("Vui lòng nhập đủ tên, địa chỉ và số điện thoại.");
            return;
        }
        String token = ClientSession.getInstance().getToken();
        deliveryYesBtn.setDisable(true);
        new Thread(() -> {
            try {
                auctionClient.requestDelivery(token, deliveryTarget.getId(), name, address, phone);
                Platform.runLater(() -> {
                    closeOverlays();
                    deliveryYesBtn.setDisable(false);
                    loadMyItems();
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    deliveryYesBtn.setDisable(false);
                    deliveryError.setText(e.getMessage());
                });
            }
        }, "request-delivery").start();
    }

    private void replaceDashboardContent(Node source, Parent root) {
        Parent currentRoot = source.getScene().getRoot();
        if (currentRoot instanceof HBox) {
            VBox mainCard = (VBox) ((HBox) currentRoot).getChildren().get(1);
            StackPane contentArea = (StackPane) mainCard.getChildren().get(1);
            contentArea.getChildren().setAll(root);
        }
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

        Label quantity = createQuantityLabel(item);
        VBox actions = createActions(data);

        UiLayout.wrap(title, price, quantity);
        approvalBadge.setWrapText(true);
        auctionStatusBadge.setWrapText(true);
        card.getChildren().addAll(title, price, quantity, approvalBadge, auctionStatusBadge, details, actions);
        return card;
    }

    private Label createQuantityLabel(ItemDTO item) {
        boolean out = item.getQuantity() <= 0;
        Label label = new Label(out ? "Hết hàng" : "Số lượng: " + item.getQuantity());
        label.getStyleClass().add(out ? "item-out-of-stock-badge" : "text-secondary");
        label.setStyle("-fx-font-size: 13px;");
        return label;
    }

    /** Seller: Tạo phiên → Thêm hàng → Rút hàng → Lịch sử → Gỡ. Người khác chỉ có Lịch sử. */
    private VBox createActions(ItemCardData data) {
        ItemDTO item = data.item();
        VBox actions = new VBox(8);
        Button history = actionButton("Lịch sử", null);
        history.setOnAction(e -> openItemHistory(history, item));
        if (!ClientSession.getInstance().isSeller()) {
            actions.getChildren().add(history);
            return actions;
        }
        Button restock = actionButton("Thêm hàng", null);
        restock.setOnAction(e -> showStockAdjust(item, true));
        Button withdraw = actionButton("Rút hàng", null);
        withdraw.setOnAction(e -> showStockAdjust(item, false));
        Button delete = dangerActionButton("Gỡ");
        delete.setOnAction(e -> showArchive(item));
        actions.getChildren().addAll(createAuctionButton(data), restock, withdraw, history, delete);
        return actions;
    }

    private Button actionButton(String text, String style) {
        Button button = new Button(text);
        UiLayout.compactButton(button);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setStyle(style != null ? style : "-fx-font-size: 13px;");
        return button;
    }

    private Button dangerActionButton(String text) {
        Button button = actionButton(text, "-fx-font-size: 13px;");
        button.getStyleClass().add("button-danger");
        return button;
    }

    /** Chưa duyệt / đã có phiên thì khóa; hết hàng thì bấm hiện overlay thông báo. */
    private Button createAuctionButton(ItemCardData data) {
        ItemDTO item = data.item();
        Button button = actionButton("Tạo phiên", null);
        if (item.getApprovalStatus() != ItemApprovalStatus.APPROVED) {
            button.setText(item.getApprovalStatus() == ItemApprovalStatus.PENDING ? "Chờ duyệt" : "Bị từ chối");
            button.setDisable(true);
        } else if (isBlockingAuctionStatus(data.auctionStatus())) {
            button.setText("Đã có phiên");
            button.setDisable(true);
        } else {
            button.setOnAction(e -> onCreateAuction(item));
        }
        return button;
    }

    private void onCreateAuction(ItemDTO item) {
        if (item.getQuantity() <= 0) {
            showOutOfStock(item);
            return;
        }
        openCreateAuction(item);
    }

    private void showArchive(ItemDTO item) {
        archiveMessage.setText("Bạn có chắc muốn gỡ \"" + item.getName() + "\"?");
        archiveYesBtn.setOnAction(e -> {
            MyItemsOverlays.hide(archiveOverlay);
            archiveItem(item);
        });
        MyItemsOverlays.show(archiveOverlay);
    }

    private void showOutOfStock(ItemDTO item) {
        outOfStockMessage.setText(
                "Sản phẩm đã hết hàng, vui lòng nhập thêm hàng để tiếp tục tạo phiên");
        MyItemsOverlays.show(outOfStockOverlay);
    }

    private void showStockAdjust(ItemDTO item, boolean add) {
        restockTitle.setText(add ? "Thêm hàng" : "Rút hàng");
        restockMessage.setText(add ? "Nhập số lượng muốn thêm" : "Nhập số lượng muốn rút");
        restockError.setText("");
        int stock = Math.max(0, item.getQuantity());
        stockTypedQty = 1;
        withdrawStockCap = Math.max(1, stock);
        // max cao để gõ tay không bị JavaFX kẹp; mũi tên rút bị chặn riêng theo tồn kho
        QuantitySpinners.setup(restockSpinner, 1, 100_000, 1);
        bindStockTypedCapture();
        boolean empty = !add && stock <= 0;
        restockError.setText(empty ? "Vật phẩm đã hết hàng, không thể rút." : "");
        restockYesBtn.setDisable(empty);
        restockYesBtn.setOnAction(e -> submitStockAdjust(item, add));
        MyItemsOverlays.show(restockOverlay);
        if (!add) {
            Platform.runLater(() -> bindWithdrawArrowCap(restockSpinner, withdrawStockCap));
        }
    }

    private void bindStockTypedCapture() {
        restockSpinner.getEditor().setOnKeyReleased(e -> {
            int parsed = QuantitySpinners.parseEditor(restockSpinner);
            if (parsed >= 0) {
                stockTypedQty = parsed;
            }
        });
        if (restockSpinner.getProperties().putIfAbsent("stockTypedValueBound", Boolean.TRUE) == null) {
            restockSpinner.valueProperty().addListener((o, a, b) -> {
                if (b != null && !restockSpinner.getEditor().isFocused()) {
                    stockTypedQty = b;
                }
            });
        }
        if (restockYesBtn.getProperties().putIfAbsent("stockTypedPressBound", Boolean.TRUE) == null) {
            restockYesBtn.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> {
                int parsed = QuantitySpinners.parseEditor(restockSpinner);
                if (parsed >= 0) {
                    stockTypedQty = parsed;
                }
            });
        }
    }

    private void bindWithdrawArrowCap(Spinner<Integer> spinner, int stockCap) {
        Node inc = spinner.lookup(".increment-arrow-button");
        if (inc == null) {
            return;
        }
        inc.getProperties().put("withdrawCap", stockCap);
        if (inc.getProperties().putIfAbsent("withdrawCapBound", Boolean.TRUE) != null) {
            return;
        }
        inc.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> {
            Object capObj = inc.getProperties().get("withdrawCap");
            int cap = capObj instanceof Number n ? n.intValue() : Integer.MAX_VALUE;
            Integer value = spinner.getValue();
            if (value != null && value >= cap) {
                e.consume();
            }
        });
    }

    private void submitStockAdjust(ItemDTO item, boolean add) {
        int parsed = QuantitySpinners.parseEditor(restockSpinner);
        // Lấy max(số đã gõ, số trên ô) — tránh ô bị kẹp về tồn kho rồi trừ nhầm
        int qty = Math.max(stockTypedQty, Math.max(parsed, 0));
        if (qty < 1) {
            restockError.setText("Vui lòng nhập số nguyên lớn hơn 0.");
            return;
        }
        if (!add && qty > item.getQuantity()) {
            MyItemsOverlays.hide(restockOverlay);
            showWithdrawOverStockNotice();
            return;
        }
        MyItemsOverlays.hide(restockOverlay);
        adjustStock(item, qty, add);
    }

    private void showWithdrawOverStockNotice() {
        outOfStockMessage.setText("Số lượng rút hàng vượt quá số lượng tồn kho");
        MyItemsOverlays.show(outOfStockOverlay);
    }

    private void adjustStock(ItemDTO item, int quantity, boolean add) {
        String token = ClientSession.getInstance().getToken();
        new Thread(() -> {
            try {
                ItemDTO updated = add
                        ? itemClient.restockItem(token, item.getId(), quantity)
                        : itemClient.withdrawItem(token, item.getId(), quantity);
                Platform.runLater(() -> {
                    statusLabel.setText((add ? "Đã thêm " : "Đã rút ") + quantity
                            + " sản phẩm: " + item.getName()
                            + " (tồn kho: " + updated.getQuantity() + ")");
                    loadMyItems();
                });
            } catch (Exception e) {
                Platform.runLater(() -> statusLabel.setText(
                        (add ? "Lỗi thêm hàng: " : "Lỗi rút hàng: ") + e.getMessage()));
            }
        }).start();
    }

    @FXML
    private void closeOverlays() {
        MyItemsOverlays.hide(archiveOverlay);
        MyItemsOverlays.hide(outOfStockOverlay);
        MyItemsOverlays.hide(restockOverlay);
        MyItemsOverlays.hide(deliveryOverlay);
        restockYesBtn.setDisable(false);
        if (deliveryYesBtn != null) {
            deliveryYesBtn.setDisable(false);
        }
        deliveryTarget = null;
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

    /** OPEN/RUNNING thì không cho tạo phiên mới; WAITING_PAYMENT vẫn tạo nếu còn tồn kho. */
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
                Platform.runLater(() -> {
                    String message = e.getMessage();
                    if ("Product already has an auction".equals(message)) {
                        message = "Không thể gỡ vật phẩm đã có phiên đấu giá.";
                    } else {
                        message = "Lỗi gỡ vật phẩm: " + message;
                    }

                    UiMessages.error(statusLabel, message);
                });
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
