// Một client một thread: đọc Request JSON, gọi RequestRouter, gửi Response/PushMessage.
package com.auctionuet.server.network.server;

import com.auctionuet.protocol.MessageSerializer;
import com.auctionuet.protocol.Request;
import com.auctionuet.protocol.Response;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;

/** Đọc từng dòng JSON, trả một dòng Response, và nhận push từ ConnectionHub. */
public final class ClientHandler implements Runnable {
    private final Socket socket;
    private final RequestRouter router;
    private final ConnectionHub hub;
    private final PrintWriter out;
    private final AtomicBoolean open = new AtomicBoolean(true);

    public ClientHandler(Socket socket, RequestRouter router, ConnectionHub hub) throws IOException {
        this.socket = socket;
        this.router = router;
        this.hub = hub;
        this.out = new PrintWriter(
                new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
    }

    @Override
    public void run() {
        hub.connected(this);
        try (BufferedReader in = new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while (open.get() && (line = in.readLine()) != null) {
                Response response;
                try {
                    Request request = MessageSerializer.deserialize(line);
                    if (request == null) {
                        response = Response.error("Request không hợp lệ (JSON/action không parse được)");
                    } else if (request.getAction() == null) {
                        response = Response.error("Request không hợp lệ (thiếu action)");
                    } else {
                        response = router.route(request, this);
                    }
                } catch (Throwable t) {
                    String msg = t.getMessage();
                    response = Response.error(msg != null && !msg.isBlank() ? msg : "Lỗi server");
                    t.printStackTrace();
                }
                send(response.toJson());
            }
        } catch (IOException e) {
            if (open.get()) {
                send(Response.error("Kết nối bị ngắt").toJson());
            }
        } finally {
            hub.disconnected(this);
            close();
        }
    }

    public void send(String json) {
        if (json == null || !open.get()) {
            return;
        }
        synchronized (out) {
            if (!open.get()) {
                return;
            }
            out.println(json);
            if (out.checkError()) {
                open.set(false);
            }
        }
    }

    public void close() {
        if (!open.compareAndSet(true, false)) {
            return;
        }
        try {
            socket.close();
        } catch (IOException ignored) {
            // Socket đã đóng.
        }
    }
}
