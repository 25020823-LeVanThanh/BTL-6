/* VAI TRÒ FILE:
- Kiểm tra khả năng chuyển đổi Product thành ItemDTO.
- Kiểm tra thông tin chung và thông tin riêng của từng loại vật phẩm.
- Kiểm tra trạng thái xét duyệt được chuyển chính xác sang DTO.
- Đảm bảo không gửi những thông tin nội bộ của người bán.
- Kiểm tra khả năng phát hiện dữ liệu không hợp lệ.
 */

package com.auctionuet.server.mapper;

import com.auctionuet.protocol.dto.response.item.ItemDTO;
import com.auctionuet.protocol.dto.response.user.UserDTO;
import com.auctionuet.protocol.enums.ItemApprovalStatus;
import com.auctionuet.protocol.enums.ItemCondition;
import com.auctionuet.protocol.enums.ItemType;
import com.auctionuet.protocol.enums.UserRole;

import com.auctionuet.server.model.Account;
import com.auctionuet.server.model.Art;
import com.auctionuet.server.model.Category;
import com.auctionuet.server.model.Electronics;
import com.auctionuet.server.model.Item;
import com.auctionuet.server.model.Product;
import com.auctionuet.server.model.ProductStatus;
import com.auctionuet.server.model.Role;
import com.auctionuet.server.model.User;
import com.auctionuet.server.model.Vehicle;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class ItemMapperTest {
    // Tạo người bán mẫu để sử dụng trong các bài kiểm thử
    private User createSeller() {
        Account account = new Account("testSeller", "testPasswordHash");
        return new User("U001", "Test Seller", "seller@example.com", Role.SELLER, account);
    }

    // Tạo sản phẩm mẫu chứa vật phẩm cần kiểm thử
    private Product createProduct(Item item) {
        Category category = new Category(
                "C001",
                item.getItemType(),
                "Danh mục thử nghiệm"
        );

        Product product = new Product(
                item,
                category,
                createSeller(),
                ProductStatus.PENDING,
                new BigDecimal("1500000.50"),
                ItemCondition.GOOD,
                "https://example.com/item.jpg"
        );

        // Gán giá trị cố định để dễ kiểm tra
        product.setId("P001");
        product.setCreatedAt(LocalDateTime.of(2026, 5, 20, 10, 30));

        return product;
    }

    // Tạo sản phẩm điện tử mẫu để sử dụng lại
    private Product createElectronicsProduct() {
        return createProduct(
                new Electronics(
                        "Laptop Dell",
                        "Laptop văn phòng",
                        "Dell",
                        12
                )
        );
    }

    // Kiểm tra các thông tin chung được chuyển từ Product sang DTO.
    private void assertCommonInformation(Product product, ItemDTO dto) {
        assertNotNull(dto);
        assertEquals(product.getId(), dto.getId());
        assertEquals(product.getItem().getName(), dto.getName());
        assertEquals(product.getItem().getDescription(), dto.getDescription());
        assertEquals(product.getStartingPrice().doubleValue(), dto.getStartingPrice(), 0.000001);
        assertEquals(product.getCondition(), dto.getCondition());
        assertEquals(product.getImageUrl(), dto.getImageUrl());
        assertEquals(product.getCreatedAt(), dto.getCreatedAt());
        assertEquals(product.getApprovalStatus(), dto.getApprovalStatus());
    }


    /// ==================== ELECTRONICS ====================

    /// TEST 1: Kiểm tra chuyển đổi sản phẩm điện tử
    @Test
    void testMapElectronics() {
        Product product = createElectronicsProduct();
        ItemDTO dto = ItemMapper.toDto(product);

        // Kiểm tra các thông tin chung
        assertCommonInformation(product, dto);

        // Kiểm tra loại vật phẩm
        assertEquals(ItemType.ELECTRONICS, dto.getType());

        // Kiểm tra các thuộc tính riêng của Electronics
        Map<String, Object> expectedExtraFields = Map.of("brand", "Dell", "warrantyMonths", 12);
        assertEquals(expectedExtraFields, dto.getExtraFields());
    }


    /// ==================== ART ====================

    /// TEST 2: Kiểm tra chuyển đổi tác phẩm nghệ thuật
    @Test
    void testMapArt() {
        Art art = new Art(
                "Tranh phong cảnh",
                "Tranh dùng để trang trí",
                "Test Artist",
                2020,
                "Sơn dầu"
        );
        Product product = createProduct(art);
        ItemDTO dto = ItemMapper.toDto(product);
        assertCommonInformation(product, dto);

        // Kiểm tra loại vật phẩm
        assertEquals(ItemType.ART, dto.getType());

        // Kiểm tra các thuộc tính riêng của Art
        Map<String, Object> expectedExtraFields = Map.of(
                "artist", "Test Artist",
                "yearCreated", 2020,
                "medium", "Sơn dầu"
        );

        assertEquals(expectedExtraFields, dto.getExtraFields());
    }


    /// ==================== VEHICLE ====================

    /// TEST 3: Kiểm tra chuyển đổi phương tiện giao thông
    @Test
    void testMapVehicle() {
        Vehicle vehicle = new Vehicle(
                "Xe Honda",
                "Xe máy đã qua sử dụng",
                "Honda",
                2022,
                1250.75
        );
        Product product = createProduct(vehicle);
        ItemDTO dto = ItemMapper.toDto(product);
        assertCommonInformation(product, dto);

        // Kiểm tra loại vật phẩm
        assertEquals(ItemType.VEHICLE, dto.getType());

        // Kiểm tra các thuộc tính riêng của Vehicle
        Map<String, Object> expectedExtraFields = Map.of(
                "brand", "Honda",
                "manufactureYear", 2022,
                "odo", 1250.75
        );

        assertEquals(expectedExtraFields, dto.getExtraFields());
    }


    /// ==================== APPROVAL STATUS ====================

    /// TEST 4: Kiểm tra chuyển đổi tất cả trạng thái xét duyệt
    @Test
    void testMapApprovalStatus() {
        Product product = createElectronicsProduct();

        // Kiểm tra sản phẩm đang chờ duyệt
        product.setStatus(ProductStatus.PENDING);
        product.setApprovalStatus(ItemApprovalStatus.PENDING);

        ItemDTO pendingDTO = ItemMapper.toDto(product);

        assertEquals(ItemApprovalStatus.PENDING, pendingDTO.getApprovalStatus());

        // Kiểm tra sản phẩm đã được duyệt
        product.setStatus(ProductStatus.ACTIVE);
        product.setApprovalStatus(ItemApprovalStatus.APPROVED);

        ItemDTO approvedDTO = ItemMapper.toDto(product);

        assertEquals(ItemApprovalStatus.APPROVED, approvedDTO.getApprovalStatus());

        // Kiểm tra sản phẩm bị từ chối
        product.setStatus(ProductStatus.CANCELLED);
        product.setApprovalStatus(ItemApprovalStatus.REJECTED);

        ItemDTO rejectedDTO = ItemMapper.toDto(product);

        assertEquals(ItemApprovalStatus.REJECTED, rejectedDTO.getApprovalStatus());

        // Sản phẩm đã bán vẫn có trạng thái xét duyệt APPROVED
        product.setStatus(ProductStatus.SOLD);
        product.setApprovalStatus(ItemApprovalStatus.APPROVED);

        ItemDTO soldDTO = ItemMapper.toDto(product);

        assertEquals(ItemApprovalStatus.APPROVED, soldDTO.getApprovalStatus());

        // Đảm bảo các DTO đã tạo trước đó không bị thay đổi
        assertEquals(ItemApprovalStatus.PENDING, pendingDTO.getApprovalStatus());

        assertEquals(ItemApprovalStatus.REJECTED, rejectedDTO.getApprovalStatus());
    }


    /// ==================== OPTIONAL INFORMATION ====================

    /// TEST 5: Vật phẩm không có hình ảnh vẫn được chuyển đổi
    @Test
    void testMapProductWithoutImage() {
        Product product = createElectronicsProduct();

        // Hình ảnh không phải thuộc tính bắt buộc
        product.setImageUrl(null);
        ItemDTO dto = ItemMapper.toDto(product);
        assertCommonInformation(product, dto);
        assertNull(dto.getImageUrl());
    }


    /// ==================== SELLER INFORMATION ====================

    /// TEST 6: Kiểm tra thông tin người bán và dữ liệu nội bộ
    @Test
    void testMapSellerInformation() {
        Product product = createElectronicsProduct();
        ItemDTO dto = ItemMapper.toDto(product);
        UserDTO sellerDTO = dto.getSeller();
        assertNotNull(sellerDTO);

        // Kiểm tra các thông tin cần thiết của người bán
        assertEquals("U001", sellerDTO.getId());
        assertEquals("testSeller", sellerDTO.getUsername());
        assertEquals("Test Seller", sellerDTO.getFullName());

        // Kiểm tra chuyển đổi Role của Server sang UserRole
        assertEquals(UserRole.SELLER, sellerDTO.getRole());

        // Không gửi email cá nhân của người bán
        assertNotNull(product.getSeller().getEmail());
        assertNull(sellerDTO.getEmail());

        // Chuyển Seller DTO thành JSON để kiểm tra dữ liệu nội bộ
        ObjectMapper mapper = new ObjectMapper();

        JsonNode sellerJson = mapper.valueToTree(sellerDTO);

        // DTO không được chứa thông tin tài khoản và ví
        assertFalse(sellerJson.has("account"));
        assertFalse(sellerJson.has("password"));
        assertFalse(sellerJson.has("passwordHash"));
        assertFalse(sellerJson.has("wallet"));
        assertFalse(sellerJson.has("balance"));

        // Đảm bảo không có giá trị email hoặc mật khẩu giả trong JSON
        assertFalse(sellerJson.toString().contains("seller@example.com"));

        assertFalse(sellerJson.toString().contains("testPasswordHash"));
    }


    /// ==================== INVALID PRODUCT ====================

    /// TEST 7: Không cho phép chuyển đổi Product bằng null
    @Test
    void testMapNullProduct() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> ItemMapper.toDto(null));
        assertEquals("Invalid product", exception.getMessage());
    }

    /// TEST 8: Không cho phép chuyển đổi Product thiếu Item
    @Test
    void testMapProductWithoutItem() {
        // Sử dụng Mockito vì Setter của Product không cho Item bằng null
        Product product = mock(Product.class);

        when(product.getItem()).thenReturn(null);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> ItemMapper.toDto(product));

        assertEquals("Invalid product", exception.getMessage());
    }

    /// TEST 9: Không cho phép chuyển đổi Product thiếu giá khởi điểm
    @Test
    void testMapProductWithoutStartingPrice() {
        Product product = mock(Product.class);

        Electronics item = new Electronics(
                "Laptop Dell",
                "Laptop văn phòng",
                "Dell",
                12
        );

        when(product.getItem()).thenReturn(item);
        when(product.getStartingPrice()).thenReturn(null);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> ItemMapper.toDto(product));

        assertEquals("Invalid product", exception.getMessage());
    }

    /// TEST 10: Không cho phép chuyển đổi loại vật phẩm chưa được hỗ trợ
    @Test
    void testMapUnsupportedItem() {
        // Tạo một lớp con Item không thuộc ba loại được hỗ trợ
        Item unsupportedItem = new Item("Unknown Item", "Vật phẩm chưa được hỗ trợ") {
            @Override
            public String getItemType() {
                return "Unknown";
            }
        };

        Product product = createProduct(unsupportedItem);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> ItemMapper.toDto(product));

        assertEquals("Unsupported item type", exception.getMessage());
    }


    /// ==================== INVALID SELLER ====================

    /// TEST 11: Không cho phép chuyển đổi sản phẩm thiếu người bán
    @Test
    void testMapProductWithoutSeller() {
        // Sử dụng Mockito vì Setter không cho seller bằng null
        Product product = mock(Product.class);

        Electronics item = new Electronics(
                "Laptop Dell",
                "Laptop văn phòng",
                "Dell",
                12
        );

        when(product.getItem()).thenReturn(item);
        when(product.getStartingPrice()).thenReturn(new BigDecimal("1500000"));
        when(product.getSeller()).thenReturn(null);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> ItemMapper.toDto(product));

        assertEquals("Invalid seller", exception.getMessage());
    }

    /// TEST 12: Không cho phép chuyển đổi người bán thiếu tài khoản
    @Test
    void testMapSellerWithoutAccount() {
        Product product = createElectronicsProduct();

        // Giả lập trường hợp người bán không có Account
        product.getSeller().setAccount(null);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> ItemMapper.toDto(product));

        assertEquals("Invalid seller", exception.getMessage());
    }

    /// TEST 13: Không cho phép chuyển đổi người bán thiếu Role
    @Test
    void testMapSellerWithoutRole() {
        Product product = createElectronicsProduct();

        // Giả lập trường hợp người bán chưa có quyền
        product.getSeller().setRole(null);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> ItemMapper.toDto(product));

        assertEquals("Invalid seller", exception.getMessage());
    }
}