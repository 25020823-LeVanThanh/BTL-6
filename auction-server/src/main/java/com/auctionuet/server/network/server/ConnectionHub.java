package com.auctionuet.server.network.server;


import com.auctionuet.protocol.PushActionType;
import com.auctionuet.protocol.PushMessage;
import com.auctionuet.protocol.dto.push.PushEvents;
import com.auctionuet.protocol.dto.response.admin.SystemMonitorDTO;
import com.auctionuet.server.manager.AuctionManager;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** Đếm kết nối socket và đẩy snapshot giám sát cho admin đã subscribe. */
@Setter
public final class ConnectionHub {
    private AuctionSubscriptionRegistry auctionSubscriptions;
    private final Set<ClientHandler> clients = ConcurrentHashMap.newKeySet();
    private final Set<ClientHandler> monitors = ConcurrentHashMap.newKeySet();
    private final Map<ClientHandler, String> userByClient = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();



    public void connected(ClientHandler client) {
        clients.add(client);
        publish();
    }

    public void disconnected(ClientHandler client) {
        clients.remove(client);
        monitors.remove(client);
        userByClient.remove(client);
        if(auctionSubscriptions!=null){
            auctionSubscriptions.unsubscribeAll(client);
        }
        publish();
    }

    /** Gắn socket với user sau khi đăng nhập / request có token hợp lệ. */
    public void bindUser(ClientHandler client, String userId) {
        if (client == null || userId == null || userId.isBlank()) {
            return;
        }
        userByClient.put(client, userId);
    }

    public void unbind(ClientHandler client) {
        if (client != null) {
            userByClient.remove(client);
        }
    }

    /** Đẩy JSON push tới mọi socket đang gắn với userId. */
    public void pushToUser(String userId, String json) {
        if (userId == null || userId.isBlank() || json == null) {
            return;
        }
        for (Map.Entry<ClientHandler, String> entry : userByClient.entrySet()) {
            if (userId.equals(entry.getValue())) {
                entry.getKey().send(json);
            }
        }
    }

    public void subscribe(ClientHandler client) {
        monitors.add(client);
    }

    public void unsubscribe(ClientHandler client) {
        monitors.remove(client);
    }

    public SystemMonitorDTO snapshot() {
        return new SystemMonitorDTO(
                clients.size(),
                AuctionManager.getInstance().getLiveMap().size(),
                sequence.incrementAndGet(),
                LocalDateTime.now());
    }

    public void publish() {
        if (monitors.isEmpty()) {
            return;
        }
        SystemMonitorDTO snapshot = snapshot();
        PushEvents.SystemMonitorUpdatedPush pushData = new PushEvents.SystemMonitorUpdatedPush(
                snapshot.getActiveConnectionCount(),
                snapshot.getLiveAuctionCount(),
                snapshot.getSequence(),
                snapshot.getCapturedAt());
        String json = new PushMessage(PushActionType.SYSTEM_MONITOR_UPDATED, pushData).toJson();
        for (ClientHandler client : monitors) {
            client.send(json);
        }
    }
}
