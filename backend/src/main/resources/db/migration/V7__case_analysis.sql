CREATE TABLE case_summaries (
 id VARCHAR(32) PRIMARY KEY,
 case_id VARCHAR(32) NOT NULL UNIQUE,
 request_key VARCHAR(36) NOT NULL,
 state VARCHAR(16) NOT NULL,
 started_at DATETIME(6) NOT NULL,
 completed_at DATETIME(6) NULL,
 source_hash CHAR(64) NULL,
 encrypted_result MEDIUMBLOB NULL,
 nonce VARBINARY(12) NULL,
 key_id VARCHAR(32) NULL,
 model VARCHAR(100) NULL,
 created_at DATETIME(6) NOT NULL,
 updated_at DATETIME(6) NOT NULL,
 version BIGINT NOT NULL DEFAULT 0,
 CONSTRAINT ck_summary_id CHECK(REGEXP_LIKE(id,'^CSI_[0-9]{3,}$','c')),
 CONSTRAINT ck_summary_state CHECK(state IN ('RUNNING','COMPLETE','FAILED')),
 FOREIGN KEY(case_id) REFERENCES legal_cases(id) ON DELETE RESTRICT
) ENGINE=InnoDB;
INSERT INTO id_sequences(prefix,next_value) VALUES('CSI_',1);
