// VAI TRÒ FILE: ItemCondition là kiểu liệt kê (enum) dùng để biểu diễn tình trạng vật lý của vật phẩm được đăng đấu giá.

package com.auctionuet.protocol.enums;

public enum ItemCondition {
    // Sử dụng enum có tham số để người dùng dễ hiểu về tình trạng sản phẩm hơn
    NEW ("New (100%)"),                  // Mới hoàn toàn
    LIKE_NEW ("Like new (90%)"),         // Gần như mới
    GOOD ("Good (75%)"),                 // Tình trạng tốt
    FAIR ("Fair (50%)"),                 // Tình trạng trung bình
    POOR ("Poor (< 25%)");               // Tình trạng kém

    private final String label;          // Label lưu nội dung
    ItemCondition(String label) {        // Constructor
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
