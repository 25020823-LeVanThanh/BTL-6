package com.auctionuet.server.network.server;

import com.auctionuet.protocol.ActionType;
import com.auctionuet.protocol.Request;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Seller hủy phiên OPEN/RUNNING: hoàn cọc + trả tồn kho. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class SellerCancelAuctionIntegrationTest {
	private static final String PASSWORD = "secret-pass";

	@Autowired private SocketLifecycle socket;
	@Autowired private AuthService auth;
	@Autowired private UserRepository users;
	@Autowired private ProductRepository products;
	@Autowired private AuctionRepository auctions;
	@Autowired private WalletService wallet;

	private String sellerName;
	private String bidderName;
	private String otherSellerName;
	private String sellerId;

	@BeforeEach
	void setUp() {
		String suffix = UUID.randomUUID().toString().substring(0, 8);
		sellerName = "cancel-seller-" + suffix;
		bidderName = "cancel-bidder-" + suffix;
		otherSellerName = "cancel-other-" + suffix;
		auth.register(sellerName, PASSWORD, "Seller", sellerName + "@example.com", Role.SELLER);
		auth.register(bidderName, PASSWORD, "Bidder", bidderName + "@example.com", Role.BIDDER);
		auth.register(otherSellerName, PASSWORD, "Other", otherSellerName + "@example.com", Role.SELLER);
		sellerId = users.findByUsername(sellerName).orElseThrow().getId();
	}

	@AfterEach
	void tearDown() {
		products.findBySellerId(sellerId).forEach(p ->
				auctions.findAllByProductId(p.getId()).forEach(a -> auctions.deleteById(a.getId())));
		products.findBySellerId(sellerId).forEach(p -> products.deleteById(p.getId()));
		users.findByUsername(sellerName).ifPresent(u -> users.deleteById(u.getId()));
		users.findByUsername(bidderName).ifPresent(u -> users.deleteById(u.getId()));
		users.findByUsername(otherSellerName).ifPresent(u -> users.deleteById(u.getId()));
	}

	@Test
	void sellerCancel_openAuction_restoresStock() throws Exception {
		try (TestClient client = new TestClient(socket.getPort())) {
			String sellerToken = login(client, sellerName);
			String itemId = createItem(client, sellerToken, 3).get("id").getAsString();
			JsonObject created = ok(client.send(ActionType.CREATE_AUCTION, auctionBody(itemId, 2), sellerToken))
					.getAsJsonObject("data");
			assertEquals(2, created.get("quantity").getAsInt());
			assertEquals(1, itemQty(client, sellerToken, itemId));

			JsonObject canceled = ok(client.send(ActionType.SELLER_CANCEL_AUCTION,
					Map.of("auctionId", created.get("id").getAsString()), sellerToken))
					.getAsJsonObject("data");
			assertEquals("CANCELED", canceled.get("status").getAsString());
			assertEquals(3, itemQty(client, sellerToken, itemId));
		}
	}

	@Test
	void sellerCancel_runningAuction_refundsBidderDeposit() throws Exception {
		try (TestClient client = new TestClient(socket.getPort())) {
			String sellerToken = login(client, sellerName);
			String bidderToken = login(client, bidderName);
			String itemId = createItem(client, sellerToken, 2).get("id").getAsString();
			String auctionId = ok(client.send(ActionType.CREATE_AUCTION, auctionBody(itemId, 1), sellerToken))
					.getAsJsonObject("data").get("id").getAsString();
			assertEquals("OK", status(client, ActionType.START_AUCTION, Map.of("auctionId", auctionId), sellerToken));

			String bidderId = users.findByUsername(bidderName).orElseThrow().getId();
			wallet.deposit(bidderId, 2_000_000);
			assertEquals("OK", status(client, ActionType.PLACE_BID,
					Map.of("auctionId", auctionId, "amount", 1_100_000.0), bidderToken));
			assertTrue(wallet.hasHold(bidderId, auctionId));

			ok(client.send(ActionType.SELLER_CANCEL_AUCTION, Map.of("auctionId", auctionId), sellerToken));
			assertFalse(wallet.hasHold(bidderId, auctionId));
			assertEquals(2, itemQty(client, sellerToken, itemId));
		}
	}

	@Test
	void sellerCancel_rejectsNonOwner() throws Exception {
		try (TestClient client = new TestClient(socket.getPort())) {
			String sellerToken = login(client, sellerName);
			String otherToken = login(client, otherSellerName);
			String itemId = createItem(client, sellerToken, 1).get("id").getAsString();
			String auctionId = ok(client.send(ActionType.CREATE_AUCTION, auctionBody(itemId, 1), sellerToken))
					.getAsJsonObject("data").get("id").getAsString();
			assertEquals("UNAUTHORIZED",
					status(client, ActionType.SELLER_CANCEL_AUCTION, Map.of("auctionId", auctionId), otherToken));
		}
	}

	private JsonObject createItem(TestClient client, String token, int quantity) throws Exception {
		Map<String, Object> data = new HashMap<>();
		data.put("type", "ELECTRONICS");
		data.put("name", "Cancel Laptop");
		data.put("description", "cancel test");
		data.put("startingPrice", 1_000_000.0);
		data.put("condition", "GOOD");
		data.put("imageUrl", "");
		data.put("quantity", quantity);
		data.put("extraFields", Map.of("brand", "Dell", "warrantyMonths", "12"));
		return ok(client.send(ActionType.CREATE_ITEM, data, token)).getAsJsonObject("data");
	}

	private int itemQty(TestClient client, String token, String id) throws Exception {
		var items = ok(client.send(ActionType.GET_MY_ITEMS, null, token)).getAsJsonArray("data");
		for (var el : items) {
			JsonObject item = el.getAsJsonObject();
			if (id.equals(item.get("id").getAsString())) {
				return item.get("quantity").getAsInt();
			}
		}
		throw new AssertionError("missing item " + id);
	}

	private Map<String, Object> auctionBody(String id, int qty) {
		LocalDateTime start = LocalDateTime.now().plusMinutes(10).withNano(0);
		Map<String, Object> body = new HashMap<>();
		body.put("itemId", id);
		body.put("title", "Cancel auction");
		body.put("description", "d");
		body.put("startTime", start.toString());
		body.put("endTime", start.plusHours(1).toString());
		body.put("antiSnipingWindowSeconds", 30);
		body.put("antiSnipingExtensionSeconds", 30);
		body.put("depositAmount", 100_000.0);
		body.put("bidIncrement", 10_000.0);
		body.put("quantity", qty);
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
			socket.setSoTimeout(8000);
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
