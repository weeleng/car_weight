# BUG-2026-12-29 修改记录

## 1. 依据与范围

- 需求来源：`weeleng/car_weight_evidence@9742f76f4d47f2e45dc18e310a98a11863ff3aa8` 中 `bug_report/车载称重功能修改需求-2026-12-29.xlsx`，共 24 项，SHA-256 `c051cf01140668d82ce475417dbbf54a3e7b752596cacdbb07731bd0b794d224`。
- 按负责人指令仅以该 XLSX 为依据，不读取、不修改 `backend.zip`。
- 固定 Base：`62f60763594028d00a63acb9fc8cd8ba9ced2d1f`；固定受测 S：`f6e278c4870ea7bb75e61e399761b4ea0dd5045d`；任务分支 `engineering/bugfix-2026-12-29`。
- 相对 Base 的受测源码/测试变更：77 条路径（62M / 15A，其中 8 条测试路径）；无数据库表、字段、DDL、迁移、菜单、权限、POM 或依赖文件变更。

## 2. 24 项实现结果

| 编号 | 实现结果 | 主要位置 | 验证 |
| --- | --- | --- | --- |
| 1 | 完成。项目支持按项目编号/名称模糊搜索，至少 2 个有效字符、最多 10 条；项目成员筛选改为远程选择。 | `ProjectController.search`、`ProjectServiceImpl.search`、`project-user/index.vue` | HTTP 两字符与单字符校验、浏览器 2 个项目返回、单字符零请求 |
| 2 | 完成。成员列表前四列为成员 ID、成员姓名、项目编号、项目名称，不再展示项目 ID/用户 ID。 | `ProjectUserRespVO`、`ProjectUserServiceImpl.historyView`、`project-user/index.vue` | HTTP 字段检查、浏览器列头与成员行检查 |
| 3 | 完成。授权项目成员弹窗的项目、用户均改为远程选择，显示名称、保存仍传 `projectId`/`userId`。 | `project-user/ArchiveForm.vue`、`/sanitation/project-user/user-search` | 浏览器弹窗搜索与选择、保存字段未改 |
| 4 | 完成。责任主体页面项目筛选改为项目远程搜索。 | `producer/index.vue` | 浏览器项目选择与 HTTP 查询 |
| 5 | 完成。新增/修改责任主体的项目字段改为远程选择，保存仍传 `projectId`。 | `producer/ArchiveForm.vue` | 浏览器新增弹窗搜索与选择 |
| 6 | 评估完成，本轮不新增逻辑删除。现有 `deleted` 列及跨模块外键约束不改动，继续以停用状态控制可用性；评估见第 3 节。 | 设计与边界说明 | 源码与迁移引用核查 |
| 7 | 完成。来源单元页面项目筛选改为项目远程搜索。 | `service-point/index.vue` | 浏览器项目选择 |
| 8 | 完成。来源单元表单“项目”“责任主体”均改为远程搜索，并按项目联动责任主体。 | `service-point/ArchiveForm.vue` | 浏览器真实项目/主体搜索与联动 |
| 9 | 评估完成，本轮不新增逻辑删除；评估见第 3 节。 | 设计与边界说明 | 源码与迁移引用核查 |
| 10 | 完成。RFID 页面项目筛选改为项目远程搜索。 | `rfid/index.vue` | 浏览器项目选择 |
| 11 | 完成。RFID 列表展示项目、责任主体、来源单元名称；响应保留全部 ID。 | `RfidBindingServiceImpl.pageView`、`RfidBindingRespVO`、`rfid/index.vue` | HTTP 字段与引用、浏览器三列名称 |
| 12 | 完成。RFID 表单三个对象均改为远程选择，显示名称，联动清空下游选择。 | `rfid/ArchiveForm.vue` | 浏览器项目→主体→来源单元真实级联搜索 |
| 13 | 完成。车辆页面项目筛选改为项目远程搜索。 | `vehicle/index.vue` | 浏览器项目选择 |
| 14 | 完成。车辆列表显示项目名称并保留 `projectId`；后端返回名称。 | `VehicleServiceImpl.page`、`VehicleRespVO`、`vehicle/index.vue` | HTTP、浏览器列检查 |
| 15 | 完成。新增车辆项目改为远程选择；创建时校验生效车牌重复。 | `VehicleServiceImpl.create`、`vehicle/ArchiveForm.vue` | 服务单元测试、浏览器表单 |
| 16 | 完成。修改车辆项目改为远程选择；车牌重复校验排除当前车辆自身。 | `VehicleServiceImpl.update`、`vehicle/ArchiveForm.vue` | 服务单元测试、浏览器修改弹窗项目回显 |
| 17 | 完成。变更归属项目改为远程选择；车牌重复校验排除当前车辆自身。 | `VehicleServiceImpl.assign`、`vehicle/ArchiveForm.vue` | 服务单元测试、浏览器变更归属弹窗回显 |
| 18 | 完成。设备页面项目筛选改为项目远程搜索。 | `device/index.vue` | 浏览器项目选择 |
| 19 | 完成。设备列表展示项目名称、当前车辆车牌号；响应保留 `projectId`、`vehicleId`。 | `DeviceServiceImpl.page`、`DeviceRespVO`、`device/index.vue` | HTTP、浏览器列检查及库存设备空安装测试 |
| 20 | 完成。设备表单项目改为远程选择；创建/修改保存校验设备编码及 `(issuer, deviceUid)` 重复并排除自身。 | `DeviceServiceImpl.requireUniqueDevice`、`device/ArchiveForm.vue` | 设备编码、设备 UID 两项单元测试 |
| 21 | 完成。称重页面项目、车牌号、责任主体、来源单元四个筛选均为远程选择，支持依赖条件传递。 | `weighing/index.vue`、`VehicleController.search` | 浏览器四字段真实搜索与依赖参数断言 |
| 22 | 完成。称重列表改用项目名称、车牌号列；垃圾类别显示餐厨垃圾/其他垃圾/可回收物/有害垃圾。 | `weighing/index.vue` | 浏览器列头、表体和“餐厨垃圾”中文化断言 |
| 23 | 完成。登录页移除左欢迎区及忘记密码、二维码登录、注册、其他登录方式、萌新必读；全屏右侧布局，左上角显示“绿港车载溯源计量计费系统”。 | `Login.vue`、`LoginForm.vue`、`components/index.ts` | 浏览器文本、布局、标题位置与亮色背景检查 |
| 24 | 完成。租户输入改为远程模糊搜索，仅 2 个中文字符或英文字母后调用，最多 10 条；账户登录与手机登录均接入。 | `/system/tenant/search`、`RemoteEntitySelect`、`LoginForm.vue`、`MobileForm.vue` | HTTP 字母/数字校验、浏览器单字符零请求及两字符返回 |

## 3. 责任主体与来源单元逻辑删除评估

1. 两张表在 `V0004__sanitation_base.sql` 中已有 `deleted` 列，但当前没有删除 API，页面仅有启停状态。
2. 责任主体已被来源单元、RFID 绑定、称重明细、收运任务点、计费合同/规则/账单/依据、客户结算授权及空间位置版本引用；来源单元还被 RFID、称重、任务点、固定线路节点及空间位置版本引用。
3. 直接增加逻辑删除会影响历史事实可见性、唯一编码复用、外键引用校验、历史账单/任务/位置快照展示及未来跨模块查询。当前授权没有新增删除语义、迁移或菜单权限的范围。
4. 结论：本轮不增加逻辑删除接口或级联语义，继续使用 `status=1` 停用并保留全部历史引用。后续如需删除，应单独立项明确唯一键复用、历史展示、引用阻断与审计规则。

## 4. 横切实现

- 新增 `RemoteEntitySelect` 公共组件：至少 2 个有效字符才调用；前端最多展示 10 条；请求序号防止迟到响应覆盖；输入框显示名称，`v-model` 仅保存 ID；清除时使在途响应失效。
- 后端关键词校验：`SearchKeywordUtils` 用于系统租户/用户，`SanitationLookupRules` 用于环卫档案与车辆。
- 所有搜索继续执行当前租户、当前用户可访问项目、启用状态与参数校验；不新增跨独立命令域的全局约束。

## 5. 首次失败、修正与复验

1. `SearchKeywordUtilsTest` 首次运行把 `A B` 误期望为 `AB`。实现按约定只做首尾裁剪，未改变中间空格；修正测试期望后通过。
2. 全 Reactor 编译发现现有测试桩因新增抽象 API 方法无法编译。将跨模块只读名称查询改为有默认行为的 `projectNames` 契约，并移除未使用的候选方法；全 Server 打包通过。
3. Edge 浏览器发现已有车辆打开“修改/变更归属”时项目名显示为“—”。原因是复用弹窗时合成选项未经过自定义名称格式化；组件增加 `__selectedLabel` 优先回显后，针对性浏览器复验和完整浏览器冒烟通过。
4. 复核设备分页发现未安装库存设备可能对空安装记录取值导致 NPE；补充空安装过滤并新增单元测试，20 项 Java 测试通过。
5. 登录页截图发现去左栏后深色背景与标题对比度不足；改为亮色背景/深色主题背景与文本自适应，重新构建和截图确认。
6. 浏览器脚本首次定位及 Windows Node 环境变量传递问题属于测试夹具问题，修正后复跑 108 项断言全部通过，未据此修改产品逻辑。

## 6. 未执行项与边界

- 未在共享开发库执行重复车牌/设备写入测试，避免改动演示数据；重复校验由定向服务测试覆盖，设备表原有唯一索引继续兜底。
- 未执行数据库迁移或结构变更：本任务没有 DDL 变更，不触发迁移验证矩阵。
- 未重跑 G12～G27 历史完整验收，不重新实施历史任务。
- 未执行生产部署、生产库操作、真实地图或外部统计接入；历史生产阻断与限制保持原状。
