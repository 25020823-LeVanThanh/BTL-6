package com.auctionuet.server.service.impl;

import com.auctionuet.server.event.BidEventPublisher;
import com.auctionuet.server.manager.AuctionManager;
import com.auctionuet.server.model.Auction;
import com.auctionuet.server.model.Bid;
import com.auctionuet.server.repository.AuctionRepository;
import com.auctionuet.server.repository.BidRepository;
import com.auctionuet.server.service.BidService;
import com.auctionuet.server.service.WalletService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuctionServiceImplCancelTest {
	private BidService bidService;
	private WalletService walletService;
	private AuctionRepository auctionRepository;
	private AuctionServiceImpl service;

	@BeforeEach
	void setUp() {
		AuctionManager.getInstance().getStore().clear();
		AuctionManager.getInstance().getLiveMap().clear();
		bidService = mock(BidService.class);
		walletService = mock(WalletService.class);
		auctionRepository = mock(AuctionRepository.class);
		when(auctionRepository.findAll()).thenReturn(List.of());
		service = new AuctionServiceImpl(
				bidService,
				walletService,
				mock(BidEventPublisher.class),
				auctionRepository,
				mock(BidRepository.class));
		service.loadFromDisk();
	}

	@ParameterizedTest
	@CsvSource({"OPEN", "RUNNING"})
	void cancel_refundsAllBidders(String status) {
		Auction auction = storedAuction("A1", status);
		when(bidService.getBidHistory("A1")).thenReturn(List.of(
				bid("B1", "U1", 100),
				bid("B2", "U2", 120),
				bid("B3", "U1", 150)));

		service.cancel(auction, "Người bán hủy phiên", "SELLER");

		assertEquals("CANCELED", AuctionManager.getInstance().getStore().get("A1").getStatus());
		verify(walletService).refundDeposit(eq("U1"), eq("A1"), eq(0.0));
		verify(walletService).refundDeposit(eq("U2"), eq("A1"), eq(0.0));
	}

	@ParameterizedTest
	@CsvSource({"FINISHED", "PAID"})
	void cancel_rejectsTerminalStatus(String status) {
		Auction auction = storedAuction("A2", status);
		assertThrows(IllegalStateException.class, () -> service.cancel(auction, "x", "SELLER"));
		verify(walletService, never()).refundDeposit(anyString(), anyString(), anyDouble());
	}

	private Auction storedAuction(String id, String status) {
		Auction auction = new Auction();
		auction.setId(id);
		auction.setProductId("P1");
		auction.setSellerId("SELLER");
		auction.setStatus(status);
		auction.setStartTime(LocalDateTime.now().minusHours(1));
		auction.setEndTime(LocalDateTime.now().plusHours(1));
		AuctionManager.getInstance().getStore().put(id, auction);
		return auction;
	}

	private static Bid bid(String id, String bidderId, double amount) {
		Bid bid = new Bid();
		bid.setId(id);
		bid.setAuctionId("A1");
		bid.setBidderId(bidderId);
		bid.setAmount(amount);
		return bid;
	}
}
