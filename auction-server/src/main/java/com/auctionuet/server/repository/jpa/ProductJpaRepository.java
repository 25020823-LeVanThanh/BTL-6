package com.auctionuet.server.repository.jpa;

import com.auctionuet.server.model.Product;
import com.auctionuet.server.model.ProductStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProductJpaRepository extends JpaRepository<Product, String> {
	List<Product> findBySeller_Id(String sellerId);

	List<Product> findByStatus(ProductStatus status);

	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("UPDATE Product p SET p.quantity = :quantity WHERE p.id = :id")
	int updateQuantity(@Param("id") String id, @Param("quantity") int quantity);
}
