package com.auctionuet.server.network.server;

import com.auctionuet.protocol.ActionType;
import com.auctionuet.protocol.Request;
import com.auctionuet.server.manager.AuctionManager;
import com.auctionuet.server.model.Auction;
import com.auctionuet.server.model.Role;
import com.auctionuet.server.repository.AuctionRepository;
import com.auctionuet.server.repository.ProductRepository;
import com.auctionuet.server.repository.UserRepository;
import com.auctionuet.server.service.AuthService;
import com.auctionuet.server.service.WalletService;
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
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class RequestDeliveryIntegrationTest {
	private static final String PASSWORD = "secret-pass";

	@Autowired private SocketLifecycle socket;
	@Autowired private AuthService auth;
	@Autowired private UserRepository users;
	@Autowired private ProductRepository products;
	@Autowired private AuctionRepository auctions;
	@Autowired private WalletService wallet;

	private String sellerName;
	private String bidderName;
	private String sellerId;

	@BeforeEach
	void setUp() {
		String suffix = UUID.randomUUID().toString().substring(0, 8);
		sellerName = "deliv-seller-" + suffix;
		bidderName = "deliv-bidder-" + suffix;
		auth.register(sellerName, PASSWORD, "Seller", sellerName + "@example.com", Role.SELLER);
		auth.register(bidderName, PASSWORD, "Bidder", bidderName + "@example.com", Role.BIDDER);
		sellerId = users.findByUsername(sellerName).orElseThrow().getId();
	}

	@AfterEach
	void tearDown() {
		products.findBySellerId(sellerId).forEach(p ->
				auctions.findAllByProductId(p.getId()).forEach(a -> {
					AuctionManager.getInstance().getStore().remove(a.getId());
					auctions.deleteById(a.getId());
				}));
		products.findBySellerId(sellerId).forEach(p -> products.deleteById(p.getId()));
		users.findByUsername(sellerName).ifPresent(u -> users.deleteById(u.getId()));
		users.findByUsername(bidderName).ifPresent(u -> users.deleteById(u.getId()));
	}

	@Test
	void requestDelivery_afterPaid_savesRecipient() throws Exception {
		try (TestClient client = new TestClient(socket.getPort())) {
			String sellerToken = login(client, sellerName);
			String bidderToken = login(client, bidderName);
			String itemId = createItem(client, sellerToken).get("id").getAsString();
			String auctionId = ok(client.send(ActionType.CREATE_AUCTION, auctionBody(itemId), sellerToken))
					.getAsJsonObject("data").get("id").getAsString();
			assertEquals("OK", status(client, ActionType.START_AUCTION, Map.of("auctionId", auctionId), sellerToken));

			String bidderId = users.findByUsername(bidderName).orElseThrow().getId();
			wallet.deposit(bidderId, 5_000_000);
			assertEquals("OK", status(client, ActionType.PLACE_BID,
					Map.of("auctionId", auctionId, "amount", 1_100_000.0), bidderToken));

			forceWaitingPayment(auctionId, bidderId);
			assertEquals("OK", status(client, ActionType.PAY_AUCTION, Map.of("auctionId", auctionId), bidderToken));

			Map<String, Object> delivery = new HashMap<>();
			delivery.put("auctionId", auctionId);
			delivery.put("recipientName", "Nguyen Van A");
			delivery.put("address", "1 Dai Co Viet");
			delivery.put("phone", "0901234567");
			JsonObject result = ok(client.send(ActionType.REQUEST_DELIVERY, delivery, bidderToken))
					.getAsJsonObject("data");
			assertEquals("Nguyen Van A", result.get("deliveryRecipientName").getAsString());
			assertTrue(result.get("deliveredAt") == null || result.get("deliveredAt").isJsonNull());
			assertEquals("ERROR", status(client, ActionType.REQUEST_DELIVERY, delivery, bidderToken));

			JsonObject confirmed = ok(client.send(
					ActionType.CONFIRM_DELIVERY, Map.of("auctionId", auctionId), bidderToken))
					.getAsJsonObject("data");
			assertNotNull(confirmed.get("deliveredAt"));
			assertEquals("ERROR", status(client, ActionType.CONFIRM_DELIVERY,
					Map.of("auctionId", auctionId), bidderToken));
		}
	}

	private void forceWaitingPayment(String auctionId, String winnerId) {
		Auction auction = AuctionManager.getInstance().getStore().get(auctionId);
		auction.setStatus("WAITING_PAYMENT");
		auction.setWinnerId(winnerId);
		auction.setCurrentPrice(1_100_000);
		auctions.save(auction);
	}

	private JsonObject createItem(TestClient client, String token) throws Exception {
		Map<String, Object> data = new HashMap<>();
		data.put("type", "ELECTRONICS");
		data.put("name", "Delivery Phone");
		data.put("description", "d");
		data.put("startingPrice", 1_000_000.0);
		data.put("condition", "GOOD");
		data.put("imageUrl", "");
		data.put("quantity", 1);
		data.put("extraFields", Map.of("brand", "Apple", "warrantyMonths", "12"));
		return ok(client.send(ActionType.CREATE_ITEM, data, token)).getAsJsonObject("data");
	}

	private Map<String, Object> auctionBody(String id) {
		LocalDateTime start = LocalDateTime.now().plusMinutes(10).withNano(0);
		Map<String, Object> body = new HashMap<>();
		body.put("itemId", id);
		body.put("title", "Delivery auction");
		body.put("description", "d");
		body.put("startTime", start.toString());
		body.put("endTime", start.plusHours(1).toString());
		body.put("antiSnipingWindowSeconds", 30);
		body.put("antiSnipingExtensionSeconds", 30);
		body.put("depositAmount", 100_000.0);
		body.put("bidIncrement", 10_000.0);
		body.put("quantity", 1);
		return body;
	}

	private String status(TestClient client, ActionType action, Map<String, Object> data, String token)
			throws Exception {
		return client.send(action, data, token).get("status").getAsString();
	}

	private String login(TestClient client, String username) throws Exception {
		return ok(client.send(ActionType.LOGIN, Map.of("username", username, "password", PASSWORD), null))
				.getAsJsonObject("data").get("token").getAsString();
	}

	private JsonObject ok(JsonObject response) {
		assertEquals("OK", response.get("status").getAsString(), response.toString());
		return response;
	}

	private static class TestClient implements AutoCloseable {
		private final Socket socket;
		private final PrintWriter out;
		private final BufferedReader in;

		TestClient(int port) throws Exception {
			socket = new Socket("127.0.0.1", port);
			socket.setSoTimeout(10000);
			out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
			in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
		}

		JsonObject send(ActionType action, Map<String, Object> data, String token) throws Exception {
			out.println(new Request(action, data, token).toJson());
			String line = in.readLine();
			assertNotNull(line);
			assertTrue(!line.isBlank());
			return JsonParser.parseString(line).getAsJsonObject();
		}

		@Override
		public void close() throws Exception {
			socket.close();
		}
	}
}
