/**
 * DTO request chỉ chứa auctionId, dùng cho các action không cần thêm dữ liệu
 * (START_AUCTION, GET_AUCTION_DETAIL, PAY_AUCTION...). validate() báo lỗi nếu auctionId rỗng.
 */
package com.auctionuet.protocol.dto.request.auction;

import com.auctionuet.protocol.dto.ValidatableDTO;

public class AuctionIdRequestDTO implements ValidatableDTO{
    private String auctionId;

    public AuctionIdRequestDTO() {}

    @Override
    public void validate() {
        if (auctionId == null || auctionId.isBlank()) {
            throw new IllegalArgumentException("auctionId không hợp lệ");
        }
    }
    public String getAuctionId() { return auctionId; }
    public void setAuctionId(String auctionId) { this.auctionId = auctionId; }
}
