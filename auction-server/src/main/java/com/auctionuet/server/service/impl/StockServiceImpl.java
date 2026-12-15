package com.auctionuet.server.service.impl;

import com.auctionuet.server.model.Product;
import com.auctionuet.server.model.StockHistory;
import com.auctionuet.server.repository.ProductRepository;
import com.auctionuet.server.repository.StockHistoryRepository;
import com.auctionuet.server.service.StockService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StockServiceImpl implements StockService {
    private final ProductRepository products;
    private final StockHistoryRepository histories;

    public StockServiceImpl(ProductRepository products, StockHistoryRepository histories) {
        this.products = products;
        this.histories = histories;
    }

    @Override
    @Transactional
    public void recordInitial(Product product) {
        histories.save(new StockHistory(product.getId(), product.getQuantity(), "IN"));
    }

    @Override
    @Transactional
    public Product restock(String productId, String sellerId, int quantity) {
        return adjust(productId, sellerId, quantity, true);
    }

    @Override
    @Transactional
    public Product withdraw(String productId, String sellerId, int quantity) {
        return adjust(productId, sellerId, quantity, false);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StockHistory> history(String productId) {
        return histories.findByProductId(productId);
    }

    @Override
    public void requireAvailable(Product product, int quantity) {
        if (product.getQuantity() <= 0) {
            throw new IllegalStateException("Vật phẩm đã hết hàng");
        }
        if (quantity > product.getQuantity()) {
            throw new IllegalStateException("Số lượng vượt quá tồn kho (" + product.getQuantity() + ")");
        }
    }

    @Override
    @Transactional
    public void consume(Product product, int quantity) {
        requireAvailable(product, quantity);
        product.setQuantity(product.getQuantity() - quantity);
        products.save(product);
    }

    @Override
    @Transactional
    public void restore(Product product, int quantity) {
        int add = Math.max(1, quantity);
        product.setQuantity(product.getQuantity() + add);
        products.save(product);
    }

    private Product adjust(String productId, String sellerId, int quantity, boolean add) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn 0");
        }
        Product product = products.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm"));
        requireOwner(product, sellerId);
        if (!add) {
            requireAvailable(product, quantity);
        }
        int next = add ? product.getQuantity() + quantity : product.getQuantity() - quantity;
        products.updateQuantity(productId, next);
        product.setQuantity(next);
        histories.save(new StockHistory(productId, quantity, add ? "IN" : "OUT"));
        return products.findById(productId).orElse(product);
    }

    private void requireOwner(Product product, String userId) {
        if (product.getSeller() == null || !product.getSeller().getId().equals(userId)) {
            throw new SecurityException("You are not the owner of this product");
        }
    }
}
