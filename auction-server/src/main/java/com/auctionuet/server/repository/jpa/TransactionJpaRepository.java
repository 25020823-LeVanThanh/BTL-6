package com.auctionuet.server.repository.jpa;

import com.auctionuet.server.model.BidTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TransactionJpaRepository extends JpaRepository<BidTransaction, String> {
	List<BidTransaction> findByUserId(String userId);

	List<BidTransaction> findByAuctionId(String auctionId);
}
