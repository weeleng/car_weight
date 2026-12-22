-- ENG-002G-16 isolated validation seed. Verify parent 341000 and absent candidate IDs before applying.
SET NAMES utf8mb4;
START TRANSACTION;
INSERT INTO system_menu (id,name,permission,type,sort,parent_id,path,icon,component,component_name,always_show,keep_alive) VALUES
(341130,'收运运营概览','',2,9,341000,'collection-overview','ep:data-analysis','sanitation/statistics/overview','SanitationCollectionOverview',0,0),
(341131,'企业收运台账','',2,10,341000,'producer-ledger','ep:office-building','sanitation/statistics/producer','SanitationProducerLedger',0,0),
(341132,'车辆收运台账','',2,11,341000,'vehicle-ledger','ep:van','sanitation/statistics/vehicle','SanitationVehicleLedger',0,0),
(341133,'查询收运统计','sanitation:statistics:query',3,1,341130,NULL,NULL,NULL,NULL,0,0),
(341134,'导出收运台账','sanitation:statistics:export',3,2,341130,NULL,NULL,NULL,NULL,0,0);
COMMIT;
