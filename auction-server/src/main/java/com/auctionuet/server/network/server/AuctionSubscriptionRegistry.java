/**
 * Lưu danh sách ClientHandler đang SUBSCRIBE từng phiên đấu giá (auctionId -> các client).
 * Dùng để server đẩy sự kiện realtime (bid mới, kết thúc, gia hạn) đúng nhóm client; an toàn đa luồng.
 */
package com.auctionuet.server.network.server;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

public final class AuctionSubscriptionRegistry {
    private final ConcurrentHashMap<String, CopyOnWriteArraySet<ClientHandler>> byAuction =
            new ConcurrentHashMap<>();
    //thêm client vào danh sách của một phiên.
    public void subscribe(String auctionId, ClientHandler client ){
        if (auctionId == null || auctionId.isBlank() || client == null) {
            return;
        }
        byAuction.computeIfAbsent(auctionId, id -> new CopyOnWriteArraySet<>()).add(client);
    }
    //gỡ client khỏi một phiên, nếu danh sách rỗng thì xoá luôn phiên đó khỏi bảng.
    public void unsubscribe(String auctionId, ClientHandler client) {
        if (auctionId == null || client == null) {
            return;
        }
        CopyOnWriteArraySet<ClientHandler> set = byAuction.get(auctionId);
        if (set == null) {
            return;
        }
        set.remove(client);
        if (set.isEmpty()) {
            byAuction.remove(auctionId, set);
        }
    }
    //gỡ client khỏi mọi phiên (dùng khi client ngắt kết nối).
    public void unsubscribeAll(ClientHandler client) {
        if (client == null) {
            return;
        }
        for (var e : byAuction.entrySet()) {
            e.getValue().remove(client);
            if (e.getValue().isEmpty()) {
                byAuction.remove(e.getKey(), e.getValue());
            }
        }
    }
    //trả về bản sao bất biến của danh sách client theo dõi một phiên.
    public Set<ClientHandler> subscribersOf(String auctionId) {
        CopyOnWriteArraySet<ClientHandler> set = byAuction.get(auctionId);
        return set == null ? Set.of() : Set.copyOf(set);
    }
}
