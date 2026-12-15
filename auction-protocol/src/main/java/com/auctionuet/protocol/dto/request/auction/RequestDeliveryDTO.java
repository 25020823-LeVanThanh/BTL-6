package com.auctionuet.protocol.dto.request.auction;

import com.auctionuet.protocol.dto.ValidatableDTO;

/** Winner gửi thông tin nhận hàng sau khi đã thanh toán. */
public class RequestDeliveryDTO implements ValidatableDTO {
    private String auctionId;
    private String recipientName;
    private String address;
    private String phone;

    @Override
    public void validate() {
        if (auctionId == null || auctionId.isBlank()) {
            throw new IllegalArgumentException("auctionId không hợp lệ");
        }
        if (recipientName == null || recipientName.isBlank()) {
            throw new IllegalArgumentException("Tên người nhận không được để trống");
        }
        if (address == null || address.isBlank()) {
            throw new IllegalArgumentException("Địa chỉ nhận không được để trống");
        }
        if (phone == null || phone.isBlank()) {
            throw new IllegalArgumentException("Số điện thoại không được để trống");
        }
    }

    public String getAuctionId() {
        return auctionId;
    }

    public void setAuctionId(String auctionId) {
        this.auctionId = auctionId;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public void setRecipientName(String recipientName) {
        this.recipientName = recipientName;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }
}
