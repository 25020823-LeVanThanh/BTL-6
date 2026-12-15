// VAI TRÒ CỦA FILE: ItemDTO là Response DTO, dùng để biểu diễn thông tin vật phẩm mà Server trả về cho Client
package com.auctionuet.protocol.dto.response.item;

import com.auctionuet.protocol.enums.ItemType;
import com.auctionuet.protocol.enums.ItemCondition;
import com.auctionuet.protocol.enums.ItemApprovalStatus;
import com.auctionuet.protocol.dto.response.user.UserDTO;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.util.Map;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor              // Lombok tự động sinh ra constructor rỗng
@AllArgsConstructor             // Lombok tạo ra constructor đầy đủ 12 tham số
public class ItemDTO {
    private String id;                                      // Mã định danh
    private String name;                                    // Tên sản phẩm
    private String description;                             // Mô tả sản phẩm
    private double startingPrice;                           // Giá khởi điểm
    private ItemType type;                                  // Loại sản phẩm
    private ItemCondition condition;                        // Tình trạng sản phẩm
    private String imageUrl;                                // Link ảnh
    private Map<String, Object> extraFields;                // Thuộc tính đặc thù
    private ItemApprovalStatus approvalStatus;              // Trạng thái xét duyệt của Admin
    private LocalDateTime createdAt;                        // Thời điểm đăng bán sản phẩm
    private UserDTO seller;                                 // Thông tin người bán
    private int quantity = 1;                               // Số lượng tồn kho

    /* LƯU Ý: Nạp chồng Constructor
    - Có tất cả 3 constructor, Lombok tạo ra constructor rỗng và constructor 11 tham số, ta tạo ra constructor 9 tham số
    - Constructor rỗng: Khởi tạo đối tượng rỗng, sau đó gán dữ liệu qua Setter
    - Constructor 9 tham số: Đảm bảo tương thích với Client và test
    - Constructor 11 tham số: Khởi tạo đối tượng với đầy đủ thông tin vật phẩm
     */

    // Constructor 9 tham số (không bao gồm approvalStatus và createdAt)
    public ItemDTO(String id,
                   String name,
                   String description,
                   double startingPrice,
                   ItemType type,
                   UserDTO seller,
                   String imageUrl,
                   ItemCondition condition,
                   Map<String, Object> extraFields) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.startingPrice = startingPrice;
        this.type = type;
        this.seller = seller;
        this.imageUrl = imageUrl;
        this.condition = condition;
        this.extraFields = extraFields;
    }
}
