package com.auctionuet.client.ui.view;

import com.auctionuet.client.model.ClientSession;
import com.auctionuet.client.network.AdminClient;
import com.auctionuet.protocol.dto.response.admin.AdminUserDTO;
import com.auctionuet.client.util.ItemDtoLabels;
import com.auctionuet.protocol.enums.AccountStatus;
import com.auctionuet.protocol.enums.UserRole;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.geometry.Pos;
import javafx.scene.control.ContentDisplay;

import java.util.List;

/**
 * Danh sách tài khoản cho admin: tìm theo tên, lọc vai trò và trạng thái.
 * Nút trên mỗi dòng khóa hoặc mở khóa. Tài khoản ADMIN không bị khóa từ đây.
 */
public class AdminUsersController {
    @FXML private TextField searchField;
    @FXML private ComboBox<String> roleFilter;
    @FXML private ComboBox<String> statusFilter;
    @FXML private TableView<AdminUserDTO> usersTable;
    @FXML private TableColumn<AdminUserDTO, String> usernameColumn;
    @FXML private TableColumn<AdminUserDTO, String> roleColumn;
    @FXML private TableColumn<AdminUserDTO, String> statusColumn;
    @FXML private TableColumn<AdminUserDTO, Void> actionColumn;
    @FXML private Label statusLabel;

    private final AdminClient adminClient = new AdminClient();

    /** Đổ bộ lọc, gắn cột bảng và nút Khóa/Mở khóa, rồi tải danh sách lần đầu. */
    @FXML
    public void initialize() {
        roleFilter.setItems(FXCollections.observableArrayList("Tất cả", "BIDDER", "SELLER", "ADMIN"));
        statusFilter.setItems(FXCollections.observableArrayList("Tất cả", "ACTIVE", "BLOCKED"));
        // Tự động phân bổ chiều rộng các cột.
        usersTable.setColumnResizePolicy(features -> {
            if (features.getColumn() != null) {
                return false;
            }

            return TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS
                    .call(features);
        });

        // Căn giữa và khóa vị trí toàn bộ các cột.
        usersTable.getColumns().forEach(column -> {
            column.setReorderable(false);
            column.setStyle("-fx-alignment: CENTER;");
        });
        roleFilter.setValue("Tất cả");
        statusFilter.setValue("Tất cả");

        usernameColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getUsername()));
        roleColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getRole().name()));
        statusColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(ItemDtoLabels.accountStatus(cell.getValue().getStatus())));
        UiLayout.tableTooltips(usernameColumn, roleColumn, statusColumn);
        // Mỗi dòng bảng tự tạo nút Khóa/Mở khóa theo trạng thái hiện tại.
        actionColumn.setCellFactory(column -> new TableCell<>() {
            private final Button actionButton = new Button();
            {
                actionButton.getStyleClass().add("table-action-button");
                setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
                setAlignment(Pos.CENTER);

                actionButton.setOnAction(event -> {
                    AdminUserDTO user = getTableView().getItems().get(getIndex());
                    AccountStatus nextStatus = user.getStatus() == AccountStatus.ACTIVE
                            ? AccountStatus.BLOCKED
                            : AccountStatus.ACTIVE;
                    updateStatus(user, nextStatus);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                    return;
                }
                AdminUserDTO user = getTableView().getItems().get(getIndex());
                actionButton.setText(user.getStatus() == AccountStatus.ACTIVE ? "Khóa" : "Mở khóa");
                actionButton.setDisable(user.getRole() == UserRole.ADMIN);
                setGraphic(actionButton);
            }
        });
        refreshUsers();
    }

    /** Áp dụng từ khóa và bộ lọc hiện tại rồi tải lại bảng. */
    @FXML
    private void handleSearch() {
        refreshUsers();
    }

    /** Xóa ô tìm, đưa hai combo về "Tất cả" rồi tải lại toàn bộ tài khoản. */
    @FXML
    private void handleReset() {
        searchField.clear();
        roleFilter.setValue("Tất cả");
        statusFilter.setValue("Tất cả");
        refreshUsers();
    }

    /** Gọi API danh sách user trên luồng nền; "Tất cả" được đổi thành null trước khi gửi. */
    private void refreshUsers() {
        String token = ClientSession.getInstance().getToken();
        if (token == null) {
            statusLabel.setText("Phiên đăng nhập không hợp lệ.");
            return;
        }
        statusLabel.setText("Đang tải...");
        String query = searchField.getText();
        UserRole role = parseRole(roleFilter.getValue());
        AccountStatus status = parseStatus(statusFilter.getValue());

        new Thread(() -> {
            try {
                List<AdminUserDTO> users = adminClient.getUsers(token, query, role, status);
                Platform.runLater(() -> {
                    usersTable.setItems(FXCollections.observableArrayList(users));
                    statusLabel.setText("Có " + users.size() + " tài khoản.");
                });
            } catch (Exception e) {
                Platform.runLater(() -> statusLabel.setText("Lỗi: " + e.getMessage()));
            }
        }, "admin-user-load").start();
    }

    /** Đổi ACTIVE/BLOCKED của một user rồi tải lại bảng để nút khớp trạng thái mới. */
    private void updateStatus(AdminUserDTO user, AccountStatus status) {
        String token = ClientSession.getInstance().getToken();
        statusLabel.setText("Đang cập nhật...");
        new Thread(() -> {
            try {
                adminClient.updateUserStatus(token, user.getId(), status);
                Platform.runLater(this::refreshUsers);
            } catch (Exception e) {
                Platform.runLater(() -> statusLabel.setText("Lỗi: " + e.getMessage()));
            }
        }, "admin-user-status").start();
    }

    /** "Tất cả" nghĩa là không gửi bộ lọc lên server. */
    private UserRole parseRole(String value) {
        return value == null || "Tất cả".equals(value) ? null : UserRole.valueOf(value);
    }

    /** "Tất cả" hoặc giá trị rỗng nghĩa là không lọc theo trạng thái tài khoản. */
    private AccountStatus parseStatus(String value) {
        return value == null || "Tất cả".equals(value) ? null : AccountStatus.valueOf(value);
    }
}
