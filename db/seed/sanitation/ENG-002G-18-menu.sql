-- Apply only after checking the parent and exact menu identity ranges.
SET NAMES utf8mb4;
START TRANSACTION;
INSERT INTO system_menu (id,name,permission,type,sort,parent_id,path,icon,component,component_name,always_show,keep_alive) VALUES
(341150,'末端设施','',2,15,341000,'disposal-facility','ep:office-building','sanitation/facility/index','SanitationDisposalFacility',0,0),
(341151,'运输批次','',2,16,341000,'transport-batch','ep:van','sanitation/delivery/batch','SanitationTransportBatch',0,0),
(341152,'设施交付','',2,17,341000,'delivery-record','ep:document','sanitation/delivery/record','SanitationDeliveryRecord',0,0),
(341153,'交付及计量对账','',2,18,341000,'delivery-ledger','ep:list','sanitation/delivery/ledger','SanitationDeliveryLedger',0,0),
(341154,'查询设施','sanitation:facility:query',3,1,341150,NULL,NULL,NULL,NULL,0,0),
(341155,'新增设施','sanitation:facility:create',3,2,341150,NULL,NULL,NULL,NULL,0,0),
(341156,'修改设施','sanitation:facility:update',3,3,341150,NULL,NULL,NULL,NULL,0,0),
(341157,'查询运输交付','sanitation:delivery:query',3,1,341151,NULL,NULL,NULL,NULL,0,0),
(341158,'管理批次及草稿','sanitation:delivery:manage',3,2,341151,NULL,NULL,NULL,NULL,0,0),
(341159,'关联车载称重','sanitation:delivery:link',3,3,341151,NULL,NULL,NULL,NULL,0,0),
(341160,'确认或拒收','sanitation:delivery:confirm',3,1,341152,NULL,NULL,NULL,NULL,0,0),
(341161,'调整交付','sanitation:delivery:adjust',3,2,341152,NULL,NULL,NULL,NULL,0,0),
(341162,'核对计量','sanitation:delivery:reconcile',3,1,341153,NULL,NULL,NULL,NULL,0,0),
(341163,'管理交付凭证','sanitation:delivery:attachment',3,3,341152,NULL,NULL,NULL,NULL,0,0),
(341164,'导出交付台账','sanitation:delivery:export',3,2,341153,NULL,NULL,NULL,NULL,0,0);
COMMIT;
