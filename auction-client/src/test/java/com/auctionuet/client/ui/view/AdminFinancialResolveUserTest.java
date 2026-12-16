package com.auctionuet.client.ui.view;

import com.auctionuet.protocol.dto.response.admin.AdminUserDTO;
import com.auctionuet.protocol.enums.AccountStatus;
import com.auctionuet.protocol.enums.UserRole;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AdminFinancialResolveUserTest {

	@ParameterizedTest
	@CsvSource({
			"'', ",
			"'   ', "
	})
	void blank_meansAllUsers(String typed) {
		assertNull(AdminFinancialController.resolveUserId(users(), typed));
	}

	@ParameterizedTest
	@CsvSource({
			"25020823_BIDDER, u1",
			"bidder, u1",
			"SELLER, u2",
			"xyz, __none__"
	})
	void resolve_byExactOrContains(String typed, String expected) {
		String id = AdminFinancialController.resolveUserId(users(), typed);
		String normalized = id == null ? "" : id;
		assertEquals("__none__".equals(expected) ? "" : expected, normalized);
	}

	private static List<AdminUserDTO> users() {
		return List.of(
				new AdminUserDTO("u1", "25020823_BIDDER", UserRole.BIDDER, AccountStatus.ACTIVE),
				new AdminUserDTO("u2", "25020823_SELLER", UserRole.SELLER, AccountStatus.ACTIVE));
	}
}
