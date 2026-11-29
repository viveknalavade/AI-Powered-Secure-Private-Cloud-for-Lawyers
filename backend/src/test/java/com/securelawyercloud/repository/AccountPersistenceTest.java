package com.securelawyercloud.repository;

import com.securelawyercloud.entity.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import java.util.*;
import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.*;

/** Opt-in real MySQL tests. The runner must supply a fresh isolated test database. */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "RUN_MYSQL_TESTS", matches = "true")
class AccountPersistenceTest {
    @DynamicPropertySource
    static void requireIsolatedDatabase(DynamicPropertyRegistry registry) {
        // Validate BEFORE Spring/Flyway can touch a database, not just before test data writes.
        String url = System.getenv("DB_URL");
        if (url == null || !url.matches("jdbc:mysql://[^/]+/secure_lawyer_cloud_phase2_test_[a-z0-9]+(?:\\?.*)?")) {
            throw new IllegalStateException("MySQL tests require an isolated secure_lawyer_cloud_phase2_test_* DB_URL");
        }
        registry.add("spring.datasource.url", () -> url);
    }
    private static final String HASH = "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";
    @Autowired UserRepository users;
    @Autowired ClientRepository clients;
    @Autowired LawyerRepository lawyers;
    @Autowired AdminRepository admins;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager entityManager;
    @Autowired PlatformTransactionManager transactionManager;
    TransactionTemplate tx;

    @BeforeEach
    void isolate() {
        assertThat(jdbc.queryForObject("SELECT DATABASE()", String.class))
            .matches("secure_lawyer_cloud_phase2_test_[a-z0-9]+");
        tx = new TransactionTemplate(transactionManager);
    }

    private User user(Role role) {
        return new User("Test " + role, UUID.randomUUID() + "@example.test", "9876543210", HASH, role);
    }

    @Test
    void lastTwelveCharacterIdWorksAndNextAllocationFails() {
        tx.executeWithoutResult(status -> {
            jdbc.update("UPDATE id_sequences SET next_value=999999999 WHERE prefix='UI_'");
            var saved = users.saveAndFlush(user(Role.CLIENT));
            assertThat(saved.getId()).isEqualTo("UI_999999999");
            assertThat(jdbc.queryForObject("SELECT phone FROM users WHERE id=?", Long.class, saved.getId()))
                .isEqualTo(9876543210L);
            assertThatThrownBy(() -> users.saveAndFlush(user(Role.CLIENT)))
                .hasStackTraceContaining("ID sequence is exhausted or invalid");
            status.setRollbackOnly();
        });
    }

    @Test
    void savesAndLoadsAllProfilesWithStringForeignKeys() {
        tx.executeWithoutResult(status -> {
            var clientUser = users.save(user(Role.CLIENT));
            var lawyerUser = users.save(user(Role.LAWYER));
            var adminUser = users.save(user(Role.ADMIN));
            var client = clients.save(new Client(clientUser));
            var lawyer = lawyers.save(new Lawyer(lawyerUser, UUID.randomUUID().toString(), "Civil Law", 8));
            var admin = admins.save(new Admin(adminUser));
            entityManager.flush();
            assertThat(clientUser.getId()).matches("UI_[0-9]{3,}");
            assertThat(client.getId()).matches("CI_[0-9]{3,}");
            assertThat(lawyer.getId()).matches("LI_[0-9]{2,}");
            assertThat(admin.getId()).matches("AI_[0-9]{2,}");
            assertThat(clientUser.getCreatedAt()).isNotNull();
            entityManager.clear();
            assertThat(clients.findByUserId(clientUser.getId()).orElseThrow().getUser().getEmail())
                .isEqualTo(clientUser.getEmail());
            assertThat(lawyers.findByUserId(lawyerUser.getId())).isPresent();
            assertThat(admins.findByUserId(adminUser.getId())).isPresent();
            assertThat(users.findByEmailIgnoreCase(clientUser.getEmail().toUpperCase(Locale.ROOT))).isPresent();
            status.setRollbackOnly();
        });
    }

    @Test
    void counterStartsAndPadsAsRequiredAndRollsBackWithTheEntity() {
        for (int attempt = 0; attempt < 2; attempt++) {
            tx.executeWithoutResult(status -> {
                jdbc.update("UPDATE id_sequences SET next_value = 1 WHERE prefix IN ('UI_', 'LI_', 'AI_')");
                jdbc.update("UPDATE id_sequences SET next_value = 101 WHERE prefix = 'CI_'");
                var clientUser = users.save(user(Role.CLIENT));
                assertThat(clientUser.getId()).isEqualTo("UI_001");
                assertThat(clients.save(new Client(clientUser)).getId()).isEqualTo("CI_101");
                var lawyerUser = users.save(user(Role.LAWYER));
                assertThat(lawyers.save(new Lawyer(lawyerUser, UUID.randomUUID().toString(), "Civil Law", 2)).getId()).isEqualTo("LI_01");
                assertThat(admins.save(new Admin(users.save(user(Role.ADMIN)))).getId()).isEqualTo("AI_01");
                // Allocation expands beyond padding rather than truncating or recycling IDs.
                jdbc.update("UPDATE id_sequences SET next_value = 1000 WHERE prefix = 'UI_'");
                assertThat(users.save(user(Role.CLIENT)).getId()).isEqualTo("UI_1000");
                status.setRollbackOnly();
            });
        }
    }

    @Test
    void duplicateEmailAndProfileAreRejectedByMysql() {
        assertThatThrownBy(() -> tx.executeWithoutResult(status -> {
            var first = users.saveAndFlush(user(Role.CLIENT));
            users.saveAndFlush(new User("Duplicate", first.getEmail(), "9876543210", HASH, Role.CLIENT));
        })).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        assertThatThrownBy(() -> tx.executeWithoutResult(status -> {
            var owner = users.saveAndFlush(user(Role.CLIENT));
            clients.saveAndFlush(new Client(owner));
            clients.saveAndFlush(new Client(owner));
        })).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }

    @Test
    void databaseRejectsWrongRoleAndDeletingReferencedUser() {
        assertThatThrownBy(() -> tx.executeWithoutResult(status -> {
            var wrongRole = users.saveAndFlush(user(Role.LAWYER));
            jdbc.update("INSERT INTO clients (id,user_id,account_role,created_at,updated_at,version) VALUES (?,?, 'CLIENT', NOW(6), NOW(6),0)",
                "CI_999999", wrongRole.getId());
        })).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        assertThatThrownBy(() -> tx.executeWithoutResult(status -> {
            var owner = users.saveAndFlush(user(Role.CLIENT));
            clients.saveAndFlush(new Client(owner));
            // Use SQL to prove the database FK itself prevents deletion, independently of JPA.
            jdbc.update("DELETE FROM users WHERE id = ?", owner.getId());
        })).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }

    @Test
    void duplicateBarNumberIsRejectedAndPlaintextCannotBePersisted() {
        assertThatThrownBy(() -> tx.executeWithoutResult(status -> {
            String bar = UUID.randomUUID().toString();
            lawyers.saveAndFlush(new Lawyer(users.save(user(Role.LAWYER)), bar, "Civil Law", 5));
            lawyers.saveAndFlush(new Lawyer(users.save(user(Role.LAWYER)), bar, "Family Law", 2));
        })).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        assertThatThrownBy(() -> tx.executeWithoutResult(status -> {
            users.saveAndFlush(new User("Plaintext", "plaintext@example.test", "9876543210", "plaintext", Role.CLIENT));
        })).isInstanceOf(jakarta.validation.ConstraintViolationException.class);
    }

    @Test
    void updatePreservesIdentityAndCreationTimeAndIncrementsVersion() {
        tx.executeWithoutResult(status -> {
            var saved = users.saveAndFlush(user(Role.CLIENT));
            String id = saved.getId();
            var createdAt = saved.getCreatedAt();
            long version = saved.getVersion();
            saved.updateContact("Changed Name", saved.getEmail(), saved.getPhone());
            users.flush();
            assertThat(saved.getId()).isEqualTo(id);
            assertThat(saved.getCreatedAt()).isEqualTo(createdAt);
            assertThat(saved.getUpdatedAt()).isAfterOrEqualTo(createdAt);
            assertThat(saved.getVersion()).isEqualTo(version + 1);
            status.setRollbackOnly();
        });
    }

    @Test
    void parallelTransactionsCannotAllocateDuplicateIds() throws Exception {
        var ids = new ArrayList<String>();
        try (var pool = Executors.newFixedThreadPool(4)) {
            var jobs = new ArrayList<Callable<String>>();
            for (int i = 0; i < 12; i++) {
                jobs.add(() -> tx.execute(status -> {
                    var owner = users.saveAndFlush(user(Role.CLIENT));
                    var client = clients.saveAndFlush(new Client(owner));
                    return owner.getId() + ":" + client.getId();
                }));
            }
            for (var result : pool.invokeAll(jobs, 30, TimeUnit.SECONDS)) {
                ids.add(result.get());
            }
        } finally {
            // Only this test's committed rows are removed; the schema is retained for inspection.
            tx.executeWithoutResult(status -> {
                for (String pair : ids) {
                    String[] parts = pair.split(":");
                    clients.deleteById(parts[1]);
                    clients.flush();
                    users.deleteById(parts[0]);
                }
            });
        }
        assertThat(ids).hasSize(12).doesNotHaveDuplicates();
        assertThat(ids.stream().map(pair -> pair.split(":")[0])).doesNotHaveDuplicates();
        assertThat(ids.stream().map(pair -> pair.split(":")[1])).doesNotHaveDuplicates();
    }
}
