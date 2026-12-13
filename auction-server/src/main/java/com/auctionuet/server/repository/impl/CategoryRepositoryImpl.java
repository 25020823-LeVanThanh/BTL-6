package com.auctionuet.server.repository.impl;

import com.auctionuet.server.model.Category;
import com.auctionuet.server.repository.CategoryRepository;
import com.auctionuet.server.repository.jpa.CategoryJpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class CategoryRepositoryImpl implements CategoryRepository {
	private final CategoryJpaRepository jpa;

	public CategoryRepositoryImpl(CategoryJpaRepository jpa) {
		this.jpa = jpa;
	}

	@Override
	@Transactional
	public Category save(Category category) {
		if (category.getId() == null || category.getId().isBlank()) {
			category.setId(UUID.randomUUID().toString());
		}
		return jpa.save(category);
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<Category> findById(String id) {
		return jpa.findById(id);
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<Category> findByName(String name) {
		return jpa.findByNameIgnoreCase(name);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Category> findAll() {
		return jpa.findAll();
	}

	@Override
	@Transactional
	public void deleteById(String id) {
		jpa.deleteById(id);
	}
}
