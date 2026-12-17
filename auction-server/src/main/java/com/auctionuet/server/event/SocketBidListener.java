/**
 * Observer đẩy sự kiện đấu giá qua socket tới client đã SUBSCRIBE phiên đó:
 * BID_UPDATE, AUCTION_EXTENDED, AUCTION_STARTED, AUCTION_ENDED, AUCTION_CANCELED.
 */
package com.auctionuet.server.event;

import com.auctionuet.protocol.PushActionType;
import com.auctionuet.protocol.PushMessage;
import com.auctionuet.protocol.dto.push.PushEvents;
import com.auctionuet.server.model.Auction;
import com.auctionuet.server.model.Bid;
import com.auctionuet.server.network.server.AuctionSubscriptionRegistry;
import com.auctionuet.server.network.server.ClientHandler;
import com.auctionuet.protocol.dto.response.bid.BidDTO;
import com.auctionuet.protocol.dto.response.user.UserDTO;
import com.auctionuet.protocol.enums.BidType;
import com.auctionuet.server.service.UserService;

import java.time.LocalDateTime;

public class SocketBidListener implements BidEventListener {
    private final AuctionSubscriptionRegistry subscriptions;
    private final UserService userService;
    public SocketBidListener(AuctionSubscriptionRegistry subscriptions,UserService userService) {
        this.subscriptions = subscriptions;
        this.userService=userService;
    }
    @Override
    public void onBidPlaced(Bid bid) {
        if (bid == null || bid.getAuctionId() == null) {
            return;
        }
        BidDTO dto = toBidDto(bid);
        PushMessage push = new PushMessage(
                PushActionType.BID_UPDATE,
                new PushEvents.BidUpdatePush(bid.getAuctionId(), dto));
        String json = push.toJson();
        for (ClientHandler handler : subscriptions.subscribersOf(bid.getAuctionId())) {
            handler.send(json);
        }
    }
    private BidDTO toBidDto(Bid bid) {
        UserDTO bidder = userService.getUserById(bid.getBidderId())
                .map(u -> new UserDTO(
                        u.getId(),
                        u.getAccount() != null
                                ? com.auctionuet.server.util.AccountKeys.display(u.getAccount().getUsername())
                                : null,
                        u.getFullName(),
                        u.getEmail(),
                        u.getRole() != null
                                ? com.auctionuet.protocol.enums.UserRole.valueOf(u.getRole().name())
                                : null))
                .orElse(new UserDTO(bid.getBidderId(), null, null, null, null));
        return new BidDTO(
                bid.getId(),
                bid.getAuctionId(),
                bid.getAmount(),
                bid.getTimestamp(),
                bidder,
                toBidType(bid));
    }
    @Override
    public void onAuctionFinished(Auction auction) {
        if (auction == null || auction.getId() == null) {
            return;
        }
        UserDTO winner = null;
        if (auction.getWinnerId() != null) {
            winner = userService.getUserById(auction.getWinnerId())
                    .map(u -> new UserDTO(
                            u.getId(),
                            u.getAccount() != null
                                ? com.auctionuet.server.util.AccountKeys.display(u.getAccount().getUsername())
                                : null,
                            u.getFullName(),
                            u.getEmail(),
                            u.getRole() != null
                                    ? com.auctionuet.protocol.enums.UserRole.valueOf(u.getRole().name())
                                    : null))
                    .orElse(new UserDTO(auction.getWinnerId(), null, null, null, null));
        }
        PushMessage push = new PushMessage(
                PushActionType.AUCTION_ENDED,
                new PushEvents.AuctionEndedPush(
                        auction.getId(),
                        winner,
                        auction.getCurrentPrice(),
                        "Phiên đã kết thúc"));
        String json = push.toJson();
        for (ClientHandler handler : subscriptions.subscribersOf(auction.getId())) {
            handler.send(json);
        }
    }
    @Override
    public void onAuctionExtended(String auctionId, LocalDateTime newEndTime, int extensionSeconds) {
        PushMessage push = new PushMessage(
                PushActionType.AUCTION_EXTENDED,
                new PushEvents.AuctionExtendedPush(auctionId, newEndTime, extensionSeconds));
        String json = push.toJson();
        for (ClientHandler handler : subscriptions.subscribersOf(auctionId)) {
            handler.send(json);
        }
    }
    @Override
    public void onAuctionStarted(Auction auction) {
        if (auction == null || auction.getId() == null) {
            return;
        }
        PushMessage push = new PushMessage(
                PushActionType.AUCTION_STARTED,
                new PushEvents.AuctionStartedPush(
                        auction.getId(),
                        auction.getStartTime(),
                        auction.getEndTime(),
                        "Phiên đã bắt đầu"));
        String json = push.toJson();
        for (ClientHandler handler : subscriptions.subscribersOf(auction.getId())) {
            handler.send(json);
        }
    }
    @Override
    public void onAuctionCanceled(String auctionId, String reason, LocalDateTime canceledAt) {
        if (auctionId == null) {
            return;
        }
        PushMessage push = new PushMessage(
                PushActionType.AUCTION_CANCELED,
                new PushEvents.AuctionCanceledPush(
                        auctionId,
                        reason,
                        canceledAt,
                        "Phiên đã bị hủy"));
        String json = push.toJson();
        for (ClientHandler handler : subscriptions.subscribersOf(auctionId)) {
            handler.send(json);
        }
    }
    private static BidType toBidType(Bid bid) {
        if (bid.getBidType() != null && "AUTO".equalsIgnoreCase(bid.getBidType())) {
            return BidType.AUTO;
        }
        return BidType.MANUAL;
    }
}
