-- ENG-002G-14 menu and dictionary seed. Run in the approved isolated setup or under a separately approved rollout.
-- Fixed identifiers intentionally fail on a collision; do not overwrite existing permissions.
SET NAMES utf8mb4;
START TRANSACTION;

INSERT INTO system_menu (id,name,permission,type,sort,parent_id,path,icon,component,component_name,always_show,keep_alive) VALUES
(341000, '环卫业务', '', 1, 0, 0, '/sanitation-archives', 'ep:folder-opened', NULL, NULL, 1 ,0),
(341010, '项目档案', '', 2, 1, 341000, 'project', 'ep:list', 'sanitation/project/index', 'SanitationArchiveProject', 0 ,0),
(341011, '查询项目档案', 'sanitation:project:query', 3, 1, 341010, NULL, NULL, NULL, NULL, 0 ,0),
(341012, '新增项目档案', 'sanitation:project:create', 3, 2, 341010, NULL, NULL, NULL, NULL, 0 ,0),
(341013, '修改项目档案', 'sanitation:project:update', 3, 3, 341010, NULL, NULL, NULL, NULL, 0 ,0),
(341020, '项目成员', '', 2, 2, 341000, 'project-user', 'ep:list', 'sanitation/project-user/index', 'SanitationArchiveProjectUser', 0 ,0),
(341021, '查询项目成员', 'sanitation:project-user:query', 3, 1, 341020, NULL, NULL, NULL, NULL, 0 ,0),
(341022, '授权项目成员', 'sanitation:project-user:grant', 3, 2, 341020, NULL, NULL, NULL, NULL, 0 ,0),
(341023, '撤销授权项目成员', 'sanitation:project-user:revoke', 3, 3, 341020, NULL, NULL, NULL, NULL, 0 ,0),
(341030, '责任主体', '', 2, 3, 341000, 'producer', 'ep:list', 'sanitation/producer/index', 'SanitationArchiveProducer', 0 ,0),
(341031, '查询责任主体', 'sanitation:producer:query', 3, 1, 341030, NULL, NULL, NULL, NULL, 0 ,0),
(341032, '新增责任主体', 'sanitation:producer:create', 3, 2, 341030, NULL, NULL, NULL, NULL, 0 ,0),
(341033, '修改责任主体', 'sanitation:producer:update', 3, 3, 341030, NULL, NULL, NULL, NULL, 0 ,0),
(341040, '来源单元', '', 2, 4, 341000, 'service-point', 'ep:list', 'sanitation/service-point/index', 'SanitationArchiveServicePoint', 0 ,0),
(341041, '查询来源单元', 'sanitation:service-point:query', 3, 1, 341040, NULL, NULL, NULL, NULL, 0 ,0),
(341042, '新增来源单元', 'sanitation:service-point:create', 3, 2, 341040, NULL, NULL, NULL, NULL, 0 ,0),
(341043, '修改来源单元', 'sanitation:service-point:update', 3, 3, 341040, NULL, NULL, NULL, NULL, 0 ,0),
(341050, 'RFID 绑定', '', 2, 5, 341000, 'rfid', 'ep:list', 'sanitation/rfid/index', 'SanitationArchiveRfid', 0 ,0),
(341051, '查询RFID 绑定', 'sanitation:rfid:query', 3, 1, 341050, NULL, NULL, NULL, NULL, 0 ,0),
(341052, '绑定及换绑RFID 绑定', 'sanitation:rfid:bind', 3, 2, 341050, NULL, NULL, NULL, NULL, 0 ,0),
(341053, '解绑RFID 绑定', 'sanitation:rfid:unbind', 3, 3, 341050, NULL, NULL, NULL, NULL, 0 ,0),
(341060, '车辆档案', '', 2, 6, 341000, 'vehicle', 'ep:list', 'sanitation/vehicle/index', 'SanitationArchiveVehicle', 0 ,0),
(341061, '查询车辆档案', 'sanitation:vehicle:query', 3, 1, 341060, NULL, NULL, NULL, NULL, 0 ,0),
(341062, '新增车辆档案', 'sanitation:vehicle:create', 3, 2, 341060, NULL, NULL, NULL, NULL, 0 ,0),
(341063, '修改车辆档案', 'sanitation:vehicle:update', 3, 3, 341060, NULL, NULL, NULL, NULL, 0 ,0),
(341064, '调拨车辆档案', 'sanitation:vehicle:assign', 3, 4, 341060, NULL, NULL, NULL, NULL, 0 ,0),
(341070, '设备档案', '', 2, 7, 341000, 'device', 'ep:list', 'sanitation/device/index', 'SanitationArchiveDevice', 0 ,0),
(341071, '查询设备档案', 'sanitation:device:query', 3, 1, 341070, NULL, NULL, NULL, NULL, 0 ,0),
(341072, '新增设备档案', 'sanitation:device:create', 3, 2, 341070, NULL, NULL, NULL, NULL, 0 ,0),
(341073, '修改设备档案', 'sanitation:device:update', 3, 3, 341070, NULL, NULL, NULL, NULL, 0 ,0),
(341074, '安装或卸载设备档案', 'sanitation:device:install', 3, 4, 341070, NULL, NULL, NULL, NULL, 0 ,0),
(341080, '称重归属', '', 2, 8, 341000, 'weighing', 'ep:list', 'sanitation/weighing/index', 'SanitationArchiveWeighing', 0 ,0),
(341081, '查询称重归属', 'sanitation:weighing:query', 3, 1, 341080, NULL, NULL, NULL, NULL, 0 ,0);

INSERT INTO system_dict_type (id,name,type,status) VALUES
(341001, '垃圾类别', 'sanitation_waste_type', 0),
(341002, '责任主体类型', 'sanitation_producer_type', 0),
(341003, '来源单元类型', 'sanitation_point_type', 0),
(341004, '识别状态', 'sanitation_identification_status', 0),
(341005, '归属状态', 'sanitation_attribution_status', 0),
(341006, '项目访问角色', 'sanitation_access_role', 0);

INSERT INTO system_dict_data (id,sort,label,value,dict_type,status) VALUES
(341021, 1, '其他垃圾', 'OTHER', 'sanitation_waste_type', 0),
(341022, 2, '厨余垃圾', 'KITCHEN', 'sanitation_waste_type', 0),
(341023, 3, '可回收物', 'RECYCLABLE', 'sanitation_waste_type', 0),
(341024, 4, '有害垃圾', 'HAZARDOUS', 'sanitation_waste_type', 0),
(341041, 1, '企业', 'ENTERPRISE', 'sanitation_producer_type', 0),
(341042, 2, '事业单位', 'INSTITUTION', 'sanitation_producer_type', 0),
(341043, 3, '商户', 'MERCHANT', 'sanitation_producer_type', 0),
(341044, 4, '物业', 'PROPERTY', 'sanitation_producer_type', 0),
(341045, 5, '其他', 'OTHER', 'sanitation_producer_type', 0),
(341061, 1, '租住户／产生单位', 'TENANT_UNIT', 'sanitation_point_type', 0),
(341062, 2, '收集点', 'COLLECTION_POINT', 'sanitation_point_type', 0),
(341063, 3, '其他', 'OTHER', 'sanitation_point_type', 0),
(341081, 1, '未上报', 'NOT_REPORTED', 'sanitation_identification_status', 0),
(341082, 2, '上报未验证', 'REPORTED_UNVERIFIED', 'sanitation_identification_status', 0),
(341083, 3, '已验证', 'VERIFIED', 'sanitation_identification_status', 0),
(341084, 4, '无效', 'INVALID', 'sanitation_identification_status', 0),
(341101, 1, '未归属', 'UNATTRIBUTED', 'sanitation_attribution_status', 0),
(341102, 2, '已归属', 'RESOLVED', 'sanitation_attribution_status', 0),
(341103, 3, '无有效绑定', 'UNBOUND', 'sanitation_attribution_status', 0),
(341104, 4, '项目不符', 'PROJECT_MISMATCH', 'sanitation_attribution_status', 0),
(341105, 5, '时间不可信', 'TIME_UNTRUSTED', 'sanitation_attribution_status', 0),
(341106, 6, '标识非法', 'IDENTIFICATION_INVALID', 'sanitation_attribution_status', 0),
(341107, 7, '标识未验证', 'IDENTIFICATION_UNVERIFIED', 'sanitation_attribution_status', 0),
(341108, 8, '车辆历史未解析', 'VEHICLE_UNRESOLVED', 'sanitation_attribution_status', 0),
(341121, 1, '成员', '0', 'sanitation_access_role', 0),
(341122, 2, '管理员', '1', 'sanitation_access_role', 0);

COMMIT;
