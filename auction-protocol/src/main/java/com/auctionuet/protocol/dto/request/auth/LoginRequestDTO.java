package com.auctionuet.protocol.dto.request.auth;

import com.auctionuet.protocol.enums.UserRole;
import com.auctionuet.protocol.dto.ValidatableDTO;
public class LoginRequestDTO implements ValidatableDTO {
    private String username;
    private String password;

    // Constructor mặc định bắt buộc cho Gson deserialize
    public LoginRequestDTO() {
    }

    public LoginRequestDTO(String username, String password, String fullname, String email, String role) {
        this.username = username;
        this.password = password;
    }
    @Override
    public void validate() {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Username cannot be empty");
        }
        if (password == null || password.trim().isEmpty()) {
            throw new IllegalArgumentException("Password cannot be empty");
        }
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
