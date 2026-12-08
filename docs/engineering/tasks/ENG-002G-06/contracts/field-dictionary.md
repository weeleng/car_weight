# CANDIDATE / REVIEW_PENDING / NOT_FROZEN 字段字典


候选。下表逐字段绑定 机器约束。父对象的必填状态决定其子字段是否适用。除显式列出的 null 外，null 不合法。所有字段均无默认值，空串只可能出现在错误 message 的当前结构模型中，生产推荐返回非空的安全提示。除标明 1.1 的字段外，JSON 字段首次出现于候选 1.0；未知字段拒绝，兼容性见 版本表。

| 对象 | 数据来源与所有者 | 可修改性与幂等参与 | 安全、落库与错误责任 |
|---|---|---|---|
| SingleRequest / BatchRequest | PAD 或车载上位机；terminalId 是认证主体的自报提示 | 重试可换 requestId、发送时刻与终端；events 内源字段保持 | 结构失败 400/422；平台取认证租户，禁止正文用租户覆盖 |
| Identity、Source、Original | 供应商源事件；终端按外部版本映射并无损转发 | Identity 四元组参与去重；原件摘要参与同身份冲突检测；其余源字段保持 | 设备标识、UID、原件按敏感业务数据授权，禁止明文写一般日志；来源真实性留后续，结构拒绝 422 |
| Event、Weighing、Rfid | Event 由终端组装，业务字段源自设备公开输出或经批准的规范映射 | 原件和源事件稳定；投影分开持久化，不能通过改投影覆盖同身份已收记录 | 投影一致性检查依赖真实来源样例；RFID 为业务观察；异常或缺失不能自动入账 |
| TerminalContext、Position | PAD/车载上位机提供提示；平台确认实际权限和归属 | 各终端、各上传尝试可不同；不参与源身份和原件摘要 | 车辆/人员/项目/位置受访问控制；用于审计或业务校验；不能替代真实租户与授权 |
| Response、EventResult、PlatformState、Error | 平台生成；事件结果使用已校验的源身份 | 同一提交稳定返回 recordId/committedAt；审计、处理状态可演进 | 提交证据来自权威事务；跨租户限制查询；错误只披露安全信息 |

重量的单位为克，精度 1 g，类型为有符号整数；业务入账允许范围待审批，负数可作为异常观测，缺量用 null/质量码。GPS 单位为度，JSON 数字并按坐标系解释。时间字段保留偏移，平台统一 UTC；未知源作业时间只可使用显式 null 与 UNKNOWN，终端时间和平台时间各自独立。Identity 的 epoch 与 eventSeq 均为 uint64 的十进制字符串，语义上限 18446744073709551615。原件按 RFC 4648 规范 Base64 解码，1–8192 B，摘要覆盖解码后的原字节。

GET 查询参数 issuer/deviceUid/epoch/eventSeq 与 Identity 同约束，按认证租户查询。提交以 UTF-8 application/json 封装；Bearer 仅表示候选认证边界，凭据和密钥流程待 CP-02。媒体、分页、状态码及批量边界见 API 说明 和 响应语义。

## Identity

| 字段 | 必填 | 类型、长度、取值 | 含义 |
|---|---|---|---|
| `issuer` | 是 | 字符串，长度 1–64，正则 <code>^[A-Za-z0-9._:-]+$</code> | 发行域或发行主体 |
| `deviceUid` | 是 | 字符串，长度 1–64，正则 <code>^[A-Za-z0-9._:-]+$</code> | 源设备稳定标识 |
| `epoch` | 是 | 字符串，长度 0–20，正则 <code>^(0&#124;[1-9][0-9]{0,19})$</code> | 源世代（十进制字符串） |
| `eventSeq` | 是 | 字符串，长度 0–20，正则 <code>^(0&#124;[1-9][0-9]{0,19})$</code> | 源事件序号（十进制字符串） |

## Source

| 字段 | 必填 | 类型、长度、取值 | 含义 |
|---|---|---|---|
| `identity` | 是 | Identity | 稳定源身份 |
| `eventType` | 是 | WEIGHING_OPERATION | 源业务类型 |
| `eventVersion` | 是 | 字符串，长度 1–32，正则 <code>^[A-Za-z0-9._-]+$</code> | 供应商原件版本 |
| `occurredAt` | 是 | RFC 3339，显式偏移，毫秒精度 / null | 原计量时间，未知为 null |
| `timeQuality` | 是 | KNOWN / SUSPECT / UNKNOWN | 源时钟质量 |

## Original

| 字段 | 必填 | 类型、长度、取值 | 含义 |
|---|---|---|---|
| `encoding` | 是 | 'base64' | 原件表示 |
| `bytes` | 是 | 字符串，长度 4–10924 | 原始字节的 RFC 4648 Base64 |
| `sha256` | 是 | 字符串，正则 <code>^[0-9a-f]{64}$</code> | 解码原字节的 SHA-256 小写十六进制 |

## Rfid

| 字段 | 必填 | 类型、长度、取值 | 含义 |
|---|---|---|---|
| `rawUidHex` | 是 | 字符串，正则 <code>^(?:[0-9A-Fa-f]{2}){1,32}$</code> | 原始 UID 的无分隔十六进制表示，保留原序 |
| `quality` | 是 | OBSERVED / AMBIGUOUS | 识别质量 |

## Weighing

| 字段 | 必填 | 类型、长度、取值 | 含义 |
|---|---|---|---|
| `operationId` | 是 | 字符串，长度 1–64，正则 <code>^[A-Za-z0-9._:-]+$</code> | 作业标识 |
| `operationType` | 是 | SINGLE / MULTI_BUCKET | 源作业类型候选 |
| `role` | 是 | STANDALONE / PARENT / CHILD | 父子角色 |
| `parent` | 否 | Identity | 关联父源事件 ID |
| `bucketOrdinal` | 否 | integer，1–32 | 子桶序号 |
| `unit` | 是 | 'g' | 原始重量单位 |
| `grossG` | 是 | integer，-2147483648–2147483647 / null | 毛重克 |
| `tareG` | 是 | integer，-2147483648–2147483647 / null | 皮重克 |
| `netG` | 是 | integer，-2147483648–2147483647 / null | 净重克 |
| `weightQuality` | 是 | VALID / MISSING / INVALID / OUT_OF_RANGE / UNKNOWN | 重量质量 |
| `rfid` | 是 | Rfid / null | 观察到的桶识别数据，null 代表无来源值 |
| `anomaly` | 否 | NONE / NEGATIVE_READING / UNSPECIFIED | 候选源异常标记 |

## TerminalContext

| 字段 | 必填 | 类型、长度、取值 | 含义 |
|---|---|---|---|
| `operatorRef` | 否 | 字符串，长度 1–64，正则 <code>^[A-Za-z0-9._:-]+$</code> | 操作人引用提示 |
| `vehicleRef` | 否 | 字符串，长度 1–64，正则 <code>^[A-Za-z0-9._:-]+$</code> | 车辆绑定提示 |
| `projectRef` | 否 | 字符串，长度 1–64，正则 <code>^[A-Za-z0-9._:-]+$</code> | 项目归属提示 |
| `gps` | 否 | Position | 定位附录 |
| `receivedAt` | 是 | RFC 3339，显式偏移，毫秒精度 | 终端接收时刻 |
| `uploadedAt` | 是 | RFC 3339，显式偏移，毫秒精度 | 终端上传时刻 |
| `softwareVersion` | 否 | 字符串，长度 1–32，正则 <code>^[A-Za-z0-9._-]+$</code> | 终端软件版本，仅 1.1 |

## Position

| 字段 | 必填 | 类型、长度、取值 | 含义 |
|---|---|---|---|
| `lat` | 是 | number，-90–90 | 纬度 |
| `lon` | 是 | number，-180–180 | 经度 |
| `crs` | 是 | WGS84 / GCJ02 / UNKNOWN | 坐标系提示，语义待审 |
| `at` | 是 | RFC 3339，显式偏移，毫秒精度 | 定位时刻 |
| `quality` | 是 | FIX / ESTIMATED / UNKNOWN | 定位质量 |

## Event

| 字段 | 必填 | 类型、长度、取值 | 含义 |
|---|---|---|---|
| `source` | 是 | Source | 源声明及身份 |
| `original` | 是 | Original | 原始字节及摘要 |
| `weighing` | 是 | Weighing | 独立业务投影，提交前比对源 |
| `terminalContext` | 是 | TerminalContext | 终端独立附录 |

## PlatformState

| 字段 | 必填 | 类型、长度、取值 | 含义 |
|---|---|---|---|
| `receivedAt` | 是 | RFC 3339，显式偏移，毫秒精度 | 平台接收时刻 |
| `committedAt` | 否 | RFC 3339，显式偏移，毫秒精度 | 平台权威提交时刻 |
| `recordId` | 否 | 字符串，长度 1–64，正则 <code>^[A-Za-z0-9._:-]+$</code> | 平台内部记录标识 |
| `submissionState` | 是 | ACCEPTED / PENDING / COMMITTED / UNKNOWN | 权威提交状态表示 |
| `processingState` | 是 | NOT_STARTED / PROCESSING / PROCESSED / FAILED | 后续业务处理状态 |
| `auditId` | 是 | 字符串，长度 1–64，正则 <code>^[A-Za-z0-9._:-]+$</code> | 平台审计关联 |

## BatchRequest

| 字段 | 必填 | 类型、长度、取值 | 含义 |
|---|---|---|---|
| `schemaVersion` | 是 | 1.0 / 1.1 | 接入 Schema 版本 |
| `requestId` | 是 | 字符串，长度 1–64，正则 <code>^[A-Za-z0-9._:-]+$</code> | 请求关联 ID |
| `terminalId` | 是 | 字符串，长度 1–64，正则 <code>^[A-Za-z0-9._:-]+$</code> | 自报终端 ID，须与认证匹配 |
| `terminalType` | 是 | PAD / VEHICLE_HOST | 终端形态 |
| `sentAt` | 是 | RFC 3339，显式偏移，毫秒精度 | 信封发送时刻 |
| `events` | 是 | Event[]，1–50 项 | 候选事件集合 |

## SingleRequest

| 字段 | 必填 | 类型、长度、取值 | 含义 |
|---|---|---|---|
| `schemaVersion` | 是 | 1.0 / 1.1 | 接入 Schema 版本 |
| `requestId` | 是 | 字符串，长度 1–64，正则 <code>^[A-Za-z0-9._:-]+$</code> | 请求关联 ID |
| `terminalId` | 是 | 字符串，长度 1–64，正则 <code>^[A-Za-z0-9._:-]+$</code> | 自报终端 ID，须与认证匹配 |
| `terminalType` | 是 | PAD / VEHICLE_HOST | 终端形态 |
| `sentAt` | 是 | RFC 3339，显式偏移，毫秒精度 | 信封发送时刻 |
| `events` | 是 | Event[]，1–1 项 | 候选事件集合 |

## EventResult

| 字段 | 必填 | 类型、长度、取值 | 含义 |
|---|---|---|---|
| `identity` | 是 | Identity | 对应源事件 ID |
| `code` | 是 | ACCEPTED / PENDING / COMMITTED / DUPLICATE_COMMITTED / CONFLICT / UNKNOWN / INVALID_EVENT | 单事件结果 |
| `platform` | 否 | PlatformState | 平台状态，冲突或错误可省略 |

## Response

| 字段 | 必填 | 类型、长度、取值 | 含义 |
|---|---|---|---|
| `requestId` | 是 | 字符串，长度 1–64，正则 <code>^[A-Za-z0-9._:-]+$</code> | 平台响应关联 |
| `results` | 是 | EventResult[]，1–50 项 | 逐事件结果 |

## Error

| 字段 | 必填 | 类型、长度、取值 | 含义 |
|---|---|---|---|
| `requestId` | 否 | 字符串，长度 1–64，正则 <code>^[A-Za-z0-9._:-]+$</code> | 如可识别则关联请求 |
| `code` | 是 | INVALID_REQUEST / UNAUTHENTICATED / FORBIDDEN / NOT_FOUND / CONFLICT / PAYLOAD_TOO_LARGE / UNSUPPORTED_MEDIA_TYPE / UNSUPPORTED_VERSION / INVALID_EVENT / RATE_LIMITED / TEMPORARILY_UNAVAILABLE / RESULT_UNKNOWN | 粗粒度错误 |
| `message` | 是 | 字符串，长度 0–256 | 不含凭据和原件的安全提示 |

CP-03 补充字段 index（批量结果必填，整数、0～49、非空，由服务端按原请求顺序推导），单条及查询返回恰一项。响应中仅 COMMITTED / DUPLICATE_COMMITTED 可携权威 recordId 和 committedAt。跨请求字段对应、原件编码及估算长度、摘要、身份发行、授权及 T1 证据须由业务层落实。
