CREATE TABLE sanitation_terminal (
    id bigint NOT NULL AUTO_INCREMENT,
    terminal_uid varbinary(64) NOT NULL,
    token_sha256 binary(32) NOT NULL,
    credential_version bigint NOT NULL,
    expires_at datetime(3) NOT NULL,
    enabled bit(1) NOT NULL,
    tenant_id bigint NOT NULL DEFAULT '0',
    creator varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '创建者',
    create_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updater varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '更新者',
    update_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_terminal_uid (terminal_uid),
    UNIQUE KEY uk_terminal_token (token_sha256)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE sanitation_source_grant (
    id bigint NOT NULL AUTO_INCREMENT,
    terminal_id bigint NOT NULL,
    issuer varbinary(64) NOT NULL,
    device_uid varbinary(64) NOT NULL,
    project_id bigint NOT NULL,
    vehicle_id bigint NOT NULL,
    grant_version bigint NOT NULL,
    expires_at datetime(3) NOT NULL,
    enabled bit(1) NOT NULL,
    tenant_id bigint NOT NULL DEFAULT '0',
    creator varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '创建者',
    create_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updater varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '更新者',
    update_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
    PRIMARY KEY (id),
    KEY ix_grant_source (terminal_id, issuer, device_uid, tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
