-- Apply only after checking the fixed parent and menu identity range.
SET NAMES utf8mb4;
START TRANSACTION;
INSERT INTO system_menu (id,name,permission,type,sort,parent_id,path,icon,component,component_name,always_show,keep_alive) VALUES
(341170,'服务合同','',2,19,341000,'billing-contract','ep:document','sanitation/billing/contract','SanitationBillingContract',0,0),
(341171,'计费规则','',2,20,341000,'billing-rule','ep:setting','sanitation/billing/rule','SanitationBillingRule',0,0),
(341172,'计费工作台','',2,21,341000,'billing-workbench','ep:tickets','sanitation/billing/workbench','SanitationBillingWorkbench',0,0),
(341173,'账单及应收台账','',2,22,341000,'billing-ledger','ep:list','sanitation/billing/ledger','SanitationBillingLedger',0,0),
(341174,'查询','sanitation:billing:query',3,1,341173,NULL,NULL,NULL,NULL,0,0),
(341175,'合同管理','sanitation:billing:contract',3,2,341170,NULL,NULL,NULL,NULL,0,0),
(341176,'规则管理','sanitation:billing:rule',3,3,341171,NULL,NULL,NULL,NULL,0,0),
(341177,'生成','sanitation:billing:generate',3,4,341172,NULL,NULL,NULL,NULL,0,0),
(341178,'确认','sanitation:billing:confirm',3,5,341172,NULL,NULL,NULL,NULL,0,0),
(341179,'作废','sanitation:billing:void',3,6,341172,NULL,NULL,NULL,NULL,0,0),
(341180,'调整','sanitation:billing:adjust',3,7,341172,NULL,NULL,NULL,NULL,0,0),
(341181,'导出','sanitation:billing:export',3,8,341173,NULL,NULL,NULL,NULL,0,0),
(341182,'预览','sanitation:billing:preview',3,9,341172,NULL,NULL,NULL,NULL,0,0);
COMMIT;
