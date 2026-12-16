package com.auctionuet.client.ui.view;

import com.auctionuet.client.ui.util.AntiSnipingBanner;
import com.auctionuet.client.ui.util.InAppConfirm;
import com.auctionuet.client.model.ClientSession;
import com.auctionuet.client.network.AdminClient;
import com.auctionuet.client.network.AuctionClient;
import com.auctionuet.client.network.ImageLoader;
import com.auctionuet.client.network.BidClient;
import com.auctionuet.client.network.ServerConnection;
import com.auctionuet.client.util.ItemDtoLabels;
import com.auctionuet.client.util.UserDisplayNames;
import com.auctionuet.protocol.PushActionType;
import com.auctionuet.protocol.PushMessage;
import com.auctionuet.protocol.dto.push.PushEvents;
import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import com.auctionuet.protocol.dto.response.bid.BidDTO;
import com.auctionuet.protocol.dto.response.user.UserDTO;
import com.auctionuet.protocol.enums.AuctionStatus;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXMLLoader;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.Node;

import com.auctionuet.client.util.CurrencyInputHelper;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Chi tiết một phiên: thông tin vật phẩm, lịch sử giá, biểu đồ và các hành động theo vai trò.
 * Seller của phiên OPEN được bắt đầu sớm. Người thắng ở WAITING_PAYMENT được trả tiền.
 * Admin được hủy khi phiên còn OPEN, RUNNING hoặc WAITING_PAYMENT.
 * Các trạng thái còn đổi được thì đăng ký push để cập nhật giá và kết thúc ngay trên màn hình.
 */
public class AuctionDetailController {
    private static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter BID_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    @FXML private Label nameLabel, sellerLabel, quantityLabel, typeLabel, conditionLabel, descriptionLabel;
    @FXML private Label currentPriceLabel, leaderLabel, timeLeftLabel, statusLabel;
    @FXML private Label cancelReasonLabel, imagePlaceholderLabel;
    @FXML private ImageView productImageView;

    @FXML private TableView<BidDTO> bidHistoryTable;
    @FXML private TableColumn<BidDTO, String> bidderCol, amountCol, timeCol;
    @FXML private VBox bidPriceChartBox;
    @FXML private LineChart<Number, Number> bidPriceChart;

    @FXML private Button btnStartAuction;
    @FXML private Button btnBack;
    @FXML private HBox antiSnipingSlot;
    @FXML private HBox actionArea;
    @FXML private HBox biddingArea;
    @FXML private VBox specBox;
    @FXML private TextField bidAmountField;
    @FXML private Button btnPlaceBid;
    @FXML private Label bidErrorLabel;
    @FXML private VBox paymentArea;
    @FXML private Button btnPayAuction;
    @FXML private Label paymentInfoLabel, paymentErrorLabel;
    @FXML private VBox adminCancelArea;
    @FXML private Button btnAdminCancelAuction;
    @FXML private Button btnSellerCancelAuction;
    @FXML private Label adminCancelErrorLabel;

    private String currentAuctionId;
    /** Đã gửi subscribe cho phiên này, tránh đăng ký push trùng khi tải lại dữ liệu. */
    private boolean subscribed;
    private final BidClient bidClient = new BidClient();
    private final AuctionClient auctionClient = new AuctionClient();
    private final AdminClient adminClient = new AdminClient();
    private final XYChart.Series<Number, Number> bidPriceSeries = new XYChart.Series<>();
    private AuctionDTO currentAuction;

    /** Gắn nút đặt giá, thanh toán, bảng lịch sử, biểu đồ và ô nhập tiền có dấu phẩy. */
    @FXML
    public void initialize() {
        UiLayout.wrap(nameLabel, sellerLabel, quantityLabel, conditionLabel, descriptionLabel,
                currentPriceLabel, leaderLabel, timeLeftLabel, bidErrorLabel,
                paymentInfoLabel, paymentErrorLabel, adminCancelErrorLabel);
        btnPlaceBid.setOnAction(e -> handlePlaceBid());
        btnPayAuction.setOnAction(e -> handlePayAuction());
        bidHistoryTable.setColumnResizePolicy(features -> {
            if (features.getColumn() != null) {
                return false;
            }
            return TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS
                    .call(features);
        });

        bidHistoryTable.getColumns().forEach(column -> {
            column.setReorderable(false);
        });
        setupBidHistoryTable();
        setupBidPriceChart();
        CurrencyInputHelper.setupCurrencyInput(bidAmountField);
        adminCancelErrorLabel.setVisible(false);
        adminCancelErrorLabel.setManaged(false);
    }

    /** Màn danh sách truyền id vào sau khi FXML load xong. */
    public void setAuctionData(String auctionId) {
        this.currentAuctionId = auctionId;
        String token = ClientSession.getInstance().getToken();

        btnStartAuction.setVisible(false);
        btnStartAuction.setManaged(false);
        actionArea.setVisible(false);
        actionArea.setManaged(false);
        biddingArea.setVisible(false);
        biddingArea.setManaged(false);
        bidErrorLabel.setVisible(false);
        paymentArea.setVisible(false);
        paymentArea.setManaged(false);
        paymentErrorLabel.setText("");
        adminCancelArea.setVisible(false);
        adminCancelArea.setManaged(false);
        btnAdminCancelAuction.setDisable(false);
        showAdminCancelError("");
        cancelReasonLabel.setVisible(false);
        cancelReasonLabel.setManaged(false);
        specBox.getChildren().clear();
        bidHistoryTable.getItems().clear();
        bidPriceSeries.getData().clear();

        new Thread(() -> {
            try {
                AuctionDTO dto = auctionClient.getAuctionDetail(token, auctionId);

                Platform.runLater(() -> {
                    updateUI(dto);
                    loadBidHistory();
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    clearStatusBadgeStyle();
                    statusLabel.setText("Lỗi lấy chi tiết: " + e.getMessage());
                    statusLabel.setTextFill(javafx.scene.paint.Color.RED);
                });
            }
        }).start();
    }

    /** Điền nhãn, ảnh, nút theo vai trò và đăng ký push nếu phiên còn đổi trạng thái. */
    private void updateUI(AuctionDTO dto) {
        this.currentAuction = dto;
        nameLabel.setText(dto.getTitle());
        sellerLabel.setText("Người bán: " + UserDisplayNames.of(dto.getSeller()));
        quantityLabel.setText("Số lượng: " + Math.max(1, dto.getQuantity()));
        CurrencyFormatter.setMoneyText(currentPriceLabel, "Giá hiện tại: ", dto.getCurrentPrice());

        AuctionStatus status = dto.getStatus();
        renderStatusBadge(status);
        if (status == AuctionStatus.OPEN) {
            timeLeftLabel.setText("Bắt đầu: " + formatTime(dto.getStartTime()) + " | Kết thúc: " + formatTime(dto.getEndTime()));
        } else {
            timeLeftLabel.setText("Kết thúc: " + formatTime(dto.getEndTime()));
        }

        if (status == AuctionStatus.CANCELED && dto.getWinner() != null) {
            leaderLabel.setText("Dẫn đầu trước khi hủy: " + UserDisplayNames.of(dto.getWinner()));
        } else if (dto.getWinner() != null) {
            leaderLabel.setText("Người dẫn đầu: " + UserDisplayNames.of(dto.getWinner()));
        } else {
            leaderLabel.setText("Người dẫn đầu: Chưa có");
        }
        renderCancellationInfo(dto);

        if (dto.getItem() != null) {
            typeLabel.setText(ItemDtoLabels.type(dto.getItem().getType()));
            conditionLabel.setText("Tình trạng: " + ItemDtoLabels.condition(dto.getItem().getCondition()));
            descriptionLabel.setText(nullToEmpty(dto.getItem().getDescription()));
            renderExtraFields(dto.getItem().getExtraFields());

            // Tải hình ảnh sản phẩm thực tế và quản lý placeholder qua ImageLoader
            ImageLoader.loadImage(productImageView, imagePlaceholderLabel, dto.getItem().getImageUrl());
        }

        UserDTO currentUser = ClientSession.getInstance().getCurrentUser();
        String currentUserId = currentUser != null ? currentUser.getId() : "";
        boolean isMyItem = dto.getSeller() != null && currentUserId.equals(dto.getSeller().getId());

        // Chỉ chủ vật phẩm, và chỉ khi phiên chưa tới giờ tự mở.
        boolean canStartAuction = isMyItem && status == AuctionStatus.OPEN;
        actionArea.setVisible(canStartAuction);
        actionArea.setManaged(canStartAuction);
        btnStartAuction.setVisible(canStartAuction);
        btnStartAuction.setManaged(canStartAuction);
        btnStartAuction.setDisable(false);
        btnStartAuction.setText("🚀 Bắt đầu phiên đấu giá");

        renderPaymentArea(dto, currentUserId);
        renderAdminCancelArea(dto);
        renderSellerCancelButton(dto, isMyItem);
        renderBidPriceChartVisibility(status);

        if (status == AuctionStatus.OPEN
                || status == AuctionStatus.RUNNING
                || status == AuctionStatus.WAITING_PAYMENT) {
            subscribeToAuction(dto.getId());
            ServerConnection.getInstance().setPushListener(this::onPushMessage);
        }
    }

    /** Chỉ hiện biểu đồ khi phiên đã kết thúc (không realtime trong lúc đấu). */
    private void renderBidPriceChartVisibility(AuctionStatus status) {
        boolean show = isEndedForChart(status);
        bidPriceChartBox.setVisible(show);
        bidPriceChartBox.setManaged(show);
    }

    private boolean isEndedForChart(AuctionStatus status) {
        return status == AuctionStatus.FINISHED
                || status == AuctionStatus.WAITING_PAYMENT
                || status == AuctionStatus.PAID
                || status == AuctionStatus.CANCELED;
    }

    /** Seller thấy nút hủy khi phiên OPEN/RUNNING của chính mình. */
    private void renderSellerCancelButton(AuctionDTO dto, boolean isSeller) {
        boolean visible = isSeller && canSellerCancel(dto.getStatus());
        btnSellerCancelAuction.setVisible(visible);
        btnSellerCancelAuction.setManaged(visible);
        btnSellerCancelAuction.setDisable(false);
    }

    private boolean canSellerCancel(AuctionStatus status) {
        return status == AuctionStatus.OPEN || status == AuctionStatus.RUNNING;
    }

    @FXML
    private void handleSellerCancelAuction() {
        if (currentAuction == null || !canSellerCancel(currentAuction.getStatus())) {
            return;
        }
        InAppConfirm.show(
                btnSellerCancelAuction,
                "Xác nhận hủy phiên",
                "Bạn chắc chắn muốn hủy phiên \"" + currentAuction.getTitle() + "\"?\n\n"
                        + "Tiền cọc của tất cả bidder sẽ được hoàn lại vào ví.",
                this::runSellerCancel);
    }

    private void runSellerCancel() {
        btnSellerCancelAuction.setDisable(true);
        String token = ClientSession.getInstance().getToken();
        new Thread(() -> {
            try {
                auctionClient.cancelBySeller(token, currentAuctionId);
                Platform.runLater(() -> setAuctionData(currentAuctionId));
            } catch (Exception e) {
                Platform.runLater(() -> {
                    btnSellerCancelAuction.setDisable(false);
                    InAppConfirm.notice(btnSellerCancelAuction, "THÔNG BÁO",
                            "Lỗi hủy phiên: " + e.getMessage(), "Đã hiểu");
                });
            }
        }, "seller-cancel-auction").start();
    }

    /** Seller mở phiên OPEN sớm; thành công thì tải lại chi tiết ở trạng thái RUNNING. */
    @FXML
    private void handleStartAuction() {
        String token = ClientSession.getInstance().getToken();
        btnStartAuction.setDisable(true);
        btnStartAuction.setText("Đang xử lý...");

        new Thread(() -> {
            try {
                auctionClient.startAuction(token, currentAuctionId);

                Platform.runLater(() -> {
                    renderStatusBadge(AuctionStatus.RUNNING);
                    actionArea.setVisible(false);
                    actionArea.setManaged(false);
                    btnStartAuction.setVisible(false);
                    btnStartAuction.setManaged(false);
                    setAuctionData(currentAuctionId);
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    btnStartAuction.setText("Lỗi, bấm thử lại");
                    btnStartAuction.setDisable(false);
                });
            }
        }).start();
    }

    /** Gửi một mức giá thủ công (bỏ dấu phẩy) rồi tải lại chi tiết nếu server chấp nhận. */
    private void handlePlaceBid() {
        String amountText = bidAmountField.getText().replace(",", "").trim();

        try {
            double bidAmount = Double.parseDouble(amountText);
            if (bidAmount <= 0) {
                showBidError("Giá phải lớn hơn 0.");
                return;
            }

            showBidError("Đang gửi giá...", javafx.scene.paint.Color.ORANGE);
            String token = ClientSession.getInstance().getToken();

            new Thread(() -> {
                try {
                    bidClient.placeBid(token, currentAuctionId, bidAmount);
                    Platform.runLater(() -> {
                        showBidError("Đặt giá thành công.", javafx.scene.paint.Color.GREEN);
                        bidAmountField.clear();
                        setAuctionData(currentAuctionId);
                    });
                } catch (Exception e) {
                    Platform.runLater(() -> showBidError("Lỗi: " + e.getMessage()));
                }
            }).start();
        } catch (NumberFormatException ex) {
            showBidError("Vui lòng nhập số hợp lệ.");
        }
    }

    /** Người thắng xác nhận trừ phần còn lại (giá thắng trừ cọc) từ ví. */
    private void handlePayAuction() {
        if (currentAuction == null) return;

        InAppConfirm.show(btnPayAuction, "Xác nhận thanh toán", PaymentConfirmMessage.of(currentAuction),
                this::runPayAuction);
    }

    private void runPayAuction() {
        String token = ClientSession.getInstance().getToken();
        btnPayAuction.setDisable(true);
        paymentErrorLabel.setText("Đang thanh toán...");
        paymentErrorLabel.setTextFill(javafx.scene.paint.Color.ORANGE);

        new Thread(() -> {
            try {
                auctionClient.payAuction(token, currentAuctionId);
                Platform.runLater(() -> {
                    paymentErrorLabel.setText("Thanh toán thành công. Vật phẩm đã thuộc về bạn.");
                    paymentErrorLabel.setTextFill(javafx.scene.paint.Color.web("#22c55e"));
                    btnPayAuction.setVisible(false);
                    btnPayAuction.setManaged(false);
                    setAuctionData(currentAuctionId);
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    paymentErrorLabel.setText("Lỗi thanh toán: " + e.getMessage());
                    paymentErrorLabel.setTextFill(javafx.scene.paint.Color.web("#ff4757"));
                    btnPayAuction.setDisable(false);
                });
            }
        }).start();
    }

    /** Admin nhập lý do rồi hủy phiên; lý do trống thì không gửi. */
    @FXML
    private void handleAdminCancelAuction() {
        if (currentAuction == null || !canAdminCancel(currentAuction.getStatus())) {
            return;
        }

        InAppConfirm.prompt(btnAdminCancelAuction, "Hủy phiên đấu giá",
                "Nhập lý do hủy phiên: " + currentAuction.getTitle(), this::runAdminCancel);
    }

    private void runAdminCancel(String reason) {
        if (reason.isBlank()) {
            showAdminCancelError("Lý do hủy không được để trống.");
            return;
        }
        btnAdminCancelAuction.setDisable(true);
        showAdminCancelError("Đang hủy phiên...");
        String token = ClientSession.getInstance().getToken();
        new Thread(() -> {
            try {
                adminClient.cancelAuction(token, currentAuctionId, reason);
                Platform.runLater(() -> setAuctionData(currentAuctionId));
            } catch (Exception e) {
                Platform.runLater(() -> {
                    btnAdminCancelAuction.setDisable(false);
                    showAdminCancelError("Lỗi hủy phiên: " + e.getMessage());
                });
            }
        }, "admin-cancel-auction").start();
    }

    /** Cột người đặt, số tiền và thời điểm của bảng lịch sử bid. */
    private void setupBidHistoryTable() {
        UiLayout.tableTooltips(bidderCol, amountCol, timeCol);
        bidderCol.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(UserDisplayNames.of(cell.getValue().getBidder())));
        amountCol.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(CurrencyFormatter.format(cell.getValue().getAmount())));
        timeCol.setCellValueFactory(cell -> new ReadOnlyStringWrapper(formatBidTime(cell.getValue().getTimestamp())));
    }

    private void setupBidPriceChart() {
        BidPriceCharts.setup(bidPriceChart, bidPriceSeries);
    }

    /** Tải lịch sử: bảng mới→cũ; biểu đồ chỉ khi phiên đã kết thúc. */
    private void loadBidHistory() {
        String token = ClientSession.getInstance().getToken();
        if (token == null || currentAuctionId == null) {
            return;
        }

        new Thread(() -> {
            try {
                List<BidDTO> history = bidClient.getBidHistory(token, currentAuctionId);
                Platform.runLater(() -> renderBidHistory(history));
            } catch (Exception e) {
                Platform.runLater(() -> showBidError("Lỗi tải lịch sử bid: " + e.getMessage()));
            }
        }).start();
    }

    private void renderBidHistory(List<BidDTO> history) {
        List<BidDTO> ordered = BidHistoryOrder.chronological(history);
        bidHistoryTable.getItems().setAll(BidHistoryOrder.newestFirst(ordered));
        bidPriceSeries.getData().clear();
        if (currentAuction != null && isEndedForChart(currentAuction.getStatus())) {
            for (BidDTO bid : ordered) {
                appendChartPoint(bid);
            }
            refreshEndedChartBounds();
        }
        if (!ordered.isEmpty()) {
            applyLatestBid(ordered.get(ordered.size() - 1));
        }
    }

    private void refreshEndedChartBounds() {
        if (currentAuction == null) {
            return;
        }
        double start = currentAuction.getStartingPrice() > 0
                ? currentAuction.getStartingPrice()
                : (currentAuction.getItem() != null ? currentAuction.getItem().getStartingPrice() : 0);
        double win = currentAuction.getCurrentPrice();
        BidPriceCharts.refreshBounds(bidPriceChart, bidPriceSeries, start, win);
    }

    /** Push realtime: bảng lịch sử; không cập nhật biểu đồ khi đang live. */
    private void appendBid(BidDTO bid) {
        bidHistoryTable.getItems().add(0, bid);
        applyLatestBid(bid);
    }

    private void appendChartPoint(BidDTO bid) {
        int bidIndex = bidPriceSeries.getData().size() + 1;
        bidPriceSeries.getData().add(new XYChart.Data<>(bidIndex, bid.getAmount()));
    }

    private void applyLatestBid(BidDTO bid) {
        CurrencyFormatter.setMoneyText(currentPriceLabel, "Giá hiện tại: ", bid.getAmount());
        leaderLabel.setText("Người dẫn đầu: " + UserDisplayNames.of(bid.getBidder()));
    }

    private String formatBidTime(LocalDateTime time) {
        return time != null ? time.format(BID_TIME) : "Chưa rõ";
    }

    /** Chỉ người thắng của phiên WAITING_PAYMENT thấy khu vực trả tiền và số còn phải trả. */
    private void renderPaymentArea(AuctionDTO dto, String currentUserId) {
        boolean canPay = dto.getStatus() == AuctionStatus.WAITING_PAYMENT
                && dto.getWinner() != null
                && currentUserId.equals(dto.getWinner().getId());
        paymentArea.setVisible(canPay);
        paymentArea.setManaged(canPay);
        btnPayAuction.setVisible(canPay);
        btnPayAuction.setManaged(canPay);
        btnPayAuction.setDisable(false);

        if (!canPay) {
            return;
        }

        double deposit = dto.getDepositAmount();
        double remaining = Math.max(0, dto.getCurrentPrice() - deposit);
        paymentInfoLabel.setText(String.format(
                "Cần thanh toán: %s | Cọc đã giữ: %s | Hạn: %s",
                CurrencyFormatter.format(remaining),
                CurrencyFormatter.format(deposit),
                formatTime(dto.getPaymentDeadlineAt())));
        CurrencyFormatter.installTooltip(paymentInfoLabel, String.format(
                "Cần thanh toán: %s%nCọc đã giữ: %s",
                CurrencyFormatter.formatFull(remaining),
                CurrencyFormatter.formatFull(deposit)));
    }

    /** Đăng ký nhận push của phiên một lần; lỗi thì hiện trên nhãn bid. */
    private void subscribeToAuction(String auctionId) {
        if (subscribed) {
            return;
        }
        subscribed = true;
        new Thread(() -> {
            try {
                bidClient.subscribe(ClientSession.getInstance().getToken(), auctionId);
            } catch (Exception e) {
                Platform.runLater(() -> {
                    bidErrorLabel.setText("Lỗi subscribe: " + e.getMessage());
                    bidErrorLabel.setVisible(true);
                });
            }
        }).start();
    }

    /**
     * Push đúng phiên này mới xử lý:
     * bắt đầu (bidder vào phòng đặt giá), bid mới, kết thúc, hoặc bị hủy.
     */
    private void onPushMessage(PushMessage push) {
        if (push == null || push.getPushType() == null) {
            return;
        }

        if (push.getPushType() == PushActionType.AUCTION_STARTED) {
            PushEvents.AuctionStartedPush data = push.getDataAs(PushEvents.AuctionStartedPush.class);
            if (data == null || !currentAuctionId.equals(data.getAuctionId())) {
                return;
            }

            Platform.runLater(() -> {
                // Bidder đang xem chi tiết thì chuyển thẳng vào phòng đặt giá khi phiên bắt đầu.
                if (ClientSession.getInstance().isBidder()) {
                    openBiddingView();
                } else {
                    setAuctionData(currentAuctionId);
                }
            });
            return;
        }

        if (push.getPushType() == PushActionType.BID_UPDATE) {
            PushEvents.BidUpdatePush data = push.getDataAs(PushEvents.BidUpdatePush.class);
            if (data == null || !currentAuctionId.equals(data.getAuctionId()) || data.getBid() == null) {
                return;
            }

            Platform.runLater(() -> appendBid(data.getBid()));
            return;
        }

        if (push.getPushType() == PushActionType.AUCTION_EXTENDED) {
            PushEvents.AuctionExtendedPush data = push.getDataAs(PushEvents.AuctionExtendedPush.class);
            if (data == null || !currentAuctionId.equals(data.getAuctionId())) {
                return;
            }
            Platform.runLater(() -> applyAuctionExtended(data));
            return;
        }

        if (push.getPushType() == PushActionType.AUCTION_ENDED) {
            PushEvents.AuctionEndedPush data = push.getDataAs(PushEvents.AuctionEndedPush.class);
            if (data == null || !currentAuctionId.equals(data.getAuctionId())) {
                return;
            }

            Platform.runLater(() -> {
                renderStatusBadge(AuctionStatus.WAITING_PAYMENT);
                leaderLabel.setText("Người thắng: " + UserDisplayNames.of(data.getWinner()));
                setAuctionData(currentAuctionId);
            });
            return;
        }

        if (push.getPushType() == PushActionType.AUCTION_CANCELED) {
            PushEvents.AuctionCanceledPush data = push.getDataAs(PushEvents.AuctionCanceledPush.class);
            if (data == null || !currentAuctionId.equals(data.getAuctionId())) {
                return;
            }

            Platform.runLater(() -> {
                renderStatusBadge(AuctionStatus.CANCELED);
                cancelReasonLabel.setText("Lý do hủy: " + data.getReason());
                cancelReasonLabel.setVisible(true);
                cancelReasonLabel.setManaged(true);
                setAuctionData(currentAuctionId);
            });
        }
    }

    /** Admin thấy nút hủy khi phiên còn OPEN, RUNNING hoặc WAITING_PAYMENT. */
    private void renderAdminCancelArea(AuctionDTO dto) {
        boolean visible = ClientSession.getInstance().isAdmin() && canAdminCancel(dto.getStatus());
        adminCancelArea.setVisible(visible);
        adminCancelArea.setManaged(visible);
        btnAdminCancelAuction.setDisable(false);
        if (!visible) {
            adminCancelErrorLabel.setText("");
        }
    }

    /** Phiên đã kết thúc, đã trả hoặc đã hủy thì admin không hủy được nữa. */
    private boolean canAdminCancel(AuctionStatus status) {
        return status == AuctionStatus.OPEN
                || status == AuctionStatus.RUNNING
                || status == AuctionStatus.WAITING_PAYMENT;
    }

    /** Hiện thông báo lỗi hoặc trạng thái trên khu vực hủy của admin. */
    private void showAdminCancelError(String message) {
        boolean hasMessage = message != null && !message.isBlank();
        adminCancelErrorLabel.setText(hasMessage ? message : "");
        adminCancelErrorLabel.setVisible(hasMessage);
        adminCancelErrorLabel.setManaged(hasMessage);
    }

    /** Hiện lý do hủy khi phiên CANCELED có canceledReason. */
    private void renderCancellationInfo(AuctionDTO dto) {
        boolean canceled = dto.getStatus() == AuctionStatus.CANCELED
                && dto.getCanceledReason() != null
                && !dto.getCanceledReason().isBlank();
        cancelReasonLabel.setVisible(canceled);
        cancelReasonLabel.setManaged(canceled);
        cancelReasonLabel.setText(canceled ? "Lý do hủy: " + dto.getCanceledReason() : "");
    }

    // Quay lại danh sách phiên đấu giá
    @FXML
    private void handleBack() {
        Node node = btnBack.getScene().lookup("#btnAuctionList");

        if (node instanceof Button auctionListButton) {
            cleanup();
            auctionListButton.fire();
        }
    }

    /** Anti-sniping: banner nhỏ trên thanh Quay lại + cập nhật mốc kết thúc. */
    private void applyAuctionExtended(PushEvents.AuctionExtendedPush data) {
        int seconds = resolveExtensionSeconds(data);
        AntiSnipingBanner.show(antiSnipingSlot, AntiSnipingNotice.format(seconds, data.getNewEndTime()));
        if (currentAuction != null) {
            currentAuction.setEndTime(data.getNewEndTime());
        }
        timeLeftLabel.setText("Kết thúc: " + formatTime(data.getNewEndTime()));
    }

    private int resolveExtensionSeconds(PushEvents.AuctionExtendedPush data) {
        if (data.getExtensionSeconds() > 0) {
            return data.getExtensionSeconds();
        }
        LocalDateTime previous = currentAuction != null ? currentAuction.getEndTime() : null;
        if (previous == null || data.getNewEndTime() == null) {
            return 0;
        }
        return (int) Math.max(0, Duration.between(previous, data.getNewEndTime()).getSeconds());
    }

    /** Hủy subscribe của màn chi tiết rồi thay nội dung bằng phòng đặt giá. */
    private void openBiddingView() {
        cleanup();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/BiddingView.fxml"));
            Parent root = loader.load();
            BiddingController biddingController = loader.getController();
            biddingController.setAuctionId(currentAuctionId);

            Parent currentRoot = nameLabel.getScene().getRoot();
            if (currentRoot instanceof HBox) {
                VBox mainCard = (VBox) ((HBox) currentRoot).getChildren().get(1);
                javafx.scene.layout.StackPane contentArea =
                        (javafx.scene.layout.StackPane) mainCard.getChildren().get(1);
                contentArea.getChildren().setAll(root);
            }
        } catch (Exception e) {
            statusLabel.setText("Lỗi chuyển sang màn đấu giá: " + e.getMessage());
            statusLabel.setTextFill(javafx.scene.paint.Color.RED);
        }
    }

    /** Hủy đăng ký push trước khi rời màn hình, tránh nhận tin của phiên cũ. */
    public void cleanup() {
        if (subscribed && currentAuctionId != null) {
            new Thread(() -> new BidClient().unsubscribe(
                    ClientSession.getInstance().getToken(),
                    currentAuctionId)).start();
            subscribed = false;
        }
        ServerConnection.getInstance().setPushListener(null);
    }

    /** Hiện lỗi đặt giá màu đỏ. */
    private void showBidError(String message) {
        showBidError(message, javafx.scene.paint.Color.web("#ff4757"));
    }

    /** Hiện thông báo đặt giá với màu tùy trạng thái (đỏ, cam, xanh). */
    private void showBidError(String message, javafx.scene.paint.Color color) {
        bidErrorLabel.setText(message);
        bidErrorLabel.setTextFill(color);
        bidErrorLabel.setVisible(true);
    }

    /** Đổi chữ và class CSS của badge theo trạng thái phiên. */
    private void renderStatusBadge(AuctionStatus status) {
        clearStatusBadgeStyle();
        statusLabel.setTextFill(null);

        statusLabel.setText(ItemDtoLabels.auctionStatus(status));

        if (status == AuctionStatus.RUNNING) {
            statusLabel.getStyleClass().add("status-badge-running");
        } else if (status == AuctionStatus.FINISHED || status == AuctionStatus.PAID) {
            statusLabel.getStyleClass().add("status-badge-finished");
        } else if (status == AuctionStatus.CANCELED) {
            statusLabel.getStyleClass().add("status-badge-canceled");
        } else {
            statusLabel.getStyleClass().add("status-badge-open");
        }
    }

    /** Gỡ mọi class badge cũ trước khi gắn class mới. */
    private void clearStatusBadgeStyle() {
        statusLabel.getStyleClass().removeAll(
                "status-badge-running",
                "status-badge-open",
                "status-badge-finished",
                "status-badge-canceled");
    }

    /** Mỗi thông số phụ của vật phẩm là một dòng trong specBox. */
    private void renderExtraFields(Map<String, Object> extraFields) {
        specBox.getChildren().clear();
        if (extraFields == null || extraFields.isEmpty()) {
            return;
        }

        for (Map.Entry<String, Object> entry : extraFields.entrySet()) {
            Label label = new Label(ItemDtoLabels.fieldLine(entry.getKey(), formatExtraFieldValue(entry.getValue())));
            label.getStyleClass().add("text-detail");
            label.setWrapText(true);
            specBox.getChildren().add(label);
        }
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

    /** dd/MM/yyyy HH:mm hoặc "Chưa rõ". */
    private String formatTime(LocalDateTime time) {
        return time != null ? time.format(DISPLAY_TIME) : "Chưa rõ";
    }

    /** Null thành chuỗi rỗng. */
    private String nullToEmpty(String value) {
        return value != null ? value : "";
    }

    /** Username hoặc "Chưa rõ". */

    /** Object null thành chuỗi rỗng. */
    private String valueOrEmpty(Object value) {
        return value != null ? value.toString() : "";
    }
}
