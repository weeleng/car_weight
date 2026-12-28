-- ENG-002G-26 isolated validation only. Verify parent 341000 and absence of all IDs, path, component, permission before executing.
-- RuoYi system_menu only; no system_role_menu, no automatic grant; not Flyway or production approval.
SET NAMES utf8mb4;
START TRANSACTION;
INSERT INTO system_menu (id,name,permission,type,sort,parent_id,path,icon,component,component_name,always_show,keep_alive) VALUES
(341250,'电子围栏管理','',2,33,341000,'geofence','ep:map-location','sanitation/geofence/index','SanitationGeofence',0,0),
(341251,'查询电子围栏','sanitation:geofence:query',3,1,341250,NULL,NULL,NULL,NULL,0,0),
(341252,'管理电子围栏','sanitation:geofence:manage',3,2,341250,NULL,NULL,NULL,NULL,0,0),
(341253,'空间核验','sanitation:geofence:verify',3,3,341250,NULL,NULL,NULL,NULL,0,0);
COMMIT;
