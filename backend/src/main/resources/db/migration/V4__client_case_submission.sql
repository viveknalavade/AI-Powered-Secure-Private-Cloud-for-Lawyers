CREATE TABLE legal_cases (
    id VARCHAR(32) NOT NULL PRIMARY KEY,
    client_id VARCHAR(32) NOT NULL,
    lawyer_id VARCHAR(32) NOT NULL,
    submission_key VARCHAR(36) NOT NULL,
    title VARCHAR(200) NOT NULL,
    category VARCHAR(100) NOT NULL,
    description TEXT NOT NULL,
    incident_date DATE NULL,
    location VARCHAR(300) NOT NULL,
    additional_information TEXT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_case_id CHECK (REGEXP_LIKE(id, '^CA_[0-9]{3,}$', 'c')),
    CONSTRAINT ck_case_status CHECK (status IN ('SUBMITTED','UNDER_REVIEW','AI_ANALYZED','ACCEPTED','REJECTED','MEETING_SCHEDULED','IN_PROGRESS','CLOSED')),
    CONSTRAINT fk_case_client FOREIGN KEY (client_id) REFERENCES clients(id) ON DELETE RESTRICT,
    CONSTRAINT fk_case_lawyer FOREIGN KEY (lawyer_id) REFERENCES lawyers(id) ON DELETE RESTRICT,
    CONSTRAINT uk_case_submission UNIQUE (client_id, submission_key),
    CONSTRAINT uk_case_participants UNIQUE (id, client_id, lawyer_id),
    INDEX idx_case_client_date (client_id, created_at, id),
    INDEX idx_case_lawyer_status (lawyer_id, status, created_at)
) ENGINE=InnoDB;
INSERT INTO id_sequences (prefix,next_value) VALUES ('CA_',1);
-- Bind reviews to the actual case AND its participants. Completion is still gated.
ALTER TABLE lawyer_reviews ADD CONSTRAINT fk_review_case_participants
    FOREIGN KEY (case_id,client_id,lawyer_id) REFERENCES legal_cases(id,client_id,lawyer_id) ON DELETE RESTRICT;
