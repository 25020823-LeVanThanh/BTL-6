/* VAI TRÒ FILE:
Thay vì để Controller tự gọi các constructor của từng lớp, ta giao nhiệm vụ tạo đối tượng cho các Factory.
 */
package com.auctionuet.server.factory;

import java.util.Map;
import java.math.BigDecimal;

import com.auctionuet.protocol.dto.request.item.CreateItemRequestDTO;
import com.auctionuet.server.model.Item;

public abstract class ItemFactory {
    public abstract Item createItem();

    // Lựa chọn Factory phù hợp dựa vào loại vật phẩm trong DTO.
        public static ItemFactory fromDto(CreateItemRequestDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Invalid DTO");
        }

        dto.validate(); // Kiểm tra dữ liệu vật phẩm có hợp lệ không.

        String name = dto.getName();
        String description = dto.getDescription();
        Map<String, Object> extraFields = dto.getExtraFields();

        switch (dto.getType()) {
            case ELECTRONICS: {
                // Lấy brand từ extraFields.
                String brand = (String) extraFields.get("brand");
                // Chuyển số tháng bảo hành sang kiểu int.
                int warrantyMonths = new BigDecimal(extraFields.get("warrantyMonths").toString().trim()).intValueExact();
                // Trả về Factory chuyên tạo đồ điện tử.
                return new ElectronicsFactory(name, description, brand, warrantyMonths);
            }

            case ART: {
                // Lấy tên nghệ sĩ và chất liệu của tác phẩm.
                String artist = (String) extraFields.get("artist");
                String medium = (String) extraFields.get("medium");
                // Chuyển năm tạo ra tác phẩm sang int.
                int yearCreated = new BigDecimal(extraFields.get("yearCreated").toString().trim()).intValueExact();
                // Trả về Factory chuyên tạo tác phẩm nghệ thuật.
                return new ArtFactory(name, description, artist, yearCreated, medium);
            }

            case VEHICLE: {
                // Lấy tên hãng xe.
                String brand = (String) extraFields.get("brand");
                // Chuyển năm sản xuất sang int.
                int manufactureYear = new BigDecimal(extraFields.get("manufactureYear").toString().trim()).intValueExact();
                // Chuyển số km đã đi sang double.
                double odo = Double.parseDouble(extraFields.get("odo").toString().trim());
                // Trả về Factory chuyên tạo phương tiện.
                return new VehicleFactory(name, description, brand, manufactureYear, odo);
            }
            default: {
                throw new IllegalArgumentException("Unsupported item type");
            }
        }
    }
}