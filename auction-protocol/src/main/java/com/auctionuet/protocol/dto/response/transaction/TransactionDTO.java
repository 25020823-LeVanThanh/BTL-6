package com.auctionuet.protocol.dto.response.transaction;
import com.auctionuet.protocol.enums.TransactionType;
import java.time.LocalDateTime;
public class TransactionDTO {
    private String id;
    private String userId;
    private String auctionId;
    private double amount;
    private TransactionType type;
    private LocalDateTime timestamp;
    private String usernameSnapshot;
    private String description;

    public TransactionDTO() {
    }

    public TransactionDTO(String id, String userId, String auctionId, double amount,
                          TransactionType type, LocalDateTime timestamp, String usernameSnapshot, String description) {
        this.id = id;
        this.userId = userId;
        this.auctionId = auctionId;
        this.amount = amount;
        this.type = type;
        this.timestamp = timestamp;
        this.usernameSnapshot = usernameSnapshot;
        this.description = description;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getAuctionId() {
        return auctionId;
    }

    public void setAuctionId(String auctionId) {
        this.auctionId = auctionId;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public TransactionType getType() {
        return type;
    }

    public void setType(TransactionType type) {
        this.type = type;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public LocalDateTime getCreatedAt() { return timestamp; }

    public void setCreatedAt(LocalDateTime createdAt) { this.timestamp = createdAt; }

    public String getUsernameSnapshot() {
        return usernameSnapshot;
    }

    public void setUsernameSnapshot(String usernameSnapshot) {
        this.usernameSnapshot = usernameSnapshot;
    }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
