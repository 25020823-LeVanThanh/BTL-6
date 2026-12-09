/* VAI TRÒ FILE:
- Kiểm tra chức năng tìm kiếm sản phẩm theo tên
- Kiểm tra chức năng tìm kiếm sản phẩm theo danh mục
- Kiểm tra chức năng tìm kiếm sản phẩm theo khoảng giá
- Kiểm tra khả năng xử lý dữ liệu không hợp lệ
- Sử dụng Mockito để giả lập Repository
 */
package com.auctionuet.server.service.impl;

import com.auctionuet.server.model.Account;
import com.auctionuet.server.model.Category;
import com.auctionuet.server.model.Electronics;
import com.auctionuet.server.model.Product;
import com.auctionuet.server.model.ProductStatus;
import com.auctionuet.server.model.Role;
import com.auctionuet.server.model.User;

import com.auctionuet.server.repository.ProductRepository;

import com.auctionuet.protocol.enums.ItemCondition;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class ProductSearchServiceImplTest {
    private ProductRepository productRepository;
    private ProductSearchServiceImpl service;

    // Chuẩn bị Service và Repository giả trước mỗi bài test
    @BeforeEach
    void setUp() {
        productRepository = mock(ProductRepository.class);
        service = new ProductSearchServiceImpl(productRepository);
    }

    // Tạo sản phẩm mẫu phục vụ kiểm thử
    private Product createProduct(String id, String name, Category category, String price) {
        Electronics item = new Electronics(
                name,
                "Sản phẩm thử nghiệm",
                "Test Brand",
                12
        );

        Account account = new Account(
                "testSeller",
                "testPasswordHash"
        );

        User seller = new User(
                "U001",
                "Test Seller",
                "seller@example.com",
                Role.SELLER,
                account
        );

        Product product = new Product(
                item,
                category,
                seller,
                ProductStatus.PENDING,
                new BigDecimal(price),
                ItemCondition.GOOD,
                null
        );
        product.setId(id);

        return product;
    }

    // Tạo danh mục mẫu để sử dụng lại
    private Category createCategory() {
        return new Category("C001", "Electronics", "Thiết bị điện tử");
    }


    /// ==================== CONSTRUCTOR ====================

    /// TEST 1: Không cho phép Repository bằng null
    @Test
    void testNullRepository() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new ProductSearchServiceImpl(null)
        );

        assertEquals("Invalid product repository", exception.getMessage());
    }


    /// ==================== SEARCH BY NAME ====================

    /// TEST 2: Tìm kiếm theo một phần tên, không phân biệt hoa thường
    @Test
    void testSearchByName() {
        Category category = createCategory();

        Product product1 = createProduct("P001", "iPhone 15", category, "15000000");
        Product product2 = createProduct("P002", "IPHONE 16", category, "20000000");
        Product product3 = createProduct("P003", "Laptop Dell", category, "12000000");

        when(productRepository.findAll()).thenReturn(List.of(product1, product2, product3));

        // Từ khóa có chữ hoa, chữ thường và khoảng trắng
        List<Product> result = service.searchByName("  iPhOnE  ");

        assertEquals(2, result.size());

        assertTrue(result.contains(product1));
        assertTrue(result.contains(product2));

        assertFalse(result.contains(product3));

        verify(productRepository).findAll();
    }

    /// TEST 3: Không tìm thấy sản phẩm theo tên
    @Test
    void testSearchByNameNotFound() {
        Product product = createProduct("P001", "Laptop Dell", createCategory(), "12000000");

        when(productRepository.findAll()).thenReturn(List.of(product));

        List<Product> result = service.searchByName("Samsung");

        // Trả về danh sách rỗng thay vì null
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    /// TEST 4: Không chấp nhận từ khóa tìm kiếm không hợp lệ
    @Test
    void testInvalidSearchKeyword() {
        String[] invalidKeywords = {null, "", "   "};

        for (String keyword : invalidKeywords) {
            IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> service.searchByName(keyword));

            assertEquals("Invalid search keyword", exception.getMessage());
        }

        // Dữ liệu sai nên không cần truy xuất Repository.
        verifyNoInteractions(productRepository);
    }

    /// TEST 5: Bỏ qua sản phẩm thiếu Item hoặc tên vật phẩm
    @Test
    void testSearchByNameWithInvalidProducts() {
        Product validProduct = createProduct("P001", "Laptop Dell", createCategory(), "12000000");

        // Giả lập sản phẩm không có Item
        Product productWithoutItem = mock(Product.class);
        when(productWithoutItem.getItem()).thenReturn(null);

        // Giả lập Item không có tên
        Electronics itemWithoutName = mock(Electronics.class);
        when(itemWithoutName.getName()).thenReturn(null);
        Product productWithoutName = mock(Product.class);
        when(productWithoutName.getItem()).thenReturn(itemWithoutName);

        // Arrays.asList cho phép chứa phần tử null
        when(productRepository.findAll())
                .thenReturn(Arrays.asList(
                        null,
                        productWithoutItem,
                        productWithoutName,
                        validProduct
                ));

        List<Product> result = service.searchByName("Laptop");

        // Chỉ lấy sản phẩm hợp lệ.
        assertEquals(1, result.size());
        assertSame(validProduct, result.get(0));
    }


    /// ==================== SEARCH BY CATEGORY ====================

    /// TEST 6: Tìm kiếm sản phẩm dựa trên ID danh mục
    @Test
    void testSearchByCategory() {
        Category electronics = createCategory();

        Category computers = new Category("C002", "Computers", "Máy tính");

        Product product1 = createProduct("P001", "iPhone", electronics, "15000000");
        Product product2 = createProduct("P002", "Samsung", electronics, "10000000");
        Product product3 = createProduct("P003", "Laptop Dell", computers, "12000000");

        when(productRepository.findAll()).thenReturn(List.of(product1, product2, product3));

        // Tạo đối tượng Category khác nhưng có cùng ID
        Category searchCategory = new Category("C001", "Điện tử", "Danh mục tìm kiếm");
        List<Product> result = service.searchByCategory(searchCategory);

        // So sánh theo ID chứ không so sánh tham chiếu
        assertEquals(2, result.size());

        assertTrue(result.contains(product1));
        assertTrue(result.contains(product2));

        assertFalse(result.contains(product3));

        verify(productRepository).findAll();
    }

    /// TEST 7: Không tìm thấy sản phẩm thuộc danh mục
    @Test
    void testSearchByCategoryNotFound() {
        Product product = createProduct("P001", "Laptop Dell", createCategory(), "12000000");

        Category searchCategory = new Category("C999", "Other", "Danh mục khác");
        when(productRepository.findAll()).thenReturn(List.of(product));
        List<Product> result = service.searchByCategory(searchCategory);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    /// TEST 8: Không chấp nhận danh mục tìm kiếm không hợp lệ
    @Test
    void testInvalidSearchCategory() {
        Category categoryWithoutId = new Category(null, "Electronics", "Thiết bị điện tử");

        // Giả lập danh mục có ID chỉ chứa khoảng trắng
        Category categoryWithBlankId = mock(Category.class);
        when(categoryWithBlankId.getId()).thenReturn("   ");
        Category[] invalidCategories = {null, categoryWithoutId, categoryWithBlankId};

        for (Category category : invalidCategories) {
            IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> service.searchByCategory(category));
            assertEquals("Invalid category", exception.getMessage());
        }
        verifyNoInteractions(productRepository);
    }

    /// TEST 9: Bỏ qua sản phẩm thiếu danh mục hoặc ID danh mục
    @Test
    void testSearchByCategoryWithInvalidProducts() {
        Category category = createCategory();
        Product validProduct = createProduct("P001", "Laptop Dell", category, "12000000");
        Product productWithoutCategory = mock(Product.class);
        when(productWithoutCategory.getCategory()).thenReturn(null);
        Category categoryWithoutId = new Category(null, "Electronics", "Thiếu ID");
        Product productWithoutCategoryId = mock(Product.class);
        when(productWithoutCategoryId.getCategory()).thenReturn(categoryWithoutId);
        Category categoryWithBlankId = mock(Category.class);
        when(categoryWithBlankId.getId()).thenReturn("   ");
        Product productWithBlankCategoryId = mock(Product.class);
        when(productWithBlankCategoryId.getCategory()).thenReturn(categoryWithBlankId);
        when(productRepository.findAll()).thenReturn(Arrays.asList(
                null,
                        productWithoutCategory,
                        productWithoutCategoryId,
                        productWithBlankCategoryId,
                        validProduct
                ));

        List<Product> result = service.searchByCategory(category);

        assertEquals(1, result.size());
        assertSame(validProduct, result.get(0));
    }


    /// ==================== SEARCH BY PRICE ====================

    /// TEST 10: Tìm sản phẩm trong khoảng giá, bao gồm hai đầu khoảng
    @Test
    void testSearchByPriceRange() {
        Category category = createCategory();
        Product product1 = createProduct("P001", "Item 1", category, "500000");
        Product product2 = createProduct("P002", "Item 2", category, "1000000");
        Product product3 = createProduct("P003", "Item 3", category, "1500000");
        Product product4 = createProduct("P004", "Item 4", category, "2000000");
        Product product5 = createProduct("P005", "Item 5", category, "2500000");

        when(productRepository.findAll()).thenReturn(List.of(product1, product2, product3, product4, product5));
        List<Product> result = service.searchByPriceRange(new BigDecimal("1000000"), new BigDecimal("2000000"));
        assertEquals(3, result.size());

        // Chấp nhận cả giá bằng minPrice và maxPrice
        assertTrue(result.contains(product2));
        assertTrue(result.contains(product3));
        assertTrue(result.contains(product4));

        assertFalse(result.contains(product1));
        assertFalse(result.contains(product5));

        verify(productRepository).findAll();
    }

    /// TEST 11: Chấp nhận trường hợp minPrice bằng maxPrice
    @Test
    void testSearchByExactPrice() {
        Category category = createCategory();
        Product product1 = createProduct("P001", "Item 1", category, "1000000");
        Product product2 = createProduct("P002", "Item 2", category, "1500000.00");
        Product product3 = createProduct("P003", "Item 3", category, "2000000");

        when(productRepository.findAll()).thenReturn(List.of(product1, product2, product3));
        List<Product> result = service.searchByPriceRange(new BigDecimal("1500000"), new BigDecimal("1500000"));

        // compareTo so sánh giá trị số, không phụ thuộc số chữ số thập phân
        assertEquals(1, result.size());
        assertSame(product2, result.get(0));
    }

    /// TEST 12: Không tìm thấy sản phẩm trong khoảng giá
    @Test
    void testSearchByPriceRangeNotFound() {
        Product product = createProduct("P001", "Laptop Dell", createCategory(), "12000000");
        when(productRepository.findAll()).thenReturn(List.of(product));
        List<Product> result = service.searchByPriceRange(BigDecimal.ZERO, new BigDecimal("5000000"));
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    /// TEST 13: Từ chối các khoảng giá không hợp lệ
    @Test
    void testInvalidPriceRange() {
        // Kiểm tra minPrice bằng null
        IllegalArgumentException nullMinException = assertThrows(
                IllegalArgumentException.class,
                () -> service.searchByPriceRange(
                        null,
                        new BigDecimal("1000000")
                )
        );
        assertEquals("Invalid price range", nullMinException.getMessage());

        // Kiểm tra maxPrice bằng null
        IllegalArgumentException nullMaxException = assertThrows(
                IllegalArgumentException.class,
                () -> service.searchByPriceRange(
                        BigDecimal.ZERO, null
                )
        );
        assertEquals("Invalid price range", nullMaxException.getMessage());

        // Kiểm tra minPrice lớn hơn maxPrice
        IllegalArgumentException reversedException = assertThrows(
                IllegalArgumentException.class,
                () -> service.searchByPriceRange(
                        new BigDecimal("2000000"),
                        new BigDecimal("1000000")
                )
        );
        assertEquals("Min price must not be greater than max price", reversedException.getMessage());

        // Kiểm tra giá âm.
        IllegalArgumentException negativeException = assertThrows(
                IllegalArgumentException.class,
                () -> service.searchByPriceRange(
                        new BigDecimal("-100"),
                        new BigDecimal("1000000"))
        );
        assertEquals("Price must not be negative", negativeException.getMessage());

        // Kiểm tra cả hai đầu khoảng đều âm
        assertThrows(
                IllegalArgumentException.class,
                () -> service.searchByPriceRange(
                        new BigDecimal("-100"),
                        new BigDecimal("-50"))
        );
        verifyNoInteractions(productRepository);
    }

    /// TEST 14: Bỏ qua sản phẩm không có giá khởi điểm
    @Test
    void testSearchByPriceWithInvalidProducts() {
        Product validProduct = createProduct("P001", "Laptop Dell", createCategory(), "1500000");
        Product productWithoutPrice = mock(Product.class);

        when(productWithoutPrice.getStartingPrice()).thenReturn(null);
        when(productRepository.findAll()).thenReturn(Arrays.asList(null, productWithoutPrice, validProduct));

        List<Product> result = service.searchByPriceRange(new BigDecimal("1000000"), new BigDecimal("2000000"));
        assertEquals(1, result.size());
        assertSame(validProduct, result.get(0));
    }


    /// ==================== EMPTY REPOSITORY ====================

    /// TEST 15: Cả ba chức năng đều xử lý được Repository rỗng
    @Test
    void testSearchWithEmptyRepository() {
        when(productRepository.findAll()).thenReturn(List.of());

        List<Product> nameResult = service.searchByName("Laptop");
        List<Product> categoryResult = service.searchByCategory(createCategory());
        List<Product> priceResult = service.searchByPriceRange(BigDecimal.ZERO, new BigDecimal("1000000"));

        assertNotNull(nameResult);
        assertNotNull(categoryResult);
        assertNotNull(priceResult);

        assertTrue(nameResult.isEmpty());
        assertTrue(categoryResult.isEmpty());
        assertTrue(priceResult.isEmpty());

        verify(productRepository, times(3)).findAll();
    }
}