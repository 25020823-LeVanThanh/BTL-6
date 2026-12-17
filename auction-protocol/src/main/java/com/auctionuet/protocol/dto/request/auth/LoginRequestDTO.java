package com.auctionuet.protocol.dto.request.auth;

import com.auctionuet.protocol.dto.ValidatableDTO;
import com.auctionuet.protocol.enums.UserRole;

public class LoginRequestDTO implements ValidatableDTO {
	private String username;
	private String password;
	/** BIDDER / SELLER / ADMIN — bắt buộc để phân biệt cùng tên đăng nhập. */
	private String role;

	public LoginRequestDTO() {
	}

	public LoginRequestDTO(String username, String password, String role) {
		this.username = username;
		this.password = password;
		this.role = role;
	}

	@Override
	public void validate() {
		if (username == null || username.trim().isEmpty()) {
			throw new IllegalArgumentException("Username cannot be empty");
		}
		if (password == null || password.trim().isEmpty()) {
			throw new IllegalArgumentException("Password cannot be empty");
		}
		if (role != null && !role.trim().isEmpty()) {
			try {
				UserRole.valueOf(role.trim().toUpperCase());
			} catch (IllegalArgumentException e) {
				throw new IllegalArgumentException("Vai trò không hợp lệ: " + role);
			}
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

	public String getRole() {
		return role;
	}

	public void setRole(String role) {
		this.role = role;
	}
}
