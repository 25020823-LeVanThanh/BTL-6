package com.auctionuet.protocol.dto.response.wallet;

import java.math.BigDecimal;
public class WalletResponseDTO {
    private String walletId;
    private String userId;
    private BigDecimal balance;        // Số dư khả dụng hiện tại
    private BigDecimal frozenBalance;  // Số tiền đang tạm khóa do đang đặt thầu (bid)
    private String currency;           // VD: "VND"


    public WalletResponseDTO() {
    }

    public WalletResponseDTO(String walletId, String userId, BigDecimal balance,
                             BigDecimal frozenBalance, String currency, String updatedAt) {
        this.walletId = walletId;
        this.userId = userId;
        this.balance = balance;
        this.frozenBalance = frozenBalance;
        this.currency = currency;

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

}
