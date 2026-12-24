-- Apply only after verifying the fixed parent and exact menu slots.
SET NAMES utf8mb4;
START TRANSACTION;
INSERT INTO system_menu (id,name,permission,type,sort,parent_id,path,icon,component,component_name,always_show,keep_alive) VALUES
(341190,'车辆定位与轨迹','',2,23,341000,'track','ep:location','sanitation/track/index','SanitationTrackIndex',0,0),
(341191,'查询定位','sanitation:track:query',3,1,341190,NULL,NULL,NULL,NULL,0,0);
COMMIT;
