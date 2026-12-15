package com.auctionuet.server.repository.impl;

import com.auctionuet.server.model.Bid;
import com.auctionuet.server.repository.BidRepository;
import com.auctionuet.server.repository.jpa.BidJpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class BidRepositoryImpl implements BidRepository {
	private final BidJpaRepository jpa;

	public BidRepositoryImpl(BidJpaRepository jpa) {
		this.jpa = jpa;
	}

	@Override
	@Transactional
	public Bid save(Bid bid) {
		if (bid.getId() == null || bid.getId().isEmpty()) {
			bid.setId(UUID.randomUUID().toString());
		}
		return jpa.save(bid);
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<Bid> findById(String id) {
		return jpa.findById(id);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Bid> findByAuctionId(String auctionId) {
		return jpa.findByAuctionIdOrderByTimestampAscAmountAscIdAsc(auctionId);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Bid> findByBidderId(String bidderId) {
		return jpa.findByBidderId(bidderId);
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<Bid> findHighestBidByAuctionId(String auctionId) {
		return jpa.findFirstByAuctionIdOrderByAmountDesc(auctionId);
	}
}
