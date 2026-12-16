package com.auctionuet.client.ui.view;

import com.auctionuet.client.model.ClientSession;
import com.auctionuet.client.network.ItemClient;
import com.auctionuet.client.network.ImageLoader;
import com.auctionuet.client.util.ItemDtoLabels;
import com.auctionuet.client.util.UserDisplayNames;
import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import com.auctionuet.protocol.dto.response.item.ItemDTO;
import com.auctionuet.protocol.dto.response.item.StockHistoryDTO;
import com.auctionuet.protocol.dto.response.user.UserDTO;
import com.auctionuet.protocol.enums.StockChangeType;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Chi tiết một vật phẩm và bảng các phiên đấu giá từng gắn với nó.
 * Dữ liệu phiên được sắp theo thời gian kết thúc, thiếu thì dùng thời điểm bắt đầu.
 */
public class ItemHistoryController {
    private static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String FILTER_ALL = "Tất cả";
    private static final String FILTER_IN = "Thêm hàng";
    private static final String FILTER_OUT = "Rút hàng";

    @FXML private Label quantityLabel, nameLabel, ownerLabel, typeLabel, specLabel, conditionLabel, descriptionLabel, statusLabel, imagePlaceholderLabel;
    @FXML private Label countLabel;
    @FXML private ImageView productImageView;
    @FXML private TableView<StockHistoryDTO> stockTable;
    @FXML private TableColumn<StockHistoryDTO, String> stockTimeCol, stockQtyCol, stockTypeCol;
    @FXML private TableView<AuctionDTO> soldTable;
    @FXML private TableColumn<AuctionDTO, String> soldTitleCol, soldPriceCol, soldQtyCol, soldTimeCol;
    @FXML private Button btnTabStock, btnTabSold;
    @FXML private Button btnBack;
    @FXML private ComboBox<String> stockFilterCombo;
    @FXML private TextField auctionSearchField;

    private final ItemClient itemClient = new ItemClient();
    private ItemDTO currentItem;
    private final List<StockHistoryDTO> allStock = new ArrayList<>();
    private final List<AuctionDTO> allSold = new ArrayList<>();
    private boolean stockTabActive = true;

    @FXML
    public void initialize() {
        setupStockTable();
        setupSoldTable();
        UiLayout.tableTooltips(stockTimeCol, stockQtyCol, stockTypeCol);
        UiLayout.tableTooltips(soldTitleCol, soldPriceCol, soldQtyCol, soldTimeCol);
        stockTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        soldTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        stockTable.getColumns().forEach(column -> column.setReorderable(false));
        soldTable.getColumns().forEach(column -> column.setReorderable(false));
        setupToolbar();
        selectTab(true);
    }

    @FXML
    private void showStockTab() {
        selectTab(true);
    }

    @FXML
    private void showSoldTab() {
        selectTab(false);
    }

    private void selectTab(boolean stock) {
        stockTabActive = stock;
        styleTab(btnTabStock, stock);
        styleTab(btnTabSold, !stock);
        showOnly(stock ? stockTable : soldTable, stock ? soldTable : stockTable);
        stockFilterCombo.setVisible(stock);
        stockFilterCombo.setManaged(stock);
        auctionSearchField.setVisible(!stock);
        auctionSearchField.setManaged(!stock);
        applyFilters();
    }

    private void styleTab(Button tab, boolean active) {
        tab.getStyleClass().removeAll("history-tab-active", "history-tab-inactive");
        tab.getStyleClass().add(active ? "history-tab-active" : "history-tab-inactive");

        // Giữ animation nhưng không làm 2 tab lệch bề ngang
        tab.setScaleX(1.0);
        tab.setScaleY(active ? 1.04 : 1.0);
        tab.setTranslateY(active ? -1.0 : 0.0);
    }

    private void showOnly(Node shown, Node hidden) {
        shown.setVisible(true);
        shown.setManaged(true);
        hidden.setVisible(false);
        hidden.setManaged(false);
    }

    public void setItem(ItemDTO item) {
        this.currentItem = item;
        updateItemInfo(item);
        loadHistory();
    }

    @FXML
    private void handleBack() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/MyItemsView.fxml"));
            Parent root = loader.load();

            Parent currentRoot = btnBack.getScene().getRoot();
            if (currentRoot instanceof HBox) {
                VBox mainCard = (VBox) ((HBox) currentRoot).getChildren().get(1);
                StackPane contentArea = (StackPane) mainCard.getChildren().get(1);
                contentArea.getChildren().setAll(root);
            }
        } catch (Exception e) {
            statusLabel.setText("Lỗi quay lại danh sách vật phẩm: " + e.getMessage());
        }
    }

    private void updateItemInfo(ItemDTO item) {
        if (item == null) {
            statusLabel.setText("Không tìm thấy vật phẩm.");
            return;
        }

        nameLabel.setText("Vật phẩm: " + item.getName());
        ownerLabel.setText("Chủ sở hữu: " + UserDisplayNames.of(item.getSeller()));
        typeLabel.setText("Loại: " + ItemDtoLabels.type(item.getType()));
        conditionLabel.setText("Tình trạng: " + ItemDtoLabels.condition(item.getCondition()));
        quantityLabel.setText("Tồn kho: " + item.getQuantity());
        descriptionLabel.setText("Mô tả: " + (item.getDescription() == null || item.getDescription().isBlank()
                ? "--"
                : item.getDescription()));
        specLabel.setText(buildSpecsText(item));
        ImageLoader.loadImage(productImageView, imagePlaceholderLabel, item.getImageUrl());
    }

    private void loadHistory() {
        String token = ClientSession.getInstance().getToken();
        if (token == null || currentItem == null) {
            statusLabel.setText("Bạn chưa đăng nhập.");
            return;
        }

        statusLabel.setText("Đang tải lịch sử vật phẩm...");
        new Thread(() -> {
            try {
                List<StockHistoryDTO> stock = itemClient.getStockHistory(token, currentItem.getId());
                List<AuctionDTO> auctions = itemClient.getItemAuctionHistory(token, currentItem.getId());
                Platform.runLater(() -> render(stock, auctions));
            } catch (Exception e) {
                Platform.runLater(() -> statusLabel.setText("Lỗi tải lịch sử vật phẩm: " + e.getMessage()));
            }
        }).start();
    }

    private void setupToolbar() {
        stockFilterCombo.setItems(FXCollections.observableArrayList(FILTER_ALL, FILTER_IN, FILTER_OUT));
        stockFilterCombo.getSelectionModel().select(FILTER_ALL);
        stockFilterCombo.setOnAction(e -> applyFilters());
        auctionSearchField.textProperty().addListener((o, a, b) -> applyFilters());
    }

    private void setupStockTable() {
        stockTimeCol.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(formatTime(cell.getValue().getCreatedAt())));
        stockQtyCol.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(String.valueOf(Math.abs(cell.getValue().getQuantity()))));
        stockTypeCol.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(typeLabelOf(cell.getValue())));
    }

    private void setupSoldTable() {
        soldTitleCol.setCellValueFactory(cell -> new ReadOnlyStringWrapper(valueOrUnknown(cell.getValue().getTitle())));
        soldPriceCol.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(CurrencyFormatter.format(cell.getValue().getCurrentPrice())));
        soldQtyCol.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(String.valueOf(cell.getValue().getQuantity())));
        soldTimeCol.setCellValueFactory(cell -> new ReadOnlyStringWrapper(formatTime(soldTime(cell.getValue()))));
    }

    private void render(List<StockHistoryDTO> stock, List<AuctionDTO> auctions) {
        allStock.clear();
        allStock.addAll(ItemHistoryRows.stock(stock));
        allSold.clear();
        allSold.addAll(ItemHistoryRows.sold(auctions));
        refreshStatusSummary();
        applyFilters();
    }

    private void applyFilters() {
        if (stockTabActive) {
            List<StockHistoryDTO> rows = ItemHistoryRows.stock(allStock, selectedStockType());
            stockTable.getItems().setAll(rows);
            countLabel.setText(rows.size() + " lượt");
            return;
        }
        String query = auctionSearchField.getText();
        List<AuctionDTO> rows = ItemHistoryRows.sold(allSold, query);
        soldTable.getItems().setAll(rows);
        countLabel.setText(rows.size() + " lượt đã bán");
    }

    private StockChangeType selectedStockType() {
        String selected = stockFilterCombo.getSelectionModel().getSelectedItem();
        if (FILTER_IN.equals(selected)) {
            return StockChangeType.IN;
        }
        if (FILTER_OUT.equals(selected)) {
            return StockChangeType.OUT;
        }
        return null;
    }

    private void refreshStatusSummary() {
        long added = allStock.stream().filter(r -> ItemHistoryRows.resolvedType(r) == StockChangeType.IN).count();
        long withdrawn = allStock.stream().filter(r -> ItemHistoryRows.resolvedType(r) == StockChangeType.OUT).count();
        statusLabel.setText("Tổng thay đổi: thêm " + added + " lần, rút " + withdrawn
                + " lần, đã bán " + allSold.size() + " phiên.");
    }

    private static String typeLabelOf(StockHistoryDTO row) {
        return ItemHistoryRows.resolvedType(row) == StockChangeType.OUT ? "rút ra" : "thêm vào";
    }

    private LocalDateTime soldTime(AuctionDTO auction) {
        return auction.getPaidAt() != null ? auction.getPaidAt() : auction.getEndTime();
    }

    private String formatTime(LocalDateTime time) {
        return time != null ? time.format(DISPLAY_TIME) : "Chưa rõ";
    }

    private String valueOrUnknown(String value) {
        return value != null && !value.isBlank() ? value : "Chưa rõ";
    }


    private String buildSpecsText(ItemDTO item) {
        if (item == null || item.getExtraFields() == null || item.getExtraFields().isEmpty()) {
            return "Thông số: --";
        }

        StringBuilder sb = new StringBuilder("Thông số:");
        item.getExtraFields().forEach((key, value) -> {
            sb.append("\n• ")
                    .append(ItemDtoLabels.fieldName(key))
                    .append(": ")
                    .append(formatExtraValue(value));
        });

        return sb.toString();
    }

    private String formatExtraValue(Object value) {
        if (value instanceof Number number) {
            double d = number.doubleValue();
            if (d == Math.rint(d)) {
                return String.format("%.0f", d);
            }
        }
        return value != null ? value.toString() : "--";
    }
}
