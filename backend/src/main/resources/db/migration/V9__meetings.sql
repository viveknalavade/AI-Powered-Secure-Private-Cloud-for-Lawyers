CREATE TABLE meetings (
 id VARCHAR(32) PRIMARY KEY,
 case_id VARCHAR(32) NOT NULL,
 request_key VARCHAR(36) NOT NULL,
 starts_at DATETIME(6) NOT NULL,
 ends_at DATETIME(6) NOT NULL,
 type VARCHAR(12) NOT NULL,
 status VARCHAR(24) NOT NULL,
 destination VARCHAR(500) NOT NULL,
 notes VARCHAR(2000) NULL,
 response_note VARCHAR(1000) NULL,
 created_at DATETIME(6) NOT NULL,
 updated_at DATETIME(6) NOT NULL,
 version BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uq_meeting_request(case_id,request_key),
 INDEX ix_meeting_time(starts_at,ends_at),
 CONSTRAINT ck_meeting_id CHECK(REGEXP_LIKE(id,'^MI_[0-9]{3,}$','c')),
 CONSTRAINT ck_meeting_time CHECK(ends_at>starts_at),
 CONSTRAINT ck_meeting_type CHECK(type IN ('ONLINE','OFFLINE')),
 CONSTRAINT ck_meeting_status CHECK(status IN ('PROPOSED','CONFIRMED','RESCHEDULE_REQUESTED','CANCELLED')),
 FOREIGN KEY(case_id) REFERENCES legal_cases(id) ON DELETE RESTRICT
) ENGINE=InnoDB;
INSERT INTO id_sequences(prefix,next_value) VALUES('MI_',1);
