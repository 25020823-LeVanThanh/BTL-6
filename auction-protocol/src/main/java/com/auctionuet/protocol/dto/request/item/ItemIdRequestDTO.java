// VAI TRÒ FILE: Giúp Server nhận biết mã định danh sản phẩm mà Client gửi
package com.auctionuet.protocol.dto.request.item;

import com.auctionuet.protocol.dto.ValidatableDTO;

public class ItemIdRequestDTO implements ValidatableDTO {
    private String itemId;

    public ItemIdRequestDTO() {}        // Constructor rỗng

    // Getter & Setter
    public String getItemId() {
        return itemId;
    }
    public void setItemId(String itemId) {
        this.itemId = itemId;
    }

    @Override
    public void validate() {
        if(itemId == null || itemId.isBlank()) {
            throw new IllegalArgumentException("Invalid item ID");
        }
    }
}
