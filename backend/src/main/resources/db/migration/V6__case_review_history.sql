ALTER TABLE legal_cases ADD COLUMN decision_note VARCHAR(2000) NULL;
CREATE TABLE case_history (
 id VARCHAR(32) PRIMARY KEY,
 case_id VARCHAR(32) NOT NULL,
 actor_id VARCHAR(32) NOT NULL,
 status VARCHAR(30) NOT NULL,
 note VARCHAR(2000) NULL,
 created_at DATETIME(6) NOT NULL,
 updated_at DATETIME(6) NOT NULL,
 version BIGINT NOT NULL DEFAULT 0,
 CONSTRAINT ck_history_id CHECK(REGEXP_LIKE(id,'^CHI_[0-9]{3,}$','c')),
 CONSTRAINT ck_history_status CHECK(status IN ('SUBMITTED','UNDER_REVIEW','AI_ANALYZED','ACCEPTED','REJECTED','MEETING_SCHEDULED','IN_PROGRESS','CLOSED')),
 FOREIGN KEY(case_id) REFERENCES legal_cases(id) ON DELETE RESTRICT,
 FOREIGN KEY(actor_id) REFERENCES users(id) ON DELETE RESTRICT,
 INDEX idx_history_case(case_id,created_at,id)
) ENGINE=InnoDB;
INSERT INTO case_history(id,case_id,actor_id,status,created_at,updated_at)
 SELECT CONCAT('CHI_',SUBSTRING(c.id,4)),c.id,cl.user_id,'SUBMITTED',c.created_at,c.created_at
 FROM legal_cases c JOIN clients cl ON cl.id=c.client_id;
INSERT INTO id_sequences(prefix,next_value) SELECT 'CHI_',next_value FROM id_sequences WHERE prefix='CA_';
