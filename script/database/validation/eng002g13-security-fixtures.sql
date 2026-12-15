-- Eng002g13 isolated identities only. The launcher substitutes digests, never raw terminal tokens.
INSERT INTO sanitation_terminal
(id,terminal_uid,token_sha256,credential_version,expires_at,enabled,tenant_id) VALUES
(13001,_binary'MOBA-TEST-T01',UNHEX('@TOKEN_A_SHA256@'),1,UTC_TIMESTAMP(3)+INTERVAL 2 DAY,1,1301),
(13002,_binary'MOBA-TEST-T02',UNHEX('@TOKEN_B_SHA256@'),1,UTC_TIMESTAMP(3)+INTERVAL 2 DAY,1,1301);

INSERT INTO sanitation_source_grant
(id,terminal_id,issuer,device_uid,project_id,vehicle_id,grant_version,expires_at,enabled,tenant_id) VALUES
(13101,13001,_binary'MOBA-TEST',_binary'MOBA-000001',13201,13301,1,UTC_TIMESTAMP(3)+INTERVAL 2 DAY,1,1301),
(13102,13002,_binary'MOBA-TEST',_binary'MOBA-000002',13202,13302,1,UTC_TIMESTAMP(3)+INTERVAL 2 DAY,1,1301);
