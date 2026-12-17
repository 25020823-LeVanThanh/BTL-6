package com.auctionuet.server.network.server;

import com.auctionuet.protocol.ActionType;
import com.auctionuet.protocol.Request;
import com.auctionuet.server.model.Role;
import com.auctionuet.server.repository.ProductRepository;
import com.auctionuet.server.repository.UserRepository;
import com.auctionuet.server.service.AuthService;
import com.google.gson.JsonArray;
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

/** Luồng tồn kho: tạo item, nhập thêm, lịch sử nhập, trừ kho khi tạo phiên, hết hàng. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class StockSocketIntegrationTest {
	private static final String PASSWORD = "secret-pass";

	@Autowired
	private SocketLifecycle socket;
	@Autowired
	private AuthService auth;
	@Autowired
	private UserRepository users;
	@Autowired
	private ProductRepository products;

	private String sellerName;
	private String otherName;

	@BeforeEach
	void setUp() {
		String suffix = UUID.randomUUID().toString().substring(0, 8);
		sellerName = "stock-seller-" + suffix;
		otherName = "stock-other-" + suffix;
		auth.register(sellerName, PASSWORD, "Seller", sellerName + "@example.com", Role.SELLER);
		auth.register(otherName, PASSWORD, "Other", otherName + "@example.com", Role.SELLER);
	}

	@AfterEach
	void tearDown() {
		users.findByUsername(sellerName).ifPresent(seller -> {
			products.findBySellerId(seller.getId()).forEach(p -> products.deleteById(p.getId()));
			users.deleteById(seller.getId());
		});
		users.findByUsername(otherName).ifPresent(u -> users.deleteById(u.getId()));
	}

	@Test
	void stockWorkflow() throws Exception {
		try (TestClient client = new TestClient(socket.getPort())) {
			String token = login(client, sellerName);
			String otherToken = login(client, otherName);

			JsonObject item = createItem(client, token, 2);
			String id = item.get("id").getAsString();
			assertEquals(2, item.get("quantity").getAsInt());
			assertEquals(1, history(client, token, id).size());

			assertEquals(5, restock(client, token, id, 3).get("quantity").getAsInt());
			assertEquals("ERROR", send(client, ActionType.RESTOCK_ITEM, restockBody(id, 0), token));
			assertEquals("UNAUTHORIZED", send(client, ActionType.RESTOCK_ITEM, restockBody(id, 1), otherToken));

			assertEquals(3, withdraw(client, token, id, 2).get("quantity").getAsInt());
			assertEquals("ERROR", send(client, ActionType.WITHDRAW_ITEM, withdrawBody(id, 10), token));
			assertEquals("UNAUTHORIZED", send(client, ActionType.WITHDRAW_ITEM, withdrawBody(id, 1), otherToken));
			// RESTOCK_ITEM + changeType OUT cũng phải trừ (không cộng nhầm)
			assertEquals(2, ok(client.send(ActionType.RESTOCK_ITEM, withdrawBody(id, 1), token))
					.getAsJsonObject("data").get("quantity").getAsInt());

			JsonArray rows = history(client, token, id);
			assertEquals(4, rows.size());
			JsonObject latest = rows.get(0).getAsJsonObject();
			assertEquals(1, latest.get("quantity").getAsInt());
			assertEquals("OUT", latest.get("changeType").getAsString());
		}
	}

	@Test
	void createAuctionConsumesStockAndBlocksWhenOut() throws Exception {
		try (TestClient client = new TestClient(socket.getPort())) {
			String token = login(client, sellerName);
			String id = createItem(client, token, 1).get("id").getAsString();

			assertEquals("OK", send(client, ActionType.CREATE_AUCTION, auctionBody(id, 1), token));
			assertEquals(0, myItemQuantity(client, token, id));
			assertEquals("ERROR", send(client, ActionType.CREATE_AUCTION, auctionBody(id, 1), token));

			restock(client, token, id, 2);
			assertEquals("ERROR", send(client, ActionType.CREATE_AUCTION, auctionBody(id, 5), token));
		}
	}

	private JsonObject createItem(TestClient client, String token, int quantity) throws Exception {
		Map<String, Object> data = new HashMap<>();
		data.put("type", "ELECTRONICS");
		data.put("name", "Stock Laptop");
		data.put("description", "stock test");
		data.put("startingPrice", 1_000_000.0);
		data.put("condition", "GOOD");
		data.put("imageUrl", "");
		data.put("quantity", quantity);
		data.put("extraFields", Map.of("brand", "Dell", "warrantyMonths", "12"));
		return ok(client.send(ActionType.CREATE_ITEM, data, token)).getAsJsonObject("data");
	}

	private JsonObject restock(TestClient client, String token, String id, int qty) throws Exception {
		return ok(client.send(ActionType.RESTOCK_ITEM, restockBody(id, qty), token)).getAsJsonObject("data");
	}

	private JsonObject withdraw(TestClient client, String token, String id, int qty) throws Exception {
		return ok(client.send(ActionType.WITHDRAW_ITEM, withdrawBody(id, qty), token)).getAsJsonObject("data");
	}

	private JsonArray history(TestClient client, String token, String id) throws Exception {
		JsonObject res = client.send(ActionType.GET_ITEM_STOCK_HISTORY, Map.of("itemId", id), token);
		return ok(res).getAsJsonArray("data");
	}

	private int myItemQuantity(TestClient client, String token, String id) throws Exception {
		JsonArray items = ok(client.send(ActionType.GET_MY_ITEMS, null, token)).getAsJsonArray("data");
		for (var element : items) {
			JsonObject item = element.getAsJsonObject();
			if (id.equals(item.get("id").getAsString())) {
				return item.get("quantity").getAsInt();
			}
		}
		throw new AssertionError("Không thấy item " + id);
	}

	private Map<String, Object> restockBody(String id, int qty) {
		return Map.of("itemId", id, "quantity", qty, "changeType", "IN");
	}

	private Map<String, Object> withdrawBody(String id, int qty) {
		return Map.of("itemId", id, "quantity", qty, "changeType", "OUT", "withdraw", true);
	}

	private Map<String, Object> auctionBody(String id, int qty) {
		LocalDateTime start = LocalDateTime.now().plusMinutes(10).withNano(0);
		Map<String, Object> body = new HashMap<>();
		body.put("itemId", id);
		body.put("title", "Stock auction");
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

	private String send(TestClient client, ActionType action, Map<String, Object> data, String token)
			throws Exception {
		return client.send(action, data, token).get("status").getAsString();
	}

	private String login(TestClient client, String username) throws Exception {
		JsonObject res = client.send(ActionType.LOGIN, Map.of("username", username, "password", PASSWORD), null);
		return ok(res).getAsJsonObject("data").get("token").getAsString();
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
			socket.setSoTimeout(5000);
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
