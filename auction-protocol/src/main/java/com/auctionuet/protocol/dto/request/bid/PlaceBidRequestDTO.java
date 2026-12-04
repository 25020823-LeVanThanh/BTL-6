/**
 * DTO request đặt giá (BidClient.placeBid), gồm auctionId và amount.
 * validate() báo lỗi nếu auctionId rỗng hoặc amount <= 0.
 */
package com.auctionuet.protocol.dto.request.bid;

import com.auctionuet.protocol.dto.ValidatableDTO;

public class PlaceBidRequestDTO implements ValidatableDTO{
    private String auctionId;
    private double amount;

    public PlaceBidRequestDTO(){}

    @Override
    public void validate() {
        if (auctionId == null || auctionId.isBlank()) {
            throw new IllegalArgumentException("auctionId không hợp lệ");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("amount phải > 0");
        }
    }
    public String getAuctionId() { return auctionId; }
    public void setAuctionId(String auctionId) { this.auctionId = auctionId; }
    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }
}
