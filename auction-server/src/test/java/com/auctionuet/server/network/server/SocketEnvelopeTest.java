package com.auctionuet.server.network.server;

import com.auctionuet.protocol.ActionType;
import com.auctionuet.protocol.Request;
import com.auctionuet.server.model.Role;
import com.auctionuet.server.repository.impl.UserRepositoryImpl;
import com.auctionuet.server.service.impl.AuthServiceImpl;
import com.auctionuet.server.service.impl.SessionServiceImpl;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SocketEnvelopeTest {
    private AuctionServer server;
    private UserRepositoryImpl users;
    private String username;

    @BeforeEach
    void startServer() throws Exception {
        server = AuctionServer.open(0);
        server.start();
        users = new UserRepositoryImpl();
        username = "p4-" + UUID.randomUUID().toString().substring(0, 8);
        new AuthServiceImpl(users, new SessionServiceImpl(users))
                .register(username, "secret-pass", "Người 4", username + "@uet.edu.vn", Role.ADMIN);
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop();
        }
        if (users != null && username != null) {
            users.findByUsername(username).ifPresent(user -> users.deleteById(user.getId()));
        }
    }

    @Test
    void pingAndLoginReturnTheSharedEnvelope() throws Exception {
        try (Socket socket = new Socket("127.0.0.1", server.getPort())) {
            socket.setSoTimeout(5000);
            PrintWriter out = new PrintWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));

            out.println(new Request(ActionType.PING, null, null).toJson());
            JsonObject pong = read(in);
            assertEquals("RESPONSE", pong.get("type").getAsString());
            assertEquals("OK", pong.get("status").getAsString());

            out.println(new Request(ActionType.LOGIN, Map.of("username", username, "password", "wrong"), null).toJson());
            JsonObject rejected = read(in);
            assertEquals("UNAUTHORIZED", rejected.get("status").getAsString());

            out.println(new Request(ActionType.LOGIN, Map.of(
                    "username", username,
                    "password", "secret-pass"), null).toJson());
            JsonObject accepted = read(in);
            assertEquals("OK", accepted.get("status").getAsString());
            JsonObject data = accepted.getAsJsonObject("data");
            assertFalse(data.get("token").getAsString().isBlank());
            assertEquals(username, data.getAsJsonObject("user").get("username").getAsString());
            assertEquals("ADMIN", data.getAsJsonObject("user").get("role").getAsString());
            assertEquals(false, data.get("mustChangePassword").getAsBoolean());

            out.println(new Request(ActionType.GET_WALLET, null, data.get("token").getAsString()).toJson());
            JsonObject missingHandler = read(in);
            assertEquals("ERROR", missingHandler.get("status").getAsString());
            assertTrue(missingHandler.get("message").getAsString().contains("GET_WALLET"));
        }
    }

    private static JsonObject read(BufferedReader in) throws Exception {
        String line = in.readLine();
        assertTrue(line != null && !line.isBlank());
        return JsonParser.parseString(line).getAsJsonObject();
    }
}
