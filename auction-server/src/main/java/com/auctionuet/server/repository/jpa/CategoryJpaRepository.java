package com.auctionuet.server.repository.jpa;

import com.auctionuet.server.model.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CategoryJpaRepository extends JpaRepository<Category, String> {
	Optional<Category> findByNameIgnoreCase(String name);
}
