package com.auctionuet.client.util;

import com.auctionuet.protocol.dto.response.user.UserDTO;
import com.auctionuet.protocol.enums.UserRole;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UserDisplayNamesTest {

    @ParameterizedTest
    @CsvSource({
            "SELLER, U_1, Nguyễn Văn A, seller01, Nguyễn Văn A",
            "BIDDER, U_2, Trần Thị B, bidder01, 'Trần Thị B (U_2)'",
            "BIDDER, U_3, '', bidder01, 'bidder01 (U_3)'",
            "ADMIN, U_4, Admin Hệ Thống, admin01, admin"
    })
    void of_showsFullNameAndBidderId(UserRole role, String id, String fullName, String username, String expected) {
        UserDTO user = new UserDTO(id, username, blankToNull(fullName), null, role);
        assertEquals(expected, UserDisplayNames.of(user));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
