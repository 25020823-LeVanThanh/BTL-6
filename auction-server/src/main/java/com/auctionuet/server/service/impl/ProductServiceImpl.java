/*  VAI TRÒ CỦA FILE: ProductServiceImpl.java: Thực hiện các chức năng đó như thế nào?
- Viết cách các phương thức trong file ProductService.java hoạt động.
- Quy trình:
   + ProductController: Nhận yêu cầu tạo, sửa, tìm sản phẩm
   + ProductServiceImpl: Kiểm tra dữ liệu và xử lý quy tắc nghiệp vụ
   + ProductRepository: Truy xuất và lưu trữ sản phẩm
 */

package com.auctionuet.server.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;

import com.auctionuet.server.model.Product;
import com.auctionuet.server.service.ProductService;
import com.auctionuet.server.repository.ProductRepository;
import com.auctionuet.server.repository.AuctionRepository;
import com.auctionuet.server.exception.ProductNotFoundException;
import com.auctionuet.server.model.ProductStatus;
import com.auctionuet.protocol.enums.ItemApprovalStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;
import java.math.BigDecimal;


@Service
public class ProductServiceImpl implements ProductService {
    private final ProductRepository productRepository;
    private final AuctionRepository auctionRepository;
    private static final String APPROVAL_KEY = "itemApprovalEnabled";
    private final Preferences approvalPreferences;

    private volatile boolean itemApprovalEnabled = true;
    // Sử dụng volatile để đồng bộ hóa khả năng quan sát của các luồng, đảm bảo các luồng đều nhìn thấy giá trị mới cập nhật

    // Constructor
    @Autowired
    public ProductServiceImpl(ProductRepository productRepository, AuctionRepository auctionRepository) {
        this(
                productRepository,
                auctionRepository,
                Preferences.userRoot().node(
                        System.getProperty("auction.item.approval.preferences.node", "/com/auctionuet/btl6/item-approval")
                )
        );
    }

    // Constructor hỗ trợ truyền nơi lưu cài đặt riêng khi kiểm thử
    ProductServiceImpl(ProductRepository productRepository, AuctionRepository auctionRepository, Preferences approvalPreferences) {
        this.productRepository = productRepository;
        this.auctionRepository = auctionRepository;
        this.approvalPreferences = approvalPreferences;
        try {
            approvalPreferences.sync();
            itemApprovalEnabled = approvalPreferences.getBoolean(APPROVAL_KEY, true);
        }
        catch (BackingStoreException e) {
            throw new IllegalStateException("Cannot load item approval settings", e);
        }
    }

    @Override
    public Product createProduct(Product product) {
        if (product == null) {
            throw new IllegalArgumentException("Invalid product");
        }
        if(product.getId() == null || product.getId().isBlank()) {
            throw new IllegalArgumentException("Invalid product ID");
        }
        if(productRepository.findById(product.getId()).isPresent()) {
            throw new IllegalArgumentException("Product ID already exists");
        }
        if (product.getItem() == null ||
                product.getItem().getName() == null ||
                product.getItem().getName().isBlank()) {
            throw new IllegalArgumentException("Invalid item");
        }
        if (product.getStartingPrice() == null ||
                product.getStartingPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Invalid starting price");
        }
        if (product.getCategory() == null) {
            throw new IllegalArgumentException("Invalid category");
        }
        if (product.getCategory().getId() == null ||
                product.getCategory().getId().isBlank()) {
            throw new IllegalArgumentException("Invalid ID");
        }
        if (product.getSeller() == null) {
            throw new IllegalArgumentException("Invalid seller");
        }
        if(product.getSeller().getId() == null || product.getSeller().getId().isBlank()) {
            throw new IllegalArgumentException("Invalid seller ID");
        }
        if(product.getCondition() == null) {
            throw new IllegalArgumentException("Invalid condition");
        }
        if(product.getCreatedAt() == null) {
            throw new IllegalArgumentException("Invalid create time");
        }

        product.setStatus(ProductStatus.PENDING);

        if (isItemApprovalEnabled()) {                      // Bật xét duyệt: gán trạng thái phù hợp
            product.setApprovalStatus(ItemApprovalStatus.PENDING);
        } else {                                            // Tắt xét duyệt: tự động chấp nhận
            product.setStatus(ProductStatus.ACTIVE);
            product.setApprovalStatus(ItemApprovalStatus.APPROVED);
        }
        return productRepository.save(product);
    }

    @Override
    public Product getProductById(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Invalid ID");
        }
        Optional<Product> result = productRepository.findById(id);
        if (result.isPresent()) {
            return result.get();
        }
        throw new ProductNotFoundException("Product not found: " + id);
    }

    @Override
    public Product updateProduct(String id, Product product, String currentUserId) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Invalid ID");
        }
        if (product == null) {
            throw new IllegalArgumentException("Invalid product");
        }
        if (currentUserId == null || currentUserId.isBlank()) {
            throw new IllegalArgumentException("Invalid current user ID");
        }
        Product existingProduct = getProductById(id);
        if (existingProduct.getSeller() == null) {
            throw new IllegalStateException("Product has no seller");
        }
        String ownerId = existingProduct.getSeller().getId();
        if (ownerId == null || ownerId.isBlank()) {
            throw new IllegalStateException ("Product seller has invalid ID");
        }
        if(!ownerId.equals(currentUserId)) {
            throw new SecurityException("You are not the owner of this product");
        }
        if (existingProduct.getStatus() != ProductStatus.PENDING) {
            throw new IllegalStateException("Only pending products can be updated");
        }
        if(existingProduct.getApprovalStatus() != ItemApprovalStatus.PENDING){
            throw new IllegalStateException("Product is not pending approval");
        }
        if (product.getItem() == null ||
                product.getItem().getName() == null ||
                product.getItem().getName().isBlank()) {
            throw new IllegalArgumentException("Invalid product");
        }
        if(product.getCondition() == null) {
            throw new IllegalArgumentException("Invalid condition");
        }
        if (product.getStartingPrice() == null ||
                product.getStartingPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Invalid starting price");
        }
        if (product.getCategory() == null ||
                product.getCategory().getId() == null ||
                product.getCategory().getId().isBlank()) {
            throw new IllegalArgumentException("Invalid category");
        }

        existingProduct.setItem(product.getItem());
        existingProduct.setStartingPrice(product.getStartingPrice());
        existingProduct.setCategory(product.getCategory());
        existingProduct.setCondition(product.getCondition());
        existingProduct.setImageUrl(product.getImageUrl());

        return productRepository.save(existingProduct);
    }

    @Override
    public void deleteProduct(String id) {      // FIXME: (HÀM CÓ THỂ CẦN XÓA SAU NÀY) Controller phải xác thực quyền ADMIN trước khi gọi
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Invalid ID");
        }
        getProductById(id);
        // Không cho phép xóa sản phẩm đã có phiên đấu giá liên quan
        if (auctionRepository.findByProductId(id).isPresent()) {
            throw new IllegalStateException("Product already has an auction");
        }
        productRepository.deleteById(id);
    }

    @Override
    public void deleteProduct(String id, String currentUserId) {
        if(currentUserId == null || currentUserId.isBlank()) {              // ID đã được kiểm tra trong getProductById(id)
            throw new IllegalArgumentException("Invalid current user ID");
        }
        Product existingProduct = getProductById(id);
        if(existingProduct.getSeller() == null) {
            throw new IllegalStateException("Invalid seller");
        }
        String ownerId = existingProduct.getSeller().getId();
        if (ownerId == null || ownerId.isBlank()) {
            throw new IllegalStateException ("Product seller has invalid ID");
        }
        if(!ownerId.equals(currentUserId)) {
            throw new SecurityException("You are not the owner of this product");
        }
        // Chỉ cho phép xóa sản phẩm đang chờ duyệt hoặc đã được duyệt
        if (existingProduct.getStatus() != ProductStatus.PENDING && existingProduct.getStatus() != ProductStatus.ACTIVE) {
            throw new IllegalStateException("Only pending or active products can be deleted");
        }
        // Không cho phép xóa sản phẩm đã có phiên đấu giá liên quan
        if (auctionRepository.findByProductId(id).isPresent()) {
            throw new IllegalStateException("Product already has an auction");
        }

        productRepository.deleteById(id);
    }

    @Override
    public List<Product> getProductsBySellerId(String sellerId) {
        if(sellerId == null || sellerId.isBlank()) {
            throw new IllegalArgumentException("Invalid seller ID");
        }
        return productRepository.findBySellerId(sellerId);
    }

    @Override
    public List<Product> getProductsForApproval() {
        List<Product> result = new ArrayList<>();
        List<Product> products = getAllProducts();
        for(Product product : products) {
            if(product.getApprovalStatus() == ItemApprovalStatus.PENDING && product.getStatus() == ProductStatus.PENDING) {
                result.add(product);
            }
        }
        return result;
    }

    @Override
    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    @Override
    public Product approveProduct(String id) {
        Product product = getProductById(id);
        if(product.getStatus() != ProductStatus.PENDING) {
            throw new IllegalStateException("Product is not pending");
        }
        if(product.getApprovalStatus() != ItemApprovalStatus.PENDING) {
            throw new IllegalStateException("Product is not pending approval");
        }
        product.setStatus(ProductStatus.ACTIVE);
        product.setApprovalStatus(ItemApprovalStatus.APPROVED);
        return productRepository.save(product);
    }

    @Override
    public Product rejectProduct(String id) {
        Product product = getProductById(id);
        if(product.getStatus() != ProductStatus.PENDING) {
            throw new IllegalStateException("Product is not pending");
        }
        if(product.getApprovalStatus() != ItemApprovalStatus.PENDING) {
            throw new IllegalStateException("Product is not pending approval");
        }
        product.setStatus(ProductStatus.CANCELLED);
        product.setApprovalStatus(ItemApprovalStatus.REJECTED);
        return productRepository.save(product);
    }

    @Override
    public boolean isItemApprovalEnabled() {
        return itemApprovalEnabled;
    }

    @Override
    public synchronized void setItemApprovalEnabled(boolean enabled) {
        boolean oldEnabled = itemApprovalEnabled;
        try {
            approvalPreferences.putBoolean(APPROVAL_KEY, enabled);
            approvalPreferences.flush();
            itemApprovalEnabled = enabled;
        }
        catch (BackingStoreException e) {
            try {
                approvalPreferences.putBoolean(APPROVAL_KEY, oldEnabled);
                approvalPreferences.flush();
            }
            catch (BackingStoreException rollbackError) {
                // Không thêm ngoại lệ nếu cả hai cùng là một đối tượng
                if (e != rollbackError) {
                    e.addSuppressed(rollbackError);
                }
            }
            throw new IllegalStateException("Cannot save item approval settings", e);
        }
    }
}
