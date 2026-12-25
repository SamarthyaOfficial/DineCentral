package com.dinecentral;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

/**
 * Migrations must work on a database that ALREADY HAS DATA, not only on an empty one.
 * This builds a database up to schema version 5, inserts a Phase-2-era STAFF user (no branch),
 * then applies every later migration. Without the back-fill in V6 this fails.
 */
class MigrationWithExistingDataTest {

    @Test
    void upgradingADatabaseThatAlreadyHasStaffUsersWorks() throws Exception {
        var pg = AbstractIntegrationTest.POSTGRES; // shared container; we create a separate database in it
        try (Connection admin = DriverManager.getConnection(pg.getJdbcUrl(), pg.getUsername(), pg.getPassword());
             Statement st = admin.createStatement()) {
            st.execute("CREATE DATABASE migration_check");
        }
        String url = pg.getJdbcUrl().replaceFirst("/[^/?]+(\\?|$)", "/migration_check$1");

        // 1. An "old" database: schema up to V5 only.
        Flyway.configure().dataSource(url, pg.getUsername(), pg.getPassword()).target("5").load().migrate();

        // 2. Old data: a STAFF user created when branches did not apply to users.
        try (Connection c = DriverManager.getConnection(url, pg.getUsername(), pg.getPassword());
             Statement st = c.createStatement()) {
            st.execute("INSERT INTO users (email, password_hash, full_name, role) "
                    + "VALUES ('old-staff@x.com', 'hash', 'Old Staff', 'STAFF')");
        }

        // 3. Upgrade to the latest schema. Must not throw.
        Flyway.configure().dataSource(url, pg.getUsername(), pg.getPassword()).load().migrate();

        // 4. The old employee now belongs to a branch.
        try (Connection c = DriverManager.getConnection(url, pg.getUsername(), pg.getPassword());
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT branch_id FROM users WHERE email = 'old-staff@x.com'")) {
            assertThat(rs.next()).isTrue();
            rs.getLong(1);
            assertThat(rs.wasNull()).isFalse();
        }
    }
}
