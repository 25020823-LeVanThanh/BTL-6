package com.auctionuet.server.model;

import com.auctionuet.protocol.enums.ItemApprovalStatus;
import com.auctionuet.protocol.enums.ItemCondition;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "products")
@Getter
public class Product {
    @Id
    @Column(nullable = false, length = 64)
    private String id;

    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "item_id", nullable = false, unique = true)
    private Item item;

    @ManyToOne
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @ManyToOne
    @JoinColumn(name = "seller_id", nullable = false)
    private User seller;                    // Dùng User để nhận trực tiếp người dùng đã được xác thực từ Session.

    @Column(precision = 19, scale = 2)
    private BigDecimal startingPrice;       // Sử dụng BigDecimal thay vì double giúp thực hiện các phép tính thập phân chính xác hơn

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ProductStatus status;

    private String imageUrl;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ItemApprovalStatus approvalStatus;

    private LocalDateTime createdAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "item_condition", length = 20)
    private ItemCondition condition;

    @Column(nullable = false, columnDefinition = "INT NOT NULL DEFAULT 1")
    private int quantity = 1;               // Tồn kho; 0 = hết hàng
    /* LƯU Ý:
    - double được sử dụng để biểu diễn số thực với độ chính xác hữu hạn, phục vụ các phép tính cần tốc độ cao
    - Dù không biểu diễn chính xác mọi số thập phân, độ chính xác của double vẫn đủ cho nhiều ứng dụng.
    - Với tiền tệ, ưu tiên BigDecimal để tránh sai số biểu diễn thập phân và kiểm soát quy tắc làm tròn.
     */

    public Product() {
    }

    // Constructor 5 tham số tạo sản phẩm mới và tự sinh ID bằng UUID
    public Product(Item item,
                   Category category,
                   User seller,
                   ProductStatus status,
                   BigDecimal startingPrice) {
        this.id = UUID.randomUUID().toString();
        setItem(item);
        setCategory(category);
        setSeller(seller);
        if(status == null) {
            setStatus(ProductStatus.PENDING);
        }
        else {
            setStatus(status);
        }
        setStartingPrice(startingPrice);
        setApprovalStatus(ItemApprovalStatus.PENDING);
        setCreatedAt(LocalDateTime.now());
    }

    // Constructor 7 tham số
    public Product(Item item,
                   Category category,
                   User seller,
                   ProductStatus status,
                   BigDecimal startingPrice,
                   ItemCondition condition,
                   String imageUrl) {
        this(item, category, seller, status, startingPrice);
        setCondition(condition);
        setImageUrl(imageUrl);
    }

    // Constructor 10 tham số dùng để khôi phục sản phẩm từ JSON
    @JsonCreator
    public Product(
            @JsonProperty("id") String id,
            @JsonProperty("item") Item item,
            @JsonProperty("category") Category category,
            @JsonProperty("seller") User seller,
            @JsonProperty("startingPrice") BigDecimal startingPrice,
            @JsonProperty("status") ProductStatus status,
            @JsonProperty("imageUrl") String imageUrl,
            @JsonProperty("approvalStatus") ItemApprovalStatus approvalStatus,
            @JsonProperty("createdAt") LocalDateTime createdAt,
            @JsonProperty("condition") ItemCondition condition) {
        setId(id);
        setItem(item);
        setCategory(category);
        setSeller(seller);
        setStartingPrice(startingPrice);
        setStatus(status);
        setImageUrl(imageUrl);
        setApprovalStatus(approvalStatus);
        setCreatedAt(createdAt);
        setCondition(condition);
    }


    // Viết các hàm setter
    public void setId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Invalid product ID");
        }
        this.id = id;
    }

    public void setItem (Item item) {
        // Ta chỉ xét trường hợp item == null do chỉ kiểm tra null để đảm bảo có đối tượng món hàng được truyền vào.
        // Tên và mô tả món hàng được xử lý theo quy tắc của lớp Item.
        if (item == null) {
            throw new IllegalArgumentException ("Invalid item");
        }
        else {
            this.item = item;
        }
    }

    public void setCategory (Category category) {
        if (category == null) {
            throw new IllegalArgumentException("Invalid category");
        }
        else {
            this.category = category;
        }
    }

    public void setSeller (User seller) {
        if (seller == null) {
            throw new IllegalArgumentException("Invalid seller");
        }
        else {
            this.seller = seller;
        }
    }

    /* Sử dụng kiểu ProductStatus thay vì String vì:
    - Đây là kiểu liệt kê (enum) đã được định nghĩa trước với bốn trạng thái hợp lệ
    - Tránh trường hợp người dùng có thể gán status với 1 chuỗi khác (VD: status = "abcde")
    - Ta có thể viết: status = ProductStatus.PENDING;
     */
    public void setStatus (ProductStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Invalid status");
        }
        else {
            this.status = status;
        }
    }

    public void setStartingPrice (BigDecimal startingPrice) {
        if(startingPrice == null) {
            throw new IllegalArgumentException("Invalid starting price");
        } else if (startingPrice.compareTo(BigDecimal.ZERO) <= 0) {      // Biểu thức trả về true nếu startingPrice nhỏ hơn bằng 0
            throw new IllegalArgumentException("Invalid starting price");
        }
        else {
            this.startingPrice = startingPrice;
        }
    }

    public void setApprovalStatus(ItemApprovalStatus approvalStatus) {
        if(approvalStatus == null) {
            throw new IllegalArgumentException("Invalid approval status");
        }
        else {
            this.approvalStatus = approvalStatus;
        }
    }

    public void setCondition(ItemCondition condition) {
        if(condition == null) {
            throw new IllegalArgumentException("Invalid condition");
        }
        else {
            this.condition = condition;
        }
    }

    public void setQuantity(int quantity) {
        if (quantity < 0) {
            throw new IllegalArgumentException("Invalid quantity");
        }
        this.quantity = quantity;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;           // Không nhất thiết phải có ảnh sản phẩm
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        if(createdAt == null) {
            throw new IllegalArgumentException("Invalid create time");
        }
        else {
            this.createdAt = createdAt;
        }
    }
}