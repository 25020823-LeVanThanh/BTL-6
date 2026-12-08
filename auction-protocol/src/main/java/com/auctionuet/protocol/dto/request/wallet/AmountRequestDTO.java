package com.auctionuet.protocol.dto.request.wallet;
import com.auctionuet.protocol.dto.ValidatableDTO;

public class AmountRequestDTO implements ValidatableDTO{
    private double amount;

    public AmountRequestDTO() {
    }

    public AmountRequestDTO(double amount) {
        this.amount = amount;
    }
    @Override
    public void validate() {
        // Kiểm tra số tiền hợp lệ và phải lớn hơn 0
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("Amount must be greater than 0");
        }
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }
}
