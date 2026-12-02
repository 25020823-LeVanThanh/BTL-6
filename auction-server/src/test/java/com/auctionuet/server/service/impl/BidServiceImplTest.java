package com.auctionuet.server.service.impl;

import com.auctionuet.server.event.BidEventPublisher;
import com.auctionuet.server.exception.AuctionClosedException;
import com.auctionuet.server.exception.InvalidBidException;
import com.auctionuet.server.model.Auction;
import com.auctionuet.server.model.Bid;
import com.auctionuet.server.model.LiveAuction;
import com.auctionuet.server.repository.BidRepository;
import com.auctionuet.server.service.AuctionService;
import com.auctionuet.server.service.WalletService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BidServiceImplTest {

    @Mock WalletService walletService;
    @Mock AuctionService auctionService;
    @Mock BidEventPublisher publisher;
    @Mock BidRepository bidRepository;
    BidServiceImpl bidService;

    @BeforeEach
    void setUp() {
        bidService = new BidServiceImpl(walletService, auctionService, publisher, bidRepository);
        when(bidRepository.save(any(Bid.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void placeBid_happyPath_holdsDeposit_saves_andPublishes() throws Exception {
        LiveAuction live = runningAuction();
        bidService.registerLive(live);

        Bid bid = bidService.placeBid("a1", "bidder1", 100);

        assertEquals("a1", bid.getAuctionId());
        assertEquals("bidder1", bid.getBidderId());
        assertEquals(100, bid.getAmount());
        assertEquals("bidder1", live.getCurrentLeaderId());
        assertEquals(100, live.getCurrentPrice());
        verify(walletService).holdDeposit("bidder1", "a1", 50);
        verify(bidRepository).save(any(Bid.class));
        verify(publisher).publishBidPlaced(any(Bid.class));
    }

    @Test
    void placeBid_rejectsWhenNotRegistered() {
        assertThrows(AuctionClosedException.class,
                () -> bidService.placeBid("a1", "bidder1", 100));
    }

    @Test
    void placeBid_rejectsSeller() {
        bidService.registerLive(runningAuction());
        assertThrows(InvalidBidException.class,
                () -> bidService.placeBid("a1", "seller", 100));
    }

    @Test
    void placeBid_rejectsLowAmount_afterFirstBid() throws Exception {
        bidService.registerLive(runningAuction());
        bidService.placeBid("a1", "b1", 100);

        assertThrows(InvalidBidException.class,
                () -> bidService.placeBid("a1", "b2", 105));
    }

    @Test
    void placeBid_acceptsSecondBid_atMinIncrement() throws Exception {
        LiveAuction live = runningAuction();
        bidService.registerLive(live);
        bidService.placeBid("a1", "b1", 100);

        Bid second = bidService.placeBid("a1", "b2", 110);

        assertEquals(110, second.getAmount());
        assertEquals("b2", live.getCurrentLeaderId());
        assertEquals(2, live.getTotalBids());
    }

    @Test
    void placeBid_whenAlreadyHeld_continues() throws Exception {
        bidService.registerLive(runningAuction());
        doThrow(new IllegalStateException("Đã giữ cọc cho phiên này"))
                .when(walletService).holdDeposit(eq("b1"), eq("a1"), anyDouble());

        assertDoesNotThrow(() -> bidService.placeBid("a1", "b1", 100));
        verify(publisher).publishBidPlaced(any(Bid.class));
    }

    @Test
    void placeBid_whenInsufficientBalance_wrapsInvalidBid() {
        bidService.registerLive(runningAuction());
        doThrow(new IllegalStateException("Số dư không đủ"))
                .when(walletService).holdDeposit(anyString(), anyString(), anyDouble());

        assertThrows(InvalidBidException.class,
                () -> bidService.placeBid("a1", "b1", 100));
    }

    @Test
    void getBidHistory_prefersRepository() {
        Bid saved = new Bid("bid1", "a1", "b1", 100, LocalDateTime.now());
        when(bidRepository.findByAuctionId("a1")).thenReturn(List.of(saved));

        List<Bid> history = bidService.getBidHistory("a1");

        assertEquals(1, history.size());
        assertEquals("bid1", history.get(0).getId());
    }

    @Test
    void registerLive_rejectsNull() {
        assertThrows(IllegalArgumentException.class, () -> bidService.registerLive(null));
    }

    @Test
    void unregisterLive_thenPlaceBid_fails() throws Exception {
        bidService.registerLive(runningAuction());
        bidService.unregisterLive("a1");

        assertThrows(AuctionClosedException.class,
                () -> bidService.placeBid("a1", "b1", 100));
    }

    private static LiveAuction runningAuction() {
        Auction base = new Auction();
        base.setId("a1");
        base.setSellerId("seller");
        base.setStartingPrice(100);
        base.setCurrentPrice(100);
        base.setBidIncrement(10);
        base.setDepositAmount(50);
        base.setStatus("RUNNING");
        base.setStartTime(LocalDateTime.now().minusHours(1));
        base.setEndTime(LocalDateTime.now().plusHours(1));
        base.setAntiSnipingWindowSeconds(0);
        base.setAntiSnipingExtensionSeconds(0);
        LiveAuction live = new LiveAuction(base);
        live.setStatus("RUNNING");
        return live;
    }
}
