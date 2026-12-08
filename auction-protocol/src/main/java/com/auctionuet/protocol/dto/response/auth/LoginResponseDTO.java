package com.auctionuet.protocol.dto.response.auth;
import com.auctionuet.protocol.dto.response.user.UserDTO;
public class LoginResponseDTO {
    private String token;       // Session ID hoặc JWT token
    private String tokenType;   // Thường là "Bearer"
    private long expiresIn;     // Thời gian hết hạn token (tính bằng giây hoặc ms)
    private UserDTO user;// Thông tin người dùng vừa đăng nhập
    private boolean mustChangePassword;

    public LoginResponseDTO() {
    }

    public LoginResponseDTO(String token, String tokenType, long expiresIn, UserDTO user, boolean mustChangePassword) {
        this.token = token;
        this.tokenType = tokenType;
        this.expiresIn = expiresIn;
        this.user = user;
        this.mustChangePassword = mustChangePassword;
    }

    // Getters và Setters
    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public String getTokenType() { return tokenType; }
    public void setTokenType(String tokenType) { this.tokenType = tokenType; }

    public long getExpiresIn() { return expiresIn; }
    public void setExpiresIn(long expiresIn) { this.expiresIn = expiresIn; }

    public UserDTO getUser() { return user; }
    public void setUser(UserDTO user) { this.user = user; }

    public boolean isMustChangePassword() { return mustChangePassword; }
    public void setMustChangePassword(boolean mustChangePassword) { this.mustChangePassword = mustChangePassword; }
}
