package com.auctionuet.server.util;

import com.auctionuet.server.model.Role;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccountKeysTest {
	@Test
	void storageAndDisplayRoundTrip() {
		assertEquals("25020823#SELLER", AccountKeys.storage("25020823", Role.SELLER));
		assertEquals("25020823", AccountKeys.display("25020823#SELLER"));
		assertEquals("legacy", AccountKeys.display("legacy"));
		assertTrue(AccountKeys.isStorageKey("u#ADMIN"));
		assertFalse(AccountKeys.isStorageKey("plain"));
	}
}
