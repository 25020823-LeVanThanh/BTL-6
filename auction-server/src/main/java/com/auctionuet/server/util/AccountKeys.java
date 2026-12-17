package com.auctionuet.server.util;

import com.auctionuet.server.model.Role;

/** Username lưu DB = login#ROLE để trùng tên đăng nhập khác vai trò. */
public final class AccountKeys {
	private static final char SEP = '#';

	private AccountKeys() {
	}

	public static String storage(String login, Role role) {
		String name = login == null ? "" : login.trim();
		Role r = role != null ? role : Role.BIDDER;
		return name + SEP + r.name();
	}

	public static String display(String stored) {
		if (stored == null || stored.isBlank()) {
			return stored;
		}
		int i = stored.lastIndexOf(SEP);
		return i > 0 ? stored.substring(0, i) : stored;
	}

	public static boolean isStorageKey(String stored) {
		return stored != null && stored.lastIndexOf(SEP) > 0;
	}
}
