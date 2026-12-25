-- ENG-002G-22 isolated validation seed. Verify parent 341000 and absent candidate IDs before applying.
SET NAMES utf8mb4;
START TRANSACTION;
INSERT INTO system_menu (id,name,permission,type,sort,parent_id,path,icon,component,component_name,always_show,keep_alive) VALUES
(341210,'异常待办','',2,25,341000,'exceptioncase/candidates','ep:warning','sanitation/exceptioncase/candidates/index','SanitationExceptionCandidates',0,0),
(341211,'查询','sanitation:exception:query',3,1,341210,NULL,NULL,NULL,NULL,0,0),
(341212,'登记','sanitation:exception:create',3,2,341210,NULL,NULL,NULL,NULL,0,0),
(341213,'异常事件管理','',2,26,341000,'exceptioncase/events','ep:list','sanitation/exceptioncase/events/index','SanitationExceptionEvents',0,0),
(341214,'查询','sanitation:exception:query',3,1,341213,NULL,NULL,NULL,NULL,0,0),
(341215,'处置','sanitation:exception:handle',3,2,341213,NULL,NULL,NULL,NULL,0,0),
(341216,'关闭/误报','sanitation:exception:close',3,3,341213,NULL,NULL,NULL,NULL,0,0);
COMMIT;
