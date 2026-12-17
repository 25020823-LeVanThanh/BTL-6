package com.auctionuet.server.service.impl;

import com.auctionuet.server.event.BidEventPublisher;
import com.auctionuet.server.exception.AuctionClosedException;
import com.auctionuet.server.exception.InvalidBidException;
import com.auctionuet.server.model.Auction;
import com.auctionuet.server.model.AutoBidConfig;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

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

        InvalidBidException ex = assertThrows(InvalidBidException.class,
                () -> bidService.placeBid("a1", "b2", 105));
        assertTrue(ex.getMessage().contains("bước nhảy tối thiểu"));
        assertTrue(ex.getMessage().contains("110"));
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
    @Test
    void placeBid_inAntiSnipingWindow_publishesAuctionExtended() throws Exception {
        LiveAuction live = auctionInAntiSnipingWindow();
        LocalDateTime oldEnd = live.getEndTime();
        bidService.registerLive(live);

        bidService.placeBid("a1", "bidder1", 100);

        assertTrue(live.getEndTime().isAfter(oldEnd));
        verify(auctionService).updateEndTime(eq("a1"), any(LocalDateTime.class));
        verify(publisher).publishAuctionExtended(eq("a1"), any(LocalDateTime.class), eq(120));
        verify(publisher).publishBidPlaced(any(Bid.class));
    }

    @Test
    void placeBid_outsideAntiSnipingWindow_doesNotPublishExtended() throws Exception {
        LiveAuction live = runningAuction();
        live.setAntiSnipingWindowSeconds(60);
        live.setAntiSnipingExtensionSeconds(120);
        bidService.registerLive(live);

        bidService.placeBid("a1", "bidder1", 100);

        verify(publisher, never()).publishAuctionExtended(anyString(), any(), anyInt());
        verify(publisher).publishBidPlaced(any(Bid.class));
    }
    @Test
    void placeBid_triggersAutoBid_whenCompetitorHasHigherMax() throws Exception {
        LiveAuction live = runningAuction();
        bidService.registerLive(live);

        bidService.placeBid("a1", "manualUser", 100);      // leader = manual
        bidService.setAutoBid("a1", "autoUser", 200, 10); // chưa dẫn → auto lấy 110

        assertEquals("autoUser", live.getCurrentLeaderId());
        assertEquals(110, live.getCurrentPrice());
        verify(publisher, atLeast(2)).publishBidPlaced(any(Bid.class));
    }

    @Test
    void placeBid_rejectsConsecutiveBidByLeader() throws Exception {
        bidService.registerLive(runningAuction());
        bidService.placeBid("a1", "b1", 100);
        assertThrows(InvalidBidException.class, () -> bidService.placeBid("a1", "b1", 110));
    }

    @Test
    void placeBid_doesNotAutoBid_whenMaxBelowNextMin() throws Exception {
        LiveAuction live = runningAuction();
        bidService.registerLive(live);

        bidService.placeBid("a1", "manualUser", 100);
        bidService.setAutoBid("a1", "autoUser", 105, 10); // next min = 110 > 105 → không auto

        assertEquals("manualUser", live.getCurrentLeaderId());
        assertEquals(100, live.getCurrentPrice());
        verify(publisher, times(1)).publishBidPlaced(any(Bid.class));
    }

    @Test
    void autoBid_setsBidTypeAuto() throws Exception {
        LiveAuction live = runningAuction();
        bidService.registerLive(live);

        bidService.placeBid("a1", "manualUser", 100);
        bidService.setAutoBid("a1", "autoUser", 200, 10);

        Bid last = live.getBidHistory().get(live.getBidHistory().size() - 1);
        assertEquals("AUTO", last.getBidType());
        assertEquals("autoUser", last.getBidderId());
    }

    @Test
    void twoAutoBids_usePersonalSteps_andHigherMaxWinsPast20Rounds() {
        LiveAuction live = runningAuction();
        live.setStartingPrice(1_000_000);
        live.setCurrentPrice(1_000_000);
        live.setBidIncrement(10_000); // bước phiên nhỏ như server 1%
        bidService.registerLive(live);

        bidService.setAutoBid("a1", "thanh", 100_000_000, 500_000);
        bidService.setAutoBid("a1", "bidder1", 50_000_000, 600_000);

        assertTrue(live.getTotalBids() > 20, "phải vượt giới hạn 20 lượt cũ");
        assertEquals("thanh", live.getCurrentLeaderId());
        assertEquals(50_500_000, live.getCurrentPrice(), 0.01);
        assertNoConsecutiveSameBidder(live.getBidHistory());
    }

    @Test
    void twoAutoBids_image2_higherMaxOutbidsLowerCeiling() {
        LiveAuction live = runningAuction();
        live.setStartingPrice(1_000_000);
        live.setCurrentPrice(1_000_000);
        live.setBidIncrement(10_000);
        bidService.registerLive(live);

        // T max 100tr step 600k; M max 500tr step 500k
        bidService.setAutoBid("a1", "T", 100_000_000, 600_000);
        bidService.setAutoBid("a1", "M", 500_000_000, 500_000);

        assertEquals("M", live.getCurrentLeaderId());
        assertEquals(100_500_000, live.getCurrentPrice(), 0.01);
        assertNoConsecutiveSameBidder(live.getBidHistory());
    }

    @ParameterizedTest
    @CsvSource({
            "0, 10, 100, 100",
            "1, 10, 100, NaN",
            "1, 25, 200, 125"
    })
    void offerAmount_usesPersonalStep(int totalBids, double cfgInc, double maxBid, String expectedRaw)
            throws Exception {
        LiveAuction live = runningAuction();
        bidService.registerLive(live);
        if (totalBids > 0) {
            bidService.placeBid("a1", "manual", 100);
        }
        AutoBidConfig cfg = new AutoBidConfig("a1", "auto", maxBid, cfgInc);
        double offer = bidService.offerAmount(live, cfg);
        if ("NaN".equals(expectedRaw)) {
            assertTrue(Double.isNaN(offer));
        } else {
            assertEquals(Double.parseDouble(expectedRaw), offer, 0.01);
        }
    }

    private static void assertNoConsecutiveSameBidder(List<Bid> history) {
        String prev = null;
        for (Bid bid : history) {
            assertFalse(bid.getBidderId().equals(prev), "không được bid liên tiếp cùng người");
            prev = bid.getBidderId();
        }
    }
    @ParameterizedTest
    @CsvSource({
            "a1, , 100, 10",          // userId blank
            "a1, u1, 0, 10",          // maxBid <= 0
            "a1, u1, 100, 0"          // increment <= 0
    })
    void setAutoBid_rejectsInvalid(String auctionId, String userId, double max, double inc) {
        bidService.registerLive(runningAuction());
        String uid = "null".equals(userId) || userId == null || userId.isBlank() ? "" : userId;
        assertThrows(IllegalArgumentException.class,
                () -> bidService.setAutoBid(auctionId, uid, max, inc));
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
    private static LiveAuction auctionInAntiSnipingWindow() {
        LiveAuction live = runningAuction();
        live.setAntiSnipingWindowSeconds(60);
        live.setAntiSnipingExtensionSeconds(120);
        live.setEndTime(LocalDateTime.now().plusSeconds(30));
        return live;
    }
}
