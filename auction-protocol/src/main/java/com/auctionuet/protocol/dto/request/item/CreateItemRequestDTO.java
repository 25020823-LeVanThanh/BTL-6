package com.auctionuet.protocol.dto.request.item;

import com.auctionuet.protocol.enums.ItemType;
import com.auctionuet.protocol.enums.ItemCondition;
import com.auctionuet.protocol.dto.ValidatableDTO;

import java.util.Map;
import java.math.BigDecimal;
import java.time.Year;

public class CreateItemRequestDTO implements ValidatableDTO{
    private ItemType type;
    private String name;
    private String description;
    private double startingPrice;
    private ItemCondition condition;
    private String imageUrl;
    private Map<String, Object> extraFields;
    private int quantity = 1;

    // Constructor rỗng: Client có thể khởi tạo một đối tượng DTO trước, sau đó lần lượt gán dữ liệu thông qua các Setter
    public CreateItemRequestDTO() {}

    // Getter, setter
    public ItemType getType() {
        return type;
    }
    public void setType(ItemType type) {
        this.type = type;
    }

    public String getName() {
        return name;
    }
    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }
    public void setDescription(String description) {
        this.description = description;
    }

    public double getStartingPrice() {
        return startingPrice;
    }
    public void setStartingPrice(double startingPrice) {
        this.startingPrice = startingPrice;
    }

    public ItemCondition getCondition() {
        return condition;
    }
    public void setCondition(ItemCondition condition) {
        this.condition = condition;
    }

    public String getImageUrl() {
        return imageUrl;
    }
    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public Map<String, Object> getExtraFields() {
        return extraFields;
    }
    public void setExtraFields(Map<String, Object> extraFields) {
        this.extraFields = extraFields;
    }

    public int getQuantity() {
        return quantity;
    }
    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    // Phương thức validate: Kiểm tra dữ liệu trước khi gửi yêu cầu hoặc xử lý nghiệp vụ trên server
    @Override
    public void validate() {
        // Kiểm tra thuộc tính có hợp lệ không
        if(type == null) {
            throw new IllegalArgumentException("Invalid item type");
        }
        if(name == null || name.isBlank()) {
            throw new IllegalArgumentException("Invalid item name");
        }
        if(!Double.isFinite(startingPrice) || startingPrice <= 0) {
            throw new IllegalArgumentException("Invalid starting price");
        }
        if(condition == null) {
            throw new IllegalArgumentException("Invalid condition");
        }
        if(quantity < 1) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn 0");
        }
        if(extraFields == null || extraFields.isEmpty()) {
            throw new IllegalArgumentException("Invalid extra fields");
        }

        // Kiểm tra các thuộc tính đặc thù theo từng loại vật phẩm
        if (type == ItemType.ELECTRONICS) {                             // Kiểm tra Electronics
            Object brand = extraFields.get("brand");
            Object warrantyMonths = extraFields.get("warrantyMonths");

            if(!(brand instanceof String) || ((String) brand).isBlank()) {
                throw new IllegalArgumentException("Invalid brand");
            }
            if (!(warrantyMonths instanceof String) && !(warrantyMonths instanceof Number)) {
                throw new IllegalArgumentException("Invalid warranty months");
            }

            int months;         // Lưu số tháng bảo hành sau khi chuyển đổi thành công
            try {               // Chuyển đổi dữ liệu thành số nguyên
                /* Giải thích lệnh:
                Từ dữ liệu Object ban đầu
                 -> toString(): Chuyển thành String
                  -> trim(): Loại bỏ khoảng trắng ở đầu đuôi
                   -> new BigDecimal: Chuyển thành BigDecimal
                    -> intValueExact(): Chuyển từ BigDecimal sang int mà không làm mất giá trị số
                     -> Gán cho months
                 */
                months = new BigDecimal(warrantyMonths.toString().trim()).intValueExact();
            } catch(NumberFormatException | ArithmeticException e) {        // Bắt nhiều ngoại lệ Multi-catch (Dấu '|')
                // NumberFormatException: Không thể chuyển chuỗi thành 1 số hợp lệ
                // ArithmeticException: Ngoại lệ liên quan đến các phép toán số học
                throw new IllegalArgumentException("Invalid warranty months", e);
            }
            if(months < 0) {
                throw new IllegalArgumentException("Invalid warranty months");
            }
        }

        else if (type == ItemType.ART) {                                 // Kiểm tra Art
            Object artist = extraFields.get("artist");
            Object yearCreated = extraFields.get("yearCreated");
            Object medium = extraFields.get("medium");

            if (artist != null && !(artist instanceof String)) {
                throw new IllegalArgumentException("Invalid artist");
            }
            if (!(yearCreated instanceof String) && !(yearCreated instanceof Number)) {
                throw new IllegalArgumentException("Invalid year created");
            }

            int year;
            try {
                year = new BigDecimal(yearCreated.toString().trim()).intValueExact();
            } catch(NumberFormatException | ArithmeticException e) {
                throw new IllegalArgumentException("Invalid year created", e);
            }
            if(year <= 0 || year > Year.now().getValue()) {
                throw new IllegalArgumentException("Invalid year created");
            }
            if(!(medium instanceof String) || ((String) medium).isBlank()) {
                throw new IllegalArgumentException("Invalid medium");
            }
        }

        else if (type == ItemType.VEHICLE) {                              // Kiểm tra Vehicle
            Object brand = extraFields.get("brand");
            Object manufactureYear = extraFields.get("manufactureYear");
            Object odo = extraFields.get("odo");

            if (brand != null && !(brand instanceof String)) {
                throw new IllegalArgumentException("Invalid brand");
            }
            if (!(manufactureYear instanceof String) && !(manufactureYear instanceof Number)) {
                throw new IllegalArgumentException("Invalid manufacture year");
            }

            int year;       // Kiểm tra năm sản xuất
            try {
                year = new BigDecimal(manufactureYear.toString().trim()).intValueExact();
            } catch(NumberFormatException | ArithmeticException e) {
                throw new IllegalArgumentException("Invalid manufacture year", e);
            }
            if(year <= 0 || year > Year.now().getValue()) {
                throw new IllegalArgumentException("Invalid manufacture year");
            }
            if (!(odo instanceof String) && !(odo instanceof Number)) {
                throw new IllegalArgumentException("Invalid odo");
            }

            double km;         // Kiểm tra số km đã đi
            try {
                km = Double.parseDouble(odo.toString().trim());
            } catch(NumberFormatException | ArithmeticException e) {
                throw new IllegalArgumentException("Invalid odo", e);
            }
            if(km < 0 || Double.isNaN(km)) {
                throw new IllegalArgumentException("Invalid odo");
            }
        }

        else {
            throw new IllegalArgumentException("Unsupported item type");
        }
    }
}
