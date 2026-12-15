package com.auctionuet.server.repository.impl;

import com.auctionuet.server.model.Product;
import com.auctionuet.server.model.ProductStatus;
import com.auctionuet.server.repository.ProductRepository;
import com.auctionuet.server.repository.jpa.ProductJpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class ProductRepositoryImpl implements ProductRepository {
	private final ProductJpaRepository jpa;

	public ProductRepositoryImpl(ProductJpaRepository jpa) {
		this.jpa = jpa;
	}

	@Override
	@Transactional
	public Product save(Product product) {
		if (product.getId() == null || product.getId().isBlank()) {
			product.setId(UUID.randomUUID().toString());
		}
		return jpa.save(product);
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<Product> findById(String id) {
		return jpa.findById(id).map(this::touchAssociations);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Product> findAll() {
		return jpa.findAll().stream().map(this::touchAssociations).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<Product> findBySellerId(String sellerId) {
		return jpa.findBySeller_Id(sellerId).stream().map(this::touchAssociations).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<Product> findByStatus(ProductStatus status) {
		return jpa.findByStatus(status).stream().map(this::touchAssociations).toList();
	}

	@Override
	@Transactional
	public void deleteById(String id) {
		jpa.deleteById(id);
	}

	@Override
	@Transactional
	public void updateQuantity(String id, int quantity) {
		jpa.updateQuantity(id, quantity);
	}

	private Product touchAssociations(Product product) {
		if (product.getItem() != null) {
			product.getItem().getName();
			product.getItem().getItemType();
		}
		if (product.getCategory() != null) {
			product.getCategory().getName();
		}
		if (product.getSeller() != null) {
			product.getSeller().getId();
			if (product.getSeller().getAccount() != null) {
				product.getSeller().getAccount().getUsername();
			}
		}
		return product;
	}
}
