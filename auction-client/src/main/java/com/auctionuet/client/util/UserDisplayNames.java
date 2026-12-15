package com.auctionuet.client.util;

import com.auctionuet.protocol.dto.response.user.UserDTO;
import com.auctionuet.protocol.enums.UserRole;

/** Hiển thị họ tên công khai; BIDDER kèm id trong ngoặc. */
public final class UserDisplayNames {
    private UserDisplayNames() {
    }

    public static String of(UserDTO user) {
        if (user == null) {
            return "Chưa rõ";
        }
        if (user.getRole() == UserRole.ADMIN) {
            return "admin";
        }
        String name = fullName(user);
        if (user.getRole() == UserRole.BIDDER && user.getId() != null && !user.getId().isBlank()) {
            return name + " (" + user.getId() + ")";
        }
        return name;
    }

    public static String fullName(UserDTO user) {
        if (user == null) {
            return "Chưa rõ";
        }
        if (user.getFullName() != null && !user.getFullName().isBlank()) {
            return user.getFullName().trim();
        }
        if (user.getUsername() != null && !user.getUsername().isBlank()) {
            return user.getUsername().trim();
        }
        return "Chưa rõ";
    }
}
