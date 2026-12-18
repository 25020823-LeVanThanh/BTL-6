//báo lỗi khi hệ thống không xác nhận được "bạn là ai".

package com.auctionuet.server.exception;

public class AuthenticationException extends RuntimeException {
    public AuthenticationException(String message) {
        super(message);
    }
}
