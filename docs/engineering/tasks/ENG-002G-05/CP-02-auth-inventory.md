# CP-02 固定树认证调查

调查源为 CP-01 固定树 `d3a76a36c2d2e495758db6380a45ad6c51cfe604`。下列能力来自源码阅读，部署与运行均 NOT_RUN。

| 类及固定源码 | 方法或配置 | 能力、复用边界及缺口 |
|---|---|---|
| [AdminAuthServiceImpl](https://github.com/weeleng/car_weight/blob/d3a76a36c2d2e495758db6380a45ad6c51cfe604/yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/auth/AdminAuthServiceImpl.java) | authenticate/login/refreshToken | 用户登录和会话，可复用管理端身份；终端独立注册和授权 |
| [OAuth2TokenServiceImpl](https://github.com/weeleng/car_weight/blob/d3a76a36c2d2e495758db6380a45ad6c51cfe604/yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/oauth2/OAuth2TokenServiceImpl.java) | createAccessToken/getAccessToken/checkAccessToken/removeAccessToken/refreshAccessToken | DB 和 Redis 的访问令牌、刷新、删除；撤销及缓存传播实测待验，终端需独立策略 |
| [OAuth2AccessTokenRedisDAO](https://github.com/weeleng/car_weight/blob/d3a76a36c2d2e495758db6380a45ad6c51cfe604/yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/dal/redis/oauth2/OAuth2AccessTokenRedisDAO.java) | get/set/delete | 可参考缓存接口；不能把缓存命中当作实时有效 |
| [IotHttpAuthHandler](https://github.com/weeleng/car_weight/blob/d3a76a36c2d2e495758db6380a45ad6c51cfe604/yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/protocol/http/handler/upstream/IotHttpAuthHandler.java) | PATH=/auth、handle0 | 校验设备认证请求并签发产品设备 Token；不能授予终端/项目权限 |
| [IotDeviceServiceImpl](https://github.com/weeleng/car_weight/blob/d3a76a36c2d2e495758db6380a45ad6c51cfe604/yudao-module-iot/yudao-module-iot-biz/src/main/java/cn/iocoder/yudao/module/iot/service/device/IotDeviceServiceImpl.java) | authDevice/getDeviceFromCache | 产品设备身份和设备缓存；非跨终端历史授权台账 |
| [IotDeviceApiImpl](https://github.com/weeleng/car_weight/blob/d3a76a36c2d2e495758db6380a45ad6c51cfe604/yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/service/device/remote/IotDeviceApiImpl.java) | authDevice /rpc-api/iot/device/auth | Gateway 使用 RestTemplate 调设备 RPC；需独立证明服务身份与 INGEST 授权链 |
| [TenantContextWebFilter](https://github.com/weeleng/car_weight/blob/d3a76a36c2d2e495758db6380a45ad6c51cfe604/yudao-framework/yudao-spring-boot-starter-biz-tenant/src/main/java/cn/iocoder/yudao/framework/tenant/core/web/TenantContextWebFilter.java) | doFilterInternal | 读取请求租户提示；候选 INGEST 上下文仅由可信关系推导 |
| [TenantSecurityWebFilter](https://github.com/weeleng/car_weight/blob/d3a76a36c2d2e495758db6380a45ad6c51cfe604/yudao-framework/yudao-spring-boot-starter-biz-tenant/src/main/java/cn/iocoder/yudao/framework/tenant/core/security/TenantSecurityWebFilter.java) | doFilterInternal/validTenant | 用户租户一致性及启用检查；终端/历史绑定授权另建 |
| [DeptDataPermissionRule](https://github.com/weeleng/car_weight/blob/d3a76a36c2d2e495758db6380a45ad6c51cfe604/yudao-framework/yudao-spring-boot-starter-biz-data-permission/src/main/java/cn/iocoder/yudao/framework/datapermission/core/rule/dept/DeptDataPermissionRule.java) | getExpression | 部门和用户的表规则；项目授权需独立服务端关系 |
| [OperateLogServiceImpl](https://github.com/weeleng/car_weight/blob/d3a76a36c2d2e495758db6380a45ad6c51cfe604/yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/logger/OperateLogServiceImpl.java) | createOperateLog | 可参考管理操作日志；终端审计字段、脱敏及访问策略另行审查 |
| [LoginLogServiceImpl](https://github.com/weeleng/car_weight/blob/d3a76a36c2d2e495758db6380a45ad6c51cfe604/yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/logger/LoginLogServiceImpl.java) | createLoginLog | 用户登录日志基础；独立终端审计流待定 |

根 [pom.xml](https://github.com/weeleng/car_weight/blob/d3a76a36c2d2e495758db6380a45ad6c51cfe604/pom.xml) 启用 sanitation-modules，IoT 模块装配行已注释。静态调查覆盖 system、framework、IoT gateway/core/biz 和 sanitation；没有定位到适用于本候选的终端注册、项目/设备历史绑定、INGEST 权威提交认证链。候选新增终端授权组件与审计接口，沿 C-01/C-06 调用公开契约；部署和正式组件归属待审批。
