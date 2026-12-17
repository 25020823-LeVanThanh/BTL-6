package com.auctionuet.server.repository;
import com.auctionuet.server.model.Role;
import com.auctionuet.server.model.User; // Model User
import java.util.List;
import java.util.Optional;
public interface UserRepository {
    User save(User user); // Thêm mới hoặc cập nhật User (nếu trùng id thì ghi đè)
    Optional<User> findById(String id); // Tìm User theo id
    Optional<User> findByUsername(String username); // Tìm theo login hoặc login#ROLE
    Optional<User> findByUsernameAndRole(String username, Role role);
    List<User> findAll(); // Lấy toàn bộ danh sách User
    void deleteById(String id); // Xóa User theo id
}
