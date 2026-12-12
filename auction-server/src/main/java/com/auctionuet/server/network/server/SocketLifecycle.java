package com.auctionuet.server.network.server;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;

/** Mở socket trên router Spring. {@code AuctionServer.main} và {@code ServerApp.main} đều đi qua đây. */
@Component
public class SocketLifecycle {
    private final AuctionServer server;

    public SocketLifecycle(
            ConnectionHub hub,
            RequestRouter router,
            @Value("${auction.socket.port:3307}") int port) throws IOException {
        this.server = AuctionServer.open(port, hub, router);
    }

    @PostConstruct
    public void start() {
        server.start();
        System.out.println("Auction socket đang nghe cổng " + server.getPort());
    }

    @PreDestroy
    public void stop() {
        server.stop();
    }

    public int getPort() {
        return server.getPort();
    }
}
