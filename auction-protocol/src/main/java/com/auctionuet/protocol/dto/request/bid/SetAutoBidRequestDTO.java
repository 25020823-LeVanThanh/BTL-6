/**
 * DTO request bật đặt giá tự động (BidClient.setAutoBid), gồm auctionId, maxBid và increment.
 * validate() báo lỗi nếu auctionId rỗng hoặc maxBid, increment <= 0.
 */
package com.auctionuet.protocol.dto.request.bid;
import com.auctionuet.protocol.dto.ValidatableDTO;
public class SetAutoBidRequestDTO implements ValidatableDTO {
    private String auctionId;
    private double maxBid;
    private double increment;
    public SetAutoBidRequestDTO() {}
    @Override
    public void validate() {
        if (auctionId == null || auctionId.isBlank()) {
            throw new IllegalArgumentException("auctionId không hợp lệ");
        }
        if (maxBid <= 0) {
            throw new IllegalArgumentException("maxBid phải > 0");
        }
        if (increment <= 0) {
            throw new IllegalArgumentException("increment phải > 0");
        }
    }
    public String getAuctionId() { return auctionId; }
    public void setAuctionId(String auctionId) { this.auctionId = auctionId; }
    public double getMaxBid() { return maxBid; }
    public void setMaxBid(double maxBid) { this.maxBid = maxBid; }
    public double getIncrement() { return increment; }
    public void setIncrement(double increment) { this.increment = increment; }
}

