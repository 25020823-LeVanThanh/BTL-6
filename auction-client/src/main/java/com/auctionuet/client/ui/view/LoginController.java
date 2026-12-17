package com.auctionuet.client.ui.view;

import com.auctionuet.client.model.ClientSession;
import com.auctionuet.client.network.AuthClient;
import com.auctionuet.client.network.ServerConnection;
import com.auctionuet.protocol.dto.response.auth.LoginResponseDTO;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * Màn hình đăng nhập kèm chọn vai trò (BIDDER / SELLER / ADMIN)
 * để phân biệt tài khoản trùng tên đăng nhập.
 */
public class LoginController {
	@FXML private TextField usernameField;
	@FXML private PasswordField passwordField;
	@FXML private Label passwordHintLabel;
	@FXML private ComboBox<String> roleComboBox;
	@FXML private Label errorLabel;
	@FXML private javafx.scene.control.Button loginButton;

	private MainController mainController;

	@FXML
	public void initialize() {
		UiLayout.wrap(errorLabel);
		// Gợi ý 14px chỉ hiển thị khi ô mật khẩu trống và chưa có focus.
		// Nhờ vậy dấu chấm che mật khẩu vẫn có cỡ 13px.
		passwordHintLabel.visibleProperty().bind(
			passwordField.textProperty().isEmpty()
				.and(passwordField.focusedProperty().not())
		);
		roleComboBox.getItems().setAll("BIDDER", "SELLER", "ADMIN");
		roleComboBox.getSelectionModel().select("BIDDER");
	}

	public void setMainController(MainController mainController) {
		this.mainController = mainController;
	}

	@FXML
	public void handleLogin() {
		String username = usernameField.getText();
		String password = passwordField.getText();
		String role = roleComboBox.getValue();

		if (username == null || username.isBlank() || password == null || password.isBlank()) {
			errorLabel.setText("Lỗi: Không được để trống!");
			errorLabel.setVisible(true);
			return;
		}
		if (role == null || role.isBlank()) {
			errorLabel.setText("Lỗi: Vui lòng chọn vai trò đăng nhập!");
			errorLabel.setVisible(true);
			return;
		}

		errorLabel.setText("Đang kết nối Server...");
		errorLabel.setStyle("-fx-text-fill: #d6ae58;");
		errorLabel.setVisible(true);
		loginButton.setDisable(true);

		new Thread(() -> {
			try {
				ServerConnection.getInstance().connect(
						ServerConnection.DEFAULT_HOST, ServerConnection.DEFAULT_PORT);
				AuthClient client = new AuthClient();
				LoginResponseDTO loginResponse = client.login(username, password, role);

				javafx.application.Platform.runLater(() -> {
					ClientSession.getInstance().login(
							loginResponse.getToken(),
							loginResponse.getUser(),
							loginResponse.isMustChangePassword());
					SceneManager.getInstance().switchScene("/fxml/DashboardView.fxml");
					loginButton.setDisable(false);
				});
			} catch (Exception e) {
				javafx.application.Platform.runLater(() -> {
					errorLabel.setText("Lỗi đăng nhập: " + e.getMessage());
					errorLabel.setStyle("-fx-text-fill: red;");
					loginButton.setDisable(false);
					e.printStackTrace();
				});
			}
		}).start();
	}

	@FXML
	public void handleSwitchToRegister() {
		if (mainController != null) {
			mainController.switchToRegister();
		}
	}

	@FXML
	public void handleBack() {
		SceneManager.getInstance().switchScene("/fxml/MainView.fxml");
	}
}
