/* VAI TRÒ FILE:
- Chuyển đổi Product phía Server thành ItemDTO để gửi cho Client
- Chỉ lấy những thông tin cần thiết, tránh gửi dữ liệu nội bộ
 */

package com.auctionuet.server.mapper;

import java.util.Map;
import java.util.HashMap;

import com.auctionuet.server.model.Item;
import com.auctionuet.server.model.Electronics;
import com.auctionuet.server.model.Art;
import com.auctionuet.server.model.Vehicle;
import com.auctionuet.protocol.enums.ItemType;
import com.auctionuet.server.model.Product;
import com.auctionuet.protocol.dto.response.item.ItemDTO;
import com.auctionuet.server.model.User;
import com.auctionuet.server.util.AccountKeys;
import com.auctionuet.protocol.dto.response.user.UserDTO;
import com.auctionuet.protocol.enums.UserRole;

public class ItemMapper {
    public static ItemDTO toDto(Product product) {
        if (product == null || product.getItem() == null || product.getStartingPrice() == null) {
            throw new IllegalArgumentException("Invalid product");
        }
        // Tạo đối tượng ItemDTO để chứa dữ liệu trả về
        ItemDTO dto = new ItemDTO();

        // Chuyển đổi các thuộc tính của sản phẩm
        dto.setId(product.getId());
        dto.setName(product.getItem().getName());
        dto.setDescription(product.getItem().getDescription());
        dto.setStartingPrice(product.getStartingPrice().doubleValue());
        dto.setCondition(product.getCondition());
        dto.setImageUrl(product.getImageUrl());
        dto.setApprovalStatus(product.getApprovalStatus());
        dto.setCreatedAt(product.getCreatedAt());
        dto.setQuantity(product.getQuantity());

        // Xác định loại vật phẩm
        Item item = product.getItem();
        // Tạo Map để chứa các thuộc tính riêng của từng loại vật phẩm
        Map<String, Object> extraFields = new HashMap<>();

        if (item instanceof Electronics) {
            dto.setType(ItemType.ELECTRONICS);
            // Ép kiểu để lấy được các thuộc tính riêng của đồ điện tử
            Electronics electronics = (Electronics) item;
            // Đưa thương hiệu và thời gian bảo hành vào Map
            extraFields.put("brand", electronics.getBrand());
            extraFields.put("warrantyMonths", electronics.getWarrantyMonths());
        }

        else if(item instanceof Art) {
            dto.setType(ItemType.ART);
            Art art = (Art) item;

            extraFields.put("artist", art.getArtist());
            extraFields.put("yearCreated", art.getYearCreated());
            extraFields.put("medium", art.getMedium());
        }
        else if(item instanceof Vehicle) {
            dto.setType(ItemType.VEHICLE);
            Vehicle vehicle = (Vehicle) item;

            extraFields.put("brand", vehicle.getBrand());
            extraFields.put("manufactureYear", vehicle.getManufactureYear());
            extraFields.put("odo", vehicle.getOdo());
        }
        else {
            throw new IllegalArgumentException("Unsupported item type");
        }

        // Gán các thuộc tính riêng vừa lấy được vào DTO
        dto.setExtraFields(extraFields);
        // Lấy thông tin người bán từ sản phẩm
        User seller = product.getSeller();
        if (seller == null || seller.getAccount() == null || seller.getRole() == null) {
            throw new IllegalArgumentException("Invalid seller");
        }

        // Tạo DTO để chứa những thông tin cần thiết của người bán
        UserDTO sellerDto = new UserDTO();
        // Gán thông tin người bán.
        sellerDto.setId(seller.getId());
        sellerDto.setUsername(AccountKeys.display(seller.getAccount().getUsername()));
        sellerDto.setFullName(seller.getFullName());
        sellerDto.setEmail(null);                                           // Không gửi email cá nhân của người bán
        sellerDto.setRole(UserRole.valueOf(seller.getRole().name()));       // Chuyển đổi Role của Server thành UserRole của Protocol
        dto.setSeller(sellerDto);                                           // Gán thông tin người bán vào DTO vật phẩm
        return dto;
    }
}