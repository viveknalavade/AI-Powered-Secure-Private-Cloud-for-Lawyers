package com.securelawyercloud.repository;

import java.sql.*;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import static org.assertj.core.api.Assertions.*;

/** Each test creates and removes its own isolated MySQL schema; never uses app data. */
@EnabledIfEnvironmentVariable(named="RUN_MYSQL_TESTS", matches="true")
class StorageMigrationTest {
    private String schema;
    private String url;
    private Connection connection;
    private String username = System.getenv("DB_USERNAME");
    private String password = System.getenv("DB_PASSWORD");

    @BeforeEach void setup() throws Exception {
        String testUrl = System.getenv("DB_URL");
        if (testUrl == null || !testUrl.matches("jdbc:mysql://[^/]+/secure_lawyer_cloud_phase2_test_[a-z0-9]+(?:\\?.*)?")) {
            throw new IllegalStateException("Requires an isolated MySQL test DB_URL");
        }
        schema = "secure_lawyer_cloud_phase2_test_m" + UUID.randomUUID().toString().replace("-", "").substring(0,16);
        url = testUrl.replaceFirst("/secure_lawyer_cloud_phase2_test_[a-z0-9]+", "/" + schema);
        try (var admin = DriverManager.getConnection(testUrl, username, password);
             var statement = admin.createStatement()) {
            statement.execute("CREATE DATABASE `" + schema + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci");
        }
        Flyway.configure().dataSource(url, username, password).target("11").load().migrate();
        connection = DriverManager.getConnection(url, username, password);
    }

    @AfterEach void cleanup() throws Exception {
        if (connection != null) connection.close();
        if (schema != null && schema.matches("secure_lawyer_cloud_phase2_test_m[a-f0-9]{16}")) {
            try (var admin = DriverManager.getConnection(System.getenv("DB_URL"), username, password);
                 var statement = admin.createStatement()) { statement.execute("DROP DATABASE `" + schema + "`"); }
        }
    }

    void seed(String id, String phone) throws Exception {
        try (var statement = connection.prepareStatement("INSERT INTO users(id,full_name,email,phone,password_hash,role,created_at,updated_at) VALUES (?, 'Migration fixture', ?, ?, ?, 'CLIENT', NOW(6), NOW(6))")) {
            statement.setString(1,id); statement.setString(2,id+"@example.test"); statement.setString(3,phone);
            statement.setString(4,"$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy"); statement.executeUpdate();
        }
    }
    void migrate() { Flyway.configure().dataSource(url, username, password).load().migrate(); }
    String query(String sql) throws Exception {
        try (var s=connection.createStatement(); var r=s.executeQuery(sql)) { r.next(); return r.getString(1); }
    }
    @Test void upgradesPhonesAndReferencesWithoutLosingData() throws Exception {
        seed("UI_001", "9876543210"); seed("UI_002", "+919876543211"); seed("UI_003", "919876543212");
        try(var s=connection.createStatement()) {
            s.executeUpdate("INSERT INTO clients(id,user_id,created_at,updated_at) VALUES ('CI_101','UI_001',NOW(6),NOW(6))");
        }
        migrate();
        assertThat(query("SELECT GROUP_CONCAT(phone ORDER BY id) FROM users")).isEqualTo("9876543210,9876543211,9876543212");
        assertThat(query("SELECT column_type FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='users' AND column_name='phone'")).isEqualTo("bigint");
        assertThat(query("SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND data_type='varchar' AND character_maximum_length=12")).isEqualTo("33"); // 32 IDs + meeting type
        assertThat(query("SELECT COUNT(*) FROM information_schema.referential_constraints WHERE constraint_schema=DATABASE()")).isEqualTo("17");
        assertThat(query("SELECT u.id FROM clients c JOIN users u ON u.id=c.user_id")).isEqualTo("UI_001");
        assertThat(query("SELECT character_maximum_length FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='legal_cases' AND column_name='submission_key'")).isEqualTo("36");
        assertThatThrownBy(() -> { try(var s=connection.createStatement()) { s.executeUpdate("UPDATE users SET phone=1234567890 WHERE id='UI_001'"); } }).isInstanceOf(SQLException.class);
        assertThatThrownBy(() -> { try(var s=connection.createStatement()) { s.executeUpdate("UPDATE clients SET user_id='UI_999'"); } }).isInstanceOf(SQLException.class);
    }
    @Test void invalidPhoneFailsBeforeChangingTables() throws Exception {
        seed("UI_001", "0123456789");
        assertThatThrownBy(this::migrate).hasStackTraceContaining("invalid Indian mobile");
        assertThat(query("SELECT column_type FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='users' AND column_name='phone'")).isEqualTo("varchar(16)");
        assertThat(query("SELECT COUNT(*) FROM information_schema.referential_constraints WHERE constraint_schema=DATABASE()")).isEqualTo("17");
    }
    @Test void longIdFailsWithoutTruncation() throws Exception {
        seed("UI_1234567890", "9876543210");
        assertThatThrownBy(this::migrate).hasStackTraceContaining("ID longer than 12");
        assertThat(query("SELECT id FROM users")).isEqualTo("UI_1234567890");
    }
}
