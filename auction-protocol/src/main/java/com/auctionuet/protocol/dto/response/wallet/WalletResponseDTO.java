package com.auctionuet.protocol.dto.response.wallet;

public class WalletResponseDTO {
    private String walletId;
    private String userId;
    private double balance;        // Số dư khả dụng hiện tại
    private double frozenBalance;// Số tiền đang tạm khóa do đang đặt thầu (bid)
    private double totalBalance;
    private String currency;     // VD: "VND"
    private String updatedAt;


    public WalletResponseDTO() {
    }

    public WalletResponseDTO(String walletId, String userId, double balance,
                             double frozenBalance, String currency, String updatedAt) {
        this.walletId = walletId;
        this.userId = userId;
        this.balance = balance;
        this.frozenBalance = frozenBalance;
        this.totalBalance = balance + frozenBalance;
        this.currency = currency;
        this.updatedAt = updatedAt;

    }

    // Getters và Setters
    public String getWalletId() { return walletId; }
    public void setWalletId(String walletId) { this.walletId = walletId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public double getBalance() { return balance; }
    public void setBalance(double balance) { this.balance = balance; }

    public double getFrozenBalance() { return frozenBalance; }
    public void setFrozenBalance(double frozenBalance) { this.frozenBalance = frozenBalance; }

    public double getTotalBalance() {
        return totalBalance != 0 ? totalBalance : (balance + frozenBalance);
    }
    public void setTotalBalance(double totalBalance) {
        this.totalBalance = totalBalance;
    }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
    public double getAvailableBalance() {
        return balance;
    }

    public double getLockedBalance() {
        return frozenBalance;
    }
}
