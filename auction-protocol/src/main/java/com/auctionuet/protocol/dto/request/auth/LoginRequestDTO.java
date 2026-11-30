package com.auctionuet.protocol.dto.request.auth;

import com.auctionuet.protocol.enums.UserRole;

public class LoginRequestDTO {
    private String username;
    private String password;

    // Constructor mặc định bắt buộc cho Gson deserialize
    public LoginRequestDTO() {
    }

    public LoginRequestDTO(String username, String password, String fullname, String email, String role) {
        this.username = username;
        this.password = password;

    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
