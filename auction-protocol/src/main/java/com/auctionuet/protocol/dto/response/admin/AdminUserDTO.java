package com.auctionuet.protocol.dto.response.admin;

import com.auctionuet.protocol.dto.ValidatableDTO;
import com.auctionuet.protocol.enums.AccountStatus;
import com.auctionuet.protocol.enums.UserRole;

public class AdminUserDTO implements ValidatableDTO {
	private final String id;
	private final String username;
	private final UserRole role;
	private final AccountStatus status;
	private final int reputationStars;

	public AdminUserDTO(String id, String username, UserRole role, AccountStatus status) {
		this(id, username, role, status, 1);
	}

	public AdminUserDTO(String id, String username, UserRole role, AccountStatus status, int reputationStars) {
		this.id = id;
		this.username = username;
		this.role = role;
		this.status = status;
		this.reputationStars = clampStars(reputationStars);
		validate();
	}

	@Override
	public void validate() {
		if (id == null || id.isBlank()) {
			throw new IllegalArgumentException("id ko đc để trống");
		}
		if (username == null || username.isBlank()) {
			throw new IllegalArgumentException("username ko đc để trống");
		}
		if (role == null) {
			throw new IllegalArgumentException("role ko đc để trống");
		}
		if (status == null) {
			throw new IllegalArgumentException("status ko đc để trống");
		}
	}

	public String getId() { return id; }
	public String getUsername() { return username; }
	public UserRole getRole() { return role; }
	public AccountStatus getStatus() { return status; }

	/** Số sao uy tín 1–5 (mặc định 1 nếu thiếu). */
	public int getReputationStars() {
		return clampStars(reputationStars);
	}

	private static int clampStars(int stars) {
		return stars < 1 ? 1 : Math.min(5, stars);
	}
}
