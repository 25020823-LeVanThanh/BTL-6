package com.auctionuet.server.event;

import com.auctionuet.server.model.Auction;
import com.auctionuet.server.model.LiveAuction;
import com.auctionuet.server.network.server.AuctionSubscriptionRegistry;
import com.auctionuet.server.network.server.ClientHandler;
import com.auctionuet.server.repository.BidRepository;
import com.auctionuet.server.service.AuctionService;
import com.auctionuet.server.service.UserService;
import com.auctionuet.server.service.WalletService;
import com.auctionuet.server.service.impl.BidServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuctionExtendedPushTest {

    @Mock WalletService walletService;
    @Mock AuctionService auctionService;
    @Mock BidRepository bidRepository;
    @Mock UserService userService;
    @Mock ClientHandler client1;
    @Mock ClientHandler client2;

    BidServiceImpl bidService;
    AuctionSubscriptionRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new AuctionSubscriptionRegistry();
        SocketBidListener socketListener = new SocketBidListener(registry, userService);
        BidEventPublisher publisher = new BidEventPublisher(List.of(socketListener));
        bidService = new BidServiceImpl(walletService, auctionService, publisher, bidRepository);
        when(bidRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(userService.getUserById(anyString())).thenReturn(Optional.empty());
    }

    @Test
    void twoSubscribers_receiveAuctionExtended_whenBidInWindow() throws Exception {
        LiveAuction live = auctionInAntiSnipingWindow();
        bidService.registerLive(live);
        registry.subscribe("a1", client1);
        registry.subscribe("a1", client2);

        bidService.placeBid("a1", "bidder1", 100);

        ArgumentCaptor<String> cap1 = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> cap2 = ArgumentCaptor.forClass(String.class);
        verify(client1, atLeastOnce()).send(cap1.capture());
        verify(client2, atLeastOnce()).send(cap2.capture());

        assertTrue(cap1.getAllValues().stream().anyMatch(j -> j.contains("AUCTION_EXTENDED")));
        assertTrue(cap2.getAllValues().stream().anyMatch(j -> j.contains("AUCTION_EXTENDED")));
        assertTrue(cap1.getAllValues().stream().anyMatch(j ->
                j.contains("AUCTION_EXTENDED") && j.contains("\"extensionSeconds\":120")));
        verify(auctionService).updateEndTime(eq("a1"), any(LocalDateTime.class));
    }

    private static LiveAuction auctionInAntiSnipingWindow() {
        Auction base = new Auction();
        base.setId("a1");
        base.setSellerId("seller");
        base.setStartingPrice(100);
        base.setCurrentPrice(100);
        base.setBidIncrement(10);
        base.setDepositAmount(50);
        base.setStatus("RUNNING");
        base.setStartTime(LocalDateTime.now().minusHours(1));
        base.setEndTime(LocalDateTime.now().plusSeconds(30));
        base.setAntiSnipingWindowSeconds(60);
        base.setAntiSnipingExtensionSeconds(120);
        LiveAuction live = new LiveAuction(base);
        live.setStatus("RUNNING");
        return live;
    }
}