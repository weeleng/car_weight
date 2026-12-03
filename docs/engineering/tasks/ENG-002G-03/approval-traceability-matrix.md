# G03-01 历史审批追踪

编号对应 [G-02 报告](../../ENG-002G-vwcp-validation-report.md) §11。下表 G-01 章节见[原设计](../../ENG-002G-vwcp-protocol-and-device-security-design.md)，证据等级见[基线](evidence-baseline.md)。所列实验结果均为 REPORTED，原始执行证据 MISSING。各行决策均 PENDING。V1～V5 对应[复验计划](targeted-validation-plan.md)。

| 原编号 | DEC | 来源 | 候选与已有证据 | 未验证事项与风险 | 最小复验 | 负责人批准 |
| --- | --- | --- | --- | --- | --- | --- |
| 1 帧结构 | 001 | G-01 §5/21；G-02 §3 | AA55 固定头/尾，Java/C/Python 候选向量 | 四端 ABI、截断粘包歧义 | V1 固定向量和分段边界 | 帧布局、认证区间及云契约 |
| 2 CRC16 | 001 | G-01 §5/21；G-02 §3 | MODBUS 候选，双标准与 V01～V03 | 参数错配、坏帧漏检 | V1 对照 CRC 和损坏拒绝 | 变体、全部参数及覆盖/结果端序 |
| 3 字节序 | 001；007 依赖 | G-01 §5/9；G-02 §3/6 | 整数小端，UID 保持线序，u64 高位互通 | UID 显示反转、重量符号错误 | V1 高位、负重量、含前导零 UID | 整数布局及 UID 显示约定 |
| 4 最大帧长 | 001；004 依赖 | G-01 §5/6；G-02 §3 | 4096 B 及有界重组模型 | MTU 23、RAM、尾延迟、NOR 单条上限 | V1 最大/越界与缺片，实机验证预算 | 帧上限、MTU 降级和超时 |
| 5 消息类型 | 001 | G-01 §7；G-02 §3 | v1.0、保留位及未知类型拒绝 | 跨端能力、角色与引导隔离 | V1 未知类型/版本及引导门控 | 类型、方向、权限和兼容 |
| 6 设备身份 | 002 | G-01 §10/12；G-02 §4 | 发行域及 BoardID 等构成原始身份 | 制造、换板、租户解绑导致误去重 | V2 对照原始身份及换板授权语义 | 制造登记、主体和换板边界 |
| 7 Epoch/Seq | 002 | G-01 §11；G-02 §4/8 | 水位预留、旧镜像复用反例 | 可信锚、掉电、回绕及新原件不可恢复 | V2 旧快照、重启及耗尽 | 代际、预留、可信锚和隔离 |
| 8 密钥方案 | 002 | G-01 §13/14；G-02 §4 | 逐设备分域凭据，HMAC/P-256/Ed25519 候选 | MCU RAM、耗时、安全存储和轮换 | V2 认证域、版本及轮换边界 | 算法及制造、注入、轮换政策 |
| 9 历史补传权限 | 002 | G-01 §14；G-02 §4/6 | 历史许可、版本和租户测试 | 撤销后的可信时间与多方越权 | V2 受限历史、跨租户和撤销拒绝 | 历史条件、隔离审核及保留 |
| 10 ACK 认证 | 003 | G-01 §17；G-02 §5 | 192 B 候选、身份摘要绑定、签发核查边界 | 签名不能独立证明成功提交 | V3 校验签发入口与持久提交因果关系 | 签发权限、证明引用、审计及撤销 |
| 11 ACK 释放条件 | 003；004 依赖 | G-01 §17/18；G-02 §5/8 | SQLite T1、持久收讫、分离回收 | ACK 丢失、重复、失败窗口和正式 T1 | V3 回滚、查证及收讫重启 | Release 条件与回收时点 |
| 12 离线存储介质 | 004 | G-01 §18；G-02 §7 | 文件 SPI NOR 分段和页模型 | 真实器件、坏区、掉电与供货 | V4 前缀恢复及隔离 | 介质和升级布局 |
| 13 容量 | 004 | G-01 §19；G-02 §7 | 2048 B 为 6097 理论、3275 模型 | 板实际容量和两终端配额 | V4 复算及 2048 B 填满 | 预算、告警门槛与离线目标 |
| 14 满载策略 | 004 | G-01 §18；G-02 §7/8 | 保护未确认，显式拒收及受控遥测降级 | 现场停收、缺件和人工对账 | V4 满载、未确认及确认后回收 | 阈值、停收与人工补录权限 |
| 15 双终端切换 | 004；001/002/003 接口 | G-01 §15/16；G-02 §6/8 | 主上传切换、独立缓存与重复上行 | 真机断链、撤销与末端收讫 | V5 切换和重复事件一次 T1 | 主端租约、重试与保真交接 |
| 16 RFID 冲突 | 001；007 业务依赖 | G-01 §8/9；G-02 §6 | 保存 8 B UID、窗口和冲突原始证据 | 缓存时序及错误桶归属 | V5 原始 UID 和冲突保全 | 线格式与质量标记；归属由 DEC-007 审批 |
| 17 升级兼容 | 001/002/004；003 接口 | G-01 §20；G-02 §3/4/7 | 未知版本隔离及旧镜像反例 | 跨版本未确认原件和旧 ACK | V1/V2/V4 未知版本、回滚、保全 | 兼容矩阵和迁移/回退条件 |

## G03-07 审批包映射

以上保留 G03-01 历史映射。下表列出后续取得的独立宿主证据。材料编号链接至专项审批材料，各项为 PENDING。

| 原编号 | 专项材料 | 正式约束 | 本任务证据 | 未解决事项 |
| --- | --- | --- | --- | --- |
| 1 | [001](DEC-001-approval-brief.md) | C-01/02/04 | [V1](targeted-validation-report.md) 帧与云边界 | 四端 ABI 和发布版本 |
| 2 | [001](DEC-001-approval-brief.md) | C-04 | [V1](targeted-validation-report.md) CRC 向量 | 正式变体、版本与设备互通 |
| 3 | [001](DEC-001-approval-brief.md) | C-02/03 | [V1](targeted-validation-report.md) u64、重量与 UID | 读卡器线序及独立云编码 |
| 4 | [001](DEC-001-approval-brief.md) / [004](DEC-004-approval-brief.md) | C-01/04 | [V1](targeted-validation-report.md) MTU / [V4](targeted-validation-v4-report.md) 布局 | RAM、MTU 23、时限和真实原件长尾 |
| 5 | [001](DEC-001-approval-brief.md) | C-04/06 | [V1](targeted-validation-report.md) 引导与非法类型 | 能力协商及类型权限 |
| 6 | [002](DEC-002-approval-brief.md) | C-04/06 | [V2](targeted-validation-v2-report.md) 稳定身份夹具 | 制造 UID 登记、换板和租户迁移 |
| 7 | [002](DEC-002-approval-brief.md) | C-04/05 | [V2](targeted-validation-v2-report.md) 快照反例及耗尽 | 可信硬件状态 BLOCKED |
| 8 | [002](DEC-002-approval-brief.md) | C-01/04/06 | [V2](targeted-validation-v2-report.md) 域/版本 | 算法、硬件注入、资源及轮换 |
| 9 | [002](DEC-002-approval-brief.md) | C-02/04/06 | [V2](targeted-validation-v2-report.md) 历史授权 | 耐久承诺及实际撤销传播 |
| 10 | [003](DEC-003-approval-brief.md) | C-04/05/06 | [V3](targeted-validation-v3-report.md) 签发反例 | 真实 T1 及权限隔离 BLOCKED |
| 11 | [003](DEC-003-approval-brief.md) / [004](DEC-004-approval-brief.md) | C-04/05 | [V3](targeted-validation-v3-report.md) 收讫 / [V4](targeted-validation-v4-report.md) 回收 | 实机掉电；签发后发送前故障点 NOT_RUN |
| 12 | [004](DEC-004-approval-brief.md) | C-01/04 | [V4](targeted-validation-v4-report.md) 页/坏段夹具 | 物理介质、寿命与升级 |
| 13 | [004](DEC-004-approval-brief.md) | C-01/04 | [V4](targeted-validation-v4-report.md) 3275 模型 | 板和两端保底配额与运营窗 |
| 14 | [004](DEC-004-approval-brief.md) | C-04/06 | [V4](targeted-validation-v4-report.md) 满载保护 | 运营停收、人工补录与对账 |
| 15 | [001](DEC-001-approval-brief.md) / [002](DEC-002-approval-brief.md) / [003](DEC-003-approval-brief.md) / [004](DEC-004-approval-brief.md) | C-04/05/06 | [V5](targeted-validation-v5-report.md) 双端 | 真机接管、授权与独立缓存 |
| 16 | [001](DEC-001-approval-brief.md) | C-02/03/06 | [V5](targeted-validation-v5-report.md) RFID | 真实读卡与左右归属（DEC-007） |
| 17 | [001](DEC-001-approval-brief.md) / [002](DEC-002-approval-brief.md) / [003](DEC-003-approval-brief.md) / [004](DEC-004-approval-brief.md) | C-01/04/05 | [兼容矩阵](cross-end-contract-matrix.md) / [V5](targeted-validation-v5-report.md) | 跨版本原件、独立锚、旧回执和升级联调 |
