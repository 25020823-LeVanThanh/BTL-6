package com.auctionuet.server.network.server;

import com.auctionuet.protocol.ActionType;
import com.auctionuet.protocol.Request;
import com.auctionuet.protocol.enums.ItemApprovalStatus;
import com.auctionuet.server.model.Art;
import com.auctionuet.server.model.Electronics;
import com.auctionuet.server.model.Product;
import com.auctionuet.server.model.ProductStatus;
import com.auctionuet.server.model.Role;
import com.auctionuet.server.model.Vehicle;
import com.auctionuet.server.repository.ProductRepository;
import com.auctionuet.server.repository.UserRepository;
import com.auctionuet.server.service.AuthService;
import com.auctionuet.server.util.AccountKeys;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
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
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.UUID;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class ItemSocketIntegrationTest {
	private static final String PASSWORD = "secret-pass";
	private static final String PREFS_NODE =
			"/com/auctionuet/btl6/tests/" + UUID.randomUUID();

	static {
		System.setProperty("auction.item.approval.preferences.node", PREFS_NODE);
	}

	@Autowired
	private SocketLifecycle socket;
	@Autowired
	private AuthService auth;
	@Autowired
	private UserRepository users;
	@Autowired
	private ProductRepository productRepository;

	private String sellerUsername;
	private String adminUsername;

	@BeforeEach
	void setUp() {
		String suffix = UUID.randomUUID().toString().substring(0, 8);
		sellerUsername = "p2-seller-" + suffix;
		adminUsername = "p2-admin-" + suffix;
		auth.register(sellerUsername, PASSWORD, "Seller Test", sellerUsername + "@example.com", Role.SELLER);
		auth.register(adminUsername, PASSWORD, "Admin Test", adminUsername + "@example.com", Role.ADMIN);
	}

	@AfterEach
	void tearDown() throws Exception {
		users.findByUsername(sellerUsername).ifPresent(seller -> {
			productRepository.findBySellerId(seller.getId())
					.forEach(product -> productRepository.deleteById(product.getId()));
			users.deleteById(seller.getId());
		});
		users.findByUsername(adminUsername).ifPresent(u -> users.deleteById(u.getId()));
		Preferences preferences = Preferences.userRoot().node(PREFS_NODE);
		Preferences parent = preferences.parent();
		preferences.removeNode();
		parent.flush();
	}

	@Test
	void testItemSocketWorkflow() throws Exception {
		try (
				TestClient seller = new TestClient(socket.getPort());
				TestClient admin = new TestClient(socket.getPort())
		) {
			String sellerToken = login(seller, sellerUsername);
			String adminToken = login(admin, adminUsername);

			JsonObject enabled = sendOk(
					admin,
					ActionType.UPDATE_ITEM_APPROVAL_SETTINGS,
					Map.of("enabled", true),
					adminToken
			).getAsJsonObject("data");
			assertTrue(enabled.get("enabled").getAsBoolean());

			JsonObject settings = sendOk(
					admin,
					ActionType.GET_ITEM_APPROVAL_SETTINGS,
					null,
					adminToken
			).getAsJsonObject("data");
			assertTrue(settings.get("enabled").getAsBoolean());

			JsonObject electronics = createItem(
					seller,
					sellerToken,
					"ELECTRONICS",
					"Laptop Test",
					Map.of("brand", "Dell", "warrantyMonths", "12")
			);
			String electronicsId = electronics.get("id").getAsString();
			assertEquals("ELECTRONICS", electronics.get("type").getAsString());
			assertEquals("PENDING", electronics.get("approvalStatus").getAsString());
			assertEquals("Dell", electronics.getAsJsonObject("extraFields").get("brand").getAsString());
			assertEquals(12, electronics.getAsJsonObject("extraFields").get("warrantyMonths").getAsInt());

			JsonObject art = createItem(
					seller,
					sellerToken,
					"ART",
					"Painting Test",
					Map.of("artist", "Test Artist", "yearCreated", "2020", "medium", "Oil painting")
			);
			String artId = art.get("id").getAsString();
			assertEquals("ART", art.get("type").getAsString());
			assertEquals("PENDING", art.get("approvalStatus").getAsString());

			JsonObject vehicle = createItem(
					seller,
					sellerToken,
					"VEHICLE",
					"Vehicle Test",
					Map.of("brand", "Toyota", "manufactureYear", "2021", "odo", "1250.75")
			);
			String vehicleId = vehicle.get("id").getAsString();
			assertEquals("VEHICLE", vehicle.get("type").getAsString());
			assertEquals(1250.75, vehicle.getAsJsonObject("extraFields").get("odo").getAsDouble(), 0.0001);

			Product savedElectronics = productRepository.findById(electronicsId).orElseThrow();
			Product savedArt = productRepository.findById(artId).orElseThrow();
			Product savedVehicle = productRepository.findById(vehicleId).orElseThrow();
			assertInstanceOf(Electronics.class, savedElectronics.getItem());
			assertInstanceOf(Art.class, savedArt.getItem());
			assertInstanceOf(Vehicle.class, savedVehicle.getItem());
			assertEquals(
					AccountKeys.storage(sellerUsername, Role.SELLER),
					savedElectronics.getSeller().getAccount().getUsername());

			JsonArray myItems = sendOk(seller, ActionType.GET_MY_ITEMS, null, sellerToken).getAsJsonArray("data");
			assertEquals(3, myItems.size());
			assertTrue(containsItem(myItems, electronicsId));
			assertTrue(containsItem(myItems, artId));
			assertTrue(containsItem(myItems, vehicleId));

			JsonArray history = sendOk(
					seller,
					ActionType.GET_ITEM_AUCTION_HISTORY,
					Map.of("itemId", electronicsId),
					sellerToken
			).getAsJsonArray("data");
			assertEquals(0, history.size());

			JsonArray pendingItems = sendOk(
					admin,
					ActionType.GET_ITEMS_FOR_APPROVAL,
					null,
					adminToken
			).getAsJsonArray("data");
			assertTrue(containsItem(pendingItems, electronicsId));
			assertTrue(containsItem(pendingItems, artId));
			assertTrue(containsItem(pendingItems, vehicleId));

			JsonObject approved = sendOk(
					admin,
					ActionType.UPDATE_ITEM_APPROVAL_STATUS,
					Map.of("itemId", electronicsId, "status", "APPROVED"),
					adminToken
			).getAsJsonObject("data");
			assertEquals("APPROVED", approved.get("approvalStatus").getAsString());
			Product approvedProduct = productRepository.findById(electronicsId).orElseThrow();
			assertEquals(ProductStatus.ACTIVE, approvedProduct.getStatus());
			assertEquals(ItemApprovalStatus.APPROVED, approvedProduct.getApprovalStatus());

			JsonObject rejected = sendOk(
					admin,
					ActionType.UPDATE_ITEM_APPROVAL_STATUS,
					Map.of("itemId", artId, "status", "REJECTED"),
					adminToken
			).getAsJsonObject("data");
			assertEquals("REJECTED", rejected.get("approvalStatus").getAsString());
			Product rejectedProduct = productRepository.findById(artId).orElseThrow();
			assertEquals(ProductStatus.CANCELLED, rejectedProduct.getStatus());
			assertEquals(ItemApprovalStatus.REJECTED, rejectedProduct.getApprovalStatus());

			JsonArray remainingPending = sendOk(
					admin,
					ActionType.GET_ITEMS_FOR_APPROVAL,
					null,
					adminToken
			).getAsJsonArray("data");
			assertFalse(containsItem(remainingPending, electronicsId));
			assertFalse(containsItem(remainingPending, artId));
			assertTrue(containsItem(remainingPending, vehicleId));

			sendOk(seller, ActionType.DELETE_ITEM, Map.of("itemId", vehicleId), sellerToken);
			assertTrue(productRepository.findById(vehicleId).isEmpty());
			JsonArray updatedItems = sendOk(seller, ActionType.GET_MY_ITEMS, null, sellerToken).getAsJsonArray("data");
			assertEquals(2, updatedItems.size());
			assertFalse(containsItem(updatedItems, vehicleId));

			JsonObject disabled = sendOk(
					admin,
					ActionType.UPDATE_ITEM_APPROVAL_SETTINGS,
					Map.of("enabled", false),
					adminToken
			).getAsJsonObject("data");
			assertFalse(disabled.get("enabled").getAsBoolean());

			JsonObject autoApproved = createItem(
					seller,
					sellerToken,
					"ELECTRONICS",
					"Auto Approved Laptop",
					Map.of("brand", "HP", "warrantyMonths", "6")
			);
			assertEquals("APPROVED", autoApproved.get("approvalStatus").getAsString());
			String autoApprovedId = autoApproved.get("id").getAsString();
			Product autoApprovedProduct = productRepository.findById(autoApprovedId).orElseThrow();
			assertEquals(ProductStatus.ACTIVE, autoApprovedProduct.getStatus());
			assertEquals(ItemApprovalStatus.APPROVED, autoApprovedProduct.getApprovalStatus());

			JsonObject forbidden = seller.send(
					ActionType.UPDATE_ITEM_APPROVAL_SETTINGS,
					Map.of("enabled", true),
					sellerToken
			);
			assertEquals("UNAUTHORIZED", forbidden.get("status").getAsString());

			JsonObject invalidToken = seller.send(ActionType.GET_MY_ITEMS, null, null);
			assertEquals("UNAUTHORIZED", invalidToken.get("status").getAsString());

			JsonObject restored = sendOk(
					admin,
					ActionType.UPDATE_ITEM_APPROVAL_SETTINGS,
					Map.of("enabled", true),
					adminToken
			).getAsJsonObject("data");
			assertTrue(restored.get("enabled").getAsBoolean());

			JsonObject invalidItem = seller.send(
					ActionType.CREATE_ITEM,
					Map.of(
							"type", "ELECTRONICS",
							"name", "Invalid Laptop",
							"description", "Invalid starting price",
							"startingPrice", -1000000.0,
							"condition", "GOOD",
							"imageUrl", "",
							"extraFields", Map.of("brand", "Dell", "warrantyMonths", "12")
					),
					sellerToken
			);
			assertEquals("ERROR", invalidItem.get("status").getAsString());

			LocalDateTime startTime = LocalDateTime.now().plusMinutes(10).withNano(0);
			LocalDateTime endTime = startTime.plusHours(1);
			JsonObject createdAuction = sendOk(
					seller,
					ActionType.CREATE_AUCTION,
					Map.of(
							"itemId", electronicsId,
							"title", "Laptop Auction Test",
							"description", "Integration test auction",
							"startTime", startTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
							"endTime", endTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
							"depositAmount", 100000.0,
							"bidIncrement", 10000.0,
							"antiSnipingWindowSeconds", 30,
							"antiSnipingExtensionSeconds", 30
					),
					sellerToken
			).getAsJsonObject("data");
			String auctionId = createdAuction.get("id").getAsString();
			assertFalse(auctionId.isBlank());
			assertEquals(10000.0, createdAuction.get("bidIncrement").getAsDouble());
			JsonObject auctionItem = createdAuction.getAsJsonObject("item");
			assertNotNull(auctionItem);
			assertEquals(electronicsId, auctionItem.get("id").getAsString());

			JsonArray auctionHistory = sendOk(
					seller,
					ActionType.GET_ITEM_AUCTION_HISTORY,
					Map.of("itemId", electronicsId),
					sellerToken
			).getAsJsonArray("data");
			assertEquals(1, auctionHistory.size());
			JsonObject historyAuction = auctionHistory.get(0).getAsJsonObject();
			assertEquals(auctionId, historyAuction.get("id").getAsString());
			assertEquals("Laptop Auction Test", historyAuction.get("title").getAsString());

			JsonObject historyItem = historyAuction.getAsJsonObject("item");
			assertNotNull(historyItem);
			assertEquals(electronicsId, historyItem.get("id").getAsString());
			assertEquals("Laptop Test", historyItem.get("name").getAsString());
			assertEquals("ELECTRONICS", historyItem.get("type").getAsString());
			assertEquals("GOOD", historyItem.get("condition").getAsString());
			assertEquals("APPROVED", historyItem.get("approvalStatus").getAsString());
			assertNotNull(historyItem.get("createdAt"));
			assertFalse(historyItem.get("createdAt").getAsString().isBlank());
			assertEquals("Dell", historyItem.getAsJsonObject("extraFields").get("brand").getAsString());
			assertEquals(sellerUsername, historyItem.getAsJsonObject("seller").get("username").getAsString());
			assertEquals(auctionItem, historyItem);

			JsonArray adminHistory = sendOk(
					admin,
					ActionType.GET_ITEM_AUCTION_HISTORY,
					Map.of("itemId", electronicsId),
					adminToken
			).getAsJsonArray("data");
			assertEquals(1, adminHistory.size());
			assertEquals(auctionId, adminHistory.get(0).getAsJsonObject().get("id").getAsString());
		}
	}

	private String login(TestClient client, String username) throws Exception {
		JsonObject response = sendOk(client, ActionType.LOGIN, Map.of("username", username, "password", PASSWORD), null);
		String token = response.getAsJsonObject("data").get("token").getAsString();
		assertFalse(token.isBlank());
		return token;
	}

	private JsonObject createItem(
			TestClient client,
			String token,
			String type,
			String name,
			Map<String, Object> extraFields
	) throws Exception {
		Map<String, Object> data = Map.of(
				"type", type,
				"name", name,
				"description", "Integration test item",
				"startingPrice", 1000000.0,
				"condition", "GOOD",
				"imageUrl", "https://example.com/item-test.png",
				"extraFields", extraFields
		);
		JsonObject result = sendOk(client, ActionType.CREATE_ITEM, data, token).getAsJsonObject("data");
		assertFalse(result.get("id").getAsString().isBlank());
		return result;
	}

	private boolean containsItem(JsonArray items, String itemId) {
		for (JsonElement element : items) {
			if (itemId.equals(element.getAsJsonObject().get("id").getAsString())) {
				return true;
			}
		}
		return false;
	}

	private JsonObject sendOk(
			TestClient client,
			ActionType action,
			Map<String, Object> data,
			String token
	) throws Exception {
		JsonObject response = client.send(action, data, token);
		assertEquals("OK", response.get("status").getAsString(), action + ": " + response);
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
			assertNotNull(line, "Server không trả Response");
			assertFalse(line.isBlank());
			JsonObject response = JsonParser.parseString(line).getAsJsonObject();
			assertEquals("RESPONSE", response.get("type").getAsString());
			return response;
		}

		@Override
		public void close() throws Exception {
			socket.close();
		}
	}
}
