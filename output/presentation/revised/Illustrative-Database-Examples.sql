-- Fictional classroom dataset. Run only in an empty demonstration database.

-- Never run this against secure_lawyer_cloud. No real records or secrets are included.

CREATE DATABASE IF NOT EXISTS lexcore_presentation_demo CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

USE lexcore_presentation_demo;

CREATE TABLE `users` (
  `id` varchar(12) NOT NULL,
  `full_name` varchar(120) NOT NULL,
  `email` varchar(254) NOT NULL,
  `phone` bigint NOT NULL,
  `password_hash` varchar(60) NOT NULL,
  `role` enum('CLIENT','LAWYER','ADMIN') NOT NULL,
  `active` tinyint(1) NOT NULL DEFAULT '1',
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL DEFAULT '0',
  `token_version` bigint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_users_email` (`email`),
  UNIQUE KEY `uk_users_id_role` (`id`,`role`),
  KEY `idx_users_role_active` (`role`,`active`),
  CONSTRAINT `ck_users_hash` CHECK (regexp_like(`password_hash`,_utf8mb4'^[$]2[aby][$](0[4-9]|[12][0-9]|3[01])[$][./A-Za-z0-9]{53}$',_utf8mb4'c')),
  CONSTRAINT `ck_users_id` CHECK (regexp_like(`id`,_utf8mb4'^UI_[0-9]{3,}$',_utf8mb4'c')),
  CONSTRAINT `ck_users_name` CHECK ((char_length(trim(`full_name`)) > 0)),
  CONSTRAINT `ck_users_phone` CHECK ((`phone` between 6000000000 and 9999999999))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `clients` (
  `id` varchar(12) NOT NULL,
  `user_id` varchar(12) NOT NULL,
  `account_role` enum('CLIENT','LAWYER','ADMIN') NOT NULL DEFAULT 'CLIENT',
  `address` varchar(500) DEFAULT NULL,
  `city` varchar(100) DEFAULT NULL,
  `state` varchar(100) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_clients_user` (`user_id`),
  KEY `fk_clients_user_role` (`user_id`,`account_role`),
  CONSTRAINT `fk_clients_user_role` FOREIGN KEY (`user_id`, `account_role`) REFERENCES `users` (`id`, `role`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_clients_id` CHECK (regexp_like(`id`,_utf8mb4'^CI_[0-9]{3,}$',_utf8mb4'c')),
  CONSTRAINT `ck_clients_role` CHECK ((`account_role` = _utf8mb4'CLIENT'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `lawyers` (
  `id` varchar(12) NOT NULL,
  `user_id` varchar(12) NOT NULL,
  `account_role` enum('CLIENT','LAWYER','ADMIN') NOT NULL DEFAULT 'LAWYER',
  `bar_registration_number` varchar(100) NOT NULL,
  `specialization` varchar(100) NOT NULL,
  `years_of_experience` int NOT NULL DEFAULT '0',
  `profile_image_path` varchar(500) DEFAULT NULL,
  `address` varchar(500) DEFAULT NULL,
  `city` varchar(100) DEFAULT NULL,
  `state` varchar(100) DEFAULT NULL,
  `languages` varchar(500) DEFAULT NULL,
  `education` varchar(2000) DEFAULT NULL,
  `professional_experience` varchar(4000) DEFAULT NULL,
  `biography` varchar(2000) DEFAULT NULL,
  `consultation_type` enum('ONLINE','OFFLINE','BOTH') NOT NULL DEFAULT 'BOTH',
  `verification_status` enum('PENDING_VERIFICATION','VERIFIED','REJECTED') NOT NULL DEFAULT 'PENDING_VERIFICATION',
  `available` tinyint(1) NOT NULL DEFAULT '0',
  `consultation_fee` decimal(10,2) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL DEFAULT '0',
  `profile_photo` mediumblob,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_lawyers_user` (`user_id`),
  UNIQUE KEY `uk_lawyers_bar` (`bar_registration_number`),
  KEY `idx_lawyers_verification` (`verification_status`),
  KEY `idx_lawyers_discovery` (`specialization`,`city`),
  KEY `fk_lawyers_user_role` (`user_id`,`account_role`),
  CONSTRAINT `fk_lawyers_user_role` FOREIGN KEY (`user_id`, `account_role`) REFERENCES `users` (`id`, `role`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_lawyers_experience` CHECK ((`years_of_experience` between 0 and 80)),
  CONSTRAINT `ck_lawyers_fee` CHECK (((`consultation_fee` is null) or (`consultation_fee` >= 0))),
  CONSTRAINT `ck_lawyers_id` CHECK (regexp_like(`id`,_utf8mb4'^LI_[0-9]{2,}$',_utf8mb4'c')),
  CONSTRAINT `ck_lawyers_role` CHECK ((`account_role` = _utf8mb4'LAWYER'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `admins` (
  `id` varchar(12) NOT NULL,
  `user_id` varchar(12) NOT NULL,
  `account_role` enum('CLIENT','LAWYER','ADMIN') NOT NULL DEFAULT 'ADMIN',
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_admins_user` (`user_id`),
  KEY `fk_admins_user_role` (`user_id`,`account_role`),
  CONSTRAINT `fk_admins_user_role` FOREIGN KEY (`user_id`, `account_role`) REFERENCES `users` (`id`, `role`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_admins_id` CHECK (regexp_like(`id`,_utf8mb4'^AI_[0-9]{2,}$',_utf8mb4'c')),
  CONSTRAINT `ck_admins_role` CHECK ((`account_role` = _utf8mb4'ADMIN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `legal_cases` (
  `id` varchar(12) NOT NULL,
  `client_id` varchar(12) NOT NULL,
  `lawyer_id` varchar(12) NOT NULL,
  `submission_key` varchar(36) NOT NULL,
  `title` varchar(200) NOT NULL,
  `category` varchar(100) NOT NULL,
  `description` text NOT NULL,
  `incident_date` date DEFAULT NULL,
  `location` varchar(300) NOT NULL,
  `additional_information` text,
  `status` varchar(30) NOT NULL DEFAULT 'SUBMITTED',
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL DEFAULT '0',
  `decision_note` varchar(2000) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_case_submission` (`client_id`,`submission_key`),
  UNIQUE KEY `uk_case_participants` (`id`,`client_id`,`lawyer_id`),
  KEY `idx_case_client_date` (`client_id`,`created_at`,`id`),
  KEY `idx_case_lawyer_status` (`lawyer_id`,`status`,`created_at`),
  CONSTRAINT `fk_case_client` FOREIGN KEY (`client_id`) REFERENCES `clients` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_case_lawyer` FOREIGN KEY (`lawyer_id`) REFERENCES `lawyers` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `ck_case_id` CHECK (regexp_like(`id`,_utf8mb4'^CA_[0-9]{3,}$',_utf8mb4'c')),
  CONSTRAINT `ck_case_status` CHECK ((`status` in (_utf8mb4'SUBMITTED',_utf8mb4'UNDER_REVIEW',_utf8mb4'AI_ANALYZED',_utf8mb4'ACCEPTED',_utf8mb4'REJECTED',_utf8mb4'MEETING_SCHEDULED',_utf8mb4'IN_PROGRESS',_utf8mb4'CLOSED')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `documents` (
  `id` varchar(12) NOT NULL,
  `case_id` varchar(12) NOT NULL,
  `uploaded_by` varchar(12) NOT NULL,
  `original_file_name` varchar(180) NOT NULL,
  `storage_name` varchar(40) NOT NULL,
  `media_type` varchar(100) NOT NULL,
  `file_size` bigint NOT NULL,
  `checksum` char(64) NOT NULL,
  `nonce` varbinary(12) NOT NULL,
  `key_id` varchar(32) NOT NULL,
  `encryption_status` varchar(30) NOT NULL DEFAULT 'AES_256_GCM',
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `storage_name` (`storage_name`),
  KEY `idx_document_case` (`case_id`,`created_at`,`id`),
  KEY `fk_document_uploader` (`uploaded_by`),
  CONSTRAINT `fk_document_case` FOREIGN KEY (`case_id`) REFERENCES `legal_cases` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_document_uploader` FOREIGN KEY (`uploaded_by`) REFERENCES `clients` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `ck_document_encryption` CHECK ((`encryption_status` = _utf8mb4'AES_256_GCM')),
  CONSTRAINT `ck_document_id` CHECK (regexp_like(`id`,_utf8mb4'^DI_[0-9]{3,}$',_utf8mb4'c')),
  CONSTRAINT `ck_document_size` CHECK ((`file_size` between 1 and 5242880))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `case_history` (
  `id` varchar(12) NOT NULL,
  `case_id` varchar(12) NOT NULL,
  `actor_id` varchar(12) NOT NULL,
  `status` varchar(30) NOT NULL,
  `note` varchar(2000) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_history_case` (`case_id`,`created_at`,`id`),
  KEY `case_history_ibfk_2` (`actor_id`),
  CONSTRAINT `case_history_ibfk_1` FOREIGN KEY (`case_id`) REFERENCES `legal_cases` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `case_history_ibfk_2` FOREIGN KEY (`actor_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `ck_history_id` CHECK (regexp_like(`id`,_utf8mb4'^CHI_[0-9]{3,}$',_utf8mb4'c')),
  CONSTRAINT `ck_history_status` CHECK ((`status` in (_utf8mb4'SUBMITTED',_utf8mb4'UNDER_REVIEW',_utf8mb4'AI_ANALYZED',_utf8mb4'ACCEPTED',_utf8mb4'REJECTED',_utf8mb4'MEETING_SCHEDULED',_utf8mb4'IN_PROGRESS',_utf8mb4'CLOSED')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `case_summaries` (
  `id` varchar(12) NOT NULL,
  `case_id` varchar(12) NOT NULL,
  `request_key` varchar(36) NOT NULL,
  `state` varchar(16) NOT NULL,
  `started_at` datetime(6) NOT NULL,
  `completed_at` datetime(6) DEFAULT NULL,
  `source_hash` char(64) DEFAULT NULL,
  `encrypted_result` mediumblob,
  `nonce` varbinary(12) DEFAULT NULL,
  `key_id` varchar(32) DEFAULT NULL,
  `model` varchar(100) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `case_id` (`case_id`),
  CONSTRAINT `case_summaries_ibfk_1` FOREIGN KEY (`case_id`) REFERENCES `legal_cases` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `ck_summary_id` CHECK (regexp_like(`id`,_utf8mb4'^CSI_[0-9]{3,}$',_utf8mb4'c')),
  CONSTRAINT `ck_summary_state` CHECK ((`state` in (_utf8mb4'RUNNING',_utf8mb4'COMPLETE',_utf8mb4'FAILED')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `case_document_indexes` (
  `case_id` varchar(12) NOT NULL,
  `state` varchar(16) NOT NULL,
  `request_key` varchar(36) NOT NULL,
  `started_at` datetime(6) NOT NULL,
  `completed_at` datetime(6) DEFAULT NULL,
  `source_hash` char(64) DEFAULT NULL,
  `embedding_model` varchar(100) DEFAULT NULL,
  `encrypted_index` mediumblob,
  `nonce` varbinary(12) DEFAULT NULL,
  `key_id` varchar(32) DEFAULT NULL,
  `question_started_at` datetime(6) DEFAULT NULL,
  `question_key` varchar(36) DEFAULT NULL,
  PRIMARY KEY (`case_id`),
  CONSTRAINT `case_document_indexes_ibfk_1` FOREIGN KEY (`case_id`) REFERENCES `legal_cases` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `ck_document_index_state` CHECK ((`state` in (_utf8mb4'RUNNING',_utf8mb4'READY',_utf8mb4'EMPTY',_utf8mb4'FAILED')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `meetings` (
  `id` varchar(12) NOT NULL,
  `case_id` varchar(12) NOT NULL,
  `request_key` varchar(36) NOT NULL,
  `starts_at` datetime(6) NOT NULL,
  `ends_at` datetime(6) NOT NULL,
  `type` varchar(12) NOT NULL,
  `status` varchar(24) NOT NULL,
  `destination` varchar(500) NOT NULL,
  `notes` varchar(2000) DEFAULT NULL,
  `response_note` varchar(1000) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_meeting_request` (`case_id`,`request_key`),
  KEY `ix_meeting_time` (`starts_at`,`ends_at`),
  CONSTRAINT `meetings_ibfk_1` FOREIGN KEY (`case_id`) REFERENCES `legal_cases` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `ck_meeting_id` CHECK (regexp_like(`id`,_utf8mb4'^MI_[0-9]{3,}$',_utf8mb4'c')),
  CONSTRAINT `ck_meeting_status` CHECK ((`status` in (_utf8mb4'PROPOSED',_utf8mb4'CONFIRMED',_utf8mb4'RESCHEDULE_REQUESTED',_utf8mb4'CANCELLED'))),
  CONSTRAINT `ck_meeting_time` CHECK ((`ends_at` > `starts_at`)),
  CONSTRAINT `ck_meeting_type` CHECK ((`type` in (_utf8mb4'ONLINE',_utf8mb4'OFFLINE')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `notifications` (
  `id` varchar(12) NOT NULL,
  `recipient_id` varchar(12) NOT NULL,
  `case_id` varchar(12) NOT NULL,
  `meeting_id` varchar(12) DEFAULT NULL,
  `event_key` varchar(120) NOT NULL,
  `type` varchar(40) NOT NULL,
  `message` varchar(250) NOT NULL,
  `read_at` datetime(6) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_notification_event` (`recipient_id`,`event_key`),
  KEY `ix_notification_inbox` (`recipient_id`,`created_at`,`id`),
  KEY `ix_notification_unread` (`recipient_id`,`read_at`),
  KEY `notifications_ibfk_2` (`case_id`),
  CONSTRAINT `notifications_ibfk_1` FOREIGN KEY (`recipient_id`) REFERENCES `users` (`id`) ON DELETE CASCADE,
  CONSTRAINT `notifications_ibfk_2` FOREIGN KEY (`case_id`) REFERENCES `legal_cases` (`id`) ON DELETE CASCADE,
  CONSTRAINT `ck_notification_id` CHECK (regexp_like(`id`,_utf8mb4'^NI_[0-9]{3,}$',_utf8mb4'c'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `lawyer_reviews` (
  `id` varchar(12) NOT NULL,
  `lawyer_id` varchar(12) NOT NULL,
  `client_id` varchar(12) NOT NULL,
  `case_id` varchar(12) NOT NULL,
  `rating` int NOT NULL,
  `comment` varchar(2000) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_review_case` (`case_id`),
  KEY `idx_review_lawyer_date` (`lawyer_id`,`created_at`),
  KEY `fk_review_case_participants` (`case_id`,`client_id`,`lawyer_id`),
  KEY `fk_review_client` (`client_id`),
  CONSTRAINT `fk_review_case_participants` FOREIGN KEY (`case_id`, `client_id`, `lawyer_id`) REFERENCES `legal_cases` (`id`, `client_id`, `lawyer_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_review_client` FOREIGN KEY (`client_id`) REFERENCES `clients` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_review_lawyer` FOREIGN KEY (`lawyer_id`) REFERENCES `lawyers` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `ck_review_case_id` CHECK (regexp_like(`case_id`,_utf8mb4'^CA_[0-9]{3,}$',_utf8mb4'c')),
  CONSTRAINT `ck_review_id` CHECK (regexp_like(`id`,_utf8mb4'^RI_[0-9]{3,}$',_utf8mb4'c')),
  CONSTRAINT `ck_review_rating` CHECK ((`rating` between 1 and 5))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `admin_activity` (
  `id` varchar(12) NOT NULL,
  `actor_id` varchar(12) NOT NULL,
  `target_id` varchar(12) NOT NULL,
  `action` varchar(40) NOT NULL,
  `reason` varchar(300) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `ix_admin_activity_time` (`created_at`,`id`),
  CONSTRAINT `ck_admin_activity_id` CHECK (regexp_like(`id`,_utf8mb4'^ADI_[0-9]{3,}$',_utf8mb4'c'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `admin_control` (
  `id` int NOT NULL,
  PRIMARY KEY (`id`),
  CONSTRAINT `ck_admin_control` CHECK ((`id` = 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `id_sequences` (
  `prefix` varchar(8) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  `next_value` bigint NOT NULL,
  PRIMARY KEY (`prefix`),
  CONSTRAINT `ck_sequence_positive` CHECK ((`next_value` > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `flyway_schema_history` (
  `installed_rank` int NOT NULL,
  `version` varchar(50) DEFAULT NULL,
  `description` varchar(200) NOT NULL,
  `type` varchar(20) NOT NULL,
  `script` varchar(1000) NOT NULL,
  `checksum` int DEFAULT NULL,
  `installed_by` varchar(100) NOT NULL,
  `installed_on` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `execution_time` int NOT NULL,
  `success` tinyint(1) NOT NULL,
  PRIMARY KEY (`installed_rank`),
  KEY `flyway_schema_history_s_idx` (`success`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

SET @now = '2026-09-21 09:00:00';

SET @demo_hash = '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy';

INSERT INTO users
  (id, full_name, email, phone, password_hash, role, created_at, updated_at)
VALUES
  ('UI_001', 'Tejas Demo', 'tejas@example.test', 9876543210, @demo_hash, 'CLIENT', @now, @now);

INSERT INTO users
  (id, full_name, email, phone, password_hash, role, created_at, updated_at)
VALUES
  ('UI_002', 'Lawyer Demo', 'lawyer@example.test', 9876543210, @demo_hash, 'LAWYER', @now, @now);

INSERT INTO users
  (id, full_name, email, phone, password_hash, role, created_at, updated_at)
VALUES
  ('UI_003', 'Admin Demo', 'admin@example.test', 9876543210, @demo_hash, 'ADMIN', @now, @now);

INSERT INTO clients
  (id, user_id, city, state, created_at, updated_at)
VALUES
  ('CI_101', 'UI_001', 'Pune', 'Maharashtra', @now, @now);

INSERT INTO lawyers
  (id, user_id, bar_registration_number, specialization, years_of_experience, verification_status, available, created_at, updated_at)
VALUES
  ('LI_01', 'UI_002', 'DEMO/BAR/001', 'Civil Law', 5, 'VERIFIED', 1, @now, @now);

INSERT INTO admins
  (id, user_id, created_at, updated_at)
VALUES
  ('AI_01', 'UI_003', @now, @now);

INSERT INTO legal_cases
  (id, client_id, lawyer_id, submission_key, title, category, description, location, status, created_at, updated_at)
VALUES
  ('CA_001', 'CI_101', 'LI_01', '550e8400-e29b-41d4-a716-446655440000', 'Marker dispute - demo', 'General', 'Fictional classroom complaint.', 'Pune classroom', 'ACCEPTED', @now, @now);

INSERT INTO legal_cases
  (id, client_id, lawyer_id, submission_key, title, category, description, location, status, created_at, updated_at)
VALUES
  ('CA_002', 'CI_101', 'LI_01', '550e8400-e29b-41d4-a716-446655440001', 'Closed matter - SQL fixture', 'General', 'Fictional classroom complaint.', 'Pune classroom', 'CLOSED', @now, @now);

INSERT INTO documents
  (id, case_id, uploaded_by, original_file_name, storage_name, media_type, file_size, checksum, nonce, key_id, created_at, updated_at)
VALUES
  ('DI_001', 'CA_001', 'CI_101', 'statement.pdf', 'demo-evidence.enc', 'application/pdf', 2048, SHA2('demo',256), UNHEX('00112233445566778899aabb'), 'demo-key', @now, @now);

INSERT INTO case_history
  (id, case_id, actor_id, status, note, created_at, updated_at)
VALUES
  ('CHI_001', 'CA_001', 'UI_002', 'ACCEPTED', 'Accepted for initial review.', @now, @now);

INSERT INTO case_summaries
  (id, case_id, request_key, state, started_at, created_at, updated_at)
VALUES
  ('CSI_001', 'CA_001', '550e8400-e29b-41d4-a716-446655440000', 'RUNNING', @now, @now, @now);

INSERT INTO case_document_indexes
  (case_id, state, request_key, started_at)
VALUES
  ('CA_001', 'RUNNING', '550e8400-e29b-41d4-a716-446655440000', @now);

INSERT INTO meetings
  (id, case_id, request_key, starts_at, ends_at, type, status, destination, created_at, updated_at)
VALUES
  ('MI_001', 'CA_001', '550e8400-e29b-41d4-a716-446655440000', '2026-09-22 10:00:00', '2026-09-22 10:30:00', 'ONLINE', 'PROPOSED', 'https://meet.example.test/demo', @now, @now);

INSERT INTO notifications
  (id, recipient_id, case_id, meeting_id, event_key, type, message, created_at, updated_at)
VALUES
  ('NI_001', 'UI_001', 'CA_001', 'MI_001', 'demo-meeting-proposed', 'MEETING_PROPOSED', 'A meeting has been proposed.', @now, @now);

INSERT INTO lawyer_reviews
  (id, case_id, client_id, lawyer_id, rating, comment, created_at, updated_at)
VALUES
  ('RI_001', 'CA_002', 'CI_101', 'LI_01', 5, 'Clear explanation - demo.', @now, @now);

INSERT INTO admin_activity
  (id, actor_id, target_id, action, reason, created_at, updated_at)
VALUES
  ('ADI_001', 'UI_003', 'UI_002', 'VERIFY_LAWYER', 'Demo credential check.', @now, @now);

INSERT INTO admin_control
  (id)
VALUES
  (1);

INSERT INTO id_sequences
  (prefix, next_value)
VALUES
  ('UI_', 4);

INSERT INTO id_sequences
  (prefix, next_value)
VALUES
  ('CI_', 102);

INSERT INTO id_sequences
  (prefix, next_value)
VALUES
  ('LI_', 2);

INSERT INTO id_sequences
  (prefix, next_value)
VALUES
  ('AI_', 2);

INSERT INTO id_sequences
  (prefix, next_value)
VALUES
  ('CA_', 3);

INSERT INTO id_sequences
  (prefix, next_value)
VALUES
  ('DI_', 2);

INSERT INTO id_sequences
  (prefix, next_value)
VALUES
  ('CHI_', 2);

INSERT INTO id_sequences
  (prefix, next_value)
VALUES
  ('CSI_', 2);

INSERT INTO id_sequences
  (prefix, next_value)
VALUES
  ('MI_', 2);

INSERT INTO id_sequences
  (prefix, next_value)
VALUES
  ('NI_', 2);

INSERT INTO id_sequences
  (prefix, next_value)
VALUES
  ('RI_', 2);

INSERT INTO id_sequences
  (prefix, next_value)
VALUES
  ('ADI_', 2);

INSERT INTO flyway_schema_history
  (installed_rank, version, description, type, script, installed_by, execution_time, success)
VALUES
  (12, '12', 'compact ids and indian phones', 'JDBC', 'db.migration.V12__compact_ids_and_indian_phones', 'demo_migration', 1440, 1);