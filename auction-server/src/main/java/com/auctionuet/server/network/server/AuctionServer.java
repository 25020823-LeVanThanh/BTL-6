// Mở ServerSocket :3307, nhận kết nối client và giao mỗi socket cho ClientHandler.
package com.auctionuet.server.network.server;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;
import com.auctionuet.server.service.AuctionService;
import com.auctionuet.server.model.Auction;
import com.auctionuet.server.model.LiveAuction;

import java.time.LocalDateTime;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Socket TCP cổng 3307: mỗi kết nối một luồng, một dòng JSON một request. */
public final class AuctionServer {
    private ScheduledExecutorService timer;
    private final ServerSocket serverSocket;
    private final ConnectionHub hub = new ConnectionHub();
    private final RequestRouter router;
    private final ExecutorService clients = Executors.newCachedThreadPool(task -> {
        Thread thread = new Thread(task, "auction-client");
        thread.setDaemon(true);
        return thread;
    });
    private final Set<ClientHandler> handlers = ConcurrentHashMap.newKeySet();
    private volatile boolean running;
    private Thread acceptThread;

    private AuctionServer(ServerSocket serverSocket) {
        this.serverSocket = serverSocket;
        this.router = SocketRuntime.router(hub);
    }

    public static AuctionServer open(int port) throws IOException {
        return new AuctionServer(new ServerSocket(port));
    }

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 3307;
        AuctionServer server = open(port);
        server.start();
        System.out.println("Auction socket đang nghe cổng " + server.getPort());
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop, "auction-socket-shutdown"));
        Thread.currentThread().join();
    }

    public void start() {
        if (running) {
            return;
        }
        running = true;
        acceptThread = new Thread(this::acceptLoop, "auction-accept");
        acceptThread.setDaemon(true);
        acceptThread.start();

        timer = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "auction-timer");
            t.setDaemon(true);
            return t;
        });
        timer.scheduleWithFixedDelay(() -> tick(router.auctions()), 1, 1, TimeUnit.SECONDS);
    }

    public void stop() {
        running = false;
        try {
            serverSocket.close();
        } catch (IOException ignored) {
            // Đóng cổng để accept() thoát.
        }
        for (ClientHandler handler : handlers) {
            handler.close();
        }
        clients.shutdownNow();
        if (timer != null) {
            timer.shutdownNow();
        }
        if (acceptThread != null) {
            acceptThread.interrupt();
        }
    }

    public int getPort() {
        return serverSocket.getLocalPort();
    }

    private void acceptLoop() {
        while (running) {
            Socket socket;
            try {
                socket = serverSocket.accept();
            } catch (IOException e) {
                if (running) {
                    System.out.println("Không nhận được kết nối: " + e.getMessage());
                }
                break;
            }
            try {
                ClientHandler handler = new ClientHandler(socket, router, hub);
                handlers.add(handler);
                clients.execute(handler);
            } catch (IOException e) {
                try {
                    socket.close();
                } catch (IOException ignored) {
                    // Không mở được luồng cho socket này.
                }
            }
        }
    }
    private void tick(AuctionService auctions) {
        LocalDateTime now = LocalDateTime.now();
        for (Auction a : auctions.listAll()) {
            tryStart(auctions, a, now);
            tryFinish(auctions, a, now);
        }
    }

    private void tryStart(AuctionService auctions, Auction a, LocalDateTime now) {
        if (!"OPEN".equals(a.getStatus())) {
            return;
        }
        if (a.getStartTime() == null || now.isBefore(a.getStartTime())) {
            return;
        }
        try {
            auctions.start(a);
        } catch (RuntimeException e) {
            System.out.println("[Timer] start lỗi " + a.getId() + ": " + e.getMessage());
        }
    }

    private void tryFinish(AuctionService auctions, Auction a, LocalDateTime now) {
        if (!"RUNNING".equals(a.getStatus())) {
            return;
        }
        LocalDateTime end = auctions.getLive(a.getId())
                .map(LiveAuction::getEndTime)
                .orElse(a.getEndTime());
        if (end == null || now.isBefore(end)) {
            return;
        }
        try {
            auctions.finish(a);
        } catch (RuntimeException e) {
            System.out.println("[Timer] finish lỗi " + a.getId() + ": " + e.getMessage());
        }
    }

}
