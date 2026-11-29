-- Phase 2 only. InnoDB transactions protect ID allocation and relationship integrity.
CREATE TABLE id_sequences (
    prefix VARCHAR(8) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    next_value BIGINT NOT NULL,
    CONSTRAINT ck_sequence_positive CHECK (next_value > 0)
) ENGINE=InnoDB;

INSERT INTO id_sequences (prefix, next_value) VALUES
    ('UI_', 1), ('CI_', 101), ('LI_', 1), ('AI_', 1);

CREATE TABLE users (
    id VARCHAR(32) NOT NULL PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(254) NOT NULL,
    phone VARCHAR(16) NOT NULL,
    password_hash VARCHAR(60) NOT NULL,
    role ENUM('CLIENT', 'LAWYER', 'ADMIN') NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT uk_users_id_role UNIQUE (id, role),
    CONSTRAINT ck_users_id CHECK (REGEXP_LIKE(id, '^UI_[0-9]{3,}$', 'c')),
    CONSTRAINT ck_users_name CHECK (CHAR_LENGTH(TRIM(full_name)) > 0),
    CONSTRAINT ck_users_hash CHECK (REGEXP_LIKE(password_hash, '^[$]2[aby][$](0[4-9]|[12][0-9]|3[01])[$][./A-Za-z0-9]{53}$', 'c')),
    INDEX idx_users_role_active (role, active)
) ENGINE=InnoDB;

CREATE TABLE clients (
    id VARCHAR(32) NOT NULL PRIMARY KEY,
    user_id VARCHAR(32) NOT NULL,
    account_role ENUM('CLIENT', 'LAWYER', 'ADMIN') NOT NULL DEFAULT 'CLIENT',
    address VARCHAR(500),
    city VARCHAR(100),
    state VARCHAR(100),
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_clients_user UNIQUE (user_id),
    CONSTRAINT ck_clients_id CHECK (REGEXP_LIKE(id, '^CI_[0-9]{3,}$', 'c')),
    CONSTRAINT ck_clients_role CHECK (account_role = 'CLIENT'),
    CONSTRAINT fk_clients_user_role FOREIGN KEY (user_id, account_role)
        REFERENCES users (id, role) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE lawyers (
    id VARCHAR(32) NOT NULL PRIMARY KEY,
    user_id VARCHAR(32) NOT NULL,
    account_role ENUM('CLIENT', 'LAWYER', 'ADMIN') NOT NULL DEFAULT 'LAWYER',
    bar_registration_number VARCHAR(100) NOT NULL,
    specialization VARCHAR(100) NOT NULL,
    years_of_experience INT NOT NULL DEFAULT 0,
    profile_image_path VARCHAR(500),
    address VARCHAR(500),
    city VARCHAR(100),
    state VARCHAR(100),
    languages VARCHAR(500),
    education VARCHAR(2000),
    professional_experience VARCHAR(4000),
    biography VARCHAR(2000),
    consultation_type ENUM('ONLINE', 'OFFLINE', 'BOTH') NOT NULL DEFAULT 'BOTH',
    verification_status ENUM('PENDING_VERIFICATION', 'VERIFIED', 'REJECTED') NOT NULL DEFAULT 'PENDING_VERIFICATION',
    available BOOLEAN NOT NULL DEFAULT FALSE,
    consultation_fee DECIMAL(10,2),
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_lawyers_user UNIQUE (user_id),
    CONSTRAINT uk_lawyers_bar UNIQUE (bar_registration_number),
    CONSTRAINT ck_lawyers_id CHECK (REGEXP_LIKE(id, '^LI_[0-9]{2,}$', 'c')),
    CONSTRAINT ck_lawyers_role CHECK (account_role = 'LAWYER'),
    CONSTRAINT ck_lawyers_experience CHECK (years_of_experience BETWEEN 0 AND 80),
    CONSTRAINT ck_lawyers_fee CHECK (consultation_fee IS NULL OR consultation_fee >= 0),
    CONSTRAINT fk_lawyers_user_role FOREIGN KEY (user_id, account_role)
        REFERENCES users (id, role) ON DELETE RESTRICT ON UPDATE RESTRICT,
    INDEX idx_lawyers_verification (verification_status),
    INDEX idx_lawyers_discovery (specialization, city)
) ENGINE=InnoDB;

CREATE TABLE admins (
    id VARCHAR(32) NOT NULL PRIMARY KEY,
    user_id VARCHAR(32) NOT NULL,
    account_role ENUM('CLIENT', 'LAWYER', 'ADMIN') NOT NULL DEFAULT 'ADMIN',
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_admins_user UNIQUE (user_id),
    CONSTRAINT ck_admins_id CHECK (REGEXP_LIKE(id, '^AI_[0-9]{2,}$', 'c')),
    CONSTRAINT ck_admins_role CHECK (account_role = 'ADMIN'),
    CONSTRAINT fk_admins_user_role FOREIGN KEY (user_id, account_role)
        REFERENCES users (id, role) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;
