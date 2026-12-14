package com.auctionuet.client.util;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InputLanguageTest {

    @ParameterizedTest
    @CsvSource({
            "Unikey, true",
            "Bamboo, true",
            "xkb:us::eng, false",
            "xkb:us, false"
    })
    void fromEngine_followsIbus(String engine, boolean vietnamese) {
        assertEquals(vietnamese, InputLanguage.fromEngine(engine));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "uint32 0|[('xkb', 'us'), ('ibus', 'Unikey')]|false",
            "uint32 1|[('xkb', 'us'), ('ibus', 'Unikey')]|true"
    })
    void fromGnomeSources_usesCurrentLayout(String current, String sources, boolean vietnamese) {
        assertEquals(vietnamese, InputLanguage.fromGnomeSources(current, sources));
    }
}
