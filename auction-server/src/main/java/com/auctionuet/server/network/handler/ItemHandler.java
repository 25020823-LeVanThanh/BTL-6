/* VAI TRÒ FILE:
- Tiếp nhận và xử lý các yêu cầu liên quan đến vật phẩm từ Client.
- Xác thực người dùng và kiểm tra quyền thực hiện yêu cầu.
- Gọi các Service để xử lý nghiệp vụ và trả kết quả về Client.
 */
package com.auctionuet.server.network.handler;

import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.List;
import java.util.ArrayList;
import java.math.BigDecimal;

import com.auctionuet.server.model.User;
import com.auctionuet.server.model.Category;
import com.auctionuet.server.model.Item;
import com.auctionuet.server.model.Product;
import com.auctionuet.server.model.ProductStatus;
import com.auctionuet.server.factory.ItemFactory;
import com.auctionuet.server.service.SessionService;
import com.auctionuet.server.service.PermissionService;
import com.auctionuet.server.service.CategoryService;
import com.auctionuet.server.service.ProductService;
import com.auctionuet.server.mapper.ItemMapper;
import com.auctionuet.protocol.Request;
import com.auctionuet.protocol.Response;
import com.auctionuet.protocol.dto.response.item.ItemDTO;
import com.auctionuet.protocol.dto.request.item.CreateItemRequestDTO;

@Component
public class ItemHandler {
    // Khai báo các Service cần sử dụng
    private final SessionService sessionService;                // Xác thực người dùng thông qua token
    private final PermissionService permissionService;          // Kiểm tra quyền thực hiện yêu cầu
    private final CategoryService categoryService;              // Tìm danh mục của vật phẩm
    private final ProductService productService;                // Xử lý nghiệp vụ sản phẩm

    // Constructor
    public ItemHandler(SessionService sessionService,
                       PermissionService permissionService,
                       CategoryService categoryService,
                       ProductService productService) {
        this.sessionService = sessionService;
        this.permissionService = permissionService;
        this.categoryService = categoryService;
        this.productService = productService;
    }

    // Xác thực người dùng thông qua token.
    private User authenticateUser(String token) {
        // Kiểm tra token có hợp lệ không.
        if(token == null || token.isBlank()) {
            throw new SecurityException("Invalid token");
        }
        // Tìm người dùng tương ứng với token
        Optional<User> existingUser = sessionService.getUserByToken(token);
        if(existingUser.isPresent()) {
            return existingUser.get();
        }
        else {
            throw new SecurityException("Invalid token");
        }
    }

    // Xử lý yêu cầu đăng vật phẩm từ Client
    public Response createItem(Request request) {
        if(request == null) {
            throw new IllegalArgumentException("Invalid request");
        }
        User currentUser = authenticateUser(request.getToken());
        if(permissionService.canCreateProduct(currentUser) == false) {
            throw new SecurityException("Current user does not have permission to create item");
        }
        CreateItemRequestDTO dto = request.getDataAs(CreateItemRequestDTO.class);   // Chuyển dữ liệu trong Request thành DTO.
        ItemFactory factory = ItemFactory.fromDto(dto);                             // Lựa chọn Factory phù hợp với loại vật phẩm.
        Item item = factory.createItem();                                           // Tạo đối tượng vật phẩm.

        // Xác định tên danh mục dựa trên loại vật phẩm.
        String categoryName;
        switch (dto.getType()) {
            case ELECTRONICS: {
                categoryName = "Electronics";
                break;
            }
            case ART: {
                categoryName = "Art";
                break;
            }
            case VEHICLE: {
                categoryName = "Vehicle";
                break;
            }
            default: {
                throw new IllegalArgumentException("Unsupported item type");
            }
        }
        // Tìm danh mục tương ứng với vật phẩm.
        Category category = categoryService.getCategoryByName(categoryName);
        // Chuyển giá khởi điểm sang BigDecimal.
        BigDecimal startingPrice = BigDecimal.valueOf(dto.getStartingPrice());
        // Tạo đối tượng sản phẩm.
        Product product = new Product(
                item,
                category,
                currentUser,
                ProductStatus.PENDING,
                startingPrice,
                dto.getCondition(),
                dto.getImageUrl()
        );
        Product savedProduct = productService.createProduct(product);       // Lưu sản phẩm thông qua ProductService.
        ItemDTO itemDTO = ItemMapper.toDto(savedProduct);                   // Chuyển sản phẩm đã lưu thành DTO để gửi cho Client.
        return Response.ok(itemDTO);
    }

    // Lấy danh sách vật phẩm của người dùng hiện tại.
    public Response getMyItems(Request request) {
        if(request == null) {
            throw new IllegalArgumentException("Invalid request");
        }
        // Xác thực người dùng.
        User currentUser = authenticateUser(request.getToken());
        // Lấy danh sách sản phẩm của người dùng.
        List<Product> products = productService.getProductsBySellerId(currentUser.getId());
        // Khởi tạo danh sách DTO để gửi về Client.
        List<ItemDTO> itemDTOs = new ArrayList<>();
        for (Product product : products) {
            ItemDTO itemDTO = ItemMapper.toDto(product);
            itemDTOs.add(itemDTO);
        }
        return Response.ok(itemDTOs);
    }
}