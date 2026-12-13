package com.auctionuet.server.network.server;

import com.auctionuet.protocol.ActionType;
import com.auctionuet.protocol.Request;
import com.auctionuet.server.model.Role;
import com.auctionuet.server.repository.UserRepository;
import com.auctionuet.server.service.AuthService;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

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

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class SocketEnvelopeTest {
	@Autowired
	private SocketLifecycle socket;
	@Autowired
	private AuthService auth;
	@Autowired
	private UserRepository users;

	private String username;

	@BeforeEach
	void registerAdmin() {
		username = "p4-" + UUID.randomUUID().toString().substring(0, 8);
		auth.register(username, "secret-pass", "Người 4", username + "@uet.edu.vn", Role.ADMIN);
	}

	@AfterEach
	void cleanupUser() {
		if (users == null || username == null) {
			return;
		}
		users.findByUsername(username).ifPresent(user -> users.deleteById(user.getId()));
	}

	@Test
	void pingAndLoginReturnTheSharedEnvelope() throws Exception {
		try (Socket client = new Socket("127.0.0.1", socket.getPort())) {
			client.setSoTimeout(5000);
			PrintWriter out = new PrintWriter(
					new OutputStreamWriter(client.getOutputStream(), StandardCharsets.UTF_8), true);
			BufferedReader in = new BufferedReader(
					new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));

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
			JsonObject wallet = read(in);
			assertEquals("OK", wallet.get("status").getAsString());
			assertTrue(wallet.getAsJsonObject("data").has("availableBalance")
					|| wallet.getAsJsonObject("data").has("balance")
					|| wallet.getAsJsonObject("data").has("walletId"));
		}
	}

	private static JsonObject read(BufferedReader in) throws Exception {
		String line = in.readLine();
		assertTrue(line != null && !line.isBlank());
		return JsonParser.parseString(line).getAsJsonObject();
	}
}
