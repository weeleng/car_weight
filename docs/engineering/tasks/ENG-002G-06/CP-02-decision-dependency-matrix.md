# 审批依赖

| 编号 | 约束、依赖 | 可独立范围、联合审批与 ACR |
|---|---|---|
| HTTP-01 | C-01/04/06；DEC-001/002 | A 接口边界，C 设备实现；改变已生效边界时 ACR_REQUIRED |
| HTTP-02 | C-06、ADR-008；DEC-017 | A 设计，B 发布兼容；改变已生效边界时 ACR_REQUIRED |
| HTTP-03 | C-04/05；IDEM-D11、TX-D15、AUTH-D11 | B；改变已生效边界时 ACR_REQUIRED |
| HTTP-04 | C-02/03/04；DEC-002/005/007/017 | A 结构，B 业务语义；改变已生效边界时 ACR_REQUIRED |
| HTTP-05 | C-04；IDEM-D03/08/09 | A 编码，B 保全；改变已生效边界时 ACR_REQUIRED |
| HTTP-06 | C-04/05；DEC-002、IDEM-D01～08/10/14 | B，C 发行；改变已生效边界时 ACR_REQUIRED |
| HTTP-07 | C-04/06、ADR-031；DEC-002/008、AUTH-D01～12 | B；改变已生效边界时 ACR_REQUIRED |
| HTTP-08 | C-04/05；DEC-017、TX-D08/15 | A 线格式，B 权威状态；改变已生效边界时 ACR_REQUIRED |
| HTTP-09 | C-04/05；DEC-006、TX-D04/07/08 | B；改变已生效边界时 ACR_REQUIRED |
| HTTP-10 | C-04/05；DEC-003/004、TX-D18 | B/C，改边界需 D；改变已生效边界时 ACR_REQUIRED |
| HTTP-11 | C-02/04、DEC-017 | A 规则，B/C 上线；改变已生效边界时 ACR_REQUIRED |
| HTTP-12 | C-01～06、BLOCK-001～007 | A 计划，B/C 运行；改变已生效边界时 ACR_REQUIRED |
