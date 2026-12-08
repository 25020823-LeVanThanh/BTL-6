package com.auctionuet.server.network.server;

import com.auctionuet.server.event.SocketBidListener;
import com.auctionuet.server.repository.UserRepository;
import com.auctionuet.server.service.AuthService;
import com.auctionuet.server.service.PermissionService;
import com.auctionuet.server.service.SessionService;
import com.auctionuet.server.service.UserService;
import com.auctionuet.server.service.impl.AuthServiceImpl;
import com.auctionuet.server.service.impl.PermissionServiceImpl;
import com.auctionuet.server.service.impl.SessionServiceImpl;
import com.auctionuet.server.service.impl.UserServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Bổ sung bean auth/session mà impl chưa gắn {@code @Service}, để socket, REST và timer dùng chung một instance.
 */
@Configuration
public class SocketSpringConfig {

    @Bean
    public SessionService sessionService(UserRepository users) {
        return new SessionServiceImpl(users);
    }

    @Bean
    public AuthService authService(UserRepository users, SessionService sessions) {
        return new AuthServiceImpl(users, sessions);
    }

    @Bean
    public UserService userService(UserRepository users) {
        return new UserServiceImpl(users);
    }

    @Bean
    public PermissionService permissionService() {
        return new PermissionServiceImpl();
    }

    @Bean
    public AuctionSubscriptionRegistry auctionSubscriptionRegistry() {
        return new AuctionSubscriptionRegistry();
    }

    @Bean
    public ConnectionHub connectionHub(AuctionSubscriptionRegistry registry) {
        ConnectionHub hub = new ConnectionHub();
        hub.setAuctionSubscriptions(registry);
        return hub;
    }

    @Bean
    public BidSubscribeSupport bidSubscribeSupport(AuctionSubscriptionRegistry registry) {
        return new BidSubscribeSupport(registry);
    }

    @Bean
    public SocketBidListener socketBidListener(AuctionSubscriptionRegistry registry, UserService users) {
        return new SocketBidListener(registry, users);
    }
}
