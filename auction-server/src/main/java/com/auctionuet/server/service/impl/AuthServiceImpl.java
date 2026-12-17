package com.auctionuet.server.service.impl;

import com.auctionuet.server.model.Account;
import com.auctionuet.server.model.Admin;
import com.auctionuet.server.model.Bidder;
import com.auctionuet.server.model.Role;
import com.auctionuet.server.model.Seller;
import com.auctionuet.server.model.Session;
import com.auctionuet.server.model.User;
import com.auctionuet.server.repository.UserRepository;
import com.auctionuet.server.service.AuthService;
import com.auctionuet.server.service.SessionService;
import com.auctionuet.server.util.AccountKeys;
import com.auctionuet.server.util.PasswordUtils;

import java.util.UUID;

public class AuthServiceImpl implements AuthService {
	private final UserRepository userRepository;
	private final SessionService sessionService;

	public AuthServiceImpl(UserRepository userRepository, SessionService sessionService) {
		this.userRepository = userRepository;
		this.sessionService = sessionService;
	}

	@Override
	public User register(String username, String rawPassword, String fullName, String email, Role role) {
		if (username == null || username.isBlank() || rawPassword == null || rawPassword.isBlank()) {
			throw new IllegalArgumentException("Username và mật khẩu không được để trống");
		}
		Role assignedRole = role != null ? role : Role.BIDDER;
		String login = username.trim();
		if (userRepository.findByUsernameAndRole(login, assignedRole).isPresent()) {
			throw new IllegalArgumentException("Username đã được sử dụng cho vai trò " + assignedRole);
		}

		String userId = "U_" + UUID.randomUUID().toString().substring(0, 8);
		String hashedPassword = PasswordUtils.hashPassword(rawPassword);
		Account account = new Account(AccountKeys.storage(login, assignedRole), hashedPassword);
		User newUser = switch (assignedRole) {
			case SELLER -> new Seller(userId, fullName, email, account, null);
			case ADMIN -> new Admin(userId, fullName, email, account);
			case BIDDER -> new Bidder(userId, fullName, email, account, null);
		};
		return userRepository.save(newUser);
	}

	@Override
	public Session login(String username, String rawPassword) {
		return login(username, rawPassword, null);
	}

	@Override
	public Session login(String username, String rawPassword, Role role) {
		User user = resolveLoginUser(username, role)
				.orElseThrow(() -> new IllegalArgumentException("Sai tên đăng nhập, vai trò hoặc mật khẩu"));

		Account account = user.getAccount();
		if (account == null || !PasswordUtils.verifyPassword(rawPassword, account.getPasswordHash())) {
			throw new IllegalArgumentException("Sai tên đăng nhập, vai trò hoặc mật khẩu");
		}
		return sessionService.createSession(user);
	}

	@Override
	public void logout(String token) {
		sessionService.invalidateSession(token);
	}

	@Override
	public void changePassword(String userId, String oldPassword, String newPassword) {
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người dùng"));

		Account account = user.getAccount();
		if (account == null || !PasswordUtils.verifyPassword(oldPassword, account.getPasswordHash())) {
			throw new IllegalArgumentException("Mật khẩu cũ không chính xác");
		}

		account.setPasswordHash(PasswordUtils.hashPassword(newPassword));
		userRepository.save(user);
	}

	private java.util.Optional<User> resolveLoginUser(String username, Role role) {
		if (username == null || username.isBlank()) {
			return java.util.Optional.empty();
		}
		String login = username.trim();
		if (role != null) {
			return userRepository.findByUsernameAndRole(login, role);
		}
		return userRepository.findByUsername(login);
	}
}
