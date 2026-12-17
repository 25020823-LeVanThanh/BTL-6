package com.auctionuet.server.service.impl;

import com.auctionuet.server.model.Account;
import com.auctionuet.server.model.Role;
import com.auctionuet.server.model.Session;
import com.auctionuet.server.model.User;
import com.auctionuet.server.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class SessionServiceImplInvalidateUserTest {
	private SessionServiceImpl sessions;
	private UserRepository users;

	@BeforeEach
	void setUp() {
		users = mock(UserRepository.class);
		sessions = new SessionServiceImpl(users);
	}

	@Test
	void invalidateSessionsForUserRemovesOnlyThatUser() {
		User target = user("u1", "bidder");
		User other = user("u2", "seller");
		Session s1 = sessions.createSession(target);
		Session s2 = sessions.createSession(target);
		Session s3 = sessions.createSession(other);

		sessions.invalidateSessionsForUser("u1");

		assertFalse(sessions.isValidSession(s1.getToken()));
		assertFalse(sessions.isValidSession(s2.getToken()));
		assertTrue(sessions.isValidSession(s3.getToken()));
	}

	@Test
	void invalidateSessionsForUserIgnoresBlank() {
		User user = user("u1", "bidder");
		Session session = sessions.createSession(user);
		sessions.invalidateSessionsForUser(" ");
		assertTrue(sessions.isValidSession(session.getToken()));
	}

	private static User user(String id, String username) {
		Account account = new Account(username, "pass");
		account.setActive(true);
		return new User(id, "Name", "a@b.c", Role.BIDDER, account);
	}
}
