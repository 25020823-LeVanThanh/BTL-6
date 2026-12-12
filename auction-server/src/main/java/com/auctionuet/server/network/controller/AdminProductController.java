package com.auctionuet.server.network.controller;

import com.auctionuet.server.service.ProductService;
import com.auctionuet.server.service.SessionService;
import com.auctionuet.server.service.PermissionService;
import com.auctionuet.server.model.Product;
import com.auctionuet.server.model.User;

import com.auctionuet.server.mapper.ItemMapper;
import com.auctionuet.protocol.dto.response.item.ItemDTO;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;


@RestController
@RequestMapping("/api/admin/products")
public class AdminProductController {
    private final ProductService productService;
    private final SessionService sessionService;
    private final PermissionService permissionService;

    // Constructor
    public AdminProductController(ProductService productService, SessionService sessionService, PermissionService permissionService) {
        this.productService = productService;
        this.sessionService = sessionService;
        this.permissionService = permissionService;
    }

    // Xác thực người dùng và kiểm tra quyền Admin
    private User authenticateAdmin(String authHeader) {
        if(authHeader == null || authHeader.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        String token;
        // Tách token khỏi Authorization Header
        if(authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7).trim();
        }
        else {
            token = authHeader.trim();
        }
        if(token.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid token");
        }
        Optional<User> existingUser = sessionService.getUserByToken(token);
        if(existingUser.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid token");
        }
        User currentUser = existingUser.get();
        if(currentUser.getAccount() == null || !currentUser.getAccount().isActive()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User account is not active");
        }
        if(!permissionService.isAdmin(currentUser)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin permission required");
        }
        return currentUser;
    }

    // Xóa sản phẩm
    @DeleteMapping("/{id}")
    public void deleteProduct(@PathVariable String id, @RequestHeader(value = "Authorization", required = false) String authHeader) {
        // Kiểm tra quyền Admin trước khi xóa sản phẩm
        authenticateAdmin(authHeader);
        // Service kiểm tra sản phẩm có phiên đấu giá liên quan hay không
        productService.deleteProduct(id);
    }

    @PutMapping("/{id}/approve")    // PutMapping: Nhận yêu cầu HTTP PUT.
    public ItemDTO approveProduct(@PathVariable String id, @RequestHeader(value = "Authorization", required = false) String authHeader) {
        // Kiểm tra quyền Admin trước khi duyệt sản phẩm
        authenticateAdmin(authHeader);
        Product product = productService.approveProduct(id);
        // Chuyển Product thành DTO để tránh gửi dữ liệu nội bộ
        return ItemMapper.toDto(product);
    }
}
