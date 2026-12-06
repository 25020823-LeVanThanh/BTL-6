package com.auctionuet.server.network.server;

import com.auctionuet.server.scheduler.AuctionTimerTask;
import com.auctionuet.server.service.AuctionService;
import com.auctionuet.server.service.WalletService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = "auction.socket.port=0"
)
class SocketSpringContextTest {
    @Autowired
    private RequestRouter router;
    @Autowired
    private AuctionService auctions;
    @Autowired
    private WalletService wallet;
    @Autowired
    private AuctionTimerTask timer;
    @Autowired
    private SocketLifecycle socket;

    @Test
    void socketTimerAndRouterShareOneContext() {
        assertNotNull(router);
        assertNotNull(auctions);
        assertNotNull(wallet);
        assertNotNull(timer);
        assertTrue(socket.getPort() > 0);
    }
}
