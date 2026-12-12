/* VAI TRÒ FILE:
- Kiểm thử xác thực và phân quyền trong AdminProductController
- Đảm bảo chỉ Admin có tài khoản hoạt động mới được xóa và duyệt sản phẩm
- Kiểm tra dữ liệu trả về sau khi duyệt sản phẩm
- Sử dụng Mockito để giả lập Service, không ảnh hưởng dữ liệu thật
 */

package com.auctionuet.server.network.controller;

import com.auctionuet.server.model.Account;
import com.auctionuet.server.model.User;
import com.auctionuet.server.model.Role;
import com.auctionuet.server.model.Product;
import com.auctionuet.server.model.ProductStatus;
import com.auctionuet.server.model.Category;
import com.auctionuet.server.model.Electronics;
import com.auctionuet.server.service.ProductService;
import com.auctionuet.server.service.SessionService;
import com.auctionuet.server.service.PermissionService;
import com.auctionuet.server.service.impl.PermissionServiceImpl;
import com.auctionuet.protocol.dto.response.item.ItemDTO;
import com.auctionuet.protocol.enums.ItemType;
import com.auctionuet.protocol.enums.ItemCondition;
import com.auctionuet.protocol.enums.ItemApprovalStatus;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.Optional;

public class AdminProductControllerTest {
    private ProductService productService;
    private SessionService sessionService;
    private AdminProductController controller;
    private static final String VALID_TOKEN = "valid-token";
    private static final String PRODUCT_ID = "P001";

    // Chuẩn bị lại Controller trước mỗi bài kiểm thử
    @BeforeEach
    void setUp() {
        productService = mock(ProductService.class);
        sessionService = mock(SessionService.class);

        // Sử dụng PermissionService thật để kiểm tra quyền
        PermissionService permissionService = new PermissionServiceImpl();
        controller = new AdminProductController(productService, sessionService, permissionService);
    }

    // Tạo người dùng mẫu với quyền tương ứng
    private User createUser(Role role, boolean active) {
        Account account = new Account("testUser", "testPasswordHash");
        account.setActive(active);
        return new User("U001", "Test User", "user@example.com", role, account);
    }

    // Tạo sản phẩm mẫu đã được duyệt
    private Product createApprovedProduct() {
        Electronics item = new Electronics("Laptop Dell", "Laptop văn phòng", "Dell", 12);
        Category category = new Category("C001", "Electronics", "Thiết bị điện tử");
        User seller = createUser(Role.SELLER, true);

        Product product = new Product(
                item,
                category,
                seller,
                ProductStatus.ACTIVE,
                new BigDecimal("15000000"),
                ItemCondition.GOOD,
                "https://example.com/laptop.jpg"
        );

        product.setId(PRODUCT_ID);
        product.setApprovalStatus(ItemApprovalStatus.APPROVED);

        return product;
    }

    // Giả lập SessionService tìm thấy người dùng theo token
    private void authenticateAs(User user) {
        when(sessionService.getUserByToken(VALID_TOKEN)).thenReturn(Optional.of(user));
    }

    // Kiểm tra cả hai chức năng đều từ chối yêu cầu không hợp lệ
    private void assertAccessDenied(String authHeader, HttpStatus expectedStatus) {
        ResponseStatusException deleteException = assertThrows(
                ResponseStatusException.class,
                () -> controller.deleteProduct(PRODUCT_ID, authHeader)
        );
        assertEquals(expectedStatus, deleteException.getStatusCode());

        ResponseStatusException approveException = assertThrows(
                ResponseStatusException.class,
                () -> controller.approveProduct(PRODUCT_ID, authHeader)
        );

        assertEquals(expectedStatus, approveException.getStatusCode());

        // Không được gọi nghiệp vụ nếu xác thực thất bại
        verifyNoInteractions(productService);
    }

    /// TEST 1: Không có Authorization Header
    @Test
    void testMissingAuthorizationHeader() {
        assertAccessDenied(null, HttpStatus.UNAUTHORIZED);
        assertAccessDenied("", HttpStatus.UNAUTHORIZED);
        assertAccessDenied("   ", HttpStatus.UNAUTHORIZED);

        verifyNoInteractions(sessionService);
    }

    /// TEST 2: Header Bearer không chứa token
    @Test
    void testEmptyBearerToken() {
        assertAccessDenied("Bearer ", HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(sessionService);
    }

    /// TEST 3: Token không hợp lệ
    @Test
    void testInvalidToken() {
        when(sessionService.getUserByToken("invalid-token")).thenReturn(Optional.empty());
        assertAccessDenied("Bearer invalid-token", HttpStatus.UNAUTHORIZED);
    }

    /// TEST 4: Tài khoản Admin bị khóa
    @Test
    void testInactiveAdmin() {
        User admin = createUser(Role.ADMIN, false);
        authenticateAs(admin);
        assertAccessDenied("Bearer " + VALID_TOKEN, HttpStatus.FORBIDDEN);
    }

    /// TEST 5: User không có Account
    @Test
    void testUserWithoutAccount() {
        User admin = createUser(Role.ADMIN, true);
        admin.setAccount(null);
        authenticateAs(admin);
        assertAccessDenied("Bearer " + VALID_TOKEN, HttpStatus.FORBIDDEN);
    }

    /// TEST 6: Seller không được sử dụng chức năng Admin
    @Test
    void testSellerAccessDenied() {
        User seller = createUser(Role.SELLER, true);
        authenticateAs(seller);
        assertAccessDenied("Bearer " + VALID_TOKEN, HttpStatus.FORBIDDEN);
    }

    /// TEST 7: Bidder không được sử dụng chức năng Admin
    @Test
    void testBidderAccessDenied() {
        User bidder = createUser(Role.BIDDER, true);
        authenticateAs(bidder);
        assertAccessDenied("Bearer " + VALID_TOKEN, HttpStatus.FORBIDDEN);
    }

    /// TEST 8: Admin được phép yêu cầu xóa sản phẩm
    @Test
    void testAdminDeleteProduct() {
        User admin = createUser(Role.ADMIN, true);
        authenticateAs(admin);
        // Kiểm tra trường hợp truyền token trực tiếp
        assertDoesNotThrow(() -> controller.deleteProduct(PRODUCT_ID, VALID_TOKEN));
        verify(productService).deleteProduct(PRODUCT_ID);
    }

    /// TEST 9: Admin duyệt sản phẩm và nhận ItemDTO
    @Test
    void testAdminApproveProduct() {
        User admin = createUser(Role.ADMIN, true);
        authenticateAs(admin);
        Product product = createApprovedProduct();
        when(productService.approveProduct(PRODUCT_ID)).thenReturn(product);
        ItemDTO result = controller.approveProduct(PRODUCT_ID, "Bearer " + VALID_TOKEN);
        assertNotNull(result);
        assertEquals(PRODUCT_ID, result.getId());
        assertEquals("Laptop Dell", result.getName());
        assertEquals(ItemType.ELECTRONICS, result.getType());
        assertEquals(ItemCondition.GOOD, result.getCondition());
        assertEquals(ItemApprovalStatus.APPROVED, result.getApprovalStatus());
        assertEquals("Dell", result.getExtraFields().get("brand"));
        assertEquals(12, result.getExtraFields().get("warrantyMonths"));

        // Kiểm tra thông tin người bán được chuyển thành DTO
        assertNotNull(result.getSeller());
        assertEquals(product.getSeller().getId(), result.getSeller().getId());

        // Không gửi email cá nhân của người bán
        assertNull(result.getSeller().getEmail());
        verify(productService).approveProduct(PRODUCT_ID);
    }

    /// TEST 10: Service từ chối xóa sản phẩm đã có phiên đấu giá
    @Test
    void testDeleteProductWithAuction() {
        User admin = createUser(Role.ADMIN, true);
        authenticateAs(admin);

        // Giả lập Service phát hiện sản phẩm đã có phiên đấu giá
        doThrow(new IllegalStateException("Product already has an auction")).when(productService).deleteProduct(PRODUCT_ID);
        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> controller.deleteProduct(
                        PRODUCT_ID,
                        "Bearer " + VALID_TOKEN
                )
        );

        assertEquals("Product already has an auction", exception.getMessage());
        verify(productService).deleteProduct(PRODUCT_ID);
    }
}
