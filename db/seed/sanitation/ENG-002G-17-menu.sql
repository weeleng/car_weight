-- Verify parent and absent IDs, components and permissions in the isolated catalog before applying.
SET NAMES utf8mb4;
START TRANSACTION;
INSERT INTO system_menu (id,name,permission,type,sort,parent_id,path,icon,component,component_name,always_show,keep_alive) VALUES
(341140,'收运计划','',2,12,341000,'collection-plan','ep:calendar','sanitation/collection/plan','SanitationCollectionPlan',0,0),
(341141,'车辆作业任务','',2,13,341000,'collection-task','ep:van','sanitation/collection/task','SanitationCollectionTask',0,0),
(341142,'作业执行台账','',2,14,341000,'collection-ledger','ep:list','sanitation/collection/ledger','SanitationCollectionLedger',0,0),
(341143,'查询收运作业','sanitation:collection:query',3,1,341140,NULL,NULL,NULL,NULL,0,0),
(341144,'管理计划','sanitation:collection:plan',3,2,341140,NULL,NULL,NULL,NULL,0,0),
(341145,'调度任务','sanitation:collection:dispatch',3,1,341141,NULL,NULL,NULL,NULL,0,0),
(341146,'执行任务','sanitation:collection:execute',3,2,341141,NULL,NULL,NULL,NULL,0,0),
(341147,'关联称重','sanitation:collection:link',3,3,341141,NULL,NULL,NULL,NULL,0,0),
(341148,'调整称重关联','sanitation:collection:adjust',3,4,341141,NULL,NULL,NULL,NULL,0,0);
COMMIT;
