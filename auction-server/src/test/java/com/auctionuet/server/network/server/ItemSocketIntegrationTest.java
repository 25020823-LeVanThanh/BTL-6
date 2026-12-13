/* VAI TRÒ FILE:
- Kiểm thử tích hợp các chức năng quản lý vật phẩm qua Socket TCP.
- Kiểm tra sự kết nối giữa RequestRouter, ItemHandler, Service và Repository.
- Sử dụng tài khoản Seller và Admin thử nghiệm.
- Chỉ chạy với môi trường dữ liệu riêng.
 */

package com.auctionuet.server.network.server;

import com.auctionuet.server.model.Role;
import com.auctionuet.server.model.Product;
import com.auctionuet.server.model.ProductStatus;
import com.auctionuet.server.model.Electronics;
import com.auctionuet.server.model.Art;
import com.auctionuet.server.model.Vehicle;
import com.auctionuet.server.repository.impl.UserRepositoryImpl;
import com.auctionuet.server.repository.impl.ProductRepositoryImpl;
import com.auctionuet.server.service.impl.AuthServiceImpl;
import com.auctionuet.server.service.impl.SessionServiceImpl;

import com.auctionuet.protocol.enums.ItemApprovalStatus;
import com.auctionuet.protocol.ActionType;
import com.auctionuet.protocol.Request;

import com.google.gson.JsonObject;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.File;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;

import java.net.Socket;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import java.util.prefs.Preferences;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import static org.junit.jupiter.api.Assertions.*;

// Kiểm thử tích hợp trong tiến trình và thư mục dữ liệu riêng
class ItemSocketIntegrationTest {
    private AuctionServer server;
    private ProductRepositoryImpl productRepository;
    private String sellerUsername;
    private String adminUsername;
    private static final String PASSWORD = "secret-pass";



    // Chạy kiểm thử Socket trong một tiến trình Java riêng
    @Test
    void testItemSocketWorkflowInIsolatedProcess(@TempDir Path tempDir) throws Exception {
        // Tạo thư mục dữ liệu riêng cho Server thử nghiệm
        Files.createDirectories(tempDir.resolve("auction-server/data"));

        // Tạo vùng lưu cài đặt riêng cho bài kiểm thử
        String preferencesNode =
                "/com/auctionuet/btl6/tests/" + UUID.randomUUID();

        try {
            // Tiến trình 1: Kiểm thử nghiệp vụ và tắt xét duyệt
            runIsolatedProcess(tempDir, preferencesNode, "WORKFLOW");

            // Tiến trình 2: Kiểm tra xét duyệt vẫn tắt và bật lại
            runIsolatedProcess(tempDir, preferencesNode, "VERIFY_DISABLED");

            // Tiến trình 3: Kiểm tra xét duyệt vẫn được bật
            runIsolatedProcess(tempDir, preferencesNode, "VERIFY_ENABLED");

            // Kiểm tra sản phẩm được lưu trong thư mục tạm
            assertTrue(
                    Files.isRegularFile(
                            tempDir.resolve(
                                    "auction-server/data/products.json"
                            )
                    ),
                    "Product data was not saved in the temporary directory"
            );
        }
        finally {
            // Xóa vùng lưu cài đặt sau khi kiểm thử kết thúc
            Preferences preferences =
                    Preferences.userRoot().node(preferencesNode);

            Preferences parent = preferences.parent();
            preferences.removeNode();
            parent.flush();
        }
    }

    // Khởi chạy một tiến trình Java với chế độ kiểm thử tương ứng
    private void runIsolatedProcess(Path tempDir, String preferencesNode, String mode) throws Exception {
        String javaFileName;
        if (File.separatorChar == '\\') {
            javaFileName = "java.exe";
        }
        else {
            javaFileName = "java";
        }

        Path javaExecutable = Path.of(System.getProperty("java.home"), "bin", javaFileName);
        Path logFile = tempDir.resolve("item-socket-test-" + mode + ".log");

        ProcessBuilder processBuilder = new ProcessBuilder(
                javaExecutable.toString(),
                "-Dfile.encoding=UTF-8",
                "-Dauction.item.approval.preferences.node=" + preferencesNode,
                "-cp",
                getAbsoluteClasspath(),
                ItemSocketIntegrationTest.class.getName(),
                tempDir.toAbsolutePath().toString(),
                mode
        );
        processBuilder.directory(tempDir.toFile());

        processBuilder.redirectErrorStream(true);
        processBuilder.redirectOutput(logFile.toFile());

        Process process = processBuilder.start();

        try {
            boolean completed = process.waitFor(
                    120, TimeUnit.SECONDS
            );
            assertTrue(completed, "Item Socket Integration Test timed out: " + mode);

            String output = Files.readString(logFile, StandardCharsets.UTF_8);
            assertEquals(0, process.exitValue(), "Item Socket Integration Test failed: " + mode + "\n" + output);
        }
        finally {
            if (process.isAlive()) {
                process.destroyForcibly();
                process.waitFor(10, TimeUnit.SECONDS);
            }
        }
    }

    // Chuyển các đường dẫn thư viện thành đường dẫn tuyệt đối
    private static String getAbsoluteClasspath() {

        // Ưu tiên classpath do Maven Surefire cung cấp
        String classpath = System.getProperty("surefire.test.class.path");

        // Sử dụng classpath hiện tại nếu không chạy bằng Maven
        if(classpath == null || classpath.isBlank()) {
            classpath = System.getProperty("java.class.path");
        }
        String[] entries = classpath.split(Pattern.quote(File.pathSeparator), -1);

        // Chuyển từng đường dẫn thành đường dẫn tuyệt đối
        for(int i = 0; i < entries.length; i++) {
            entries[i] = Path.of(entries[i]).toAbsolutePath().normalize().toString();
        }

        return String.join(File.pathSeparator, entries);
    }


    // Điểm bắt đầu của tiến trình Java kiểm thử riêng
    public static void main(String[] args) throws Exception {
        if (args.length != 2 || !Path.of("").toRealPath().equals(Path.of(args[0]).toRealPath())) {
            throw new IllegalStateException("Invalid integration test working directory");
        }
        String preferencesNode = System.getProperty("auction.item.approval.preferences.node");
        if (preferencesNode == null || !preferencesNode.startsWith("/com/auctionuet/btl6/tests/")) {
            throw new IllegalStateException("Invalid integration test preferences node");
        }
        String mode = args[1];
        ItemSocketIntegrationTest test = new ItemSocketIntegrationTest();
        try {
            test.setUp();
            switch (mode) {
                case "WORKFLOW":
                    test.testItemSocketWorkflow();
                    test.verifyAndUpdateApprovalSettings(true, false);
                    break;

                case "VERIFY_DISABLED":
                    test.verifyAndUpdateApprovalSettings(false, true);
                    break;

                case "VERIFY_ENABLED":
                    test.verifyAndUpdateApprovalSettings(true, null);
                    break;

                default:
                    throw new IllegalArgumentException("Invalid test mode: " + mode);
            }
            System.out.println(
                    "Item Socket Integration Test passed: " + mode
            );
        }
        finally {
            test.tearDown();
        }
    }

    // Khởi tạo dữ liệu và Server trước khi chạy test
    void setUp() throws Exception {
        UserRepositoryImpl users = new UserRepositoryImpl();
        AuthServiceImpl auth = new AuthServiceImpl(users, new SessionServiceImpl(users));

        // Sinh tên tài khoản riêng để tránh trùng dữ liệu
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        sellerUsername = "p2-seller-" + suffix;
        adminUsername = "p2-admin-" + suffix;

        // Tạo tài khoản người bán
        auth.register(sellerUsername, PASSWORD, "Seller Test", sellerUsername + "@example.com", Role.SELLER);
        // Tạo tài khoản Admin
        auth.register(adminUsername, PASSWORD, "Admin Test", adminUsername + "@example.com", Role.ADMIN);

        productRepository = new ProductRepositoryImpl();
        // Cổng 0 để hệ điều hành tự chọn cổng khả dụng
        server = AuctionServer.open(0);
        server.start();
    }

    // Dừng Server sau khi kiểm thử kết thúc
    void tearDown() {
        if (server != null) {
            server.stop();
        }
    }

    // Kiểm thử toàn bộ luồng quản lý và xét duyệt vật phẩm
    void testItemSocketWorkflow() throws Exception {
        // Tạo hai kết nối Socket riêng cho Seller và Admin
        try (
                TestClient seller = new TestClient(server.getPort());
                TestClient admin = new TestClient(server.getPort())
        ) {
            String sellerToken = login(seller, sellerUsername);
            String adminToken = login(admin, adminUsername);

            /// TEST 1: Bật chế độ xét duyệt vật phẩm
            JsonObject enabled = sendOk(
                    admin,
                    ActionType.UPDATE_ITEM_APPROVAL_SETTINGS,
                    Map.of("enabled", true),
                    adminToken
            ).getAsJsonObject("data");
            assertTrue(enabled.get("enabled").getAsBoolean());

            /// TEST 2: Kiểm tra cài đặt xét duyệt
            JsonObject settings = sendOk(
                    admin,
                    ActionType.GET_ITEM_APPROVAL_SETTINGS,
                    null,
                    adminToken
            ).getAsJsonObject("data");
            assertTrue(settings.get("enabled").getAsBoolean());

            /// TEST 3: Tạo vật phẩm Electronics
            JsonObject electronics = createItem(
                    seller,
                    sellerToken,
                    "ELECTRONICS",
                    "Laptop Test",
                    Map.of(
                            "brand", "Dell",
                            "warrantyMonths", "12"
                    )
            );

            String electronicsId = electronics.get("id").getAsString();

            assertEquals("ELECTRONICS", electronics.get("type").getAsString());
            assertEquals("PENDING", electronics.get("approvalStatus").getAsString());
            assertEquals("Dell", electronics.getAsJsonObject("extraFields").get("brand").getAsString());
            assertEquals(12, electronics.getAsJsonObject("extraFields").get("warrantyMonths").getAsInt());

            /// TEST 4: Tạo vật phẩm Art
            JsonObject art = createItem(
                    seller,
                    sellerToken,
                    "ART",
                    "Painting Test",
                    Map.of(
                            "artist", "Test Artist",
                            "yearCreated", "2020",
                            "medium", "Oil painting"
                    )
            );
            String artId = art.get("id").getAsString();
            assertEquals("ART", art.get("type").getAsString());
            assertEquals("PENDING", art.get("approvalStatus").getAsString());
            assertEquals("Oil painting", art.getAsJsonObject("extraFields").get("medium").getAsString());

            /// TEST 5: Tạo vật phẩm Vehicle
            JsonObject vehicle = createItem(
                    seller,
                    sellerToken,
                    "VEHICLE",
                    "Vehicle Test",
                    Map.of(
                            "brand", "Toyota",
                            "manufactureYear", "2021",
                            "odo", "1250.75"
                    )
            );
            String vehicleId = vehicle.get("id").getAsString();

            assertEquals("VEHICLE", vehicle.get("type").getAsString());
            assertEquals("PENDING", vehicle.get("approvalStatus").getAsString());
            assertEquals(1250.75, vehicle.getAsJsonObject("extraFields").get("odo").getAsDouble(), 0.0001);

            /// TEST 6: Kiểm tra Repository đã lưu đủ ba loại vật phẩm
            Product savedElectronics = productRepository.findById(electronicsId).orElseThrow();
            Product savedArt = productRepository.findById(artId).orElseThrow();
            Product savedVehicle = productRepository.findById(vehicleId).orElseThrow();

            assertInstanceOf(Electronics.class, savedElectronics.getItem());
            assertInstanceOf(Art.class, savedArt.getItem());
            assertInstanceOf(Vehicle.class, savedVehicle.getItem());
            assertEquals(sellerUsername, savedElectronics.getSeller().getAccount().getUsername());

            /// TEST 7: Seller lấy danh sách vật phẩm của mình
            JsonArray myItems = sendOk(seller, ActionType.GET_MY_ITEMS, null, sellerToken).getAsJsonArray("data");

            assertEquals(3, myItems.size());

            assertTrue(containsItem(myItems, electronicsId));
            assertTrue(containsItem(myItems, artId));
            assertTrue(containsItem(myItems, vehicleId));

            /// TEST 8: Vật phẩm mới chưa có lịch sử đấu giá
            JsonArray history = sendOk(
                    seller,
                    ActionType.GET_ITEM_AUCTION_HISTORY,
                    Map.of("itemId", electronicsId),
                    sellerToken
            ).getAsJsonArray("data");

            assertEquals(0, history.size());

            /// TEST 9: Admin lấy danh sách vật phẩm chờ duyệt
            JsonArray pendingItems = sendOk(
                    admin,
                    ActionType.GET_ITEMS_FOR_APPROVAL,
                    null,
                    adminToken
            ).getAsJsonArray("data");

            assertTrue(containsItem(pendingItems, electronicsId));
            assertTrue(containsItem(pendingItems, artId));
            assertTrue(containsItem(pendingItems, vehicleId));

            /// TEST 10: Admin duyệt Electronics
            JsonObject approved = sendOk(
                    admin,
                    ActionType.UPDATE_ITEM_APPROVAL_STATUS,
                    Map.of(
                            "itemId", electronicsId,
                            "status", "APPROVED"
                    ),
                    adminToken
            ).getAsJsonObject("data");

            assertEquals("APPROVED", approved.get("approvalStatus").getAsString());

            // Kiểm tra trạng thái thực tế trong Repository
            Product approvedProduct = productRepository.findById(electronicsId).orElseThrow();

            assertEquals(ProductStatus.ACTIVE, approvedProduct.getStatus());
            assertEquals(ItemApprovalStatus.APPROVED, approvedProduct.getApprovalStatus());

            /// TEST 11: Admin từ chối Art
            JsonObject rejected = sendOk(
                    admin,
                    ActionType.UPDATE_ITEM_APPROVAL_STATUS,
                    Map.of(
                            "itemId", artId,
                            "status", "REJECTED"
                    ),
                    adminToken
            ).getAsJsonObject("data");

            assertEquals("REJECTED", rejected.get("approvalStatus").getAsString());

            Product rejectedProduct = productRepository.findById(artId).orElseThrow();

            assertEquals(ProductStatus.CANCELLED, rejectedProduct.getStatus());
            assertEquals(ItemApprovalStatus.REJECTED, rejectedProduct.getApprovalStatus());

            /// TEST 12: Danh sách chờ duyệt phải được cập nhật
            JsonArray remainingPending = sendOk(
                    admin,
                    ActionType.GET_ITEMS_FOR_APPROVAL,
                    null,
                    adminToken
            ).getAsJsonArray("data");

            assertFalse(containsItem(remainingPending, electronicsId));
            assertFalse(containsItem(remainingPending, artId));
            assertTrue(containsItem(remainingPending, vehicleId));

            /// TEST 13: Seller xóa Vehicle đang chờ duyệt
            sendOk(
                    seller,
                    ActionType.DELETE_ITEM,
                    Map.of("itemId", vehicleId),
                    sellerToken
            );

            // Kiểm tra vật phẩm đã bị xóa khỏi Repository
            assertTrue(productRepository.findById(vehicleId).isEmpty());

            JsonArray updatedItems = sendOk(
                    seller,
                    ActionType.GET_MY_ITEMS,
                    null,
                    sellerToken
            ).getAsJsonArray("data");

            assertEquals(2, updatedItems.size());
            assertFalse(containsItem(updatedItems, vehicleId));

            /// TEST 14: Admin tắt chế độ xét duyệt
            JsonObject disabled = sendOk(
                    admin,
                    ActionType.UPDATE_ITEM_APPROVAL_SETTINGS,
                    Map.of("enabled", false),
                    adminToken
            ).getAsJsonObject("data");

            assertFalse(disabled.get("enabled").getAsBoolean());

            JsonObject disabledSettings = sendOk(
                    admin,
                    ActionType.GET_ITEM_APPROVAL_SETTINGS,
                    null,
                    adminToken
            ).getAsJsonObject("data");

            assertFalse(disabledSettings.get("enabled").getAsBoolean());

            /// TEST 15: Vật phẩm mới được duyệt tự động
            JsonObject autoApproved = createItem(
                    seller,
                    sellerToken,
                    "ELECTRONICS",
                    "Auto Approved Laptop",
                    Map.of(
                            "brand", "HP",
                            "warrantyMonths", "6"
                    )
            );

            assertEquals("APPROVED", autoApproved.get("approvalStatus").getAsString());

            String autoApprovedId = autoApproved.get("id").getAsString();
            Product autoApprovedProduct = productRepository.findById(autoApprovedId).orElseThrow();
            assertEquals(ProductStatus.ACTIVE, autoApprovedProduct.getStatus());
            assertEquals(ItemApprovalStatus.APPROVED, autoApprovedProduct.getApprovalStatus());

            /// TEST 16: Seller không được thay đổi cài đặt Admin
            JsonObject forbidden = seller.send(
                    ActionType.UPDATE_ITEM_APPROVAL_SETTINGS,
                    Map.of("enabled", true),
                    sellerToken
            );
            assertEquals("UNAUTHORIZED", forbidden.get("status").getAsString());
            assertEquals("Admin permission required", forbidden.get("message").getAsString());

            /// TEST 17: Không có token thì không được xem vật phẩm.
            JsonObject invalidToken = seller.send(ActionType.GET_MY_ITEMS, null, null);

            assertEquals("UNAUTHORIZED", invalidToken.get("status").getAsString());
            assertEquals("Invalid token", invalidToken.get("message").getAsString());

            /// TEST 18: Admin bật lại chế độ xét duyệt
            JsonObject restored = sendOk(
                    admin,
                    ActionType.UPDATE_ITEM_APPROVAL_SETTINGS,
                    Map.of("enabled", true),
                    adminToken
            ).getAsJsonObject("data");

            assertTrue(restored.get("enabled").getAsBoolean());

            /// TEST 19: Dữ liệu vật phẩm không hợp lệ vẫn phải trả ERROR
            JsonObject invalidItem = seller.send(
                    ActionType.CREATE_ITEM,
                    Map.of(
                            "type", "ELECTRONICS",
                            "name", "Invalid Laptop",
                            "description", "Invalid starting price",
                            "startingPrice", -1000000.0,
                            "condition", "GOOD",
                            "imageUrl", "",
                            "extraFields", Map.of(
                                    "brand", "Dell",
                                    "warrantyMonths", "12"
                            )
                    ),
                    sellerToken
            );
            assertEquals("ERROR", invalidItem.get("status").getAsString());


            /// TEST 20: Kiểm tra lịch sử đấu giá khi vật phẩm đã có phiên đấu giá

            // Xác định thời gian bắt đầu và kết thúc phiên đấu giá
            LocalDateTime startTime = LocalDateTime.now().plusMinutes(10).withNano(0);
            LocalDateTime endTime = startTime.plusHours(1);

            // Seller tạo phiên đấu giá cho Electronics đã được Admin duyệt
            JsonObject createdAuction = sendOk(
                    seller,
                    ActionType.CREATE_AUCTION,
                    Map.of(
                            "itemId", electronicsId,
                            "title", "Laptop Auction Test",
                            "description", "Integration test auction",
                            "startTime", startTime.format(
                                    DateTimeFormatter.ISO_LOCAL_DATE_TIME
                            ),
                            "endTime", endTime.format(
                                    DateTimeFormatter.ISO_LOCAL_DATE_TIME
                            ),
                            "antiSnipingWindowSeconds", 30,
                            "antiSnipingExtensionSeconds", 30
                    ),
                    sellerToken
            ).getAsJsonObject("data");

            // Lấy ID của phiên đấu giá vừa tạo
            String auctionId = createdAuction.get("id").getAsString();
            assertFalse(auctionId.isBlank());

            // Kiểm tra vật phẩm trong Response tạo phiên đấu giá
            JsonObject auctionItem = createdAuction.getAsJsonObject("item");

            assertNotNull(auctionItem);
            assertEquals(electronicsId, auctionItem.get("id").getAsString());

            // Seller lấy lịch sử đấu giá của vật phẩm
            JsonArray auctionHistory = sendOk(
                    seller,
                    ActionType.GET_ITEM_AUCTION_HISTORY,
                    Map.of("itemId", electronicsId),
                    sellerToken
            ).getAsJsonArray("data");

            // Lịch sử phải chứa đúng một phiên đấu giá
            assertEquals(1, auctionHistory.size());

            JsonObject historyAuction = auctionHistory.get(0).getAsJsonObject();

            // Kiểm tra thông tin phiên đấu giá
            assertEquals(auctionId, historyAuction.get("id").getAsString());
            assertEquals("Laptop Auction Test", historyAuction.get("title").getAsString());

            // Lấy thông tin vật phẩm bên trong phiên đấu giá
            JsonObject historyItem = historyAuction.getAsJsonObject("item");

            assertNotNull(historyItem);

            // Kiểm tra thông tin cơ bản của vật phẩm
            assertEquals(electronicsId, historyItem.get("id").getAsString());
            assertEquals("Laptop Test", historyItem.get("name").getAsString());
            assertEquals("ELECTRONICS", historyItem.get("type").getAsString());
            assertEquals("Integration test item", historyItem.get("description").getAsString());
            assertEquals(1000000.0, historyItem.get("startingPrice").getAsDouble(), 0.0001);

            // Kiểm tra các thuộc tính mà Mapper cũ còn thiếu
            assertEquals("GOOD", historyItem.get("condition").getAsString());
            assertEquals("https://example.com/item-test.png", historyItem.get("imageUrl").getAsString());
            assertEquals("APPROVED", historyItem.get("approvalStatus").getAsString());

            // Thời điểm tạo vật phẩm phải tồn tại và không bị thay đổi
            assertNotNull(historyItem.get("createdAt"));
            assertFalse(historyItem.get("createdAt").isJsonNull());
            assertFalse(historyItem.get("createdAt").getAsString().isBlank());
            assertEquals(electronics.get("createdAt"), historyItem.get("createdAt"));

            // Kiểm tra thông tin riêng của Electronics
            JsonObject historyExtraFields = historyItem.getAsJsonObject("extraFields");
            assertNotNull(historyExtraFields);
            assertEquals("Dell", historyExtraFields.get("brand").getAsString());
            assertEquals(12, historyExtraFields.get("warrantyMonths").getAsInt());

            // Kiểm tra thông tin người bán của vật phẩm
            JsonObject historySeller = historyItem.getAsJsonObject("seller");
            assertNotNull(historySeller);
            assertEquals(sellerUsername, historySeller.get("username").getAsString());

            // Không được thay đổi ID của chủ sở hữu vật phẩm
            assertEquals(electronics.getAsJsonObject("seller").get("id"), historySeller.get("id"));

            // Kiểm tra hai Response sử dụng cùng dữ liệu vật phẩm
            assertEquals(auctionItem, historyItem);

            // Admin cũng có quyền xem lịch sử đấu giá của vật phẩm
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

    // Kiểm tra và cập nhật cài đặt xét duyệt qua Socket
    private void verifyAndUpdateApprovalSettings(boolean expectedEnabled, Boolean newEnabled) throws Exception {
        try (TestClient admin = new TestClient(server.getPort())) {
            String adminToken = login(admin, adminUsername);

            // Lấy cài đặt xét duyệt hiện tại
            JsonObject settings = sendOk(
                    admin,
                    ActionType.GET_ITEM_APPROVAL_SETTINGS,
                    null,
                    adminToken
            ).getAsJsonObject("data");

            // Kiểm tra cài đặt có đúng với giá trị mong đợi không
            assertEquals(expectedEnabled, settings.get("enabled").getAsBoolean());

            // Chỉ cập nhật nếu có giá trị mới
            if (newEnabled != null) {
                JsonObject updatedSettings = sendOk(
                        admin,
                        ActionType.UPDATE_ITEM_APPROVAL_SETTINGS,
                        Map.of("enabled", newEnabled),
                        adminToken
                ).getAsJsonObject("data");

                assertEquals(newEnabled.booleanValue(), updatedSettings.get("enabled").getAsBoolean());
            }
        }
    }


    // Đăng nhập và lấy token từ Response
    private String login(TestClient client, String username) throws Exception {
        JsonObject response = sendOk(
                client,
                ActionType.LOGIN,
                Map.of("username", username, "password", PASSWORD), null);
        String token = response.getAsJsonObject("data").get("token").getAsString();
        assertFalse(token.isBlank());

        return token;
    }

    // Tạo Request đăng vật phẩm mới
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

    // Kiểm tra danh sách JSON có chứa vật phẩm theo ID không
    private boolean containsItem(JsonArray items, String itemId) {
        for (JsonElement element : items) {
            JsonObject item = element.getAsJsonObject();
            if (itemId.equals(item.get("id").getAsString())) {
                return true;
            }
        }

        return false;
    }

    // Gửi Request và kiểm tra Response thành công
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

    // Lớp hỗ trợ đóng vai Client gửi Request qua Socket
    private static class TestClient implements AutoCloseable {
        private final Socket socket;
        private final PrintWriter out;
        private final BufferedReader in;

        public TestClient(int port) throws Exception {
            socket = new Socket("127.0.0.1", port);
            // Không chờ Response vô thời hạn
            socket.setSoTimeout(5000);
            out = new PrintWriter(
                    new OutputStreamWriter(
                            socket.getOutputStream(),
                            StandardCharsets.UTF_8
                    ),
                    true
            );
            in = new BufferedReader(
                    new InputStreamReader(
                            socket.getInputStream(),
                            StandardCharsets.UTF_8
                    )
            );
        }

        // Chuyển Request thành JSON và gửi tới Server
        public JsonObject send(ActionType action, Map<String, Object> data, String token) throws Exception {
            Request request = new Request(action, data, token);
            out.println(request.toJson());

            // Đọc một dòng Response từ Server
            String line = in.readLine();
            assertNotNull(line, "Server không trả Response");
            assertFalse(line.isBlank());
            JsonObject response = JsonParser.parseString(line).getAsJsonObject();
            assertEquals("RESPONSE", response.get("type").getAsString());

            return response;
        }

        // Đóng kết nối khi kết thúc khối try-with-resources
        @Override
        public void close() throws Exception {
            socket.close();
        }
    }
}
