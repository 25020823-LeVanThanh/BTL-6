package com.auctionuet.protocol.dto.response.user;
import com.auctionuet.protocol.enums.UserRole;
public class UserDTO {
    private String id;
    private String username;
    private String fullName;
    private String email;
    private UserRole role;
    private String phoneNumber;
    private String createdAt;

    public UserDTO() {
    }
    public UserDTO(String id, String username, UserRole role) {
        this(id, username, null, null, role);
    }
    public UserDTO(String id, String username, String fullName, String email, UserRole role) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.phoneNumber = phoneNumber;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public UserRole getRole() {
        return role;
    }

    public void setRole(UserRole role) {
        this.role = role;
    }

    public String getPhoneNumber() { return phoneNumber; }

    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }

    public String getCreatedAt() { return createdAt; }

    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}

