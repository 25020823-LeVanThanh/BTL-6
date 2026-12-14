package com.auctionuet.server.repository.jpa;

import com.auctionuet.server.model.Auction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AuctionJpaRepository extends JpaRepository<Auction, String> {
	Optional<Auction> findByProductId(String productId);
}
