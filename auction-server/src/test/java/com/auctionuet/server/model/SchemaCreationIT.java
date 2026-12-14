package com.auctionuet.server.model;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.TestPropertySource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;

import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@TestPropertySource(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.datasource.driver-class-name=org.h2.Driver"
})
class SchemaCreationIT {

    @Autowired
    private DataSource dataSource;

    @ParameterizedTest
    @CsvSource({
            "accounts, username",
            "users, id",
            "wallets, wallet_id",
            "sessions, token",
            "categories, id",
            "items, id",
            "electronics, id",
            "art, id",
            "vehicles, id",
            "products, id",
            "auctions, id",
            "bids, id",
            "bid_transactions, id",
            "auto_bid_configs, auction_id"
    })
    void startup_createsTableWithPrimaryKey(String table, String pk) throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            assertTrue(hasPrimaryKey(connection.getMetaData(), table, pk), table);
        }
    }

    private boolean hasPrimaryKey(DatabaseMetaData meta, String table, String pk) throws Exception {
        return containsPk(meta, table, pk) || containsPk(meta, table.toUpperCase(), pk.toUpperCase());
    }

    private boolean containsPk(DatabaseMetaData meta, String table, String pk) throws Exception {
        try (ResultSet keys = meta.getPrimaryKeys(null, null, table)) {
            while (keys.next()) {
                if (pk.equalsIgnoreCase(keys.getString("COLUMN_NAME"))) {
                    return true;
                }
            }
        }
        return false;
    }
}
