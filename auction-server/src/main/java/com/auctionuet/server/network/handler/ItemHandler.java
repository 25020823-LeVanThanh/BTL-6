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
import java.util.function.BiFunction;
import java.math.BigDecimal;

import com.auctionuet.server.model.User;
import com.auctionuet.server.model.Category;
import com.auctionuet.server.model.Item;
import com.auctionuet.server.model.Product;
import com.auctionuet.server.model.ProductStatus;
import com.auctionuet.server.model.Auction;
import com.auctionuet.server.service.AuctionService;
import com.auctionuet.server.service.SessionService;
import com.auctionuet.server.service.PermissionService;
import com.auctionuet.server.service.CategoryService;
import com.auctionuet.server.service.ProductService;
import com.auctionuet.server.service.StockService;
import org.springframework.beans.factory.annotation.Autowired;
import com.auctionuet.server.factory.ItemFactory;
import com.auctionuet.server.mapper.ItemMapper;
import com.auctionuet.protocol.Request;
import com.auctionuet.protocol.Response;
import com.auctionuet.protocol.dto.response.item.ItemDTO;
import com.auctionuet.protocol.dto.response.admin.ItemApprovalSettingsDTO;
import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import com.auctionuet.protocol.dto.request.item.CreateItemRequestDTO;
import com.auctionuet.protocol.dto.request.item.ItemIdRequestDTO;
import com.auctionuet.protocol.dto.request.admin.UpdateItemApprovalStatusRequestDTO;
import com.auctionuet.protocol.dto.request.admin.UpdateItemApprovalSettingsRequestDTO;
import com.auctionuet.protocol.enums.ItemApprovalStatus;

@Component
public class ItemHandler {
    private final SessionService sessionService;                // Xác thực người dùng thông qua token
    private final PermissionService permissionService;          // Kiểm tra quyền thực hiện yêu cầu
    private final CategoryService categoryService;              // Tìm danh mục của vật phẩm
    private final ProductService productService;                // Xử lý nghiệp vụ sản phẩm
    private final AuctionService auctionService;                // Xử lý nghiệp vụ phiên đấu giá
    private final StockService stockService;                    // Ghi lịch sử nhập hàng (có thể null trong test)

    public ItemHandler(SessionService sessionService,
                       PermissionService permissionService,
                       CategoryService categoryService,
                       ProductService productService,
                       AuctionService auctionService) {
        this(sessionService, permissionService, categoryService, productService, auctionService, null);
    }

    // Constructor
    @Autowired
    public ItemHandler(SessionService sessionService,
                       PermissionService permissionService,
                       CategoryService categoryService,
                       ProductService productService,
                       AuctionService auctionService,
                       StockService stockService) {
        this.stockService = stockService;
        this.sessionService = sessionService;
        this.permissionService = permissionService;
        this.categoryService = categoryService;
        this.productService = productService;
        this.auctionService = auctionService;
    }

    // Xác thực người dùng thông qua token
    private User authenticateUser(String token) {
        if(token == null || token.isBlank()) {
            throw new SecurityException("Invalid token");
        }
        // Tìm người dùng tương ứng với token
        Optional<User> existingUser = sessionService.getUserByToken(token);
        if(existingUser.isPresent()) {
            User currentUser = existingUser.get();
            // Kiểm tra tài khoản có đang hoạt động không
            if(currentUser.getAccount() == null || !currentUser.getAccount().isActive()) {
                throw new SecurityException("User account is not active");
            }
            return currentUser;
        }
        else {
            throw new SecurityException("Invalid token");
        }
    }

    // Xác thực và kiểm tra quyền Admin
    private User authenticateAdmin(String token) {
        User currentUser = authenticateUser(token);
        if(permissionService.isAdmin(currentUser) == false) {
            throw new SecurityException("Admin permission required");
        }
        return currentUser;
    }

    // Xử lý yêu cầu đăng vật phẩm từ Client
    public Response createItem(Request request) {
        if (request == null) {
            throw new IllegalArgumentException("Invalid request");
        }
        User currentUser = authenticateUser(request.getToken());
        if(permissionService.canCreateProduct(currentUser) == false) {
            throw new SecurityException("Current user does not have permission to create item");
        }
        CreateItemRequestDTO dto = request.getDataAs(CreateItemRequestDTO.class);   // Chuyển dữ liệu trong Request thành DTO
        ItemFactory factory = ItemFactory.fromDto(dto);                             // Lựa chọn Factory phù hợp với loại vật phẩm
        Item item = factory.createItem();                                           // Tạo đối tượng vật phẩm

        // Xác định tên danh mục dựa trên loại vật phẩm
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
        // Tìm danh mục tương ứng với vật phẩm
        Category category = categoryService.getCategoryByName(categoryName);
        // Chuyển giá khởi điểm sang BigDecimal
        BigDecimal startingPrice = BigDecimal.valueOf(dto.getStartingPrice());
        // Tạo đối tượng sản phẩm
        Product product = new Product(
                item,
                category,
                currentUser,
                ProductStatus.PENDING,
                startingPrice,
                dto.getCondition(),
                dto.getImageUrl()
        );
        product.setQuantity(dto.getQuantity());
        Product savedProduct = productService.createProduct(product);       // Lưu sản phẩm thông qua ProductService
        if (stockService != null) {
            stockService.recordInitial(savedProduct);
        }
        ItemDTO itemDTO = ItemMapper.toDto(savedProduct);                   // Chuyển sản phẩm đã lưu thành DTO để gửi cho Client
        return Response.ok(itemDTO);
    }

    // Lấy danh sách vật phẩm của người dùng hiện tại
    public Response getMyItems(Request request) {
        if(request == null) {
            throw new IllegalArgumentException("Invalid request");
        }
        User currentUser = authenticateUser(request.getToken());            // Xác thực người dùng
        // Lấy danh sách sản phẩm của người dùng
        List<Product> products = productService.getProductsBySellerId(currentUser.getId());
        List<ItemDTO> itemDTOs = new ArrayList<>();                         // Khởi tạo danh sách DTO để gửi về Client
        for (Product product : products) {
            ItemDTO itemDTO = ItemMapper.toDto(product);
            itemDTOs.add(itemDTO);
        }
        return Response.ok(itemDTOs);       // ok(): Phương thức static dùng để tạo phản hồi thành công theo API đang sử dụng
    }

    // Xử lý yêu cầu xóa vật phẩm của người dùng.
    public Response deleteItem(Request request) {
        if(request == null) {
            throw new IllegalArgumentException("Invalid request");
        }
        User currentUser = authenticateUser(request.getToken());
        ItemIdRequestDTO dto = request.getDataAs(ItemIdRequestDTO.class);   // Chuyển dữ liệu trong Request thành DTO
        if (dto == null) {
            throw new IllegalArgumentException("Invalid DTO");
        }
        dto.validate();
        String itemId = dto.getItemId();
        productService.deleteProduct(itemId, currentUser.getId());          // Xóa sản phẩm có kiểm tra quyền sở hữu

        return Response.ok(null);
    }

    public Response updateItem(Request request) {
        if (request == null) {
            throw new IllegalArgumentException("Invalid request");
        }
        User currentUser = authenticateUser(request.getToken());

        String itemId = request.getDataString("itemId");
        if (itemId == null || itemId.isBlank()) {
            itemId = request.getDataString("id");
        }
        if (itemId == null || itemId.isBlank()) {
            throw new IllegalArgumentException("Thiếu itemId cần cập nhật");
        }

        Product updateData = request.getDataAs(Product.class);
        if (updateData == null) {
            throw new IllegalArgumentException("Dữ liệu cập nhật không hợp lệ");
        }

        Product updatedProduct = productService.updateProduct(itemId, updateData, currentUser.getId());
        return Response.ok(ItemMapper.toDto(updatedProduct));
    }

    // Lấy danh sách vật phẩm đang chờ xét duyệt
    public Response getItemsForApproval(Request request) {
        if(request == null) {
            throw new IllegalArgumentException("Invalid request");
        }
        authenticateAdmin(request.getToken());
        List<Product> products = productService.getProductsForApproval();
        List<ItemDTO> itemDTOs = new ArrayList<>();
        for (Product product : products) {
            ItemDTO itemDTO = ItemMapper.toDto(product);
            itemDTOs.add(itemDTO);
        }
        return Response.ok(itemDTOs);
    }

    // Xử lý yêu cầu duyệt hoặc từ chối vật phẩm
    public Response updateItemApprovalStatus(Request request) {
        if (request == null) {
            throw new IllegalArgumentException("Invalid request");
        }
        authenticateAdmin(request.getToken());
        UpdateItemApprovalStatusRequestDTO dto = request.getDataAs(UpdateItemApprovalStatusRequestDTO.class);
        // Kiểm tra dữ liệu DTO
        if (dto == null) {
            throw new IllegalArgumentException("Invalid DTO");
        }
        dto.validate();

        String itemId = dto.getItemId();
        ItemApprovalStatus status = dto.getStatus();

        // Xác định vật phẩm được duyệt hay bị từ chối
        Product updatedProduct;
        if (status == ItemApprovalStatus.APPROVED) {
            updatedProduct = productService.approveProduct(itemId);
        }
        else if (status == ItemApprovalStatus.REJECTED) {
            updatedProduct = productService.rejectProduct(itemId);
        }
        else {
            throw new IllegalArgumentException("Invalid approval status");
        }

        // Chuyển sản phẩm đã cập nhật thành DTO để gửi về Client
        ItemDTO itemDTO = ItemMapper.toDto(updatedProduct);
        return Response.ok(itemDTO);
    }

    // Lấy cài đặt xét duyệt vật phẩm của hệ thống
    public Response getItemApprovalSettings(Request request) {
        if (request == null) {
            throw new IllegalArgumentException("Invalid request");
        }
        authenticateAdmin(request.getToken());

        // Lấy trạng thái bật hoặc tắt xét duyệt hiện tại
        boolean enabled = productService.isItemApprovalEnabled();

        // Tạo DTO chứa cài đặt xét duyệt để gửi về Client
        ItemApprovalSettingsDTO dto = new ItemApprovalSettingsDTO(enabled);
        return Response.ok(dto);
    }

    // Xử lý yêu cầu thay đổi cài đặt xét duyệt vật phẩm
    public Response updateItemApprovalSettings(Request request) {
        if (request == null) {
            throw new IllegalArgumentException("Invalid request");
        }
        authenticateAdmin(request.getToken());
        // Chuyển dữ liệu trong Request thành DTO
        UpdateItemApprovalSettingsRequestDTO dto = request.getDataAs(UpdateItemApprovalSettingsRequestDTO.class);
        if (dto == null) {
            throw new IllegalArgumentException("Invalid DTO");
        }
        dto.validate();

        // Thay đổi chế độ xét duyệt vật phẩm
        productService.setItemApprovalEnabled(dto.getEnabled());

        // Lấy cài đặt sau khi cập nhật
        boolean enabled = productService.isItemApprovalEnabled();
        ItemApprovalSettingsDTO settingsDTO = new ItemApprovalSettingsDTO(enabled);

        return Response.ok(settingsDTO);
    }

    // Lấy danh sách các phiên đấu giá của vật phẩm
    private List<Auction> findItemAuctions(String itemId) {
        List<Auction> auctions = auctionService.listAll();      // Lấy toàn bộ các phiên đấu giá
        List<Auction> itemAuctions = new ArrayList<>();

        // Duyệt qua các phiên đấu giá và tìm phiên có ID vật phẩm tương ứng
        for (Auction auction : auctions) {
            if (itemId.equals(auction.getProductId())) {
                itemAuctions.add(auction);
            }
        }
        return itemAuctions;
    }

    // Lấy lịch sử đấu giá của vật phẩm
    public Response getItemAuctionHistory(Request request, BiFunction<Auction, User, AuctionDTO> auctionMapper) {
        if (request == null) {
            throw new IllegalArgumentException("Invalid request");
        }
        User currentUser = authenticateUser(request.getToken());

        ItemIdRequestDTO dto = request.getDataAs(ItemIdRequestDTO.class);
        if (dto == null) {
            throw new IllegalArgumentException("Invalid DTO");
        }
        dto.validate();
        String itemId = dto.getItemId();

        Product product = productService.getProductById(itemId);        // Tìm sản phẩm tương ứng với ID vật phẩm

        if (permissionService.isAdmin(currentUser) == false) {
            if (product.getSeller() == null ||
                    currentUser.getId() == null ||
                    currentUser.getId().equals(product.getSeller().getId()) == false) {
                throw new SecurityException("Current user does not have permission to view item history");
            }
        }

        // Lấy danh sách các phiên đấu giá của vật phẩm
        List<Auction> itemAuctions = findItemAuctions(itemId);
        List<AuctionDTO> auctionDTOs = new ArrayList<>();

        // Chuyển từng phiên đấu giá thành DTO để gửi về Client
        for (Auction auction : itemAuctions) {
            AuctionDTO auctionDTO = auctionMapper.apply(auction, currentUser);
            auctionDTOs.add(auctionDTO);
        }

        return Response.ok(auctionDTOs);
    }
}
