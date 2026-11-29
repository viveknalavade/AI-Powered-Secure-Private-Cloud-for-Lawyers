CREATE TABLE notifications (
 id VARCHAR(32) PRIMARY KEY,
 recipient_id VARCHAR(32) NOT NULL,
 case_id VARCHAR(32) NOT NULL,
 meeting_id VARCHAR(32) NULL,
 event_key VARCHAR(120) NOT NULL,
 type VARCHAR(40) NOT NULL,
 message VARCHAR(250) NOT NULL,
 read_at DATETIME(6) NULL,
 created_at DATETIME(6) NOT NULL,
 updated_at DATETIME(6) NOT NULL,
 version BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uq_notification_event(recipient_id,event_key),
 INDEX ix_notification_inbox(recipient_id,created_at,id),
 INDEX ix_notification_unread(recipient_id,read_at),
 CONSTRAINT ck_notification_id CHECK(REGEXP_LIKE(id,'^NI_[0-9]{3,}$','c')),
 FOREIGN KEY(recipient_id) REFERENCES users(id) ON DELETE CASCADE,
 FOREIGN KEY(case_id) REFERENCES legal_cases(id) ON DELETE CASCADE
) ENGINE=InnoDB;
INSERT INTO id_sequences(prefix,next_value) VALUES('NI_',1);
