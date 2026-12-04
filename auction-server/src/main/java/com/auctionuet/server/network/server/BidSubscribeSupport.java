/**
 * Xử lý action SUBSCRIBE / UNSUBSCRIBE của client: thêm hoặc gỡ client khỏi
 * AuctionSubscriptionRegistry theo auctionId. Tách khỏi RequestRouter cho gọn.
 */
package com.auctionuet.server.network.server;

import com.auctionuet.protocol.Request;
import com.auctionuet.protocol.Response;
import com.auctionuet.protocol.dto.request.bid.AuctionIdRequestDTO;

public class BidSubscribeSupport {
    private final AuctionSubscriptionRegistry subscriptions;

    public BidSubscribeSupport(AuctionSubscriptionRegistry subscriptions){
        this.subscriptions=subscriptions;
    }
    public Response subscribe(Request request, ClientHandler client) {
        AuctionIdRequestDTO dto = request.getDataAs(AuctionIdRequestDTO.class);
        subscriptions.subscribe(dto.getAuctionId(), client);
        return Response.ok("SUBSCRIBED");
    }
    public Response unsubscribe(Request request, ClientHandler client) {
        AuctionIdRequestDTO dto = request.getDataAs(AuctionIdRequestDTO.class);
        subscriptions.unsubscribe(dto.getAuctionId(), client);
        return Response.ok("UNSUBSCRIBED");
    }
    public AuctionSubscriptionRegistry registry() {
        return subscriptions;
    }
}
