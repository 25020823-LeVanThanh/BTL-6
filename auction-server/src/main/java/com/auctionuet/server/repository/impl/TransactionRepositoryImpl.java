package com.auctionuet.server.repository.impl;

import com.auctionuet.server.model.BidTransaction;
import com.auctionuet.server.repository.TransactionRepository;
import com.auctionuet.server.repository.jpa.TransactionJpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Repository
public class TransactionRepositoryImpl implements TransactionRepository {
	private final TransactionJpaRepository jpa;

	public TransactionRepositoryImpl(TransactionJpaRepository jpa) {
		this.jpa = jpa;
	}

	@Override
	@Transactional
	public BidTransaction save(BidTransaction tx) {
		if (tx.getId() == null || tx.getId().isEmpty()) {
			tx.setId(UUID.randomUUID().toString());
		}
		return jpa.save(tx);
	}

	@Override
	@Transactional(readOnly = true)
	public List<BidTransaction> findByUserId(String userId) {
		return jpa.findByUserId(userId);
	}

	@Override
	@Transactional(readOnly = true)
	public List<BidTransaction> findByAuctionId(String auctionId) {
		return jpa.findByAuctionId(auctionId);
	}

	@Override
	@Transactional(readOnly = true)
	public List<BidTransaction> findAll() {
		return jpa.findAll();
	}
}
