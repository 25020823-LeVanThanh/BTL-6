package com.auctionuet.server.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "stock_history")
@Getter
@Setter
public class StockHistory {
    @Id
    @Column(nullable = false, length = 64)
    private String id;

    @Column(nullable = false, length = 64)
    private String productId;

    @Column(nullable = false)
    private int quantity;

    /** IN = thêm vào, OUT = rút ra. Null cũ coi như IN. */
    @Column(length = 16)
    private String changeType;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    public StockHistory() {
    }

    public StockHistory(String productId, int quantity) {
        this(productId, quantity, "IN");
    }

    public StockHistory(String productId, int quantity, String changeType) {
        this.id = UUID.randomUUID().toString();
        this.productId = productId;
        this.quantity = quantity;
        this.changeType = changeType;
        this.createdAt = LocalDateTime.now();
    }

    public String resolvedChangeType() {
        return changeType == null || changeType.isBlank() ? "IN" : changeType;
    }
}
