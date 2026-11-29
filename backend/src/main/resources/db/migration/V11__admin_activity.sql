CREATE TABLE admin_control (id INT PRIMARY KEY, CONSTRAINT ck_admin_control CHECK(id=1)) ENGINE=InnoDB;
INSERT INTO admin_control(id) VALUES(1);
CREATE TABLE admin_activity (
 id VARCHAR(32) PRIMARY KEY,
 actor_id VARCHAR(32) NOT NULL,
 target_id VARCHAR(32) NOT NULL,
 action VARCHAR(40) NOT NULL,
 reason VARCHAR(300) NOT NULL,
 created_at DATETIME(6) NOT NULL,
 updated_at DATETIME(6) NOT NULL,
 version BIGINT NOT NULL DEFAULT 0,
 CONSTRAINT ck_admin_activity_id CHECK(REGEXP_LIKE(id,'^ADI_[0-9]{3,}$','c')),
 INDEX ix_admin_activity_time(created_at,id)
) ENGINE=InnoDB;
INSERT INTO id_sequences(prefix,next_value) VALUES('ADI_',1);
