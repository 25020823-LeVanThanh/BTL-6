package com.auctionuet.protocol.dto.response.admin;

import com.auctionuet.protocol.enums.AccountStatus;
import com.auctionuet.protocol.enums.UserRole;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AdminUserDTOTest {

	@ParameterizedTest
	@CsvSource({
			"1, 1",
			"5, 5",
			"0, 1",
			"9, 5",
			"-2, 1"
	})
	void reputationStarsAreClamped(int input, int expected) {
		AdminUserDTO dto = new AdminUserDTO("u1", "user1", UserRole.BIDDER, AccountStatus.ACTIVE, input);
		assertEquals(expected, dto.getReputationStars());
	}
}
