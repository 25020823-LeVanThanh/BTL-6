package com.auctionuet.server.service.impl;

import com.auctionuet.server.event.BidEventPublisher;
import com.auctionuet.server.manager.AuctionManager;
import com.auctionuet.server.model.Auction;
import com.auctionuet.server.repository.AuctionRepository;
import com.auctionuet.server.repository.BidRepository;
import com.auctionuet.server.service.BidService;
import com.auctionuet.server.service.WalletService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuctionServiceImplCreateTest {
	private AuctionRepository auctionRepository;
	private AuctionServiceImpl service;

	@BeforeEach
	void setUp() {
		AuctionManager.getInstance().getStore().clear();
		AuctionManager.getInstance().getLiveMap().clear();
		auctionRepository = mock(AuctionRepository.class);
		when(auctionRepository.findAll()).thenReturn(List.of());
		service = new AuctionServiceImpl(
				mock(BidService.class),
				mock(WalletService.class),
				mock(BidEventPublisher.class),
				auctionRepository,
				mock(BidRepository.class));
		service.loadFromDisk();
	}

	@ParameterizedTest
	@CsvSource({
			"OPEN",
			"RUNNING"
	})
	void create_rejectsWhenProductHasBlockingAuction(String status) {
		Auction existing = sampleAuction("A-old", "P1", status);
		when(auctionRepository.findAllByProductId("P1")).thenReturn(List.of(existing));

		IllegalStateException ex = assertThrows(
				IllegalStateException.class,
				() -> service.create(sampleAuction(null, "P1", null)));
		assertEquals("Vật phẩm đã có phiên đấu giá đang chiếm", ex.getMessage());
		verify(auctionRepository, never()).save(any());
	}

	@Test
	void create_allowsWhenOnlyFinishedAuctionsExist() {
		Auction finished = sampleAuction("A-old", "P1", "FINISHED");
		when(auctionRepository.findAllByProductId("P1")).thenReturn(List.of(finished));
		when(auctionRepository.findById(any())).thenReturn(Optional.empty());
		when(auctionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

		Auction created = service.create(sampleAuction(null, "P1", null));
		assertEquals("OPEN", created.getStatus());
		verify(auctionRepository).save(created);
	}

	@Test
	void create_allowsWhenPreviousAuctionWaitingPayment() {
		Auction waiting = sampleAuction("A-old", "P1", "WAITING_PAYMENT");
		when(auctionRepository.findAllByProductId("P1")).thenReturn(List.of(waiting));
		when(auctionRepository.findById(any())).thenReturn(Optional.empty());
		when(auctionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

		Auction created = service.create(sampleAuction(null, "P1", null));
		assertEquals("OPEN", created.getStatus());
		verify(auctionRepository).save(created);
	}

	private static Auction sampleAuction(String id, String productId, String status) {
		Auction auction = new Auction();
		if (id != null) {
			auction.setId(id);
		}
		auction.setProductId(productId);
		auction.setSellerId("S1");
		auction.setStartingPrice(1_000_000);
		auction.setCurrentPrice(1_000_000);
		auction.setBidIncrement(10_000);
		auction.setDepositAmount(100_000);
		auction.setStartTime(LocalDateTime.now().plusMinutes(1));
		auction.setEndTime(LocalDateTime.now().plusHours(1));
		auction.setTitle("t");
		auction.setDescription("d");
		auction.setAntiSnipingWindowSeconds(60);
		auction.setAntiSnipingExtensionSeconds(120);
		if (status != null) {
			auction.setStatus(status);
		}
		return auction;
	}
}
