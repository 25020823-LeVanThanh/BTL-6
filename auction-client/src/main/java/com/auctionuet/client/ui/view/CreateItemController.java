package com.auctionuet.client.ui.view;

import com.auctionuet.client.model.ClientSession;
import com.auctionuet.client.network.ItemClient;
import com.auctionuet.client.network.ImageUploader;
import com.auctionuet.client.network.ImageLoader;
import com.auctionuet.client.ui.util.QuantitySpinners;
import com.auctionuet.protocol.dto.request.item.CreateItemRequestDTO;
import com.auctionuet.protocol.dto.response.item.ItemDTO;
import com.auctionuet.protocol.enums.ItemCondition;
import com.auctionuet.protocol.enums.ItemType;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import com.auctionuet.client.util.CurrencyInputHelper;
import com.auctionuet.client.util.ItemDtoLabels;
import javafx.scene.control.ListCell;
import javafx.util.StringConverter;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * Form seller tạo vật phẩm.
 * Loại ELECTRONICS / ART / VEHICLE hiện thêm ô thông số riêng.
 * Ảnh có thể dán URL hoặc tải file lên; preview cập nhật theo ô link.
 */
public class CreateItemController {

    @FXML private ComboBox<String> typeComboBox;
    @FXML private ComboBox<ItemCondition> conditionComboBox;
    @FXML private TextField nameField, priceField, imageUrlField;
    @FXML private Spinner<Integer> quantitySpinner;
    @FXML private TextArea descArea;
    @FXML private Label statusLabel;
    @FXML private Button submitBtn;
    @FXML private Button uploadBtn;
    @FXML private Button cancelBtn;
    @FXML private ImageView previewImageView;
    @FXML private StackPane previewContainer;

    @FXML private VBox electronicsBox, artBox, vehicleBox;

    @FXML private TextField brandField, warrantyField;
    @FXML private TextField artistField, yearCreatedField, mediumField;
    @FXML private TextField vehicleBrandField, manufactureYearField, odoField;

    private Runnable successCallback;

    /** MyItems gọi callback này để đóng form và tải lại danh sách sau khi tạo xong. */
    public void setSuccessCallback(Runnable successCallback) {
        this.successCallback = successCallback;
    }
    // Thiết lập chức năng cho nút Hủy
    public void setCancelCallback(Runnable cancelCallback) {
        cancelBtn.setVisible(true);
        cancelBtn.setManaged(true);

        cancelBtn.setOnAction(e -> cancelCallback.run());

        // Không cho hủy khi đang gửi sản phẩm lên Server
        cancelBtn.disableProperty().bind(submitBtn.disableProperty());
    }


    /** Điền loại sản phẩm, tình trạng, đổi form phụ theo loại và xem trước ảnh khi URL đổi. */
    @FXML
    public void initialize() {
        UiLayout.wrap(statusLabel);
        for (ItemType type : ItemType.values()) {
            typeComboBox.getItems().add(type.name());
        }
        conditionComboBox.getItems().addAll(ItemCondition.values());
        setupTypeComboLabels();
        setupConditionComboLabels();

        typeComboBox.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
            switchDynamicForm(newValue);
        });

        // Tự động lắng nghe thay đổi của ô link ảnh để cập nhật khung xem trước
        imageUrlField.textProperty().addListener((observable, oldValue, newValue) -> {
            updateImagePreview(newValue);
        });

        // Cài đặt định dạng số tiền cho priceField
        CurrencyInputHelper.setupCurrencyInput(priceField);
        QuantitySpinners.setup(quantitySpinner, 1, 100_000, 1);
        quantitySpinner.getStyleClass().setAll("spinner", "time-spinner");
    }

    private void setupTypeComboLabels() {
        StringConverter<String> labels = new StringConverter<>() {
            @Override
            public String toString(String value) {
                return ItemDtoLabels.type(value);
            }

            @Override
            public String fromString(String text) {
                return text;
            }
        };
        typeComboBox.setConverter(labels);
        typeComboBox.setButtonCell(typeCell(labels));

        // Đổi màu chữ khi chưa chọn loại sản phẩm
        typeComboBox.getButtonCell().styleProperty().bind(
                Bindings.when(typeComboBox.valueProperty().isNull())
                        .then("-fx-text-fill: #8a8274;")
                        .otherwise("")
        );

// Đổi màu các lựa chọn trong danh sách
        typeComboBox.setCellFactory(list -> {
            ListCell<String> cell = typeCell(labels);
            cell.getStyleClass().add("create-item-option");
            return cell;
        });
    }

    private ListCell<String> typeCell(StringConverter<String> labels) {
        return new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : labels.toString(item));
            }
        };
    }

    private void setupConditionComboLabels() {
        StringConverter<ItemCondition> labels = new StringConverter<>() {
            @Override
            public String toString(ItemCondition value) {
                return ItemDtoLabels.condition(value);
            }

            @Override
            public ItemCondition fromString(String text) {
                return null;
            }
        };
        conditionComboBox.setConverter(labels);
        conditionComboBox.setButtonCell(conditionCell(labels));

        // Đổi màu chữ khi chưa chọn tình trạng
        conditionComboBox.getButtonCell().styleProperty().bind(
                Bindings.when(conditionComboBox.valueProperty().isNull())
                        .then("-fx-text-fill: #8a8274;")
                        .otherwise("")
        );

        // Đổi màu các lựa chọn trong danh sách
        conditionComboBox.setCellFactory(list -> {
            ListCell<ItemCondition> cell = conditionCell(labels);
            cell.getStyleClass().add("create-item-option");
            return cell;
        });
    }

    private ListCell<ItemCondition> conditionCell(StringConverter<ItemCondition> labels) {
        return new ListCell<>() {
            @Override
            protected void updateItem(ItemCondition item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : labels.toString(item));
            }
        };
    }

    /** Chỉ hiện khối thông số đúng loại sản phẩm; ẩn bằng cả visible và managed để không chừa khoảng trống. */
    private void switchDynamicForm(String type) {
        electronicsBox.setVisible(false); electronicsBox.setManaged(false);
        artBox.setVisible(false); artBox.setManaged(false);
        vehicleBox.setVisible(false); vehicleBox.setManaged(false);

        if (type == null) return;

        switch (type) {
            case "ELECTRONICS" -> { electronicsBox.setVisible(true); electronicsBox.setManaged(true); }
            case "ART" -> { artBox.setVisible(true); artBox.setManaged(true); }
            case "VEHICLE" -> { vehicleBox.setVisible(true); vehicleBox.setManaged(true); }
            default -> {}
        }
    }

    /**
     * Kiểm tra form, gom thông số phụ rồi gọi API tạo vật phẩm trên luồng nền.
     * Thành công thì xóa form và gọi callback để màn "vật phẩm của tôi" tải lại.
     */
    @FXML
    public void handleSubmit() {
        String typeValue = typeComboBox.getValue();
        String name = nameField.getText();
        // Ô tiền đang hiện dấu phẩy ngăn cách hàng nghìn, phải bỏ trước khi parse.
        String priceStr = priceField.getText().replace(",", "").trim();

        if (typeValue == null || name.isBlank() || priceStr.isBlank()) {
            showError("Vui lòng nhập tên, giá và chọn loại sản phẩm.");
            return;
        }

        double price;
        try {
            price = Double.parseDouble(priceStr);
            if (price <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            showError("Giá tiền phải là số lớn hơn 0.");
            return;
        }

        ItemType type;
        try {
            type = ItemType.valueOf(typeValue);
        } catch (IllegalArgumentException e) {
            showError("Loại sản phẩm không hợp lệ.");
            return;
        }

        CreateItemRequestDTO request = new CreateItemRequestDTO();
        request.setType(type);
        request.setName(name);
        request.setDescription(descArea.getText());
        request.setStartingPrice(price);
        request.setQuantity(QuantitySpinners.read(quantitySpinner));
        request.setCondition(conditionComboBox.getValue());
        request.setImageUrl(imageUrlField.getText());
        request.setExtraFields(buildExtraFields(type));

        String currentToken = ClientSession.getInstance().getToken();
        if (currentToken == null || currentToken.isEmpty()) {
            showError("Bạn chưa đăng nhập.");
            return;
        }

        submitBtn.setDisable(true);
        statusLabel.setText("Đang gửi dữ liệu lên Server...");
        statusLabel.setStyle("-fx-text-fill: #f39c12;");

        new Thread(() -> {
            try {
                ItemClient client = new ItemClient();
                ItemDTO result = client.createItem(currentToken, request);

                Platform.runLater(() -> {
                    statusLabel.setText("Đăng sản phẩm thành công! ID: " + result.getId());
                    statusLabel.setStyle("-fx-text-fill: #2ecc71;");

                    nameField.clear();
                    priceField.clear();
                    descArea.clear();
                    imageUrlField.clear();
                    quantitySpinner.getValueFactory().setValue(1);
                    if (successCallback != null) {
                        successCallback.run();
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> showError(e.getMessage()));
            } finally {
                Platform.runLater(() -> submitBtn.setDisable(false));
            }
        }).start();
    }

    /** Gom ô phụ theo loại vào map extraFields gửi kèm request. */
    private Map<String, Object> buildExtraFields(ItemType type) {
        Map<String, Object> extraFields = new HashMap<>();
        switch (type) {
            case ELECTRONICS -> {
                extraFields.put("brand", brandField.getText());
                extraFields.put("warrantyMonths", warrantyField.getText());
            }
            case ART -> {
                extraFields.put("artist", artistField.getText());
                extraFields.put("yearCreated", yearCreatedField.getText());
                extraFields.put("medium", mediumField.getText());
            }
            case VEHICLE -> {
                extraFields.put("brand", vehicleBrandField.getText());
                extraFields.put("manufactureYear", manufactureYearField.getText());
                extraFields.put("odo", odoField.getText());
            }
        }
        return extraFields;
    }

    /** Hiện lỗi màu đỏ trên nhãn trạng thái, chưa gửi request. */
    private void showError(String msg) {
        statusLabel.setText("Lỗi: " + msg);
        statusLabel.setStyle("-fx-text-fill: #e94560;");
    }

    /**
     * Kích hoạt hộp thoại FileChooser để chọn tệp hình ảnh từ máy tính cục bộ
     * và thực hiện tải lên Cloudflare Worker thông qua luồng nền.
     */
    @FXML
    public void handleUploadImage() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Chọn ảnh sản phẩm");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Ảnh sản phẩm", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.webp")
        );

        javafx.stage.Window window = imageUrlField.getScene().getWindow();
        File selectedFile = fileChooser.showOpenDialog(window);

        if (selectedFile == null) {
            return;
        }

        uploadBtn.setDisable(true);
        statusLabel.setText("Đang tải ảnh lên...");
        statusLabel.setStyle("-fx-text-fill: #f39c12;");

        new Thread(() -> {
            try {
                String uploadedUrl = ImageUploader.upload(selectedFile);
                Platform.runLater(() -> {
                    imageUrlField.setText(uploadedUrl);
                    statusLabel.setText("Tải ảnh lên thành công!");
                    statusLabel.setStyle("-fx-text-fill: #2ecc71;");
                });
            } catch (Exception e) {
                Platform.runLater(() -> showError("Lỗi tải ảnh: " + e.getMessage()));
            } finally {
                Platform.runLater(() -> uploadBtn.setDisable(false));
            }
        }, "image-upload-thread").start();
    }

    /** URL trống thì ẩn khung preview; có link thì tải ảnh bất đồng bộ qua ImageLoader. */
    private void updateImagePreview(String url) {
        if (url == null || url.isBlank()) {
            previewContainer.setVisible(false);
            previewContainer.setManaged(false);
            previewImageView.setImage(null);
            return;
        }

        previewContainer.setVisible(true);
        previewContainer.setManaged(true);
        ImageLoader.loadImage(previewImageView, null, url);
    }
}
