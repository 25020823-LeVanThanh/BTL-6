// Một client một thread: đọc Request JSON, gọi RequestRouter, gửi Response/PushMessage.
package com.auctionuet.server.network.server;

import com.auctionuet.protocol.MessageSerializer;//Đổi chuỗi JSON ↔ Request (deserialize dòng client gửi)
import com.auctionuet.protocol.PushMessage;//Tin đẩy realtime (type=PUSH) — sendPush, chưa cần cho PING
import com.auctionuet.protocol.Request;//Object lệnh vừa parse được, đưa vào router.route(...)
import com.auctionuet.protocol.Response;//Object trả lời, toJson() rồi println về client

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class ClientHandler implements Runnable {
    private final Socket socket;
    private final RequestRouter router;
    private BufferedReader in;
    private PrintWriter out;

    public ClientHandler(Socket socket,RequestRouter router){
        this.socket = socket;
        this.router = router;
    }
    @Override
    public void run(){
        try{
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true); // autoFlush
            String line;
            while((line=in.readLine()) !=null){
                handleLine(line);
            }
        }catch (IOException ignored){
        }finally {
            close();
        }
    }

    private void handleLine(String line) {
        Request req=MessageSerializer.deserialize(line);
        Response res=router.route(req,this);
        send(res !=null ? res :Response.error("Null response"));
    }
    public synchronized void send(Response response){
        if(out != null && response != null){
            out.println(response.toJson());
        }
    }
    public synchronized void sendPush(PushMessage push) {
        if (out != null && push != null) {
            out.println(push.toJson());
        }
    }
    private void close() {
        try {
            if (in != null) in.close();
            if (out != null) out.close();
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException ignored) {
        }
    }
}
