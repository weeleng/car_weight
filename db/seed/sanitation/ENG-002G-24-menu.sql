-- ENG-002G-24 isolated validation seed only. Verify 341000 parent, candidate IDs, components, paths and permissions absent; never assign roles automatically.
SET NAMES utf8mb4;
START TRANSACTION;
INSERT INTO system_menu (id,name,permission,type,sort,parent_id,path,icon,component,component_name,always_show,keep_alive) VALUES
(341230,'固定收运线路','',2,29,341000,'collection-route','ep:map-location','sanitation/collection/route','SanitationCollectionRoute',0,0),
(341231,'查询线路','sanitation:collection:route-query',3,1,341230,NULL,NULL,NULL,NULL,0,0),
(341232,'管理线路','sanitation:collection:route-manage',3,2,341230,NULL,NULL,NULL,NULL,0,0),
(341233,'周期收运班次','',2,30,341000,'collection-schedule','ep:calendar','sanitation/collection/schedule','SanitationCollectionSchedule',0,0),
(341234,'查询班次','sanitation:collection:schedule-query',3,1,341233,NULL,NULL,NULL,NULL,0,0),
(341235,'管理班次','sanitation:collection:schedule-manage',3,2,341233,NULL,NULL,NULL,NULL,0,0),
(341236,'计划批量生成','',2,31,341000,'collection-generation','ep:list','sanitation/collection/generation','SanitationCollectionGeneration',0,0),
(341237,'查询生成来源','sanitation:collection:generation-query',3,1,341236,NULL,NULL,NULL,NULL,0,0),
(341238,'预览与生成草稿','sanitation:collection:generate',3,2,341236,NULL,NULL,NULL,NULL,0,0);
COMMIT;
