package com.auctionuet.server.service.impl;

import com.auctionuet.server.model.Role;
import com.auctionuet.server.model.Session;
import com.auctionuet.server.model.User;
import com.auctionuet.server.repository.UserRepository;
import com.auctionuet.server.service.SessionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthServiceImplLoginRoleTest {
	private final Map<String, User> byId = new ConcurrentHashMap<>();
	private UserRepository users;
	private AuthServiceImpl auth;

	@BeforeEach
	void setUp() {
		byId.clear();
		users = mock(UserRepository.class);
		SessionService sessions = mock(SessionService.class);
		when(sessions.createSession(any())).thenAnswer(inv -> {
			User u = inv.getArgument(0);
			return new Session("tok-" + u.getId(), u.getId(), java.time.LocalDateTime.now().plusHours(1));
		});
		when(users.save(any())).thenAnswer(inv -> {
			User u = inv.getArgument(0);
			byId.put(u.getId(), u);
			return u;
		});
		when(users.findByUsernameAndRole(any(), any())).thenAnswer(inv -> {
			String login = inv.getArgument(0);
			Role role = inv.getArgument(1);
			return byId.values().stream()
					.filter(u -> u.getRole() == role)
					.filter(u -> {
						String stored = u.getAccount().getUsername();
						return stored.equalsIgnoreCase(login + "#" + role.name())
								|| stored.equalsIgnoreCase(login);
					})
					.findFirst();
		});
		auth = new AuthServiceImpl(users, sessions);
	}

	@Test
	void register_allowsSameUsernameDifferentRoles() {
		User admin = auth.register("25020823", "password1", "Admin", "a@ex.com", Role.ADMIN);
		User seller = auth.register("25020823", "password2", "Seller", "s@ex.com", Role.SELLER);
		assertNotEquals(admin.getId(), seller.getId());
		assertEquals(Role.ADMIN, admin.getRole());
		assertEquals(Role.SELLER, seller.getRole());
	}

	@Test
	void register_rejectsSameUsernameSameRole() {
		auth.register("25020823", "password1", "Seller1", "s1@ex.com", Role.SELLER);
		assertThrows(IllegalArgumentException.class,
				() -> auth.register("25020823", "password2", "Seller2", "s2@ex.com", Role.SELLER));
	}

	@Test
	void login_withRoleSelectsCorrectAccount() {
		auth.register("25020823", "admin-pass", "Admin", "a@ex.com", Role.ADMIN);
		auth.register("25020823", "seller-pass", "Seller", "s@ex.com", Role.SELLER);

		Session adminSession = auth.login("25020823", "admin-pass", Role.ADMIN);
		Session sellerSession = auth.login("25020823", "seller-pass", Role.SELLER);
		assertEquals("tok-" + findId(Role.ADMIN), adminSession.getToken());
		assertEquals("tok-" + findId(Role.SELLER), sellerSession.getToken());
	}

	@Test
	void login_wrongRoleFails() {
		auth.register("25020823", "seller-pass", "Seller", "s@ex.com", Role.SELLER);
		assertThrows(IllegalArgumentException.class,
				() -> auth.login("25020823", "seller-pass", Role.ADMIN));
	}

	private String findId(Role role) {
		return byId.values().stream()
				.filter(u -> u.getRole() == role)
				.map(User::getId)
				.findFirst()
				.orElseThrow();
	}
}
