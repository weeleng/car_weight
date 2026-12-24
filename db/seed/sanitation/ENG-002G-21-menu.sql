-- ENG-002G-21 isolated validation seed. Verify parent 341000 and absent candidate IDs before applying.
SET NAMES utf8mb4;
START TRANSACTION;
INSERT INTO system_menu (id,name,permission,type,sort,parent_id,path,icon,component,component_name,always_show,keep_alive) VALUES
(341200,'项目运营看板','',2,24,341000,'analysis','ep:data-analysis','sanitation/analysis/index','SanitationAnalysisIndex',0,0),
(341201,'查询运营分析','sanitation:analysis:query',3,1,341200,NULL,NULL,NULL,NULL,0,0),
(341202,'导出运营分析','sanitation:analysis:export',3,2,341200,NULL,NULL,NULL,NULL,0,0);
COMMIT;
