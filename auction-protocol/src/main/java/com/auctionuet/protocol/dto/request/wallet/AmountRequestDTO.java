package com.auctionuet.protocol.dto.request.wallet;

public class AmountRequestDTO {
    private double amount;

    public AmountRequestDTO() {
    }

    public AmountRequestDTO(double amount) {
        this.amount = amount;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }
}
