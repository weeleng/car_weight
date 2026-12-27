-- ENG-002G-25 isolated validation only. Confirm existing parent 341000 and all IDs, path, component, permission absent before running.
-- RuoYi system_menu only; no system_role_menu, no automatic grants. Not Flyway; not production approval.
SET NAMES utf8mb4;
START TRANSACTION;
INSERT INTO system_menu (id,name,permission,type,sort,parent_id,path,icon,component,component_name,always_show,keep_alive) VALUES
(341240,'厨余垃圾专题地图','',2,32,341000,'spatial-map','ep:map-location','sanitation/spatial/index','SanitationSpatialMap',0,0),
(341241,'查询空间档案及专题地图','sanitation:spatial:query',3,1,341240,NULL,NULL,NULL,NULL,0,0),
(341242,'管理空间档案','sanitation:spatial:manage',3,2,341240,NULL,NULL,NULL,NULL,0,0);
COMMIT;
