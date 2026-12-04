/**
 * DTO request chỉ chứa auctionId, dùng cho các action về bid không cần thêm dữ liệu
 * (SUBSCRIBE, UNSUBSCRIBE, GET_BID_HISTORY, CANCEL_AUTO_BID, CHECK_AUTO_BID). validate() báo lỗi nếu auctionId rỗng.
 */
package com.auctionuet.protocol.dto.request.bid;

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