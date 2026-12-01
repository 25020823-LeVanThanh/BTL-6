package com.auctionuet.server.repository;

import com.auctionuet.server.model.BidTransaction;
import java.util.List;

// Lưu/đọc lịch sử giao dịch ví (BidTransaction) — thường ghi transactions.json
public interface TransactionRepository {
    BidTransaction save(BidTransaction tx);              // thêm hoặc cập nhật 1 giao dịch
    List<BidTransaction> findByUserId(String userId);    // mọi giao dịch của 1 user
    List<BidTransaction> findByAuctionId(String auctionId); // mọi giao dịch của 1 phiên
    List<BidTransaction> findAll();                      // toàn bộ giao dịch
}
