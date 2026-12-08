-- Isolated MySQL 8.4 candidate DDL.
CREATE TABLE authority (
 id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, issuer VARBINARY(64) NOT NULL,
 device_uid VARBINARY(64) NOT NULL, epoch BIGINT UNSIGNED NOT NULL,
 event_seq BIGINT UNSIGNED NOT NULL, tenant VARBINARY(64) NOT NULL,
 project VARBINARY(64) NOT NULL, auth_version BIGINT UNSIGNED NOT NULL,
 committed_at_utc DATETIME(3) NOT NULL, UNIQUE KEY source_identity(issuer,device_uid,epoch,event_seq)
) ENGINE=InnoDB;
CREATE TABLE original (
 record_id BIGINT UNSIGNED PRIMARY KEY, payload BLOB NOT NULL, digest BINARY(32) NOT NULL,
 FOREIGN KEY (record_id) REFERENCES authority(id)
) ENGINE=InnoDB;
CREATE TABLE outbox (
 event_id VARBINARY(80) PRIMARY KEY, record_id BIGINT UNSIGNED NOT NULL, kind VARBINARY(32) NOT NULL,
 version SMALLINT UNSIGNED NOT NULL, payload BLOB NOT NULL, created_at DATETIME(3) NOT NULL,
 state ENUM('PENDING','CLAIMED','RETRY_WAIT','PUBLISHED','DEAD') NOT NULL,
 attempts INT UNSIGNED NOT NULL DEFAULT 0, next_retry DATETIME(3), owner VARBINARY(64),
 lease_until DATETIME(3), lease_version BIGINT UNSIGNED NOT NULL DEFAULT 0,
 last_error VARCHAR(128), published_at DATETIME(3),
 UNIQUE KEY one_event(record_id,kind), KEY publication(state,next_retry,lease_until),
 FOREIGN KEY (record_id) REFERENCES original(record_id)
) ENGINE=InnoDB;
CREATE TABLE authorization(scope_id BIGINT UNSIGNED PRIMARY KEY, version BIGINT UNSIGNED NOT NULL, enabled BOOLEAN NOT NULL) ENGINE=InnoDB;
CREATE TABLE conflict_evidence (
 id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, record_id BIGINT UNSIGNED NOT NULL,
 submitted_digest BINARY(32) NOT NULL, tenant VARBINARY(64) NOT NULL,
 evidence_reference VARBINARY(80) NOT NULL, received_at DATETIME(3) NOT NULL,
 state VARCHAR(24) NOT NULL, KEY conflict_record(record_id)
) ENGINE=InnoDB;
-- Separate BUSINESS transaction resource; no cross-schema foreign key.
CREATE TABLE inbox(consumer_id VARBINARY(40) NOT NULL,event_id VARBINARY(80) NOT NULL,
 PRIMARY KEY(consumer_id,event_id)) ENGINE=InnoDB;
