/* VAI TRÒ FILE:
- Kiểm tra các chức năng quản lý sản phẩm trong ProductServiceImpl
- Kiểm tra quyền sở hữu khi cập nhật và xóa sản phẩm
- Kiểm tra nghiệp vụ duyệt, từ chối và cài đặt xét duyệt
- Đảm bảo không xóa sản phẩm đã có phiên đấu giá liên quan
- Sử dụng Mockito để giả lập Repository, không ảnh hưởng dữ liệu thật
 */

package com.auctionuet.server.service.impl;

import com.auctionuet.server.model.Account;
import com.auctionuet.server.model.Auction;
import com.auctionuet.server.model.Category;
import com.auctionuet.server.model.Electronics;
import com.auctionuet.server.model.Product;
import com.auctionuet.server.model.ProductStatus;
import com.auctionuet.server.model.Role;
import com.auctionuet.server.model.User;

import com.auctionuet.server.repository.ProductRepository;
import com.auctionuet.server.repository.AuctionRepository;
import com.auctionuet.server.exception.ProductNotFoundException;

import com.auctionuet.protocol.enums.ItemApprovalStatus;
import com.auctionuet.protocol.enums.ItemCondition;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.prefs.Preferences;
import java.util.prefs.BackingStoreException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class ProductServiceImplTest {
    private ProductRepository productRepository;
    private AuctionRepository auctionRepository;
    private ProductServiceImpl service;
    private Preferences testPreferences;


    // Chuẩn bị lại Service và hai Repository giả trước mỗi bài test
    @BeforeEach
    void setUp() {
        productRepository = mock(ProductRepository.class);
        auctionRepository = mock(AuctionRepository.class);

        // Tạo vùng lưu cài đặt riêng cho từng bài kiểm thử
        testPreferences = Preferences.userRoot().node("/com/auctionuet/btl6/tests/" + UUID.randomUUID());
        service = new ProductServiceImpl(productRepository, auctionRepository, testPreferences);
    }

    // Xóa cài đặt thử nghiệm sau mỗi bài test
    @AfterEach
    void tearDown() throws BackingStoreException {
        if (testPreferences != null) {
            Preferences parent = testPreferences.parent();
            testPreferences.removeNode();
            parent.flush();
        }
    }


    // Tạo người bán mẫu để sử dụng trong các bài kiểm thử
    private User createSeller(String sellerId) {
        Account account = new Account("testSeller", "testPasswordHash");
        return new User(sellerId, "Test Seller", "seller@example.com", Role.SELLER, account);
    }

    // Tạo sản phẩm mẫu có đầy đủ thông tin hợp lệ
    private Product createSampleProduct(String productId, String sellerId) {

        Electronics item = new Electronics(
                "Laptop Dell",
                "Laptop văn phòng",
                "Dell",
                12
        );

        Category category = new Category(
                "C001",
                "Electronics",
                "Thiết bị điện tử"
        );

        User seller = createSeller(sellerId);

        Product product = new Product(
                item,
                category,
                seller,
                ProductStatus.PENDING,
                new BigDecimal("15000000"),
                ItemCondition.GOOD,
                "https://example.com/laptop.jpg"
        );

        product.setId(productId);
        product.setCreatedAt(
                LocalDateTime.of(2026, 5, 20, 10, 30)
        );
        return product;
    }

    // Tạo phiên đấu giá mẫu liên kết với sản phẩm
    private Auction createSampleAuction(String productId) {
        Auction auction = new Auction();
        auction.setId("A001");
        auction.setProductId(productId);
        return auction;
    }

    /// TEST 1: Tạo sản phẩm khi bật chế độ xét duyệt
    @Test
    void testCreateProductWithApprovalEnabled() {
        Product product = createSampleProduct("P001", "U001");

        // Giả sử ID sản phẩm chưa tồn tại
        when(productRepository.findById("P001")).thenReturn(Optional.empty());
        when(productRepository.save(product)).thenReturn(product);

        Product result = service.createProduct(product);
        assertSame(product, result);
        assertEquals(ProductStatus.PENDING, result.getStatus()
        );
        assertEquals(ItemApprovalStatus.PENDING, result.getApprovalStatus()
        );
        verify(productRepository).save(product);
    }

    /// TEST 2: Tạo sản phẩm khi tắt chế độ xét duyệt
    @Test
    void testCreateProductWithApprovalDisabled() {
        service.setItemApprovalEnabled(false);
        Product product = createSampleProduct("P001", "U001");
        when(productRepository.findById("P001")).thenReturn(Optional.empty());
        when(productRepository.save(product)).thenReturn(product);

        Product result = service.createProduct(product);

        // Sản phẩm phải được tự động duyệt
        assertEquals(ProductStatus.ACTIVE, result.getStatus());
        assertEquals(ItemApprovalStatus.APPROVED, result.getApprovalStatus());
        verify(productRepository).save(product);
    }

    /// TEST 3: Không cho phép tạo sản phẩm bằng null
    @Test
    void testCreateNullProduct() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.createProduct(null)
        );
        verify(productRepository, never()).save(any(Product.class));
    }

    /// TEST 4: Không cho phép tạo sản phẩm bị trùng ID
    @Test
    void testCreateProductDuplicateId() {
        Product existingProduct = createSampleProduct("P001", "U001");
        Product newProduct = createSampleProduct("P001", "U002");

        when(productRepository.findById("P001")).thenReturn(Optional.of(existingProduct));

        assertThrows(
                IllegalArgumentException.class,
                () -> service.createProduct(newProduct)
        );
        verify(productRepository, never()).save(any(Product.class));
    }

    /// TEST 5: Không cho phép tạo sản phẩm thiếu tình trạng
    @Test
    void testCreateProductWithoutCondition() {
        Product sample = createSampleProduct("P001", "U001");

        // Constructor 5 tham số chưa khởi tạo condition
        Product product = new Product(
                sample.getItem(),
                sample.getCategory(),
                sample.getSeller(),
                ProductStatus.PENDING,
                sample.getStartingPrice()
        );

        product.setId("P002");

        when(productRepository.findById("P002")).thenReturn(Optional.empty());
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> service.createProduct(product)
        );
        assertEquals("Invalid condition", exception.getMessage());
        verify(productRepository, never()).save(any(Product.class));
    }

    /// TEST 6: Tìm sản phẩm tồn tại theo ID
    @Test
    void testGetProductById() {
        Product product = createSampleProduct("P001", "U001");
        when(productRepository.findById("P001")).thenReturn(Optional.of(product));

        Product result = service.getProductById("P001");

        assertSame(product, result);
        assertEquals("P001", result.getId());
        verify(productRepository).findById("P001");
    }

    /// TEST 7: Tìm sản phẩm không tồn tại
    @Test
    void testGetProductNotFound() {
        when(productRepository.findById("P999")).thenReturn(Optional.empty());
        ProductNotFoundException exception = assertThrows(
                ProductNotFoundException.class,
                () -> service.getProductById("P999")
        );

        assertEquals("Product not found: P999", exception.getMessage());
    }

    /// TEST 8: Tìm sản phẩm với ID không hợp lệ
    @Test
    void testGetProductInvalidId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.getProductById(null)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> service.getProductById("   ")
        );
        verifyNoInteractions(productRepository);    // ID không hợp lệ nên không cần truy xuất Repository
    }

    /// TEST 9: Chủ sở hữu cập nhật sản phẩm đang chờ duyệt
    @Test
    void testUpdateProductSuccessfully() {
        Product existingProduct = createSampleProduct("P001", "U001");
        Product newProduct = createSampleProduct("P002", "U002");

        // Lưu thông tin cũ để kiểm tra sau khi cập nhật
        User originalSeller = existingProduct.getSeller();
        LocalDateTime originalCreatedAt = existingProduct.getCreatedAt();

        // Giả lập thông tin mới của sản phẩm
        newProduct.setItem(
                new Electronics(
                        "Laptop ASUS",
                        "Laptop mới",
                        "ASUS",
                        24
                )
        );
        newProduct.setStartingPrice(new BigDecimal("20000000"));
        newProduct.setCategory(new Category("C002", "Laptop", "Máy tính xách tay"));

        newProduct.setCondition(ItemCondition.LIKE_NEW);
        newProduct.setImageUrl("https://example.com/asus.jpg");

        when(productRepository.findById("P001")).thenReturn(Optional.of(existingProduct));
        when(productRepository.save(existingProduct)).thenReturn(existingProduct);

        Product result = service.updateProduct("P001", newProduct, "U001");

        // Kiểm tra các thông tin được phép cập nhật
        assertEquals("Laptop ASUS", result.getItem().getName());
        assertEquals(new BigDecimal("20000000"), result.getStartingPrice());
        assertEquals("C002", result.getCategory().getId());
        assertEquals(ItemCondition.LIKE_NEW, result.getCondition());
        assertEquals("https://example.com/asus.jpg", result.getImageUrl());

        // Không được thay đổi ID, người bán và thời gian tạo
        assertEquals("P001", result.getId());
        assertSame(originalSeller, result.getSeller());
        assertEquals(originalCreatedAt, result.getCreatedAt());

        // Không được thay đổi trạng thái xét duyệt
        assertEquals(ProductStatus.PENDING, result.getStatus());
        assertEquals(ItemApprovalStatus.PENDING, result.getApprovalStatus());
        verify(productRepository).save(existingProduct);
    }

    /// TEST 10: Người khác không được cập nhật sản phẩm
    @Test
    void testUpdateProductNotOwner() {
        Product existingProduct = createSampleProduct("P001", "U001");
        Product newProduct = createSampleProduct("P002", "U002");

        when(productRepository.findById("P001")).thenReturn(Optional.of(existingProduct));
        assertThrows(
                SecurityException.class,
                () -> service.updateProduct("P001", newProduct, "U002")
        );
        verify(productRepository, never()).save(any(Product.class));
    }

    /// TEST 11: Không cập nhật sản phẩm đã chuyển sang ACTIVE
    @Test
    void testUpdateActiveProduct() {
        Product existingProduct = createSampleProduct("P001", "U001");
        existingProduct.setStatus(ProductStatus.ACTIVE);
        existingProduct.setApprovalStatus(ItemApprovalStatus.APPROVED);
        Product newProduct = createSampleProduct("P002", "U001");

        when(productRepository.findById("P001")).thenReturn(Optional.of(existingProduct));
        assertThrows(
                IllegalStateException.class,
                () -> service.updateProduct("P001", newProduct, "U001")
        );
        verify(productRepository, never()).save(any(Product.class));
    }

    /// TEST 12: Không cập nhật sản phẩm không còn chờ xét duyệt
    @Test
    void testUpdateProductNotPendingApproval() {
        Product existingProduct = createSampleProduct("P001", "U001");

        // Giả lập trường hợp hai trạng thái không nhất quán
        existingProduct.setApprovalStatus(ItemApprovalStatus.APPROVED);
        Product newProduct = createSampleProduct("P002", "U001");

        when(productRepository.findById("P001")).thenReturn(Optional.of(existingProduct));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.updateProduct("P001", newProduct, "U001")
        );

        assertEquals("Product is not pending approval", exception.getMessage());

        verify(productRepository, never()).save(any(Product.class));
    }

    /// TEST 13: Người bán xóa sản phẩm đang chờ duyệt
    @Test
    void testDeletePendingProduct() {
        Product product = createSampleProduct("P001", "U001");

        when(productRepository.findById("P001")).thenReturn(Optional.of(product));

        // Sản phẩm chưa có phiên đấu giá
        when(auctionRepository.findByProductId("P001")).thenReturn(Optional.empty());
        service.deleteProduct("P001", "U001");
        verify(auctionRepository).findByProductId("P001");
        verify(productRepository).deleteById("P001");
    }

    /// TEST 14: Người bán xóa sản phẩm đã được duyệt
    @Test
    void testDeleteActiveProductWithoutAuction() {
        Product product = createSampleProduct("P001", "U001");
        product.setStatus(ProductStatus.ACTIVE);
        product.setApprovalStatus(ItemApprovalStatus.APPROVED);

        when(productRepository.findById("P001")).thenReturn(Optional.of(product));
        when(auctionRepository.findByProductId("P001")).thenReturn(Optional.empty());

        service.deleteProduct("P001", "U001");

        verify(auctionRepository).findByProductId("P001");
        verify(productRepository).deleteById("P001");
    }

    /// TEST 15: Người khác không được xóa sản phẩm
    @Test
    void testDeleteProductNotOwner() {
        Product product = createSampleProduct("P001", "U001");

        when(productRepository.findById("P001")).thenReturn(Optional.of(product));
        assertThrows(
                SecurityException.class,
                () -> service.deleteProduct("P001", "U002")
        );
        verify(productRepository, never()).deleteById(anyString());
        verifyNoInteractions(auctionRepository);    // Không cần tìm phiên đấu giá nếu người dùng không có quyền
    }

    /// TEST 16: Không cho người bán xóa sản phẩm đã bán
    @Test
    void testDeleteSoldProduct() {
        Product product = createSampleProduct("P001", "U001");

        product.setStatus(ProductStatus.SOLD);
        product.setApprovalStatus(ItemApprovalStatus.APPROVED);

        when(productRepository.findById("P001")).thenReturn(Optional.of(product));
        assertThrows(
                IllegalStateException.class,
                () -> service.deleteProduct("P001", "U001")
        );

        verify(productRepository, never()).deleteById(anyString());
        verifyNoInteractions(auctionRepository);
    }

    /// TEST 17: Không cho người bán xóa sản phẩm đã bị hủy
    @Test
    void testDeleteCancelledProduct() {
        Product product = createSampleProduct("P001", "U001");

        product.setStatus(ProductStatus.CANCELLED);

        product.setApprovalStatus(ItemApprovalStatus.REJECTED);

        when(productRepository.findById("P001")).thenReturn(Optional.of(product));
        assertThrows(
                IllegalStateException.class,
                () -> service.deleteProduct("P001", "U001")
        );
        verify(productRepository, never())
                .deleteById(anyString());
    }

    /// TEST 18: Người bán không được xóa sản phẩm đã có phiên đấu giá
    @Test
    void testDeleteProductWithAuction() {
        Product product = createSampleProduct("P001", "U001");

        product.setStatus(ProductStatus.ACTIVE);

        product.setApprovalStatus(ItemApprovalStatus.APPROVED);

        Auction auction = createSampleAuction("P001");

        when(productRepository.findById("P001")).thenReturn(Optional.of(product));

        // Giả sử sản phẩm đã có phiên đấu giá liên quan
        when(auctionRepository.findByProductId("P001")).thenReturn(Optional.of(auction));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.deleteProduct("P001", "U001")
        );
        assertEquals("Product already has an auction", exception.getMessage());
        verify(productRepository, never()).deleteById(anyString());
    }

    /// TEST 19: Admin xóa sản phẩm chưa có phiên đấu giá
    @Test
    void testAdminDeleteProductWithoutAuction() {
        Product product = createSampleProduct("P001", "U001");

        when(productRepository.findById("P001")).thenReturn(Optional.of(product));
        when(auctionRepository.findByProductId("P001")).thenReturn(Optional.empty());

        // Phương thức một tham số dành cho Admin đã được xác thực
        service.deleteProduct("P001");

        verify(auctionRepository).findByProductId("P001");
        verify(productRepository).deleteById("P001");
    }

    /// TEST 20: Admin không được xóa sản phẩm đã có phiên đấu giá
    @Test
    void testAdminDeleteProductWithAuction() {
        Product product = createSampleProduct("P001", "U001");

        Auction auction = createSampleAuction("P001");

        when(productRepository.findById("P001")).thenReturn(Optional.of(product));
        when(auctionRepository.findByProductId("P001")).thenReturn(Optional.of(auction));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.deleteProduct("P001")
        );
        assertEquals(
                "Product already has an auction",
                exception.getMessage()
        );
        verify(productRepository, never()).deleteById(anyString());
    }

    /// TEST 21: Duyệt thành công sản phẩm đang chờ xét duyệt
    @Test
    void testApproveProduct() {
        Product product = createSampleProduct("P001", "U001");

        when(productRepository.findById("P001")).thenReturn(Optional.of(product));
        when(productRepository.save(product)).thenReturn(product);

        Product result = service.approveProduct("P001");

        assertEquals(ProductStatus.ACTIVE, result.getStatus());
        assertEquals(ItemApprovalStatus.APPROVED, result.getApprovalStatus());

        verify(productRepository).save(product);
    }

    /// TEST 22: Từ chối thành công sản phẩm đang chờ xét duyệt
    @Test
    void testRejectProduct() {
        Product product = createSampleProduct("P001", "U001");

        when(productRepository.findById("P001")).thenReturn(Optional.of(product));
        when(productRepository.save(product)).thenReturn(product);

        Product result = service.rejectProduct("P001");

        assertEquals(ProductStatus.CANCELLED, result.getStatus());
        assertEquals(ItemApprovalStatus.REJECTED, result.getApprovalStatus());
        verify(productRepository).save(product);
    }

    /// TEST 23: Không cho phép duyệt lại sản phẩm đã được duyệt
    @Test
    void testApproveProductAlreadyApproved() {
        Product product = createSampleProduct("P001", "U001");

        product.setStatus(ProductStatus.ACTIVE);
        product.setApprovalStatus(ItemApprovalStatus.APPROVED);

        when(productRepository.findById("P001")).thenReturn(Optional.of(product));
        assertThrows(
                IllegalStateException.class,
                () -> service.approveProduct("P001")
        );
        verify(productRepository, never()).save(any(Product.class));
    }

    /// TEST 24: Không cho phép từ chối lại sản phẩm đã bị từ chối
    @Test
    void testRejectProductAlreadyRejected() {
        Product product = createSampleProduct("P001", "U001");
        product.setStatus(ProductStatus.CANCELLED);
        product.setApprovalStatus(ItemApprovalStatus.REJECTED);

        when(productRepository.findById("P001")).thenReturn(Optional.of(product));
        assertThrows(
                IllegalStateException.class,
                () -> service.rejectProduct("P001")
        );
        verify(productRepository, never()).save(any(Product.class));
    }

    /// TEST 25: Lấy danh sách toàn bộ sản phẩm
    @Test
    void testGetAllProducts() {
        Product product1 = createSampleProduct("P001", "U001");
        Product product2 = createSampleProduct("P002", "U002");

        when(productRepository.findAll()).thenReturn(List.of(product1, product2));

        List<Product> result = service.getAllProducts();

        assertEquals(2, result.size());
        assertEquals("P001", result.get(0).getId());
        assertEquals("P002", result.get(1).getId());

        verify(productRepository).findAll();
    }

    /// TEST 26: Lấy danh sách sản phẩm theo ID người bán
    @Test
    void testGetProductsBySellerId() {
        Product product1 = createSampleProduct("P001", "U001");
        Product product2 = createSampleProduct("P002", "U001");

        when(productRepository.findBySellerId("U001")).thenReturn(List.of(product1, product2));

        List<Product> result = service.getProductsBySellerId("U001");

        assertEquals(2, result.size());

        // Kiểm tra mọi sản phẩm trả về đều thuộc người bán U001
        for (Product product : result) {
            assertEquals("U001", product.getSeller().getId());
        }
        verify(productRepository).findBySellerId("U001");
    }

    /// TEST 27: Chỉ lấy những sản phẩm thực sự đang chờ xét duyệt
    @Test
    void testGetProductsForApproval() {
        Product pendingProduct = createSampleProduct("P001", "U001");
        Product approvedProduct = createSampleProduct("P002", "U001");

        approvedProduct.setStatus(ProductStatus.ACTIVE);
        approvedProduct.setApprovalStatus(ItemApprovalStatus.APPROVED);

        Product rejectedProduct = createSampleProduct("P003", "U002");

        rejectedProduct.setStatus(ProductStatus.CANCELLED);
        rejectedProduct.setApprovalStatus(ItemApprovalStatus.REJECTED);

        // Giả lập trường hợp ProductStatus không nhất quán
        Product inconsistentProduct1 = createSampleProduct("P004", "U002");
        inconsistentProduct1.setStatus(ProductStatus.ACTIVE);

        // Giả lập trường hợp ItemApprovalStatus không nhất quán
        Product inconsistentProduct2 = createSampleProduct("P005", "U002");
        inconsistentProduct2.setApprovalStatus(ItemApprovalStatus.APPROVED);

        when(productRepository.findAll())
                .thenReturn(List.of(
                        pendingProduct,
                        approvedProduct,
                        rejectedProduct,
                        inconsistentProduct1,
                        inconsistentProduct2
                ));

        List<Product> result = service.getProductsForApproval();

        // Chỉ P001 có cả hai trạng thái là PENDING
        assertEquals(1, result.size());
        assertEquals("P001", result.get(0).getId());
        assertEquals(ProductStatus.PENDING, result.get(0).getStatus());
        assertEquals(ItemApprovalStatus.PENDING, result.get(0).getApprovalStatus());
    }

    /// TEST 28: Kiểm tra cài đặt bật và tắt xét duyệt
    @Test
    void testItemApprovalSettings() {
        // Mặc định hệ thống bật chế độ xét duyệt
        assertTrue(service.isItemApprovalEnabled());

        // Tắt chế độ xét duyệt
        service.setItemApprovalEnabled(false);
        assertFalse(service.isItemApprovalEnabled());

        // Bật lại chế độ xét duyệt
        service.setItemApprovalEnabled(true);
        assertTrue(service.isItemApprovalEnabled());
    }


    /// TEST 29: Cài đặt xét duyệt được giữ lại khi khởi tạo lại Service
    @Test
    void testApprovalSettingsAfterServiceRestart() {
        assertTrue(service.isItemApprovalEnabled());
        service.setItemApprovalEnabled(false);
        ProductServiceImpl restartedService = new ProductServiceImpl(productRepository, auctionRepository, testPreferences);
        assertFalse(restartedService.isItemApprovalEnabled());
        restartedService.setItemApprovalEnabled(true);
        ProductServiceImpl secondRestartedService = new ProductServiceImpl(productRepository, auctionRepository, testPreferences);
        assertTrue(secondRestartedService.isItemApprovalEnabled());
    }

    /// TEST 30: Không cập nhật trạng thái trong RAM nếu lưu cài đặt thất bại
    @Test
    void testSaveApprovalSettingsFailure() throws BackingStoreException {
        Preferences failedPreferences = mock(Preferences.class);
        when(failedPreferences.getBoolean("itemApprovalEnabled", true)).thenReturn(true);
        ProductServiceImpl failedService = new ProductServiceImpl(productRepository, auctionRepository, failedPreferences);

        // Giả lập lỗi khi ghi cài đặt
        doThrow(new BackingStoreException("Storage unavailable")).when(failedPreferences).flush();

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> failedService.setItemApprovalEnabled(false));
        assertEquals("Cannot save item approval settings", exception.getMessage());

        // Cài đặt trong RAM vẫn phải giữ nguyên giá trị cũ
        assertTrue(failedService.isItemApprovalEnabled());
    }


}