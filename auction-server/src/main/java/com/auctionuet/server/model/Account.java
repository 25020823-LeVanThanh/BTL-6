package com.auctionuet.server.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.io.Serializable;

@Entity
@Table(name = "accounts")
public class Account implements Serializable {
    @Id
    @Column(nullable = false, length = 64)
    private String username;

    @Column(nullable = false)
    private String passwordHash; // Luôn lưu password dạng hash (SHA-256 / BCrypt)

    @Column(nullable = false)
    private boolean active;

    public Account() {}

    public Account(String username, String passwordHash) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.active = true;
    }

    public String getUsername() {
        return username;
    }
    public void setUsername(String username) {

        this.username = username;
    }

    public String getPasswordHash() {

        return passwordHash;
    }
    public void setPasswordHash(String passwordHash) {

        this.passwordHash = passwordHash;
    }

    public boolean isActive() {
        return active;
    }
    public void setActive(boolean active) {this.active = active;}
}

