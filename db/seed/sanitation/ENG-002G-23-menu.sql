-- ENG-002G-23 isolated validation seed only. Verify parents 341000/341173 and candidate IDs absent; no automatic role assignments.
SET NAMES utf8mb4;
START TRANSACTION;
INSERT INTO system_menu (id,name,permission,type,sort,parent_id,path,icon,component,component_name,always_show,keep_alive) VALUES
(341220,'我的月度账单','',2,27,341000,'billing-my-bills','ep:tickets','sanitation/billing/my-bills','SanitationBillingMyBills',0,0),
(341221,'查询本人授权账单','sanitation:billing:customer-query',3,1,341220,NULL,NULL,NULL,NULL,0,0),
(341222,'客户账单授权','',2,28,341000,'billing-customer-grant','ep:user','sanitation/billing/customer-grant','SanitationBillingCustomerGrant',0,0),
(341223,'查询授权','sanitation:billing:grant-query',3,1,341222,NULL,NULL,NULL,NULL,0,0),
(341224,'授权及撤销','sanitation:billing:grant-manage',3,2,341222,NULL,NULL,NULL,NULL,0,0),
(341225,'收款标记','sanitation:billing:receipt',3,10,341173,NULL,NULL,NULL,NULL,0,0),
(341226,'开票标记','sanitation:billing:invoice',3,11,341173,NULL,NULL,NULL,NULL,0,0),
(341227,'标记纠错','sanitation:billing:correct',3,12,341173,NULL,NULL,NULL,NULL,0,0);
COMMIT;
