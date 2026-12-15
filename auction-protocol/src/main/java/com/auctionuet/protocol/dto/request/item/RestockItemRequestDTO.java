package com.auctionuet.protocol.dto.request.item;

import com.auctionuet.protocol.dto.ValidatableDTO;
import com.auctionuet.protocol.enums.StockChangeType;

/** Seller thêm (IN) hoặc rút (OUT) số lượng tồn kho. */
public class RestockItemRequestDTO implements ValidatableDTO {
    private String itemId;
    private int quantity;
    /** IN = thêm hàng, OUT = rút hàng. Null/blank coi như IN. */
    private String changeType = StockChangeType.IN.name();

    public RestockItemRequestDTO() {
    }

    @Override
    public void validate() {
        if (itemId == null || itemId.isBlank()) {
            throw new IllegalArgumentException("itemId không hợp lệ");
        }
        if (quantity < 1) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn 0");
        }
        if (changeType != null && !changeType.isBlank()
                && !"IN".equalsIgnoreCase(changeType)
                && !"OUT".equalsIgnoreCase(changeType)) {
            throw new IllegalArgumentException("changeType phải là IN hoặc OUT");
        }
    }

    public boolean isWithdraw() {
        return "OUT".equalsIgnoreCase(changeType);
    }

    public String getItemId() {
        return itemId;
    }

    public void setItemId(String itemId) {
        this.itemId = itemId;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public String getChangeType() {
        return changeType;
    }

    public void setChangeType(String changeType) {
        this.changeType = changeType;
    }

    /** Tương thích client cũ gửi boolean withdraw. */
    public void setWithdraw(boolean withdraw) {
        this.changeType = withdraw ? StockChangeType.OUT.name() : StockChangeType.IN.name();
    }
}
