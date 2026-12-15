package com.auctionuet.server.repository.impl;

import com.auctionuet.server.model.StockHistory;
import com.auctionuet.server.repository.StockHistoryRepository;
import com.auctionuet.server.repository.jpa.StockHistoryJpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public class StockHistoryRepositoryImpl implements StockHistoryRepository {
    private final StockHistoryJpaRepository jpa;

    public StockHistoryRepositoryImpl(StockHistoryJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional
    public StockHistory save(StockHistory history) {
        return jpa.save(history);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StockHistory> findByProductId(String productId) {
        return jpa.findByProductIdOrderByCreatedAtDesc(productId);
    }
}
