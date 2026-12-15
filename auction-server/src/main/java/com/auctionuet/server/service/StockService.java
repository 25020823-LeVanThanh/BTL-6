package com.auctionuet.server.service;

import com.auctionuet.server.model.Product;
import com.auctionuet.server.model.StockHistory;

import java.util.List;

/** Quản lý tồn kho vật phẩm và lịch sử thêm/rút hàng. */
public interface StockService {
    /** Ghi lần nhập đầu tiên khi tạo vật phẩm. */
    void recordInitial(Product product);

    /** Seller cộng thêm hàng; trả về sản phẩm đã cập nhật. */
    Product restock(String productId, String sellerId, int quantity);

    /** Seller rút hàng khỏi kho; trả về sản phẩm đã cập nhật. */
    Product withdraw(String productId, String sellerId, int quantity);

    /** Lịch sử thêm/rút, mới nhất trước. */
    List<StockHistory> history(String productId);

    /** Ném IllegalStateException khi hết hàng hoặc không đủ số lượng. */
    void requireAvailable(Product product, int quantity);

    /** Trừ tồn kho khi phiên được tạo. */
    void consume(Product product, int quantity);

    /** Trả lại tồn khi hủy phiên (không ghi lịch sử seller). */
    void restore(Product product, int quantity);
}
