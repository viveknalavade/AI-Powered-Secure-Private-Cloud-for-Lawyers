package db.migration;

import java.sql.Connection;
import java.sql.SQLException;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/** Run with application writers stopped and a backup: MySQL DDL auto-commits. */
public class V12__compact_ids_and_indian_phones extends BaseJavaMigration {
    @Override
    public boolean canExecuteInTransaction() { return false; }

    @Override
    public void migrate(Context context) throws Exception {
        Connection connection = context.getConnection();
        requireEmpty(connection, "SELECT 1 FROM users WHERE phone NOT REGEXP '^([+]91|91)?[6-9][0-9]{9}$' LIMIT 1", "An account has an invalid Indian mobile number; correct it before retrying");
        requireEmpty(connection, "SELECT 1 FROM `admin_activity` WHERE CHAR_LENGTH(`id`) > 12 OR CHAR_LENGTH(`actor_id`) > 12 OR CHAR_LENGTH(`target_id`) > 12 LIMIT 1", "admin_activity contains an ID longer than 12 characters");
        requireEmpty(connection, "SELECT 1 FROM `admins` WHERE CHAR_LENGTH(`id`) > 12 OR CHAR_LENGTH(`user_id`) > 12 LIMIT 1", "admins contains an ID longer than 12 characters");
        requireEmpty(connection, "SELECT 1 FROM `case_document_indexes` WHERE CHAR_LENGTH(`case_id`) > 12 LIMIT 1", "case_document_indexes contains an ID longer than 12 characters");
        requireEmpty(connection, "SELECT 1 FROM `case_history` WHERE CHAR_LENGTH(`id`) > 12 OR CHAR_LENGTH(`case_id`) > 12 OR CHAR_LENGTH(`actor_id`) > 12 LIMIT 1", "case_history contains an ID longer than 12 characters");
        requireEmpty(connection, "SELECT 1 FROM `case_summaries` WHERE CHAR_LENGTH(`id`) > 12 OR CHAR_LENGTH(`case_id`) > 12 LIMIT 1", "case_summaries contains an ID longer than 12 characters");
        requireEmpty(connection, "SELECT 1 FROM `clients` WHERE CHAR_LENGTH(`id`) > 12 OR CHAR_LENGTH(`user_id`) > 12 LIMIT 1", "clients contains an ID longer than 12 characters");
        requireEmpty(connection, "SELECT 1 FROM `documents` WHERE CHAR_LENGTH(`id`) > 12 OR CHAR_LENGTH(`case_id`) > 12 OR CHAR_LENGTH(`uploaded_by`) > 12 LIMIT 1", "documents contains an ID longer than 12 characters");
        requireEmpty(connection, "SELECT 1 FROM `lawyer_reviews` WHERE CHAR_LENGTH(`id`) > 12 OR CHAR_LENGTH(`lawyer_id`) > 12 OR CHAR_LENGTH(`client_id`) > 12 OR CHAR_LENGTH(`case_id`) > 12 LIMIT 1", "lawyer_reviews contains an ID longer than 12 characters");
        requireEmpty(connection, "SELECT 1 FROM `lawyers` WHERE CHAR_LENGTH(`id`) > 12 OR CHAR_LENGTH(`user_id`) > 12 LIMIT 1", "lawyers contains an ID longer than 12 characters");
        requireEmpty(connection, "SELECT 1 FROM `legal_cases` WHERE CHAR_LENGTH(`id`) > 12 OR CHAR_LENGTH(`client_id`) > 12 OR CHAR_LENGTH(`lawyer_id`) > 12 LIMIT 1", "legal_cases contains an ID longer than 12 characters");
        requireEmpty(connection, "SELECT 1 FROM `meetings` WHERE CHAR_LENGTH(`id`) > 12 OR CHAR_LENGTH(`case_id`) > 12 LIMIT 1", "meetings contains an ID longer than 12 characters");
        requireEmpty(connection, "SELECT 1 FROM `notifications` WHERE CHAR_LENGTH(`id`) > 12 OR CHAR_LENGTH(`recipient_id`) > 12 OR CHAR_LENGTH(`case_id`) > 12 OR CHAR_LENGTH(`meeting_id`) > 12 LIMIT 1", "notifications contains an ID longer than 12 characters");
        requireEmpty(connection, "SELECT 1 FROM `users` WHERE CHAR_LENGTH(`id`) > 12 LIMIT 1", "users contains an ID longer than 12 characters");
        requireEmpty(connection, "SELECT 1 FROM id_sequences WHERE CHAR_LENGTH(prefix) + CHAR_LENGTH(CAST(next_value AS CHAR)) > 12 LIMIT 1", "An ID sequence exceeds the 12-character capacity");
        try (var statement = connection.createStatement()) {
            statement.execute("ALTER TABLE `admins` DROP FOREIGN KEY `fk_admins_user_role`");
            statement.execute("ALTER TABLE `case_document_indexes` DROP FOREIGN KEY `case_document_indexes_ibfk_1`");
            statement.execute("ALTER TABLE `case_history` DROP FOREIGN KEY `case_history_ibfk_1`");
            statement.execute("ALTER TABLE `case_history` DROP FOREIGN KEY `case_history_ibfk_2`");
            statement.execute("ALTER TABLE `case_summaries` DROP FOREIGN KEY `case_summaries_ibfk_1`");
            statement.execute("ALTER TABLE `clients` DROP FOREIGN KEY `fk_clients_user_role`");
            statement.execute("ALTER TABLE `documents` DROP FOREIGN KEY `fk_document_case`");
            statement.execute("ALTER TABLE `documents` DROP FOREIGN KEY `fk_document_uploader`");
            statement.execute("ALTER TABLE `lawyer_reviews` DROP FOREIGN KEY `fk_review_case_participants`");
            statement.execute("ALTER TABLE `lawyer_reviews` DROP FOREIGN KEY `fk_review_client`");
            statement.execute("ALTER TABLE `lawyer_reviews` DROP FOREIGN KEY `fk_review_lawyer`");
            statement.execute("ALTER TABLE `lawyers` DROP FOREIGN KEY `fk_lawyers_user_role`");
            statement.execute("ALTER TABLE `legal_cases` DROP FOREIGN KEY `fk_case_client`");
            statement.execute("ALTER TABLE `legal_cases` DROP FOREIGN KEY `fk_case_lawyer`");
            statement.execute("ALTER TABLE `meetings` DROP FOREIGN KEY `meetings_ibfk_1`");
            statement.execute("ALTER TABLE `notifications` DROP FOREIGN KEY `notifications_ibfk_1`");
            statement.execute("ALTER TABLE `notifications` DROP FOREIGN KEY `notifications_ibfk_2`");
            statement.execute("UPDATE users SET phone = RIGHT(phone, 10) WHERE phone REGEXP '^([+]91|91)[6-9][0-9]{9}$'");
            statement.execute("ALTER TABLE `admin_activity` MODIFY COLUMN `id` VARCHAR(12) NOT NULL, MODIFY COLUMN `actor_id` VARCHAR(12) NOT NULL, MODIFY COLUMN `target_id` VARCHAR(12) NOT NULL");
            statement.execute("ALTER TABLE `admins` MODIFY COLUMN `id` VARCHAR(12) NOT NULL, MODIFY COLUMN `user_id` VARCHAR(12) NOT NULL");
            statement.execute("ALTER TABLE `case_document_indexes` MODIFY COLUMN `case_id` VARCHAR(12) NOT NULL");
            statement.execute("ALTER TABLE `case_history` MODIFY COLUMN `id` VARCHAR(12) NOT NULL, MODIFY COLUMN `case_id` VARCHAR(12) NOT NULL, MODIFY COLUMN `actor_id` VARCHAR(12) NOT NULL");
            statement.execute("ALTER TABLE `case_summaries` MODIFY COLUMN `id` VARCHAR(12) NOT NULL, MODIFY COLUMN `case_id` VARCHAR(12) NOT NULL");
            statement.execute("ALTER TABLE `clients` MODIFY COLUMN `id` VARCHAR(12) NOT NULL, MODIFY COLUMN `user_id` VARCHAR(12) NOT NULL");
            statement.execute("ALTER TABLE `documents` MODIFY COLUMN `id` VARCHAR(12) NOT NULL, MODIFY COLUMN `case_id` VARCHAR(12) NOT NULL, MODIFY COLUMN `uploaded_by` VARCHAR(12) NOT NULL");
            statement.execute("ALTER TABLE `lawyer_reviews` MODIFY COLUMN `id` VARCHAR(12) NOT NULL, MODIFY COLUMN `lawyer_id` VARCHAR(12) NOT NULL, MODIFY COLUMN `client_id` VARCHAR(12) NOT NULL, MODIFY COLUMN `case_id` VARCHAR(12) NOT NULL");
            statement.execute("ALTER TABLE `lawyers` MODIFY COLUMN `id` VARCHAR(12) NOT NULL, MODIFY COLUMN `user_id` VARCHAR(12) NOT NULL");
            statement.execute("ALTER TABLE `legal_cases` MODIFY COLUMN `id` VARCHAR(12) NOT NULL, MODIFY COLUMN `client_id` VARCHAR(12) NOT NULL, MODIFY COLUMN `lawyer_id` VARCHAR(12) NOT NULL");
            statement.execute("ALTER TABLE `meetings` MODIFY COLUMN `id` VARCHAR(12) NOT NULL, MODIFY COLUMN `case_id` VARCHAR(12) NOT NULL");
            statement.execute("ALTER TABLE `notifications` MODIFY COLUMN `id` VARCHAR(12) NOT NULL, MODIFY COLUMN `recipient_id` VARCHAR(12) NOT NULL, MODIFY COLUMN `case_id` VARCHAR(12) NOT NULL, MODIFY COLUMN `meeting_id` VARCHAR(12) NULL");
            statement.execute("ALTER TABLE `users` MODIFY COLUMN `id` VARCHAR(12) NOT NULL, MODIFY COLUMN phone BIGINT NOT NULL, ADD CONSTRAINT ck_users_phone CHECK (phone BETWEEN 6000000000 AND 9999999999)");
            statement.execute("ALTER TABLE `admins` ADD CONSTRAINT `fk_admins_user_role` FOREIGN KEY (`user_id`, `account_role`) REFERENCES `users` (`id`, `role`) ON DELETE RESTRICT ON UPDATE RESTRICT");
            statement.execute("ALTER TABLE `case_document_indexes` ADD CONSTRAINT `case_document_indexes_ibfk_1` FOREIGN KEY (`case_id`) REFERENCES `legal_cases` (`id`) ON DELETE RESTRICT ON UPDATE NO ACTION");
            statement.execute("ALTER TABLE `case_history` ADD CONSTRAINT `case_history_ibfk_1` FOREIGN KEY (`case_id`) REFERENCES `legal_cases` (`id`) ON DELETE RESTRICT ON UPDATE NO ACTION");
            statement.execute("ALTER TABLE `case_history` ADD CONSTRAINT `case_history_ibfk_2` FOREIGN KEY (`actor_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT ON UPDATE NO ACTION");
            statement.execute("ALTER TABLE `case_summaries` ADD CONSTRAINT `case_summaries_ibfk_1` FOREIGN KEY (`case_id`) REFERENCES `legal_cases` (`id`) ON DELETE RESTRICT ON UPDATE NO ACTION");
            statement.execute("ALTER TABLE `clients` ADD CONSTRAINT `fk_clients_user_role` FOREIGN KEY (`user_id`, `account_role`) REFERENCES `users` (`id`, `role`) ON DELETE RESTRICT ON UPDATE RESTRICT");
            statement.execute("ALTER TABLE `documents` ADD CONSTRAINT `fk_document_case` FOREIGN KEY (`case_id`) REFERENCES `legal_cases` (`id`) ON DELETE RESTRICT ON UPDATE NO ACTION");
            statement.execute("ALTER TABLE `documents` ADD CONSTRAINT `fk_document_uploader` FOREIGN KEY (`uploaded_by`) REFERENCES `clients` (`id`) ON DELETE RESTRICT ON UPDATE NO ACTION");
            statement.execute("ALTER TABLE `lawyer_reviews` ADD CONSTRAINT `fk_review_case_participants` FOREIGN KEY (`case_id`, `client_id`, `lawyer_id`) REFERENCES `legal_cases` (`id`, `client_id`, `lawyer_id`) ON DELETE RESTRICT ON UPDATE NO ACTION");
            statement.execute("ALTER TABLE `lawyer_reviews` ADD CONSTRAINT `fk_review_client` FOREIGN KEY (`client_id`) REFERENCES `clients` (`id`) ON DELETE RESTRICT ON UPDATE NO ACTION");
            statement.execute("ALTER TABLE `lawyer_reviews` ADD CONSTRAINT `fk_review_lawyer` FOREIGN KEY (`lawyer_id`) REFERENCES `lawyers` (`id`) ON DELETE RESTRICT ON UPDATE NO ACTION");
            statement.execute("ALTER TABLE `lawyers` ADD CONSTRAINT `fk_lawyers_user_role` FOREIGN KEY (`user_id`, `account_role`) REFERENCES `users` (`id`, `role`) ON DELETE RESTRICT ON UPDATE RESTRICT");
            statement.execute("ALTER TABLE `legal_cases` ADD CONSTRAINT `fk_case_client` FOREIGN KEY (`client_id`) REFERENCES `clients` (`id`) ON DELETE RESTRICT ON UPDATE NO ACTION");
            statement.execute("ALTER TABLE `legal_cases` ADD CONSTRAINT `fk_case_lawyer` FOREIGN KEY (`lawyer_id`) REFERENCES `lawyers` (`id`) ON DELETE RESTRICT ON UPDATE NO ACTION");
            statement.execute("ALTER TABLE `meetings` ADD CONSTRAINT `meetings_ibfk_1` FOREIGN KEY (`case_id`) REFERENCES `legal_cases` (`id`) ON DELETE RESTRICT ON UPDATE NO ACTION");
            statement.execute("ALTER TABLE `notifications` ADD CONSTRAINT `notifications_ibfk_1` FOREIGN KEY (`recipient_id`) REFERENCES `users` (`id`) ON DELETE CASCADE ON UPDATE NO ACTION");
            statement.execute("ALTER TABLE `notifications` ADD CONSTRAINT `notifications_ibfk_2` FOREIGN KEY (`case_id`) REFERENCES `legal_cases` (`id`) ON DELETE CASCADE ON UPDATE NO ACTION");
        }
    }

    private static void requireEmpty(Connection connection, String sql, String message) throws SQLException {
        try (var statement = connection.createStatement(); var rows = statement.executeQuery(sql)) {
            if (rows.next()) throw new SQLException(message);
        }
    }
}
