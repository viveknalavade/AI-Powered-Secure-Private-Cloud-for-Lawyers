ALTER TABLE lawyers ADD COLUMN profile_photo MEDIUMBLOB NULL;
INSERT INTO id_sequences (prefix, next_value) VALUES ('RI_', 1);

CREATE TABLE lawyer_reviews (
    id VARCHAR(32) NOT NULL PRIMARY KEY,
    lawyer_id VARCHAR(32) NOT NULL,
    client_id VARCHAR(32) NOT NULL,
    case_id VARCHAR(32) NOT NULL,
    rating INT NOT NULL,
    comment VARCHAR(2000) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_review_case UNIQUE (case_id),
    CONSTRAINT ck_review_id CHECK (REGEXP_LIKE(id, '^RI_[0-9]{3,}$', 'c')),
    CONSTRAINT ck_review_case_id CHECK (REGEXP_LIKE(case_id, '^CA_[0-9]{3,}$', 'c')),
    CONSTRAINT ck_review_rating CHECK (rating BETWEEN 1 AND 5),
    CONSTRAINT fk_review_lawyer FOREIGN KEY (lawyer_id) REFERENCES lawyers(id) ON DELETE RESTRICT,
    CONSTRAINT fk_review_client FOREIGN KEY (client_id) REFERENCES clients(id) ON DELETE RESTRICT,
    INDEX idx_review_lawyer_date (lawyer_id, created_at)
) ENGINE=InnoDB;
-- The cases table does not exist until the case-management phase. Its migration must
-- add the case_id FK. Production review creation fails closed until the eligibility
-- adapter can verify an actual completed case; no seeded reviews or fake cases.
