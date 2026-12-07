/*  VAI TRÒ FILE:   ProductService.java: Có thể thực hiện những chức năng gì với sản phẩm?
- Định nghĩa các chức năng quản lý sản phẩm
- Các chức năng bao gồm tạo, tìm kiếm theo ID, cập nhật, xóa và lấy danh sách sản phẩm.
 */
package com.auctionuet.server.service;          // Khai báo file ProductService.java thuộc package com.auctionuet.server.service
import com.auctionuet.server.model.Product;     // Import Product để Java biết đang sử dụng Product.java thuộc package com.auctionuet.server.model
import java.util.List;                          // Thư viện về List

public interface ProductService {       // Lớp triển khai ProductService phải cung cấp chức năng được khai báo trong interface này
    /*  4 thao tác CRUD:
    - C - Create: Thêm sản phẩm
    - R - Read: Đọc sản phẩm
    - U - Update: Cập nhật thông tin
    - D - Delete: Xóa sản phẩm
     */
    Product createProduct(Product product);                 // Phương thức giúp tạo sản phẩm mới
    Product getProductById(String id);                      // Phương thức giúp tìm 1 sản phẩm đã có
    Product updateProduct(String id, Product product, String currentUserId);  // Phương thức giúp sửa thông tin của 1 sản phẩm đã có sẵn
    void deleteProduct(String id);                          // Phương thức giúp xóa sản phẩm đã có, sử dụng void do ta không cần trả về giá trị nào
    void deleteProduct(String id, String currentUserId);    // Overloading
    List<Product> getAllProducts();                         // Phương thức giúp lấy danh sách các sản phẩm, trả về các phần tử kiểu Product
    List<Product> getProductsBySellerId(String sellerId);   // Lấy sản phẩm của Seller
    List<Product> getProductsForApproval();                 // Lấy sản phẩm chờ duyệt
    Product approveProduct(String id);                      // Admin duyệt sản phẩm từ trạng thái PENDING sang ACTIVE
    Product rejectProduct(String id);                       // Admin từ chối xét duyệt sản phẩm
    boolean isItemApprovalEnabled();                        // Nhận trạng thái xét duyệt mới và cập nhật cài đặt của hệ thống
    void setItemApprovalEnabled(boolean enabled);           // 	Thay đổi chế độ xét duyệt

}
