package com.auctionuet.server.repository;

import com.auctionuet.server.model.StockHistory;

import java.util.List;

public interface StockHistoryRepository {
    StockHistory save(StockHistory history);

    List<StockHistory> findByProductId(String productId);
}
