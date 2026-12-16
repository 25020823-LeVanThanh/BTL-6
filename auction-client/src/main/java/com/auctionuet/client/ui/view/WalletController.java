package com.auctionuet.client.ui.view;

import com.auctionuet.client.model.ClientSession;
import com.auctionuet.client.network.AuctionClient;
import com.auctionuet.client.network.WalletClient;
import com.auctionuet.client.util.CurrencyInputHelper;
import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import com.auctionuet.protocol.dto.response.transaction.TransactionDTO;
import com.auctionuet.protocol.dto.response.wallet.WalletResponseDTO;
import com.auctionuet.protocol.enums.TransactionType;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Ví của người dùng: số dư, thống kê giao dịch theo loại, tìm theo tên phiên,
 * nạp tiền qua popup QR và rút tiền trực tiếp.
 */
public class WalletController {
    private static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    @FXML private Label balanceLabel;
    @FXML private Label frozenLabel;
    @FXML private Label totalLabel;
    @FXML private Label statDepositLabel;
    @FXML private Label statWithdrawLabel;
    @FXML private Label statPaymentLabel;

    @FXML private TextField depositAmountField;
    @FXML private Button depositBtn;
    @FXML private TextField withdrawAmountField;
    @FXML private TextField txSearchField;
    @FXML private Label statusLabel;
    @FXML private ListView<String> transactionListView;
    @FXML private FlowPane txFilterBar;

    private final WalletClient walletClient = new WalletClient();
    private final AuctionClient auctionClient = new AuctionClient();
    private List<TransactionDTO> allTransactions = new ArrayList<>();
    private Map<String, String> auctionTitles = Map.of();
    private WalletTxFilter typeFilter = WalletTxFilter.ALL;
    private final Map<WalletTxFilter, Button> typeButtons = new LinkedHashMap<>();

    @FXML
    public void initialize() {
        UiLayout.wrap(balanceLabel, frozenLabel, totalLabel, statusLabel);
        UiLayout.listTooltips(transactionListView);
        setupTypeFilters();
        if (txSearchField != null) {
            txSearchField.textProperty().addListener((o, a, b) -> applyTxFilters());
            txSearchField.setOnAction(e -> applyTxFilters());
        }
        loadWalletInfo();
        loadTransactionHistory();
        CurrencyInputHelper.setupCurrencyInput(depositAmountField);
        CurrencyInputHelper.setupCurrencyInput(withdrawAmountField);
    }

    private void setupTypeFilters() {
        if (txFilterBar == null) {
            return;
        }
        txFilterBar.getChildren().clear();
        typeButtons.clear();
        for (WalletTxFilter filter : WalletTxFilter.VALUES) {
            Button chip = new Button(filter.chipText(0));
            chip.getStyleClass().add("payment-filter-chip");
            chip.setOnAction(e -> selectTypeFilter(filter));
            typeButtons.put(filter, chip);
            txFilterBar.getChildren().add(chip);
        }
        updateTypeFilterStyles();
    }

    private void selectTypeFilter(WalletTxFilter filter) {
        typeFilter = filter;
        updateTypeFilterStyles();
        applyTxFilters();
    }

    private void updateTypeFilterStyles() {
        typeButtons.forEach((filter, button) -> {
            button.getStyleClass().remove("active");
            if (filter == typeFilter) {
                button.getStyleClass().add("active");
            }
        });
    }

    @FXML
    private void handleTxSearch() {
        applyTxFilters();
    }

    private void loadWalletInfo() {
        String token = ClientSession.getInstance().getToken();
        if (token == null) {
            return;
        }
        new Thread(() -> {
            try {
                WalletResponseDTO walletInfo = walletClient.getWallet(token);
                Platform.runLater(() -> {
                    renderWallet(walletInfo);
                    statusLabel.setText("");
                });
            } catch (Exception e) {
                Platform.runLater(() -> statusLabel.setText("Lỗi tải ví: " + e.getMessage()));
            }
        }).start();
    }

    private void loadTransactionHistory() {
        String token = ClientSession.getInstance().getToken();
        if (token == null || transactionListView == null) {
            return;
        }
        new Thread(() -> {
            try {
                List<TransactionDTO> transactions = walletClient.getMyTransactions(token);
                Map<String, String> titles = loadAuctionTitles(token, transactions);
                Platform.runLater(() -> {
                    allTransactions = transactions != null ? transactions : List.of();
                    auctionTitles = titles;
                    applyTxFilters();
                });
            } catch (Exception e) {
                Platform.runLater(() ->
                        transactionListView.getItems().setAll("Lỗi tải lịch sử: " + e.getMessage()));
            }
        }).start();
    }

    /** Cập nhật chip đếm + tổng tiền, rồi lọc danh sách theo loại / tên phiên. */
    private void applyTxFilters() {
        String keyword = txSearchField != null ? txSearchField.getText() : "";
        List<TransactionDTO> scoped = allTransactions.stream()
                .filter(tx -> WalletTxFilter.matchesAuctionKeyword(tx, keyword, auctionTitles))
                .toList();
        refreshTypeChipCounts(scoped);
        renderStats(scoped);
        List<TransactionDTO> filtered = scoped.stream()
                .filter(typeFilter::matchesType)
                .toList();
        renderTransactions(filtered, auctionTitles);
    }

    private void refreshTypeChipCounts(List<TransactionDTO> scoped) {
        typeButtons.forEach((filter, button) ->
                button.setText(filter.chipText(WalletTxFilter.count(scoped, filter))));
    }

    private void renderStats(List<TransactionDTO> scoped) {
        if (statDepositLabel == null) {
            return;
        }
        CurrencyFormatter.setMoneyText(statDepositLabel, "Tổng nạp: ",
                WalletTxFilter.sumAmount(scoped, TransactionType.DEPOSIT));
        CurrencyFormatter.setMoneyText(statWithdrawLabel, "Tổng rút: ",
                WalletTxFilter.sumAmount(scoped, TransactionType.WITHDRAW));
        CurrencyFormatter.setMoneyText(statPaymentLabel, "Tổng thanh toán: ",
                WalletTxFilter.sumAmount(scoped, TransactionType.PAYMENT));
    }

    @FXML
    private void handleOpenDepositPopup() {
        String amountText = depositAmountField.getText().replace(",", "").trim();
        if (amountText.isEmpty()) {
            statusLabel.setText("Vui lòng nhập số tiền cần nạp.");
            return;
        }
        try {
            double amount = Double.parseDouble(amountText);
            if (amount <= 0) {
                statusLabel.setText("Số tiền phải lớn hơn 0.");
                return;
            }
            openDepositPopup(amount);
        } catch (NumberFormatException ex) {
            statusLabel.setText("Số tiền không hợp lệ.");
        }
    }

    private void openDepositPopup(double amount) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/PaymentCheckoutView.fxml"));
            Parent root = loader.load();
            PaymentCheckoutController controller = loader.getController();
            controller.setDepositData(amount, wallet -> {
                renderWallet(wallet);
                statusLabel.setText("Nạp tiền thành công!");
                statusLabel.setStyle("-fx-text-fill: #22c55e;");
                depositAmountField.clear();
                loadTransactionHistory();
            });

            Stage popup = new Stage();
            popup.setTitle("Nạp tiền");
            popup.initModality(Modality.WINDOW_MODAL);
            Window owner = depositBtn != null && depositBtn.getScene() != null
                    ? depositBtn.getScene().getWindow()
                    : null;
            if (owner != null) {
                popup.initOwner(owner);
            }
            Scene scene = new Scene(root, 980, 680);
            ThemeManager.getInstance().applyTheme(scene);
            popup.setScene(scene);
            popup.setResizable(false);
            popup.show();
        } catch (Exception e) {
            statusLabel.setText("Lỗi mở giao diện nạp tiền: " + e.getMessage());
            statusLabel.setStyle("-fx-text-fill: #dc2626;");
        }
    }

    @FXML
    private void handleWithdraw() {
        String amountText = withdrawAmountField.getText().replace(",", "").trim();
        if (amountText.isEmpty()) {
            statusLabel.setText("Vui lòng nhập số tiền cần rút.");
            return;
        }
        try {
            double amount = Double.parseDouble(amountText);
            if (amount <= 0) {
                statusLabel.setText("Số tiền phải lớn hơn 0.");
                return;
            }
            String token = ClientSession.getInstance().getToken();
            new Thread(() -> {
                try {
                    WalletResponseDTO newWallet = walletClient.withdraw(token, amount);
                    Platform.runLater(() -> {
                        renderWallet(newWallet);
                        statusLabel.setText("Rút tiền thành công!");
                        statusLabel.setStyle("-fx-text-fill: #22c55e;");
                        withdrawAmountField.clear();
                        loadTransactionHistory();
                    });
                } catch (Exception e) {
                    Platform.runLater(() -> {
                        statusLabel.setText("Lỗi rút tiền: " + e.getMessage());
                        statusLabel.setStyle("-fx-text-fill: #dc2626;");
                    });
                }
            }).start();
        } catch (NumberFormatException ex) {
            statusLabel.setText("Số tiền không hợp lệ.");
            statusLabel.setStyle("-fx-text-fill: #dc2626;");
        }
    }

    private void renderWallet(WalletResponseDTO wallet) {
        double balance = wallet != null ? wallet.getBalance() : 0.0;
        double frozen = wallet != null ? wallet.getFrozenBalance() : 0.0;
        double total = wallet != null ? wallet.getTotalBalance() : 0.0;
        CurrencyFormatter.setMoneyText(balanceLabel, balance);
        CurrencyFormatter.setMoneyText(frozenLabel, frozen);
        CurrencyFormatter.setMoneyText(totalLabel, total);
    }

    private Map<String, String> loadAuctionTitles(String token, List<TransactionDTO> transactions) {
        if (transactions == null || transactions.isEmpty()) {
            return Map.of();
        }
        Set<String> auctionIds = transactions.stream()
                .map(TransactionDTO::getAuctionId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (auctionIds.isEmpty()) {
            return Map.of();
        }
        try {
            List<AuctionDTO> auctions = auctionClient.getAuctions(token);
            Map<String, String> titles = new HashMap<>();
            for (AuctionDTO auction : auctions) {
                if (auction != null && auctionIds.contains(auction.getId())) {
                    titles.put(auction.getId(), valueOrUnknown(auction.getTitle()));
                }
            }
            return titles;
        } catch (Exception ignored) {
            return Map.of();
        }
    }

    private void renderTransactions(List<TransactionDTO> transactions, Map<String, String> titles) {
        transactionListView.getItems().clear();
        if (transactions == null || transactions.isEmpty()) {
            transactionListView.getItems().add("Không có giao dịch phù hợp.");
            return;
        }
        for (TransactionDTO transaction : transactions) {
            transactionListView.getItems().add(formatTransactionLine(transaction, titles));
        }
    }

    private String formatTransactionLine(TransactionDTO transaction, Map<String, String> titles) {
        String time = transaction.getCreatedAt() != null
                ? transaction.getCreatedAt().format(DISPLAY_TIME)
                : "Chưa rõ";
        String auctionTitle = auctionTitleOf(transaction, titles);
        String auctionText = transaction.getAuctionId() != null ? " | Phiên: " + auctionTitle : "";
        return String.format(
                "%s | %s | %s%s%s",
                time,
                transaction.getType(),
                CurrencyFormatter.format(transaction.getAmount()),
                auctionText,
                readableDescription(transaction, auctionTitle));
    }

    private String auctionTitleOf(TransactionDTO transaction, Map<String, String> titles) {
        if (transaction == null || transaction.getAuctionId() == null) {
            return "Chưa rõ";
        }
        String title = titles != null ? titles.get(transaction.getAuctionId()) : null;
        return valueOrUnknown(title);
    }

    private String readableDescription(TransactionDTO transaction, String auctionTitle) {
        if (transaction == null || transaction.getDescription() == null || transaction.getDescription().isBlank()) {
            return "";
        }
        String description = transaction.getDescription();
        if (transaction.getAuctionId() != null) {
            description = description.replace(transaction.getAuctionId(), auctionTitle);
        }
        return " | " + description;
    }

    private String valueOrUnknown(String value) {
        return value != null && !value.isBlank() ? value : "Chưa rõ";
    }
}
