// Mở ServerSocket :3307, nhận kết nối client và giao mỗi socket cho ClientHandler.
package com.auctionuet.server.network.server;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Component
public class AuctionServer {
    public static final int PORT=3307;

    private final RequestRouter router;
    private ServerSocket serverSocket;
    private ExecutorService pool;
    private volatile boolean running;

    public AuctionServer(RequestRouter router){
        this.router=router;
    }
    @PostConstruct
    public void start(){
        pool=Executors.newCachedThreadPool();
        running=true;
        Thread acceptor=new Thread(this::acceptLoop,"auction-socket-acceptor");
        acceptor.setDaemon(true);
        acceptor.start();
    }
    private void acceptLoop(){
        try{
            serverSocket = new ServerSocket(PORT);
            System.out.println("[AuctionServer] listening on " + PORT);
            while (running){
                Socket client= serverSocket.accept();
                pool.submit(new ClientHandler(client,router));
            }
        }catch (IOException e){
            if (running) {
                System.err.println("[AuctionServer] stop: " + e.getMessage());
            }
        }
    }
    @PreDestroy
    public void stop() {
        running = false;
        try {
            if (serverSocket != null) serverSocket.close();
        } catch (IOException ignored) {
        }
        if (pool != null) pool.shutdownNow();
    }
}
