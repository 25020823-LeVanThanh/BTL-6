package com.auctionuet.server.repository.jpa;

import com.auctionuet.server.model.Product;
import com.auctionuet.server.model.ProductStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductJpaRepository extends JpaRepository<Product, String> {
	List<Product> findBySeller_Id(String sellerId);

	List<Product> findByStatus(ProductStatus status);
}
