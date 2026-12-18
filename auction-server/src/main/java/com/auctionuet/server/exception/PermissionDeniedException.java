//Báo lỗi khi người dùng đã đăng nhập hợp lệ nhưng không có quyền làm việc đó.

package com.auctionuet.server.exception;

public class PermissionDeniedException extends RuntimeException {
    public PermissionDeniedException(String message) {
        super(message);
    }
}
