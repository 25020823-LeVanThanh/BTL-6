package com.auctionuet.server.repository.impl;

import com.auctionuet.server.model.Auction;
import com.auctionuet.server.repository.AuctionRepository;
import com.auctionuet.server.repository.jpa.AuctionJpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class AuctionRepositoryImpl implements AuctionRepository {
	private final AuctionJpaRepository jpa;

	public AuctionRepositoryImpl(AuctionJpaRepository jpa) {
		this.jpa = jpa;
	}

	@Override
	@Transactional
	public Auction save(Auction auction) {
		if (auction.getId() == null || auction.getId().isEmpty()) {
			auction.setId(UUID.randomUUID().toString());
		}
		return jpa.save(auction);
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<Auction> findById(String id) {
		return jpa.findById(id);
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<Auction> findByProductId(String productId) {
		return jpa.findByProductId(productId);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Auction> findAllByProductId(String productId) {
		return jpa.findAllByProductId(productId);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Auction> findAll() {
		return jpa.findAll();
	}

	@Override
	@Transactional
	public void deleteById(String id) {
		jpa.deleteById(id);
	}
}
