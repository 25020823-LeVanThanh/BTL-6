package com.auctionuet.server.repository.jpa;

import com.auctionuet.server.model.StockHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockHistoryJpaRepository extends JpaRepository<StockHistory, String> {
    List<StockHistory> findByProductIdOrderByCreatedAtDesc(String productId);
}
