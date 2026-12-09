/* VAI TRÒ FILE:
- Kiểm tra ItemFactory lựa chọn đúng Factory dựa vào loại vật phẩm.
- Kiểm tra khả năng tạo Electronics, Art và Vehicle từ DTO.
- Kiểm tra khả năng chuyển đổi dữ liệu trong extraFields.
- Đảm bảo Factory từ chối dữ liệu vật phẩm không hợp lệ.
 */

package com.auctionuet.server.factory;

import com.auctionuet.protocol.dto.request.item.CreateItemRequestDTO;
import com.auctionuet.protocol.enums.ItemType;
import com.auctionuet.protocol.enums.ItemCondition;

import com.auctionuet.server.model.Item;
import com.auctionuet.server.model.Electronics;
import com.auctionuet.server.model.Art;
import com.auctionuet.server.model.Vehicle;

import org.junit.jupiter.api.Test;

import java.time.Year;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class ItemFactoryTest {

    // Tạo DTO mẫu chứa các thông tin chung của vật phẩm
    private CreateItemRequestDTO createSampleDTO(ItemType type, Map<String, Object> extraFields) {
        CreateItemRequestDTO dto = new CreateItemRequestDTO();

        dto.setType(type);
        dto.setName("Test Item");
        dto.setDescription("Test Description");
        dto.setStartingPrice(1000000);
        dto.setCondition(ItemCondition.GOOD);
        dto.setImageUrl("https://example.com/item.jpg");
        dto.setExtraFields(extraFields);

        return dto;
    }

    // Tạo DTO hợp lệ cho đồ điện tử để sử dụng lại
    private CreateItemRequestDTO createElectronicsDTO() {
        return createSampleDTO(
                ItemType.ELECTRONICS,
                Map.of(
                        "brand", "Dell",
                        "warrantyMonths", 12
                )
        );
    }

    // Kiểm tra các thông tin chung được chuyển từ DTO sang Item
    private void assertCommonInformation(CreateItemRequestDTO dto, Item item) {
        assertEquals(dto.getName().trim(), item.getName());
        assertEquals(dto.getDescription().trim(), item.getDescription());
    }


    /// ==================== ELECTRONICS ====================

    /// TEST 1: Tạo đồ điện tử từ DTO hợp lệ
    @Test
    void testCreateElectronics() {
        CreateItemRequestDTO dto = createElectronicsDTO();
        ItemFactory factory = ItemFactory.fromDto(dto);

        // Kiểm tra Factory được lựa chọn có đúng không
        assertInstanceOf(ElectronicsFactory.class, factory);

        Item item = factory.createItem();

        // Kiểm tra đối tượng được tạo có đúng lớp không
        assertInstanceOf(Electronics.class, item);
        Electronics electronics = (Electronics) item;
        assertCommonInformation(dto, electronics);

        // Kiểm tra các thuộc tính riêng của đồ điện tử
        assertEquals("Electronics", electronics.getItemType());
        assertEquals("Dell", electronics.getBrand());
        assertEquals(12, electronics.getWarrantyMonths());
    }

    /// TEST 2: Số tháng bảo hành được gửi dưới dạng String
    @Test
    void testCreateElectronicsWithStringWarranty() {
        CreateItemRequestDTO dto = createSampleDTO(
                ItemType.ELECTRONICS,
                Map.of(
                        "brand", "  ASUS  ",
                        "warrantyMonths", " 24 "
                )
        );
        Item item = ItemFactory.fromDto(dto).createItem();
        assertInstanceOf(Electronics.class, item);
        Electronics electronics = (Electronics) item;

        // Kiểm tra khả năng loại bỏ khoảng trắng
        assertEquals("ASUS", electronics.getBrand());

        // Kiểm tra String đã được chuyển thành int
        assertEquals(24, electronics.getWarrantyMonths());
    }


    /// ==================== ART ====================

    /// TEST 3: Tạo tác phẩm nghệ thuật từ DTO hợp lệ.
    @Test
    void testCreateArt() {
        CreateItemRequestDTO dto = createSampleDTO(
                ItemType.ART,
                Map.of(
                        "artist", "Test Artist",
                        "yearCreated", 2020,
                        "medium", "Sơn dầu"
                )
        );

        ItemFactory factory = ItemFactory.fromDto(dto);
        assertInstanceOf(ArtFactory.class, factory);

        Item item = factory.createItem();
        assertInstanceOf(Art.class, item);

        Art art = (Art) item;
        assertCommonInformation(dto, art);

        // Kiểm tra các thuộc tính riêng của tác phẩm
        assertEquals("Art", art.getItemType());
        assertEquals("Test Artist", art.getArtist());
        assertEquals(2020, art.getYearCreated());
        assertEquals("Sơn dầu", art.getMedium());
    }

    /// TEST 4: Tạo tác phẩm không có tên nghệ sĩ.
    @Test
    void testCreateArtWithoutArtist() {
        CreateItemRequestDTO dto = createSampleDTO(
                ItemType.ART,
                Map.of(
                        "yearCreated", " 2021 ",
                        "medium", "  Màu nước  "
                )
        );

        Item item = ItemFactory.fromDto(dto).createItem();
        assertInstanceOf(Art.class, item);
        Art art = (Art) item;

        // Nếu không nhập nghệ sĩ thì dùng tên mặc định
        assertEquals("Unknown artist", art.getArtist());

        // Kiểm tra chuyển đổi năm và chuẩn hóa chất liệu
        assertEquals(2021, art.getYearCreated());
        assertEquals("Màu nước", art.getMedium());
    }


    /// ==================== VEHICLE ====================

    /// TEST 5: Tạo phương tiện từ DTO hợp lệ
    @Test
    void testCreateVehicle() {
        CreateItemRequestDTO dto = createSampleDTO(
                ItemType.VEHICLE,
                Map.of(
                        "brand", "Honda",
                        "manufactureYear", 2022,
                        "odo", 1250.75
                )
        );

        ItemFactory factory = ItemFactory.fromDto(dto);
        assertInstanceOf(VehicleFactory.class, factory);

        Item item = factory.createItem();
        assertInstanceOf(Vehicle.class, item);

        Vehicle vehicle = (Vehicle) item;
        assertCommonInformation(dto, vehicle);

        // Kiểm tra các thuộc tính riêng của phương tiện
        assertEquals("Vehicle", vehicle.getItemType());
        assertEquals("Honda", vehicle.getBrand());
        assertEquals(2022, vehicle.getManufactureYear());

        // Đảm bảo số km không bị mất phần thập phân
        assertEquals(1250.75, vehicle.getOdo(), 0.000001);
    }

    /// TEST 6: Tạo phương tiện không có tên hãng xe
    @Test
    void testCreateVehicleWithoutBrand() {
        CreateItemRequestDTO dto = createSampleDTO(
                ItemType.VEHICLE,
                Map.of(
                        "manufactureYear", " 2023 ",
                        "odo", " 3500.25 "
                )
        );

        Item item = ItemFactory.fromDto(dto).createItem();
        assertInstanceOf(Vehicle.class, item);
        Vehicle vehicle = (Vehicle) item;

        // Nếu không nhập hãng xe thì dùng tên mặc định
        assertEquals("Unknown brand", vehicle.getBrand());

        // Kiểm tra chuyển đổi String thành int và double
        assertEquals(2023, vehicle.getManufactureYear());
        assertEquals(3500.25, vehicle.getOdo(), 0.000001);
    }


    /// ==================== INVALID DTO ====================

    /// TEST 7: Không cho phép DTO bằng null
    @Test
    void testNullDTO() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> ItemFactory.fromDto(null)
        );

        assertEquals("Invalid DTO", exception.getMessage());
    }

    /// TEST 8: Không cho phép loại vật phẩm bằng null
    @Test
    void testNullItemType() {
        CreateItemRequestDTO dto = createElectronicsDTO();
        dto.setType(null);
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> ItemFactory.fromDto(dto));
        assertEquals("Invalid item type", exception.getMessage());
    }

    /// TEST 9: Không cho phép tên vật phẩm không hợp lệ
    @Test
    void testInvalidItemName() {
        CreateItemRequestDTO dto = createElectronicsDTO();
        dto.setName("   ");
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> ItemFactory.fromDto(dto));

        assertEquals("Invalid item name", exception.getMessage());
    }

    /// TEST 10: Không cho phép giá khởi điểm không hợp lệ.
    @Test
    void testInvalidStartingPrice() {
        CreateItemRequestDTO dto = createElectronicsDTO();

        double[] invalidPrices = {
                0,
                -100,
                Double.NaN,
                Double.POSITIVE_INFINITY,
                Double.NEGATIVE_INFINITY
        };

        // Kiểm tra lần lượt các giá trị không hợp lệ
        for (double price : invalidPrices) {
            dto.setStartingPrice(price);
            IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> ItemFactory.fromDto(dto));
            assertEquals("Invalid starting price", exception.getMessage());
        }
    }

    /// TEST 11: Không cho phép tình trạng vật phẩm bằng null
    @Test
    void testNullItemCondition() {
        CreateItemRequestDTO dto = createElectronicsDTO();
        dto.setCondition(null);
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> ItemFactory.fromDto(dto));

        assertEquals("Invalid condition", exception.getMessage());
    }

    /// TEST 12: Không cho phép extraFields bằng null hoặc rỗng
    @Test
    void testInvalidExtraFields() {
        CreateItemRequestDTO dto = createElectronicsDTO();
        dto.setExtraFields(null);
        IllegalArgumentException nullException = assertThrows(IllegalArgumentException.class, () -> ItemFactory.fromDto(dto));

        assertEquals("Invalid extra fields", nullException.getMessage());

        // Kiểm tra thêm trường hợp Map rỗng
        dto.setExtraFields(Map.of());
        IllegalArgumentException emptyException = assertThrows(IllegalArgumentException.class, () -> ItemFactory.fromDto(dto));
        assertEquals("Invalid extra fields", emptyException.getMessage());
    }


    /// ==================== INVALID ELECTRONICS ====================

    /// TEST 13: Không cho phép đồ điện tử thiếu thương hiệu
    @Test
    void testElectronicsWithoutBrand() {
        CreateItemRequestDTO dto = createSampleDTO(
                ItemType.ELECTRONICS,
                Map.of(
                        "warrantyMonths", 12
                )
        );
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> ItemFactory.fromDto(dto));
        assertEquals("Invalid brand", exception.getMessage());
    }

    /// TEST 14: Không cho phép số tháng bảo hành không hợp lệ
    @Test
    void testInvalidWarrantyMonths() {
        Object[] invalidValues = {
                -1,
                12.5,
                "abc",
                "2147483648"
        };

        // Kiểm tra số âm, số lẻ, chuỗi sai và số vượt giới hạn int
        for (Object value : invalidValues) {
            CreateItemRequestDTO dto = createSampleDTO(
                    ItemType.ELECTRONICS,
                    Map.of(
                            "brand", "Dell",
                            "warrantyMonths", value
                    )
            );
            IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> ItemFactory.fromDto(dto));
            assertEquals("Invalid warranty months", exception.getMessage());
        }
    }


    /// ==================== INVALID ART ====================

    /// TEST 15: Không cho phép tác phẩm thiếu chất liệu.
    @Test
    void testArtWithoutMedium() {
        CreateItemRequestDTO dto = createSampleDTO(
                ItemType.ART,
                Map.of(
                        "artist", "Test Artist",
                        "yearCreated", 2020
                )
        );
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> ItemFactory.fromDto(dto));
        assertEquals("Invalid medium", exception.getMessage());
    }

    /// TEST 16: Không cho phép năm tạo tác phẩm không hợp lệ.
    @Test
    void testInvalidYearCreated() {
        int[] invalidYears = {
                0,
                -1,
                Year.now().getValue() + 1
        };

        for (int year : invalidYears) {
            CreateItemRequestDTO dto = createSampleDTO(
                    ItemType.ART,
                    Map.of(
                            "artist", "Test Artist",
                            "yearCreated", year,
                            "medium", "Sơn dầu"
                    )
            );
            IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> ItemFactory.fromDto(dto));
            assertEquals("Invalid year created", exception.getMessage());
        }
    }


    /// ==================== INVALID VEHICLE ====================

    /// TEST 17: Không cho phép số km âm hoặc NaN.
    @Test
    void testInvalidVehicleOdo() {
        double[] invalidValues = {
                -100,
                Double.NaN
        };

        for (double value : invalidValues) {
            CreateItemRequestDTO dto = createSampleDTO(
                    ItemType.VEHICLE,
                    Map.of(
                            "brand", "Honda",
                            "manufactureYear", 2022,
                            "odo", value
                    )
            );
            IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> ItemFactory.fromDto(dto));
            assertEquals("Invalid odo", exception.getMessage());
        }
    }

    /// TEST 18: Không cho phép năm sản xuất là số lẻ.
    @Test
    void testFractionalManufactureYear() {
        CreateItemRequestDTO dto = createSampleDTO(
                ItemType.VEHICLE,
                Map.of(
                        "brand", "Honda",
                        "manufactureYear", 2022.5,
                        "odo", 1000
                )
        );
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> ItemFactory.fromDto(dto));
        assertEquals("Invalid manufacture year", exception.getMessage());
    }
}