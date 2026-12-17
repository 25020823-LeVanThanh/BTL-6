package com.auctionuet.server.service;

import com.auctionuet.server.model.Role;
import com.auctionuet.server.model.Session;
import com.auctionuet.server.model.User;

public interface AuthService {
	User register(String username, String rawPassword, String fullName, String email, Role role);

	Session login(String username, String rawPassword);

	Session login(String username, String rawPassword, Role role);

	void logout(String token);

	void changePassword(String userId, String oldPassword, String newPassword);
}
