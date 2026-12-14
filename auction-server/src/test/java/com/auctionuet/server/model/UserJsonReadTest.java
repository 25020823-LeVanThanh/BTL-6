package com.auctionuet.server.model;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UserJsonReadTest {

    @ParameterizedTest
    @CsvSource({
            "BIDDER, shippingAddress",
            "SELLER, bankAccountNumber"
    })
    void readList_ignoresRoleSpecificFields(String role, String extraField) throws Exception {
        String json = """
                [{"id":"U1","fullName":"n","email":"a@b.c","role":"%s",
                  "account":{"username":"u","passwordHash":"h","active":true},
                  "wallet":{"walletId":"W1","balance":0},
                  "%s":null}]
                """.formatted(role, extraField);
        List<User> users = new ObjectMapper().readValue(json, new TypeReference<>() {});
        assertEquals("u", users.getFirst().getAccount().getUsername());
        assertEquals(Role.valueOf(role), users.getFirst().getRole());
    }
}
