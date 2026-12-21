-- ENG-002G-15: isolated setup only; no role grants, no production deployment.
SET NAMES utf8mb4;
START TRANSACTION;
INSERT INTO system_menu (id,name,permission,type,sort,parent_id,path,icon,component,component_name,always_show,keep_alive) VALUES
(341090, '查询称重审核', 'sanitation:weighing-review:query', 3, 2, 341080, NULL, NULL, NULL, NULL, 0,0),
(341091, '提交称重审核', 'sanitation:weighing-review:submit', 3, 3, 341080, NULL, NULL, NULL, NULL, 0,0);
COMMIT;
