package com.auctionuet.server.repository.jpa;

import com.auctionuet.server.model.Bid;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BidJpaRepository extends JpaRepository<Bid, String> {
	List<Bid> findByAuctionId(String auctionId);

	List<Bid> findByAuctionIdOrderByTimestampAscAmountAscIdAsc(String auctionId);

	List<Bid> findByBidderId(String bidderId);

	Optional<Bid> findFirstByAuctionIdOrderByAmountDesc(String auctionId);
}
