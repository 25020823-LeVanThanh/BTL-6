package com.auctionuet.client.util;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TelexTest {

    @ParameterizedTest
    @CsvSource({
            "mowis, mới",
            "moiws, mới",
            "dd, đ",
            "DD, Đ",
            "aa, â",
            "AA, Â",
            "Aa, Â",
            "aA, â",
            "AAA, AA",
            "EE, Ê",
            "OO, Ô",
            "Dd, Đ",
            "Ddejp, Đẹp",
            "AAs, Ấ",
            "aaa, aa",
            "hoas, hóa",
            "tieesng, tiếng",
            "Maxx, Max",
            "iPhone, iPhone",
            "bidd, biđ",
            "biddd, bidd",
            "hangf, hàng",
            "hangff, hangf",
            "hangfff, hangff",
            "ddejp, đẹp",
            "mo, mo",
            "mow, mơ",
            "mowi, mơi",
            "mowis, mới"
    })
    void typeAll_appliesTelex(String keys, String expected) {
        assertEquals(expected, Telex.typeAll(keys));
    }
}
