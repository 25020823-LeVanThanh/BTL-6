package com.auctionuet.server.service.impl;

import com.auctionuet.server.repository.CategoryRepository;
import com.auctionuet.server.repository.ProductRepository;
import com.auctionuet.server.model.Category;
import com.auctionuet.server.model.Product;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;                 // Mockito: Thư viện tạo đối tượng giả lập kiểm thử
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.ArgumentMatchers.argThat;

public class CategoryServiceImplTest {
    private CategoryRepository categoryRepository;
    private ProductRepository productRepository;
    private CategoryServiceImpl service;


    // Chuẩn bị lại Service và hai Repository giả trước mỗi bài test.
    @BeforeEach     // @BeforeEach yêu cầu JUnit chạy phương thức setUp() trước mỗi phương thức có annotation @Test
    void setUp() {
        categoryRepository = mock(CategoryRepository.class);
        productRepository = mock(ProductRepository.class);
        service = new CategoryServiceImpl(categoryRepository, productRepository);
    }

    @Test
    void testCategory() {
        Category category = new Category("C001", "Electronics", "Thiet bi dien tu");

        // Giả sử ID chưa tồn tại và Repository lưu thành công
        when(categoryRepository.findById("C001")).thenReturn(Optional.empty()); // When: Xác định tình huống giả lập
        when(categoryRepository.save(category)).thenReturn(category);                 // thenReturn: Quy định kết quả giả lập

        Category result = service.createCategory(category);
        // assertEquals: Kiểm tra giá trị thực tế có bằng giá trị mong muốn không.
        assertEquals("C001", result.getId());                            // Kiểm tra xem ID lấy ra từ category có đúng không
        assertEquals("Electronics", result.getName());                   // Kiểm tra tên danh mục
        assertEquals("Thiet bi dien tu", result.getDescription());       // Kiểm tra mô tả
        verify(categoryRepository).save(category);                                // Kiểm tra Service đã yêu cầu lưu một lần
    }

    @Test
    void testCreateCategoryDuplicateId() { // Kiểm tra trong trường hợp bị trùng ID
        Category category1 = new Category("C001", "Art", "Tranh");
        Category category2 = new Category("C001", "Electronics", "Thiet bi dien tu");

        // Giả sử category1 đã có sẵn trong Repository
        when(categoryRepository.findById("C001")).thenReturn(Optional.of(category1));

        // Thử tạo category2 có cùng ID và kiểm tra lỗi
        assertThrows(IllegalArgumentException.class,            // assertThrows: Kiểm tra ngoại lệ
                () -> service.createCategory(category2));
        // verify(): Kiểm tra hành vi gọi phương thức
        // never(): Kiểm tra phương thức không được gọi
        // any(): Đại diện cho đối số bất kỳ phù hợp
        verify(categoryRepository, never()).save(any(Category.class)); // Không được lưu khi trùng ID
    }

    @Test
    void testCreateCategoryWithoutId() {
        Category category = new Category(null, "Electronics", "Thiet bi dien tu");
        Category savedCategory = new Category("C001", "Electronics", "Thiet bi dien tu");

        // Giả lập kết quả Repository trả về sau khi tự sinh ID
        when(categoryRepository.save(category)).thenReturn(savedCategory);

        Category result = service.createCategory(category);
        assertEquals("C001", result.getId());
        verify(categoryRepository, never()).findById(any()); // Chưa có ID thì không cần tìm ID trùng
        verify(categoryRepository).save(category);
    }

    @Test
    void testCreateNullCategory() {
        // Không được tạo danh mục khi đối tượng đầu vào bằng null
        assertThrows(IllegalArgumentException.class, () -> service.createCategory(null));
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void testCreateCategoryWithoutName() {
        // Constructor rỗng cho phép tạo đối tượng chưa có tên
        Category category = new Category();
        assertThrows(IllegalArgumentException.class, () -> service.createCategory(category));
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void testGetCategoryById() {
        Category category = new Category("C001", "Art", "Tranh");
        // Giả sử danh mục cần tìm có trong Repository
        when(categoryRepository.findById("C001")).thenReturn(Optional.of(category));

        Category result = service.getCategoryById("C001");
        assertEquals("C001", result.getId());
        assertEquals("Art", result.getName());
    }

    @Test
    void testGetCategoryNotFound() {
        // Giả sử Repository không tìm thấy danh mục này
        when(categoryRepository.findById("C001")).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.getCategoryById("C001"));
    }

    @Test
    void testGetCategoryByName() {
        Category category = new Category("C001", "Electronics", "Thiet bi dien tu");

        // Giả sử danh mục cần tìm có trong Repository
        when(categoryRepository.findByName("Electronics")).thenReturn(Optional.of(category));

        Category result = service.getCategoryByName("Electronics");

        // Kiểm tra thông tin danh mục trả về
        assertEquals("C001", result.getId());
        assertEquals("Electronics", result.getName());
        assertEquals("Thiet bi dien tu", result.getDescription());

        verify(categoryRepository).findByName("Electronics");
    }

    @Test
    void testGetCategoryByNameWithSpaces() {
        Category category = new Category("C001", "Electronics", "Thiet bi dien tu");

        // Giả sử Repository tìm thấy danh mục theo tên đã chuẩn hóa
        when(categoryRepository.findByName("Electronics")).thenReturn(Optional.of(category));

        Category result = service.getCategoryByName(" Electronics ");

        assertEquals("C001", result.getId());
        assertEquals("Electronics", result.getName());

        // Kiểm tra Service đã loại bỏ khoảng trắng thừa
        verify(categoryRepository).findByName("Electronics");
    }

    @Test
    void testGetCategoryByNameNotFound() {
        // Giả sử Repository không tìm thấy danh mục.
        when(categoryRepository.findByName("Unknown")).thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> service.getCategoryByName("Unknown"));

        // Kiểm tra thông báo ngoại lệ
        assertEquals("Category not found: Unknown", exception.getMessage());
        verify(categoryRepository).findByName("Unknown");
    }

    @Test
    void testGetCategoryByNullName() {
        // Không được tìm kiếm khi tên bằng null
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> service.getCategoryByName(null));
        assertEquals("Invalid category name", exception.getMessage());

        // Tên không hợp lệ thì không được truy cập Repository
        verify(categoryRepository, never()).findByName(any());
    }

    @Test
    void testGetCategoryByBlankName() {
        // Không được tìm kiếm khi tên chỉ chứa khoảng trắng.
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> service.getCategoryByName(""));
        assertEquals("Invalid category name", exception.getMessage());

        // Tên không hợp lệ thì không được truy cập Repository
        verify(categoryRepository, never()).findByName(any());
    }

    @Test
    void testUpdateCategory() {
        Category oldCategory = new Category("C001", "Art", "Tranh");
        Category newCategory = new Category("C001", "Paintings", "Tranh son dau");

        // Giả sử danh mục cũ tồn tại và Repository lưu thông tin mới thành công
        when(categoryRepository.findById("C001")).thenReturn(Optional.of(oldCategory));
        when(categoryRepository.save(newCategory)).thenReturn(newCategory);

        Category result = service.updateCategory("C001", newCategory);
        assertEquals("C001", result.getId());               // ID phải giữ nguyên
        assertEquals("Paintings", result.getName());
        assertEquals("Tranh son dau", result.getDescription());
        verify(categoryRepository).save(newCategory);
    }

    @Test
    void testUpdateCategoryDifferentId() {
        Category category = new Category("C002", "Art", "Tranh");
        // ID trong dữ liệu cập nhật khác ID cần sửa thì phải báo lỗi
        assertThrows(IllegalArgumentException.class, () -> service.updateCategory("C001", category));
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void testDeleteCategory() {
        Category category = new Category("C001", "Art", "Tranh");
        Category otherCategory = new Category("C002", "Electronics", "Thiet bi dien tu");
        Product product = mock(Product.class);

        // Giả sử danh mục tồn tại nhưng sản phẩm thuộc danh mục khác
        when(categoryRepository.findById("C001")).thenReturn(Optional.of(category));
        when(product.getCategory()).thenReturn(otherCategory);
        when(productRepository.findAll()).thenReturn(List.of(product));

        service.deleteCategory("C001");
        verify(categoryRepository).deleteById("C001");             // Kiểm tra Service đã yêu cầu xóa
    }

    @Test
    void testDeleteCategoryInUse() {
        Category category = new Category("C001", "Art", "Tranh");
        Product product = mock(Product.class);

        // Giả sử có một sản phẩm đang dùng danh mục cần xóa
        when(categoryRepository.findById("C001")).thenReturn(Optional.of(category));
        when(product.getCategory()).thenReturn(category);
        when(productRepository.findAll()).thenReturn(List.of(product));
        assertThrows(IllegalStateException.class, () -> service.deleteCategory("C001"));
        verify(categoryRepository, never()).deleteById(any());     // Không được xóa danh mục đang dùng
    }

    @Test
    void testDeleteCategoryWithProductWithoutCategory() {
        Category category = new Category("C001", "Art", "Tranh");
        Product product = mock(Product.class);

        // Giả sử có sản phẩm chưa có danh mục, để kiểm tra điều kiện null
        when(categoryRepository.findById("C001")).thenReturn(Optional.of(category));
        when(product.getCategory()).thenReturn(null);
        when(productRepository.findAll()).thenReturn(List.of(product));

        service.deleteCategory("C001");
        verify(categoryRepository).deleteById("C001");              // Không bị lỗi NullPointerException
    }

    @Test
    void testGetAllCategories() {
        Category category = new Category("C001", "Electronics", "Thiet bi dien tu");
        // Giả sử Repository đang có một danh mục
        when(categoryRepository.findAll()).thenReturn(List.of(category));
        // Lấy danh sách danh mục để kiểm tra
        List<Category> result = service.getAllCategories();

        assertEquals(1, result.size());                                 // Kiểm tra xem số lượng danh mục có đúng bằng 1 không
        assertEquals("C001", result.get(0).getId());                    // Kiểm tra ID danh mục đầu tiên
        assertEquals("Electronics", result.get(0).getName());           // Kiểm tra tên danh mục

        verify(categoryRepository).findAll();
    }

    @Test
    void testInitializeDefaultCategories() {
        // Giả sử chưa có danh mục nào trong Repository
        when(categoryRepository.findByName("Electronics")).thenReturn(Optional.empty());
        when(categoryRepository.findByName("Art")).thenReturn(Optional.empty());
        when(categoryRepository.findByName("Vehicle")).thenReturn(Optional.empty());

        service.initializeDefaultCategories();

        // Kiểm tra cả ba danh mục được lưu
        verify(categoryRepository).save(argThat(category -> "Electronics".equals(category.getName())));
        verify(categoryRepository).save(argThat(category -> "Art".equals(category.getName())));
        verify(categoryRepository).save(argThat(category -> "Vehicle".equals(category.getName())));

        // Kiểm tra tổng số lần lưu là 3
        verify(categoryRepository, times(3)).save(any());
    }

    @Test
    void testInitializeExistingCategories() {
        Category electronics = new Category("C001", "Electronics", "Thiết bị điện tử");
        Category art = new Category("C002", "Art", "Tác phẩm nghệ thuật");
        Category vehicle = new Category("C003", "Vehicle", "Phương tiện giao thông");

        // Giả sử cả ba danh mục đã tồn tại
        when(categoryRepository.findByName("Electronics")).thenReturn(Optional.of(electronics));
        when(categoryRepository.findByName("Art")).thenReturn(Optional.of(art));
        when(categoryRepository.findByName("Vehicle")).thenReturn(Optional.of(vehicle));

        service.initializeDefaultCategories();

        // Không được tạo thêm hoặc ghi đè danh mục
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void testInitializeMissingCategoryTwice() {
        Category electronics = new Category("C001", "Electronics", "Thiết bị điện tử");
        Category art = new Category("C002", "Art", "Tác phẩm nghệ thuật");
        Category vehicle = new Category("C003", "Vehicle", "Phương tiện giao thông");

        // Giả sử Electronics và Art đã tồn tại
        when(categoryRepository.findByName("Electronics")).thenReturn(Optional.of(electronics));
        when(categoryRepository.findByName("Art")).thenReturn(Optional.of(art));

        // Lần đầu chưa có Vehicle, lần sau đã tồn tại
        when(categoryRepository.findByName("Vehicle")).thenReturn(Optional.empty()).thenReturn(Optional.of(vehicle));

        // Khởi tạo hai lần
        service.initializeDefaultCategories();
        service.initializeDefaultCategories();

        // Chỉ được lưu danh mục Vehicle đúng một lần
        verify(categoryRepository).save(argThat(category -> "Vehicle".equals(category.getName())));

        verify(categoryRepository, times(1)).save(any());
    }

    @Test
    void testInitializeDefaultCategoriesOnStartup() {
        // Giả sử cả ba danh mục đều chưa tồn tại
        when(categoryRepository.findByName("Electronics")).thenReturn(Optional.empty());
        when(categoryRepository.findByName("Art")).thenReturn(Optional.empty());
        when(categoryRepository.findByName("Vehicle")).thenReturn(Optional.empty());

        // Giả lập Repository trả về danh mục vừa được lưu
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Tạo Spring Context riêng để kiểm tra @PostConstruct
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {

            // Đăng ký hai Repository giả lập.
            context.registerBean(CategoryRepository.class, () -> categoryRepository);
            context.registerBean(ProductRepository.class, () -> productRepository);

            // Đăng ký Service cần kiểm thử
            context.register(CategoryServiceImpl.class);

            // Khởi tạo Spring Context
            context.refresh();

            // Kiểm tra Spring đã tự động tạo ba danh mục
            verify(categoryRepository).save(argThat(category -> "Electronics".equals(category.getName())));
            verify(categoryRepository).save(argThat(category -> "Art".equals(category.getName())));
            verify(categoryRepository).save(argThat(category -> "Vehicle".equals(category.getName())));

            // Đảm bảo chỉ yêu cầu lưu đúng ba lần
            verify(categoryRepository, times(3)).save(any(Category.class));
        }
    }
}