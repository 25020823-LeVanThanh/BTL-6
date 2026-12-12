package com.auctionuet.protocol.dto.response.wallet;

import java.math.BigDecimal;
public class WalletResponseDTO {
    private String walletId;
    private String userId;
    private BigDecimal balance;        // Số dư khả dụng hiện tại
    private BigDecimal frozenBalance;  // Số tiền đang tạm khóa do đang đặt thầu (bid)
    private String currency;     // VD: "VND"
    private String updatedAt;


    public WalletResponseDTO() {
    }

    public WalletResponseDTO(String walletId, String userId, BigDecimal balance,
                             BigDecimal frozenBalance, String currency, String updatedAt) {
        this.walletId = walletId;
        this.userId = userId;
        this.balance = balance;
        this.frozenBalance = frozenBalance;
        this.currency = currency;
        this.updatedAt = updatedAt;

    }

    // Getters và Setters
    public String getWalletId() { return walletId; }
    public void setWalletId(String walletId) { this.walletId = walletId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }

    public BigDecimal getFrozenBalance() { return frozenBalance; }
    public void setFrozenBalance(BigDecimal frozenBalance) { this.frozenBalance = frozenBalance; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }

    public double getTotalBalance() {
        double avail = (balance != null) ? balance.doubleValue() : 0.0;
        double frozen = (frozenBalance != null) ? frozenBalance.doubleValue() : 0.0;
        return avail + frozen;
    }

    // Phòng trường hợp Client gọi getAvailableBalance() / getLockedBalance() kiểu double
    public double getAvailableBalance() {
        return (balance != null) ? balance.doubleValue() : 0.0;
    }

    public double getLockedBalance() {
        return (frozenBalance != null) ? frozenBalance.doubleValue() : 0.0;
    }

}
