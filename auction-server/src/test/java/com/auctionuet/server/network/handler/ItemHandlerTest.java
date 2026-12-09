/* VAI TRÒ FILE:
- Kiểm tra tám chức năng xử lý vật phẩm trong ItemHandler
- Kiểm tra xác thực người dùng và quyền thực hiện yêu cầu
- Kiểm tra khả năng đọc DTO từ Request và trả về Response
- Giả lập các Service để không ảnh hưởng đến dữ liệu thật
 */

package com.auctionuet.server.network.handler;

import com.auctionuet.protocol.ActionType;
import com.auctionuet.protocol.Request;
import com.auctionuet.protocol.Response;

import com.auctionuet.protocol.dto.request.item.CreateItemRequestDTO;
import com.auctionuet.protocol.dto.request.item.ItemIdRequestDTO;
import com.auctionuet.protocol.dto.request.admin.UpdateItemApprovalStatusRequestDTO;
import com.auctionuet.protocol.dto.request.admin.UpdateItemApprovalSettingsRequestDTO;

import com.auctionuet.protocol.dto.response.item.ItemDTO;
import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import com.auctionuet.protocol.dto.response.admin.ItemApprovalSettingsDTO;

import com.auctionuet.protocol.enums.ItemType;
import com.auctionuet.protocol.enums.ItemCondition;
import com.auctionuet.protocol.enums.ItemApprovalStatus;

import com.auctionuet.server.model.Account;
import com.auctionuet.server.model.User;
import com.auctionuet.server.model.Role;
import com.auctionuet.server.model.Item;
import com.auctionuet.server.model.Electronics;
import com.auctionuet.server.model.Art;
import com.auctionuet.server.model.Vehicle;
import com.auctionuet.server.model.Category;
import com.auctionuet.server.model.Product;
import com.auctionuet.server.model.ProductStatus;
import com.auctionuet.server.model.Auction;

import com.auctionuet.server.service.SessionService;
import com.auctionuet.server.service.PermissionService;
import com.auctionuet.server.service.CategoryService;
import com.auctionuet.server.service.ProductService;
import com.auctionuet.server.service.AuctionService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class ItemHandlerTest {
    private SessionService sessionService;
    private PermissionService permissionService;
    private CategoryService categoryService;
    private ProductService productService;
    private AuctionService auctionService;

    private ItemHandler handler;

    private User seller;
    private User admin;
    private User bidder;

    private static final String SELLER_TOKEN = "seller-token";
    private static final String ADMIN_TOKEN = "admin-token";
    private static final String BIDDER_TOKEN = "bidder-token";

    // Chuẩn bị Handler và các Service giả trước mỗi bài test
    @BeforeEach
    void setUp() {
        sessionService = mock(SessionService.class);
        permissionService = mock(PermissionService.class);
        categoryService = mock(CategoryService.class);
        productService = mock(ProductService.class);
        auctionService = mock(AuctionService.class);

        handler = new ItemHandler(sessionService, permissionService, categoryService, productService, auctionService);

        seller = createUser("U001", "Seller", Role.SELLER);
        admin = createUser("U002", "Admin", Role.ADMIN);
        bidder = createUser("U003", "Bidder", Role.BIDDER);

        // Giả lập kết quả xác thực người dùng
        when(sessionService.getUserByToken(SELLER_TOKEN)).thenReturn(Optional.of(seller));
        when(sessionService.getUserByToken(ADMIN_TOKEN)).thenReturn(Optional.of(admin));
        when(sessionService.getUserByToken(BIDDER_TOKEN)).thenReturn(Optional.of(bidder));

        // Giả lập quyền hạn của từng người dùng
        when(permissionService.canCreateProduct(seller)).thenReturn(true);
        when(permissionService.canCreateProduct(bidder)).thenReturn(false);
        when(permissionService.isAdmin(admin)).thenReturn(true);
        when(permissionService.isAdmin(seller)).thenReturn(false);
        when(permissionService.isAdmin(bidder)).thenReturn(false);
    }

    // Tạo người dùng mẫu phục vụ kiểm thử
    private User createUser(String id, String name, Role role) {
        Account account = new Account(name.toLowerCase(), "testPasswordHash");
        return new User(id, name, name.toLowerCase() + "@example.com", role, account);
    }

    // Tạo DTO mẫu dùng để đăng vật phẩm
    private CreateItemRequestDTO createItemDTO(ItemType type, Map<String, Object> extraFields) {
        CreateItemRequestDTO dto = new CreateItemRequestDTO();

        dto.setType(type);
        dto.setName("Test Item");
        dto.setDescription("Test Description");
        dto.setStartingPrice(1500000.50);
        dto.setCondition(ItemCondition.GOOD);
        dto.setImageUrl("https://example.com/item.jpg");
        dto.setExtraFields(extraFields);

        return dto;
    }

    // Tạo DTO đồ điện tử hợp lệ
    private CreateItemRequestDTO createElectronicsDTO() {
        return createItemDTO(ItemType.ELECTRONICS, Map.of("brand", "Dell", "warrantyMonths", 12));
    }

    // Tạo Product mẫu để giả lập dữ liệu trả về từ Service
    private Product createProduct(String id) {
        Product product = new Product(
                new Electronics("Laptop Dell", "Laptop văn phòng", "Dell", 12),
                new Category("C001", "Electronics", "Thiết bị điện tử"),
                seller,
                ProductStatus.PENDING,
                new BigDecimal("1500000.50"),
                ItemCondition.GOOD,
                "https://example.com/laptop.jpg"
        );
        product.setId(id);
        product.setCreatedAt(LocalDateTime.of(2026, 5, 20, 10, 30));

        return product;
    }

    // Tạo Request không cần dữ liệu DTO
    private Request createRequest(ActionType action, String token) {
        return new Request(action, null, token);
    }

    // Tạo Request chứa ID vật phẩm
    private Request createItemIdRequest(ActionType action, String itemId, String token) {
        ItemIdRequestDTO dto = new ItemIdRequestDTO();
        dto.setItemId(itemId);
        return Request.fromDto(action, dto, token);
    }

    // Tạo Request cập nhật trạng thái xét duyệt
    private Request createApprovalRequest(String itemId, ItemApprovalStatus status, String token) {
        UpdateItemApprovalStatusRequestDTO dto = new UpdateItemApprovalStatusRequestDTO();
        dto.setItemId(itemId);
        dto.setStatus(status);
        return Request.fromDto(ActionType.UPDATE_ITEM_APPROVAL_STATUS, dto, token);
    }

    // Kiểm tra trạng thái của Response thành công
    private void assertSuccess(Response response) {
        assertNotNull(response);
        assertEquals("RESPONSE", response.getType());
        assertEquals("OK", response.getStatus());
    }

    // Kiểm tra luồng tạo vật phẩm và lấy Product gửi vào Service
    private ItemDTO checkCreateItem(CreateItemRequestDTO dto, String categoryName, Class<? extends Item> expectedItemClass) {
        Category category = new Category("C001", categoryName, "Danh mục thử nghiệm");

        when(categoryService.getCategoryByName(categoryName)).thenReturn(category);

        // Giả lập Service lưu và trả lại Product nhận được
        when(productService.createProduct(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Request request = Request.fromDto(ActionType.CREATE_ITEM, dto, SELLER_TOKEN);
        Response response = handler.createItem(request);
        assertSuccess(response);

        // Lấy Product thực tế được Handler truyền vào Service
        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productService).createProduct(captor.capture());
        Product savedProduct = captor.getValue();

        // Kiểm tra Handler đã tạo đúng lớp vật phẩm
        assertInstanceOf(expectedItemClass, savedProduct.getItem());

        // Người bán phải lấy từ Session đã xác thực
        assertSame(seller, savedProduct.getSeller());
        assertSame(category, savedProduct.getCategory());
        assertEquals(BigDecimal.valueOf(dto.getStartingPrice()), savedProduct.getStartingPrice());
        assertEquals(dto.getCondition(), savedProduct.getCondition());
        assertEquals(dto.getImageUrl(), savedProduct.getImageUrl());

        // Product ban đầu được chuyển đến Service với trạng thái PENDING
        assertEquals(ProductStatus.PENDING, savedProduct.getStatus());

        // Kiểm tra dữ liệu thực tế được trả về Client
        ItemDTO result = response.getDataAs(ItemDTO.class);

        assertNotNull(result);
        assertEquals(savedProduct.getId(), result.getId());
        assertEquals(dto.getName(), result.getName());
        assertEquals(dto.getType(), result.getType());
        assertEquals("U001", result.getSeller().getId());

        verify(categoryService).getCategoryByName(categoryName);

        return result;
    }


    /// ==================== CREATE ITEM ====================

    /// TEST 1: Đăng vật phẩm điện tử thành công
    @Test
    void testCreateElectronics() {
        ItemDTO result = checkCreateItem(createElectronicsDTO(), "Electronics", Electronics.class);

        assertEquals("Dell", result.getExtraFields().get("brand"));

        // Gson có thể biểu diễn số trong Map dưới dạng Double
        Number warranty = (Number) result.getExtraFields().get("warrantyMonths");
        assertEquals(12, warranty.intValue());
    }

    /// TEST 2: Đăng tác phẩm nghệ thuật thành công
    @Test
    void testCreateArt() {
        CreateItemRequestDTO dto = createItemDTO(
                ItemType.ART,
                Map.of(
                        "artist", "Test Artist",
                        "yearCreated", 2020,
                        "medium", "Sơn dầu"
                )
        );

        ItemDTO result = checkCreateItem(dto, "Art", Art.class);

        assertEquals("Test Artist", result.getExtraFields().get("artist"));
        assertEquals("Sơn dầu", result.getExtraFields().get("medium"));
        Number year = (Number) result.getExtraFields().get("yearCreated");
        assertEquals(2020, year.intValue());
    }

    /// TEST 3: Đăng phương tiện giao thông thành công
    @Test
    void testCreateVehicle() {
        CreateItemRequestDTO dto = createItemDTO(
                ItemType.VEHICLE,
                Map.of(
                        "brand", "Honda",
                        "manufactureYear", 2022,
                        "odo", 1250.75
                )
        );

        ItemDTO result = checkCreateItem(dto, "Vehicle", Vehicle.class);

        assertEquals("Honda", result.getExtraFields().get("brand"));

        Number year = (Number) result.getExtraFields().get("manufactureYear");
        Number odo = (Number) result.getExtraFields().get("odo");

        assertEquals(2022, year.intValue());
        assertEquals(1250.75, odo.doubleValue(), 0.000001);
    }

    /// TEST 4: Từ chối đăng vật phẩm khi token không hợp lệ
    @Test
    void testCreateItemInvalidToken() {
        when(sessionService.getUserByToken("invalid-token")).thenReturn(Optional.empty());

        Request request = Request.fromDto(ActionType.CREATE_ITEM, createElectronicsDTO(), "invalid-token");
        SecurityException exception = assertThrows(SecurityException.class, () -> handler.createItem(request));

        assertEquals("Invalid token", exception.getMessage());
        verifyNoInteractions(productService, categoryService);
    }

    /// TEST 5: Bidder không có quyền đăng vật phẩm
    @Test
    void testCreateItemWithoutPermission() {
        Request request = Request.fromDto(ActionType.CREATE_ITEM, createElectronicsDTO(), BIDDER_TOKEN);

        assertThrows(SecurityException.class, () -> handler.createItem(request));
        verifyNoInteractions(productService, categoryService);
    }

    /// TEST 6: Từ chối Request chứa DTO không hợp lệ
    @Test
    void testCreateItemInvalidDTO() {
        // Tạo Request trực tiếp để mô phỏng dữ liệu sai từ mạng
        Request request = new Request(
                ActionType.CREATE_ITEM,
                Map.of(
                        "type", "ELECTRONICS",
                        "name", "",
                        "startingPrice", 1500000,
                        "condition", "GOOD",
                        "extraFields", Map.of(
                                "brand", "Dell",
                                "warrantyMonths", 12
                        )
                ),
                SELLER_TOKEN
        );

        assertThrows(IllegalArgumentException.class, () -> handler.createItem(request));
        verifyNoInteractions(productService, categoryService);
    }


    /// ==================== GET MY ITEMS ====================

    /// TEST 7: Lấy danh sách vật phẩm của người dùng hiện tại.
    @Test
    void testGetMyItems() {
        Product product1 = createProduct("P001");
        Product product2 = createProduct("P002");

        when(productService.getProductsBySellerId("U001")).thenReturn(List.of(product1, product2));

        Response response = handler.getMyItems(createRequest(ActionType.GET_MY_ITEMS, SELLER_TOKEN));
        assertSuccess(response);

        List<ItemDTO> items = response.getDataListAs(ItemDTO.class);

        assertEquals(2, items.size());
        assertEquals("P001", items.get(0).getId());
        assertEquals("P002", items.get(1).getId());

        verify(productService).getProductsBySellerId("U001");
    }

    /// TEST 8: Người dùng chưa có vật phẩm nào.
    @Test
    void testGetMyItemsEmpty() {
        when(productService.getProductsBySellerId("U001")).thenReturn(List.of());

        Response response = handler.getMyItems(createRequest(ActionType.GET_MY_ITEMS, SELLER_TOKEN));

        assertSuccess(response);
        assertTrue(response.getDataListAs(ItemDTO.class).isEmpty());
    }

    /// TEST 9: Không cho lấy vật phẩm khi chưa xác thực
    @Test
    void testGetMyItemsWithoutToken() {
        Request request = createRequest(ActionType.GET_MY_ITEMS, null);
        assertThrows(SecurityException.class, () -> handler.getMyItems(request));
        verifyNoInteractions(productService);
    }


    /// ==================== DELETE ITEM ====================

    /// TEST 10: Người bán gửi yêu cầu xóa vật phẩm
    @Test
    void testDeleteItem() {
        Request request = createItemIdRequest(ActionType.DELETE_ITEM, "P001", SELLER_TOKEN);
        Response response = handler.deleteItem(request);
        assertSuccess(response);

        // Handler phải truyền cả ID vật phẩm và ID người dùng
        verify(productService).deleteProduct("P001", "U001");

        // Không được sử dụng phương thức xóa dành cho Admin
        verify(productService, never()).deleteProduct(anyString());
    }

    /// TEST 11: Service từ chối xóa vật phẩm của người khác
    @Test
    void testDeleteItemNotOwner() {
        doThrow(new SecurityException(
                "You are not the owner of this product"
        )).when(productService).deleteProduct("P001", "U001");

        Request request = createItemIdRequest(ActionType.DELETE_ITEM, "P001", SELLER_TOKEN);

        assertThrows(SecurityException.class, () -> handler.deleteItem(request));
        verify(productService).deleteProduct("P001", "U001");
    }

    /// TEST 12: Từ chối yêu cầu xóa có ID không hợp lệ
    @Test
    void testDeleteItemInvalidId() {
        Request request = new Request(ActionType.DELETE_ITEM, Map.of("itemId", "   "), SELLER_TOKEN);
        assertThrows(IllegalArgumentException.class, () -> handler.deleteItem(request));
        verifyNoInteractions(productService);
    }


    /// ==================== AUCTION HISTORY ====================

    // Tạo phiên đấu giá mẫu liên kết với một Product
    private Auction createAuction(String id, String productId) {
        Auction auction = new Auction();
        auction.setId(id);
        auction.setProductId(productId);
        return auction;
    }

    // Tạo hàm Mapper mẫu để kiểm tra lịch sử đấu giá
    private BiFunction<Auction, User, AuctionDTO> createAuctionMapper() {
        return (auction, viewer) -> {AuctionDTO dto = new AuctionDTO();dto.setId(auction.getId());
            return dto;
        };
    }

    /// TEST 13: Chỉ lấy phiên đấu giá thuộc vật phẩm cần tìm
    @Test
    void testGetItemAuctionHistory() {
        Product product = createProduct("P001");

        Auction auction1 = createAuction("A001", "P001");
        Auction auction2 = createAuction("A002", "P002");
        Auction auction3 = createAuction("A003", "P001");

        when(productService.getProductById("P001")).thenReturn(product);
        when(auctionService.listAll()).thenReturn(List.of(auction1, auction2, auction3));

        Request request = createItemIdRequest(ActionType.GET_ITEM_AUCTION_HISTORY, "P001", SELLER_TOKEN);

        Response response = handler.getItemAuctionHistory(
                request,
                (auction, viewer) -> {
                    // Mapper phải nhận đúng người dùng đã xác thực.
                    assertSame(seller, viewer);

                    AuctionDTO dto = new AuctionDTO();
                    dto.setId(auction.getId());
                    return dto;
                }
        );

        assertSuccess(response);

        List<AuctionDTO> history = response.getDataListAs(AuctionDTO.class);

        assertEquals(2, history.size());
        assertEquals("A001", history.get(0).getId());
        assertEquals("A003", history.get(1).getId());
    }

    /// TEST 14: Vật phẩm chưa có phiên đấu giá
    @Test
    void testGetEmptyAuctionHistory() {
        when(productService.getProductById("P001")).thenReturn(createProduct("P001"));
        when(auctionService.listAll()).thenReturn(List.of());

        Request request = createItemIdRequest(ActionType.GET_ITEM_AUCTION_HISTORY, "P001", SELLER_TOKEN);
        Response response = handler.getItemAuctionHistory(request, createAuctionMapper());

        assertSuccess(response);
        assertTrue(response.getDataListAs(AuctionDTO.class).isEmpty());
    }

    /// TEST 15: Người không sở hữu vật phẩm bị từ chối xem lịch sử
    @Test
    void testGetAuctionHistoryNotOwner() {
        when(productService.getProductById("P001")).thenReturn(createProduct("P001"));

        Request request = createItemIdRequest(ActionType.GET_ITEM_AUCTION_HISTORY, "P001", BIDDER_TOKEN);

        assertThrows(SecurityException.class, () -> handler.getItemAuctionHistory(request, createAuctionMapper()));
        verifyNoInteractions(auctionService);
    }

    /// TEST 16: Admin được phép xem lịch sử vật phẩm
    @Test
    void testAdminGetAuctionHistory() {
        when(productService.getProductById("P001")).thenReturn(createProduct("P001"));
        when(auctionService.listAll()).thenReturn(List.of(createAuction("A001", "P001")));

        Request request = createItemIdRequest(ActionType.GET_ITEM_AUCTION_HISTORY, "P001", ADMIN_TOKEN);

        Response response = handler.getItemAuctionHistory(
                request,
                (auction, viewer) -> {
                    assertSame(admin, viewer);

                    AuctionDTO dto = new AuctionDTO();
                    dto.setId(auction.getId());
                    return dto;
                }
        );
        assertSuccess(response);
        List<AuctionDTO> history = response.getDataListAs(AuctionDTO.class);

        assertEquals(1, history.size());
        assertEquals("A001", history.get(0).getId());
    }


    /// ==================== GET ITEMS FOR APPROVAL ====================

    /// TEST 17: Admin lấy danh sách vật phẩm chờ duyệt
    @Test
    void testGetItemsForApproval() {
        Product product = createProduct("P001");

        when(productService.getProductsForApproval()).thenReturn(List.of(product));

        Response response = handler.getItemsForApproval(createRequest(ActionType.GET_ITEMS_FOR_APPROVAL, ADMIN_TOKEN));
        assertSuccess(response);

        List<ItemDTO> items = response.getDataListAs(ItemDTO.class);

        assertEquals(1, items.size());
        assertEquals("P001", items.get(0).getId());
        assertEquals(ItemApprovalStatus.PENDING, items.get(0).getApprovalStatus());
        verify(productService).getProductsForApproval();
    }

    /// TEST 18: Người bán không được lấy danh sách chờ duyệt của Admin
    @Test
    void testGetItemsForApprovalWithoutPermission() {
        Request request = createRequest(ActionType.GET_ITEMS_FOR_APPROVAL,SELLER_TOKEN);
        assertThrows(SecurityException.class, () -> handler.getItemsForApproval(request));
        verifyNoInteractions(productService);
    }


    /// ==================== UPDATE APPROVAL STATUS ====================

    /// TEST 19: Admin duyệt vật phẩm thành công
    @Test
    void testApproveItem() {
        Product product = createProduct("P001");

        product.setStatus(ProductStatus.ACTIVE);
        product.setApprovalStatus(ItemApprovalStatus.APPROVED);

        when(productService.approveProduct("P001")).thenReturn(product);

        Request request = createApprovalRequest("P001", ItemApprovalStatus.APPROVED, ADMIN_TOKEN);
        Response response = handler.updateItemApprovalStatus(request);
        assertSuccess(response);
        ItemDTO result = response.getDataAs(ItemDTO.class);

        assertEquals(ItemApprovalStatus.APPROVED, result.getApprovalStatus());
        verify(productService).approveProduct("P001");
        verify(productService, never()).rejectProduct(anyString());
    }

    /// TEST 20: Admin từ chối vật phẩm thành công
    @Test
    void testRejectItem() {
        Product product = createProduct("P001");

        product.setStatus(ProductStatus.CANCELLED);
        product.setApprovalStatus(ItemApprovalStatus.REJECTED);

        when(productService.rejectProduct("P001")).thenReturn(product);

        Request request = createApprovalRequest("P001", ItemApprovalStatus.REJECTED, ADMIN_TOKEN);
        Response response = handler.updateItemApprovalStatus(request);
        assertSuccess(response);
        ItemDTO result = response.getDataAs(ItemDTO.class);

        assertEquals(ItemApprovalStatus.REJECTED, result.getApprovalStatus());
        verify(productService).rejectProduct("P001");
        verify(productService, never()).approveProduct(anyString());
    }

    /// TEST 21: Người bán không được tự duyệt vật phẩm
    @Test
    void testApproveItemWithoutPermission() {
        Request request = createApprovalRequest("P001", ItemApprovalStatus.APPROVED, SELLER_TOKEN);

        assertThrows(SecurityException.class, () -> handler.updateItemApprovalStatus(request));
        verifyNoInteractions(productService);
    }

    /// TEST 22: Không chấp nhận yêu cầu duyệt có trạng thái PENDING
    @Test
    void testUpdateInvalidApprovalStatus() {
        Request request = new Request(
                ActionType.UPDATE_ITEM_APPROVAL_STATUS,
                Map.of(
                        "itemId", "P001",
                        "status", "PENDING"
                ),
                ADMIN_TOKEN
        );
        assertThrows(IllegalArgumentException.class, () -> handler.updateItemApprovalStatus(request));
        verifyNoInteractions(productService);
    }


    /// ==================== APPROVAL SETTINGS ====================

    /// TEST 23: Admin lấy cài đặt xét duyệt
    @Test
    void testGetItemApprovalSettings() {
        when(productService.isItemApprovalEnabled()).thenReturn(true);

        Request request = createRequest(ActionType.GET_ITEM_APPROVAL_SETTINGS, ADMIN_TOKEN);
        Response response = handler.getItemApprovalSettings(request);
        assertSuccess(response);
        ItemApprovalSettingsDTO result = response.getDataAs(ItemApprovalSettingsDTO.class);

        assertTrue(result.isEnabled());
        verify(productService).isItemApprovalEnabled();
    }

    /// TEST 24: Người bán không có quyền xem cài đặt xét duyệt
    @Test
    void testGetApprovalSettingsWithoutPermission() {
        Request request = createRequest(ActionType.GET_ITEM_APPROVAL_SETTINGS, SELLER_TOKEN);

        assertThrows(SecurityException.class, () -> handler.getItemApprovalSettings(request));
        verifyNoInteractions(productService);
    }

    /// TEST 25: Admin bật và tắt chế độ xét duyệt
    @Test
    void testUpdateItemApprovalSettings() {
        for (boolean enabled : new boolean[]{false, true}) {
            UpdateItemApprovalSettingsRequestDTO dto = new UpdateItemApprovalSettingsRequestDTO();
            dto.setEnabled(enabled);

            // Giả lập trạng thái Service trả về sau khi cập nhật
            when(productService.isItemApprovalEnabled()).thenReturn(enabled);

            Request request = Request.fromDto(ActionType.UPDATE_ITEM_APPROVAL_SETTINGS, dto, ADMIN_TOKEN);
            Response response = handler.updateItemApprovalSettings(request);
            assertSuccess(response);
            ItemApprovalSettingsDTO result = response.getDataAs(ItemApprovalSettingsDTO.class);

            assertEquals(enabled, result.isEnabled());
        }

        verify(productService).setItemApprovalEnabled(false);
        verify(productService).setItemApprovalEnabled(true);
        verify(productService, times(2)).isItemApprovalEnabled();
    }

    /// TEST 26: Người bán không được thay đổi cài đặt xét duyệt
    @Test
    void testUpdateApprovalSettingsWithoutPermission() {
        UpdateItemApprovalSettingsRequestDTO dto = new UpdateItemApprovalSettingsRequestDTO();
        dto.setEnabled(false);

        Request request = Request.fromDto(ActionType.UPDATE_ITEM_APPROVAL_SETTINGS, dto, SELLER_TOKEN);

        assertThrows(SecurityException.class, () -> handler.updateItemApprovalSettings(request));
        verifyNoInteractions(productService);
    }

    /// TEST 27: Từ chối yêu cầu cập nhật thiếu thuộc tính enabled
    @Test
    void testUpdateApprovalSettingsInvalidDTO() {
        Request request = new Request(ActionType.UPDATE_ITEM_APPROVAL_SETTINGS, Map.of(), ADMIN_TOKEN);

        assertThrows(IllegalArgumentException.class, () -> handler.updateItemApprovalSettings(request));
        verifyNoInteractions(productService);
    }


    /// ==================== INVALID REQUEST ====================

    /// TEST 28: Cả tám Handler đều phải từ chối Request bằng null.
    @Test
    void testNullRequests() {
        assertThrows(IllegalArgumentException.class, () -> handler.createItem(null));
        assertThrows(IllegalArgumentException.class, () -> handler.getMyItems(null));
        assertThrows(IllegalArgumentException.class, () -> handler.deleteItem(null));
        assertThrows(IllegalArgumentException.class, () -> handler.getItemAuctionHistory(null, createAuctionMapper()));
        assertThrows(IllegalArgumentException.class, () -> handler.getItemsForApproval(null));
        assertThrows(IllegalArgumentException.class, () -> handler.updateItemApprovalStatus(null));
        assertThrows(IllegalArgumentException.class, () -> handler.getItemApprovalSettings(null));
        assertThrows(IllegalArgumentException.class, () -> handler.updateItemApprovalSettings(null));

        // Không được gọi Service khi Request không hợp lệ
        verifyNoInteractions(
                sessionService,
                permissionService,
                categoryService,
                productService,
                auctionService
        );
    }

    /// TEST 29: Không cho phép tài khoản bị khóa thực hiện yêu cầu
    @Test
    void testLockedAccount() {
        // Giả lập người bán đã bị khóa tài khoản
        seller.getAccount().setActive(false);

        Request request = Request.fromDto(ActionType.CREATE_ITEM, createElectronicsDTO(), SELLER_TOKEN);
        SecurityException exception = assertThrows(SecurityException.class, () -> handler.createItem(request));
        assertEquals("User account is not active", exception.getMessage());

        // Dừng xử lý trước khi kiểm tra quyền và gọi nghiệp vụ
        verifyNoInteractions(permissionService, categoryService, productService, auctionService);
    }

    /// TEST 30: Không cho phép người dùng thiếu thông tin tài khoản
    @Test
    void testUserWithoutAccount() {
        // Giả lập người dùng không có Account
        seller.setAccount(null);

        Request request = createRequest(ActionType.GET_MY_ITEMS, SELLER_TOKEN);
        SecurityException exception = assertThrows(SecurityException.class, () -> handler.getMyItems(request));

        assertEquals("User account is not active", exception.getMessage());
        verifyNoInteractions(permissionService, categoryService, productService, auctionService);
    }
}