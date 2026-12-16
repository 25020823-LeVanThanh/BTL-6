package com.auctionuet.client.ui.view;

import com.auctionuet.client.model.ClientSession;
import com.auctionuet.client.network.AdminClient;
import com.auctionuet.client.network.AuctionClient;
import com.auctionuet.protocol.dto.response.admin.AdminUserDTO;
import com.auctionuet.protocol.dto.response.admin.FinancialSummaryDTO;
import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import com.auctionuet.protocol.dto.response.transaction.TransactionDTO;
import com.auctionuet.protocol.enums.TransactionType;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.PieChart;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Tổng quan tài chính của admin: số dư khả dụng, số dư đóng băng, doanh thu phạt
 * và bảng giao dịch toàn hệ thống. Lọc lại chỉ tải bảng, không tải lại tổng quan.
 */
public class AdminFinancialController {
    private static final String ALL_TYPES = "Tất cả giao dịch";
    private static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @FXML private Label availableBalanceLabel;
    @FXML private Label frozenBalanceLabel;
    @FXML private Label penaltyRevenueLabel;
    @FXML private Label statusLabel;
    @FXML private ComboBox<String> typeFilter;
    @FXML private TextField userSearchField;
    @FXML private TableView<TransactionDTO> transactionTable;
    @FXML private TableColumn<TransactionDTO, String> timeColumn;
    @FXML private TableColumn<TransactionDTO, String> userColumn;
    @FXML private TableColumn<TransactionDTO, String> typeColumn;
    @FXML private TableColumn<TransactionDTO, String> amountColumn;
    @FXML private TableColumn<TransactionDTO, String> auctionColumn;
    @FXML private TableColumn<TransactionDTO, String> descriptionColumn;
    @FXML private PieChart typePieChart;
    @FXML private VBox typeLegendBox;

    private final AdminClient adminClient = new AdminClient();
    private final AuctionClient auctionClient = new AuctionClient();
    private List<AdminUserDTO> cachedUsers = List.of();

    @FXML
    public void initialize() {
        setupTableLayout();
        setupTypeFilter();
        setupColumns();
        UiLayout.tableTooltips(timeColumn, userColumn, typeColumn, amountColumn, auctionColumn, descriptionColumn);
        UiLayout.wrap(statusLabel);
        loadDashboard();
    }

    private void setupTableLayout() {
        transactionTable.setColumnResizePolicy(features -> {
            if (features.getColumn() != null) {
                return false;
            }
            return TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS.call(features);
        });
        transactionTable.getColumns().forEach(column -> {
            column.setReorderable(false);
            column.setStyle("-fx-alignment: CENTER;");
        });
    }

    private void setupTypeFilter() {
        List<String> types = new ArrayList<>();
        types.add(ALL_TYPES);
        Arrays.stream(TransactionType.values()).map(Enum::name).forEach(types::add);
        typeFilter.setItems(FXCollections.observableArrayList(types));
        typeFilter.setValue(ALL_TYPES);
    }

    private void setupColumns() {
        timeColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(formatTime(cell.getValue())));
        userColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getUsernameSnapshot()));
        typeColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(AdminTxDisplay.typeText(cell.getValue().getType())));
        amountColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(AdminTxDisplay.amountText(cell.getValue())));
        auctionColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(AdminTxDisplay.auctionText(cell.getValue())));
        descriptionColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(valueOrDash(cell.getValue().getDescription())));
    }

    @FXML
    private void handleFilter() {
        loadTransactions();
    }

    @FXML
    private void handleReset() {
        typeFilter.setValue(ALL_TYPES);
        userSearchField.clear();
        loadTransactions();
    }

    @FXML
    private void handleRefresh() {
        loadDashboard();
    }

    private void loadDashboard() {
        String token = ClientSession.getInstance().getToken();
        if (token == null) {
            statusLabel.setText("Phiên đăng nhập không hợp lệ.");
            return;
        }
        TransactionType selectedType = selectedType();
        String typedUser = userSearchField.getText();
        statusLabel.setText("Đang tải dữ liệu tài chính...");
        new Thread(() -> {
            try {
                FinancialSummaryDTO summary = adminClient.getFinancialSummary(token);
                List<AdminUserDTO> users = adminClient.getUsers(token, null, null, null);
                String userId = resolveUserId(users, typedUser);
                if (userId != null && userId.isEmpty()) {
                    Platform.runLater(() -> showUserNotFound(summary, users));
                    return;
                }
                List<TransactionDTO> transactions = loadEnrichedTransactions(token, userId, selectedType);
                Platform.runLater(() -> {
                    renderSummary(summary);
                    cachedUsers = users != null ? users : List.of();
                    showTransactions(transactions);
                });
            } catch (Exception e) {
                Platform.runLater(() -> statusLabel.setText("Lỗi: " + e.getMessage()));
            }
        }, "admin-financial-load").start();
    }

    private void loadTransactions() {
        String token = ClientSession.getInstance().getToken();
        if (token == null) {
            statusLabel.setText("Phiên đăng nhập không hợp lệ.");
            return;
        }
        String typedUser = userSearchField.getText();
        String userId = resolveUserId(cachedUsers, typedUser);
        if (userId != null && userId.isEmpty()) {
            showUserNotFound(null, cachedUsers);
            return;
        }
        TransactionType type = selectedType();
        statusLabel.setText("Đang lọc giao dịch...");
        new Thread(() -> {
            try {
                List<TransactionDTO> transactions = loadEnrichedTransactions(token, userId, type);
                Platform.runLater(() -> showTransactions(transactions));
            } catch (Exception e) {
                Platform.runLater(() -> statusLabel.setText("Lỗi: " + e.getMessage()));
            }
        }, "admin-financial-filter").start();
    }

    private List<TransactionDTO> loadEnrichedTransactions(
            String token, String userId, TransactionType type) throws Exception {
        List<TransactionDTO> transactions = adminClient.getGlobalTransactions(token, userId, type);
        AdminTxEnricher.enrich(transactions, safeAuctions(token));
        return transactions;
    }

    private List<AuctionDTO> safeAuctions(String token) {
        try {
            List<AuctionDTO> auctions = auctionClient.getAuctions(token);
            return auctions != null ? auctions : List.of();
        } catch (Exception ignored) {
            return List.of();
        }
    }

    private void showTransactions(List<TransactionDTO> transactions) {
        transactionTable.setItems(FXCollections.observableArrayList(transactions));
        statusLabel.setText("Có " + transactions.size() + " giao dịch.");
        renderTypeStats(transactions);
    }

    private void showUserNotFound(FinancialSummaryDTO summary, List<AdminUserDTO> users) {
        if (summary != null) {
            renderSummary(summary);
        }
        if (users != null) {
            cachedUsers = users;
        }
        transactionTable.setItems(FXCollections.observableArrayList());
        statusLabel.setText("Không tìm thấy người dùng.");
        renderTypeStats(List.of());
    }

    private void renderTypeStats(List<TransactionDTO> transactions) {
        AdminTxTypeChart.render(typePieChart, typeLegendBox, AdminTxTypeStats.from(transactions));
    }

    private void renderSummary(FinancialSummaryDTO summary) {
        CurrencyFormatter.setMoneyText(availableBalanceLabel, summary.getAvailableBalanceTotal());
        CurrencyFormatter.setMoneyText(frozenBalanceLabel, summary.getFrozenBalanceTotal());
        CurrencyFormatter.setMoneyText(penaltyRevenueLabel, summary.getPenaltyRevenueTotal());
    }

    /** null = tất cả; "" = gõ rồi nhưng không khớp user. */
    static String resolveUserId(List<AdminUserDTO> users, String typed) {
        if (typed == null || typed.isBlank()) {
            return null;
        }
        String key = typed.trim().toLowerCase(Locale.ROOT);
        if (users == null || users.isEmpty()) {
            return "";
        }
        for (AdminUserDTO user : users) {
            if (user.getUsername() != null && user.getUsername().equalsIgnoreCase(key)) {
                return user.getId();
            }
        }
        for (AdminUserDTO user : users) {
            if (user.getUsername() != null
                    && user.getUsername().toLowerCase(Locale.ROOT).contains(key)) {
                return user.getId();
            }
        }
        return "";
    }

    private TransactionType selectedType() {
        String value = typeFilter.getValue();
        return value == null || ALL_TYPES.equals(value) ? null : TransactionType.valueOf(value);
    }

    private String formatTime(TransactionDTO transaction) {
        return transaction.getCreatedAt() != null
                ? transaction.getCreatedAt().format(DISPLAY_TIME)
                : "-";
    }

    private String valueOrDash(String value) {
        return value != null && !value.isBlank() ? value : "-";
    }
}
