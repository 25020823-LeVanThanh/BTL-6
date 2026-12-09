/* VAI TRÒ FILE:
- Kiểm tra khả năng chuyển đổi Product thành JSON.
- Kiểm tra khả năng khôi phục Product và các loại Item từ JSON.
- Đảm bảo thông tin sản phẩm được giữ nguyên sau khi khôi phục.
- Kiểm tra khả năng phát hiện dữ liệu JSON không hợp lệ.
 */

package com.auctionuet.server.model;

import com.auctionuet.protocol.enums.ItemApprovalStatus;
import com.auctionuet.protocol.enums.ItemCondition;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.exc.InvalidTypeIdException;
import com.fasterxml.jackson.databind.exc.ValueInstantiationException;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProductSerializationTest {

    private ObjectMapper mapper;

    @BeforeEach
    void setUp() {
        // Cấu hình Jackson tương tự ProductRepositoryImpl.
        mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .enable(SerializationFeature.INDENT_OUTPUT);
    }

    // Tạo sản phẩm mẫu để sử dụng trong các bài kiểm thử.
    private Product createProduct(Item item) {
        Category category = new Category(
                "C001",
                item.getItemType(),
                "Danh mục thử nghiệm"
        );

        // Tạo tài khoản giả để kiểm thử.
        Account account = new Account(
                "testSeller",
                "testPasswordHash"
        );

        // Tạo người bán giả để kiểm thử.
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
                ProductStatus.ACTIVE,
                new BigDecimal("1500000.50"),
                ItemCondition.GOOD,
                "https://example.com/item.jpg"
        );

        // Gán các giá trị cố định để dễ kiểm tra.
        product.setId("P001");
        product.setApprovalStatus(ItemApprovalStatus.APPROVED);
        product.setCreatedAt(
                LocalDateTime.of(2026, 5, 20, 10, 30)
        );

        return product;
    }

    // Chuyển Product thành JSON rồi khôi phục lại thành Product.
    private Product restoreProduct(Product product) throws Exception {
        String json = mapper.writeValueAsString(product);
        return mapper.readValue(json, Product.class);
    }

    // Kiểm tra các thông tin chung của sản phẩm sau khi khôi phục.
    private void assertProductInformation(
            Product original,
            Product restored) {

        // Hai đối tượng khác nhau nhưng có cùng thông tin.
        assertNotSame(original, restored);

        // Kiểm tra thông tin của sản phẩm.
        assertEquals(original.getId(),
                restored.getId());

        assertEquals(original.getStartingPrice(),
                restored.getStartingPrice());

        assertEquals(original.getStatus(),
                restored.getStatus());

        assertEquals(original.getApprovalStatus(),
                restored.getApprovalStatus());

        assertEquals(original.getCreatedAt(),
                restored.getCreatedAt());

        assertEquals(original.getCondition(),
                restored.getCondition());

        assertEquals(original.getImageUrl(),
                restored.getImageUrl());

        // Kiểm tra thông tin chung của vật phẩm.
        assertEquals(original.getItem().getName(),
                restored.getItem().getName());

        assertEquals(original.getItem().getDescription(),
                restored.getItem().getDescription());

        assertEquals(original.getItem().getItemType(),
                restored.getItem().getItemType());

        // Kiểm tra thông tin danh mục.
        assertEquals(original.getCategory().getId(),
                restored.getCategory().getId());

        assertEquals(original.getCategory().getName(),
                restored.getCategory().getName());

        assertEquals(original.getCategory().getDescription(),
                restored.getCategory().getDescription());

        // Kiểm tra thông tin người bán.
        assertEquals(original.getSeller().getId(),
                restored.getSeller().getId());

        assertEquals(original.getSeller().getFullName(),
                restored.getSeller().getFullName());

        assertEquals(original.getSeller().getEmail(),
                restored.getSeller().getEmail());

        assertEquals(original.getSeller().getRole(),
                restored.getSeller().getRole());

        assertEquals(original.getSeller().getAccount().getUsername(),
                restored.getSeller().getAccount().getUsername());
    }

    // TEST 1: Kiểm tra khả năng khôi phục Electronics.
    @Test
    void testElectronicsSerialization() throws Exception {
        Electronics electronics = new Electronics(
                "Laptop Dell",
                "Laptop văn phòng",
                "Dell",
                12
        );

        Product original = createProduct(electronics);

        Product restored = restoreProduct(original);

        // Kiểm tra thông tin chung của sản phẩm.
        assertProductInformation(original, restored);

        // Kiểm tra Jackson đã khôi phục đúng lớp Electronics.
        assertInstanceOf(Electronics.class, restored.getItem());

        Electronics restoredElectronics =
                (Electronics) restored.getItem();

        // Kiểm tra các thuộc tính riêng của Electronics.
        assertEquals("Dell", restoredElectronics.getBrand());
        assertEquals(12, restoredElectronics.getWarrantyMonths());
    }

    // TEST 2: Kiểm tra khả năng khôi phục Art.
    @Test
    void testArtSerialization() throws Exception {
        Art art = new Art(
                "Tranh phong cảnh",
                "Tranh dùng để trang trí",
                "Test Artist",
                2020,
                "Sơn dầu"
        );

        Product original = createProduct(art);

        Product restored = restoreProduct(original);

        assertProductInformation(original, restored);

        // Kiểm tra Jackson đã khôi phục đúng lớp Art.
        assertInstanceOf(Art.class, restored.getItem());

        Art restoredArt = (Art) restored.getItem();

        // Kiểm tra các thuộc tính riêng của Art.
        assertEquals("Test Artist", restoredArt.getArtist());
        assertEquals(2020, restoredArt.getYearCreated());
        assertEquals("Sơn dầu", restoredArt.getMedium());
    }

    // TEST 3: Kiểm tra khả năng khôi phục Vehicle.
    @Test
    void testVehicleSerialization() throws Exception {
        Vehicle vehicle = new Vehicle(
                "Xe Honda",
                "Xe máy đã qua sử dụng",
                "Honda",
                2022,
                1250.75
        );

        Product original = createProduct(vehicle);

        Product restored = restoreProduct(original);

        assertProductInformation(original, restored);

        // Kiểm tra Jackson đã khôi phục đúng lớp Vehicle.
        assertInstanceOf(Vehicle.class, restored.getItem());

        Vehicle restoredVehicle = (Vehicle) restored.getItem();

        // Kiểm tra các thuộc tính riêng của Vehicle.
        assertEquals("Honda", restoredVehicle.getBrand());
        assertEquals(2022, restoredVehicle.getManufactureYear());

        // Kiểm tra số km đã đi không bị mất phần thập phân.
        assertEquals(1250.75, restoredVehicle.getOdo(), 0.000001);
    }

    // TEST 4: Kiểm tra khả năng khôi phục danh sách sản phẩm.
    @Test
    void testProductListSerialization() throws Exception {
        Product electronics = createProduct(
                new Electronics(
                        "Laptop",
                        "Laptop Dell",
                        "Dell",
                        12
                )
        );

        Product art = createProduct(
                new Art(
                        "Tranh",
                        "Tranh phong cảnh",
                        "Test Artist",
                        2020,
                        "Sơn dầu"
                )
        );

        Product vehicle = createProduct(
                new Vehicle(
                        "Xe máy",
                        "Xe Honda",
                        "Honda",
                        2022,
                        1250.75
                )
        );

        // Mỗi sản phẩm có một ID riêng.
        electronics.setId("P001");
        art.setId("P002");
        vehicle.setId("P003");

        List<Product> originalProducts = List.of(
                electronics,
                art,
                vehicle
        );

        // Chuyển toàn bộ danh sách thành JSON.
        String json = mapper.writeValueAsString(originalProducts);

        // Khôi phục danh sách tương tự cách Repository đọc dữ liệu.
        List<Product> restoredProducts = mapper.readValue(
                json,
                new TypeReference<List<Product>>() {}
        );

        // Kiểm tra số lượng sản phẩm.
        assertEquals(3, restoredProducts.size());

        // Kiểm tra thông tin của từng sản phẩm.
        for (int i = 0; i < originalProducts.size(); i++) {
            assertProductInformation(
                    originalProducts.get(i),
                    restoredProducts.get(i)
            );
        }

        // Kiểm tra kiểu vật phẩm của từng sản phẩm.
        assertInstanceOf(
                Electronics.class,
                restoredProducts.get(0).getItem()
        );

        assertInstanceOf(
                Art.class,
                restoredProducts.get(1).getItem()
        );

        assertInstanceOf(
                Vehicle.class,
                restoredProducts.get(2).getItem()
        );
    }

    // TEST 5: Kiểm tra trường hợp loại vật phẩm không hợp lệ.
    @Test
    void testInvalidItemType() throws Exception {
        Product product = createProduct(
                new Electronics(
                        "Laptop",
                        "Laptop Dell",
                        "Dell",
                        12
                )
        );

        // Chuyển Product thành cấu trúc JSON có thể chỉnh sửa.
        ObjectNode json = mapper.valueToTree(product);

        ObjectNode item = (ObjectNode) json.get("item");

        // Thay loại vật phẩm bằng một loại không tồn tại.
        item.put("itemType", "Unknown");

        // Jackson phải báo lỗi khi không xác định được lớp con.
        assertThrows(
                InvalidTypeIdException.class,
                () -> mapper.readValue(json.toString(), Product.class)
        );
    }

    // TEST 6: Kiểm tra trường hợp giá khởi điểm không hợp lệ.
    @Test
    void testInvalidStartingPrice() throws Exception {
        Product product = createProduct(
                new Electronics(
                        "Laptop",
                        "Laptop Dell",
                        "Dell",
                        12
                )
        );

        ObjectNode json = mapper.valueToTree(product);

        // Thay giá khởi điểm bằng một giá trị âm.
        json.put("startingPrice", -100);

        // Kiểm tra ngoại lệ khi Jackson gọi constructor.
        ValueInstantiationException exception = assertThrows(
                ValueInstantiationException.class,
                () -> mapper.readValue(json.toString(), Product.class)
        );

        // Kiểm tra nguyên nhân thực sự gây ra ngoại lệ.
        assertInstanceOf(
                IllegalArgumentException.class,
                exception.getCause()
        );

        assertEquals(
                "Invalid starting price",
                exception.getCause().getMessage()
        );
    }

    // TEST 7: Kiểm tra trường hợp tình trạng vật phẩm bằng null.
    @Test
    void testNullCondition() throws Exception {
        Product product = createProduct(
                new Electronics(
                        "Laptop",
                        "Laptop Dell",
                        "Dell",
                        12
                )
        );

        ObjectNode json = mapper.valueToTree(product);

        // Thay tình trạng vật phẩm bằng null.
        json.putNull("condition");

        // Constructor phải từ chối tình trạng không hợp lệ.
        ValueInstantiationException exception = assertThrows(
                ValueInstantiationException.class,
                () -> mapper.readValue(json.toString(), Product.class)
        );

        // Kiểm tra nguyên nhân thực sự gây ra ngoại lệ.
        assertInstanceOf(
                IllegalArgumentException.class,
                exception.getCause()
        );

        assertEquals(
                "Invalid condition",
                exception.getCause().getMessage()
        );
    }
}