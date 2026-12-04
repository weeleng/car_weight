# 待导入原件及后续待决

本轮核对固定仓库树、现有 Git 历史、可访问的 attachments、library-files 和 shared/downloads。可用附件仅见工程指令。下表来自负责人历史索引，凡未取得的外部原件均为 SOURCE_MISSING；条目未确认原件的作者、日期、版本及哈希。相关仓库摘要可按资产索引查找。ChatGPT 旧会话、本地设计软件及其他外部资料无可访问入口。

| 待导入 ID | 类别 | 待取得原件或来源 | 状态 |
| --- | --- | --- | --- |
| SRC-01 | 需求 | 完整项目需求与 SRS 原件、批准及变更版本、相关旧对话与上传附件 | SOURCE_MISSING |
| SRC-02 | 机械 | 车辆液压挂载测重、660L 抱臂平行梁、240L 齿板、双 240L 同步称重历史方案 | SOURCE_MISSING |
| SRC-03 | 机械 | SolidWorks 零件、装配图，传感器安装与紧固件设计 | SOURCE_MISSING |
| SRC-04 | 比较 | 液压压力、Load Pin、整车称重的历史比选材料与试验 | SOURCE_MISSING |
| SRC-05 | 控制板 | STM32G0B1RET6 候选原资料，STM32L431RCT6、WD200 参考方案与说明书 | SOURCE_MISSING |
| SRC-06 | 采集 | HX711/CS1237、四路称重定义、500/800 kg 及其他量程、五线接口的原资料 | SOURCE_MISSING |
| SRC-07 | 电气 | 车载供电/保护、DI 和接近开关、RS485/CAN/GNSS/蓝牙接口图与版本 | SOURCE_MISSING |
| SRC-08 | PCB | 原理图、工程文件、BOM、M12 穿板连接器、线束、金属外壳、天线、防护和抗振原件 | SOURCE_MISSING |
| SRC-09 | RFID | ISO15693 标签/读卡器资料，三读卡器 RS485 Modbus、清缓存与触发方案 | SOURCE_MISSING |
| SRC-10 | 设备逻辑 | 接近开关方向识别、双桶 UID/重量匹配、采样/滤波/标定、原始事件生成与异常识别原件 | SOURCE_MISSING |
| SRC-11 | 供应商 | 森鹏电子方案及历史报价、定制传感器供应商资料、机械加工及安装成本 | SOURCE_MISSING |
| SRC-12 | 参考 | 4G DTU、WH-GM5 相关原理图及其他历史硬件上传件 | SOURCE_MISSING |
| SRC-13 | 历史验证 | G-02 六份 XML 和三份日志的原件，需与 EV-G01 对照验真 | SOURCE_MISSING / EVIDENCE_PARTIAL |

导入时分开保存供应商原件与摘要，记录取得渠道、版本、日期、授权、访问限制、哈希及关联资产 ID。若资料涉及供应商限制、个人信息或凭据，先核对允许的保存地点与访问范围。

待审重点见[版本冲突](DECISION_REGISTER.md)：真实硬件/器件、部署签发权限、真实 T1、物理存储及端到端互通按既有门槛取证。硬件防回滚、正式 T1、签发权限隔离仍 BLOCKED；实物称重、RFID、GNSS/CAN 设备联调、物理 NOR、RS485、BLE/SPP 和真实跨端仍未验证。
