-- This initialization is used only after identifying the new ENG-002G-13 lab.
SET NAMES utf8mb4;
START TRANSACTION;
INSERT INTO system_menu (id,name,permission,type,sort,parent_id,path,icon,component,component_name,always_show) VALUES
(36100,'环卫管理','',1,1,0,'/sanitation','ep:brush',NULL,NULL,1),
(36101,'称重管理','',1,1,36100,'weighing','ep:scale-to-original',NULL,NULL,1),
(36102,'称重记录','',2,1,36101,'records','ep:list','sanitation/weighing/index','SanitationWeighing',1),
(36103,'查询称重','sanitation:weighing:query',3,1,36102,'',NULL,NULL,NULL,0),
(36104,'原件追溯','sanitation:weighing:original',3,2,36102,'',NULL,NULL,NULL,0);
INSERT INTO system_tenant_package (id,name,status,menu_ids)
VALUES (36100,'环卫隔离验证',0,'[36100,36101,36102,36103,36104]');
INSERT INTO system_tenant (id,name,contact_name,status,websites,package_id,expire_time,account_count) VALUES
(1301,'环卫隔离甲','隔离测试',0,'',36100,DATE_ADD(UTC_TIMESTAMP(),INTERVAL 2 DAY),10),
(1302,'环卫隔离乙','隔离测试',0,'',36100,DATE_ADD(UTC_TIMESTAMP(),INTERVAL 2 DAY),10);
INSERT INTO system_dept (id,name,parent_id,status,tenant_id) VALUES
(36101,'隔离甲',0,0,1301),(36102,'隔离乙',0,0,1302);
INSERT INTO system_role (id,name,code,sort,status,type,tenant_id) VALUES
(36401,'隔离查询及原件','eng13original',1,0,2,1301),
(36402,'隔离仅查询','eng13query',1,0,2,1301),
(36403,'隔离无功能权限','eng13none',1,0,2,1301),
(36404,'隔离乙查询及原件','eng13other',1,0,2,1302);
INSERT INTO system_role_menu (role_id,menu_id,tenant_id) VALUES
(36401,36100,1301),(36401,36101,1301),(36401,36102,1301),(36401,36103,1301),(36401,36104,1301),
(36402,36100,1301),(36402,36101,1301),(36402,36102,1301),(36402,36103,1301),
(36404,36100,1302),(36404,36101,1302),(36404,36102,1302),(36404,36103,1302),(36404,36104,1302);
INSERT INTO system_users (id,username,password,nickname,dept_id,status,tenant_id) VALUES
(13401,'eng13lab13401','@HASH_13401@','隔离双项目',36101,0,1301),
(13402,'eng13lab13402','@HASH_13402@','隔离项目甲',36101,0,1301),
(13403,'eng13lab13403','@HASH_13403@','隔离项目乙',36101,0,1301),
(13404,'eng13lab13404','@HASH_13404@','隔离仅查询',36101,0,1301),
(13405,'eng13lab13405','@HASH_13405@','隔离无权限',36101,0,1301),
(13406,'eng13lab13406','@HASH_13406@','隔离另一租户',36102,0,1302),
(13407,'eng13lab13407','@HASH_13407@','隔离无项目',36101,0,1301);
INSERT INTO system_user_role (user_id,role_id,tenant_id) VALUES
(13401,36401,1301),(13402,36401,1301),(13403,36401,1301),(13404,36402,1301),
(13405,36403,1301),(13406,36404,1302),(13407,36401,1301);
COMMIT;
