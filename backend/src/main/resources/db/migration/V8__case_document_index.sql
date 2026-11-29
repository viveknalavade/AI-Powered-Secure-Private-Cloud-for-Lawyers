-- One bounded encrypted index per existing String case ID. No plaintext text or vectors.
CREATE TABLE case_document_indexes (
 case_id VARCHAR(32) PRIMARY KEY,
 state VARCHAR(16) NOT NULL,
 request_key VARCHAR(36) NOT NULL,
 started_at DATETIME(6) NOT NULL,
 completed_at DATETIME(6) NULL,
 source_hash CHAR(64) NULL,
 embedding_model VARCHAR(100) NULL,
 encrypted_index MEDIUMBLOB NULL,
 nonce VARBINARY(12) NULL,
 key_id VARCHAR(32) NULL,
 question_started_at DATETIME(6) NULL,
 question_key VARCHAR(36) NULL,
 CONSTRAINT ck_document_index_state CHECK(state IN ('RUNNING','READY','EMPTY','FAILED')),
 FOREIGN KEY(case_id) REFERENCES legal_cases(id) ON DELETE RESTRICT
) ENGINE=InnoDB;
