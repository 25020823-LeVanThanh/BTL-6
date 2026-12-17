/*
* Khi một người dùng (thường là seller) bấm "Tạo phiên đấu giá" trên client, toàn bộ thông tin họ nhập được gói vào DTO
*  này, gửi lên server dưới dạng JSON, và server dùng nó để tạo Auction mới
*/
package com.auctionuet.protocol.dto.request.auction;

import com.auctionuet.protocol.dto.ValidatableDTO;

import java.time.LocalDateTime;

public class CreateAuctionRequestDTO implements ValidatableDTO {
    private String itemId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String title;
    private String description;
    private int antiSnipingWindowSeconds;
    private int antiSnipingExtensionSeconds;
    private double depositAmount;
    private double bidIncrement;
    private int quantity = 1;

    public CreateAuctionRequestDTO(){
    }
    @Override
    public void validate() {
        if (itemId == null || itemId.isBlank()) {
            throw new IllegalArgumentException("itemId không hợp lệ");
        }
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("title không hợp lệ");
        }
        if (startTime == null || endTime == null || !startTime.isBefore(endTime)) {
            throw new IllegalArgumentException("startTime/endTime không hợp lệ");
        }
        if (antiSnipingWindowSeconds < 0 || antiSnipingExtensionSeconds < 0) {
            throw new IllegalArgumentException("anti-sniping không được âm");
        }
        if (depositAmount <= 0) {
            throw new IllegalArgumentException("depositAmount phải lớn hơn 0");
        }
        if (!Double.isFinite(bidIncrement) || bidIncrement <= 0) {
            throw new IllegalArgumentException("bidIncrement phải lớn hơn 0");
        }
        if (quantity < 1) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn 0");
        }
    }
    public double getDepositAmount() {
        return depositAmount;
    }
    public void setDepositAmount(double depositAmount) {
        this.depositAmount = depositAmount;
    }
    public double getBidIncrement() {
        return bidIncrement;
    }
    public void setBidIncrement(double bidIncrement) {
        this.bidIncrement = bidIncrement;
    }
    public int getQuantity() {
        return quantity;
    }
    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }
    public String getItemId() {
        return itemId;
    }
    public void setItemId(String itemId) {
        this.itemId = itemId;
    }
    public LocalDateTime getStartTime() {
        return startTime;
    }
    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }
    public LocalDateTime getEndTime() {
        return endTime;
    }
    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }
    public String getTitle() {
        return title;
    }
    public void setTitle(String title) {
        this.title = title;
    }
    public String getDescription() {
        return description;
    }
    public void setDescription(String description) {
        this.description = description;
    }
    public int getAntiSnipingWindowSeconds() {
        return antiSnipingWindowSeconds;
    }
    public void setAntiSnipingWindowSeconds(int antiSnipingWindowSeconds) {
        this.antiSnipingWindowSeconds = antiSnipingWindowSeconds;
    }
    public int getAntiSnipingExtensionSeconds() {
        return antiSnipingExtensionSeconds;
    }
    public void setAntiSnipingExtensionSeconds(int antiSnipingExtensionSeconds) {
        this.antiSnipingExtensionSeconds = antiSnipingExtensionSeconds;
    }
}
