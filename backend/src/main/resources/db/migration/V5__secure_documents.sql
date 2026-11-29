CREATE TABLE documents (
 id VARCHAR(32) PRIMARY KEY,
 case_id VARCHAR(32) NOT NULL,
 uploaded_by VARCHAR(32) NOT NULL,
 original_file_name VARCHAR(180) NOT NULL,
 storage_name VARCHAR(40) NOT NULL UNIQUE,
 media_type VARCHAR(100) NOT NULL,
 file_size BIGINT NOT NULL,
 checksum CHAR(64) NOT NULL,
 nonce VARBINARY(12) NOT NULL,
 key_id VARCHAR(32) NOT NULL,
 encryption_status VARCHAR(30) NOT NULL DEFAULT 'AES_256_GCM',
 created_at DATETIME(6) NOT NULL,
 updated_at DATETIME(6) NOT NULL,
 version BIGINT NOT NULL DEFAULT 0,
 CONSTRAINT ck_document_id CHECK (REGEXP_LIKE(id,'^DI_[0-9]{3,}$','c')),
 CONSTRAINT ck_document_size CHECK (file_size BETWEEN 1 AND 5242880),
 CONSTRAINT ck_document_encryption CHECK (encryption_status='AES_256_GCM'),
 CONSTRAINT fk_document_case FOREIGN KEY(case_id) REFERENCES legal_cases(id) ON DELETE RESTRICT,
 CONSTRAINT fk_document_uploader FOREIGN KEY(uploaded_by) REFERENCES clients(id) ON DELETE RESTRICT,
 INDEX idx_document_case(case_id,created_at,id)
) ENGINE=InnoDB;
INSERT INTO id_sequences(prefix,next_value) VALUES ('DI_',1);
