# CP-02 身份与信任

**CANDIDATE**。Terminal 是 PAD 或车载上位机的接入主体；Operator 是真实作业人员。SourceDevice 是独立硬件黑盒源；Vehicle 是资产；Project 是运营边界；Tenant 是隔离边界。Gateway 建立请求授权，INGEST 独占权威接入及持久化。

```mermaid
flowchart LR
Terminal -->|获准采集| SourceDevice
SourceDevice --> Vehicle
Vehicle --> Project
Project --> Tenant
Operator -->|授权作业会话| Project
```

```mermaid
flowchart LR
D[黑盒来源] --> T[终端非可信输入]
T -->|HTTPS| G[Gateway 认证和授权边界]
G -->|服务身份和授权| I[INGEST 权威边界]
I --> S[权威存储]
```

```mermaid
sequenceDiagram
participant T as Terminal
participant A as 授权服务
participant G as Gateway
participant I as INGEST
T->>A: 独立终端凭据
A-->>T: 短期访问令牌
T->>G: HTTPS Bearer + 事件
G->>A: 验证主体、凭据与绑定
G->>I: 受保护的逐事件授权上下文
I->>A: 权威接入前核对当前版本
I-->>G: 权威结果或未确认
G-->>T: 按 CP-01 候选结果语义响应
```

```mermaid
flowchart LR
G[Gateway] --> C[逐条身份、动作、租户、版本、审计引用]
C --> P[服务间身份与请求绑定]
P --> I[INGEST 复核和消费]
```

正文 terminalId/type 仅作一致性检查；车辆、项目和操作员字段为提示，服务端查权威关系。稳定源事件四元组独立于终端、凭据、租户和车辆变更。同设备可有多个独立授权终端。终端认证只能说明请求主体权限，SHA-256 只能说明原字节一致性；源原件真实性继续依赖独立硬件项目。
