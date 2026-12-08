# 稳定源身份

C-04 候选为全局四元组 (issuer, deviceUid, epoch, eventSeq)。前两项分别由可信发行域、供应商设备身份登记提供；后两项由源设备按外部契约提供。字段沿 CP-01。前两项 1–64 字节，限 ASCII 字母数字与 . _ : -；逐字节区分大小写，不折叠空白、大小写、Unicode 或转义后的其他字符。按解析后的四个逻辑字符串比较，JSON 合法转义仅是传输形式。

epoch、eventSeq 接受规范十进制字符串，范围 0～18446744073709551615，拒绝 null、负数、正号、空白、前导零、Unicode 数字、JSON Number 及溢出。跨语言用字符串无损传输，Java 用无符号比较或 BigInteger、JavaScript 用 BigInt、Python 用 int 校验。禁止使用浮点比较，特别是 2^53 左右。完整身份逐列持久化，内部代理 ID 仅作为外键和已提交结果引用。

终端、凭据、车辆、项目、租户或请求改变不改变源身份。替换源设备应有供应商可信 UID，身份无法证实时隔离；不得使用 terminalId、requestId、messageId、车牌、RFID、租户项目、时间、重量或终端 UUID 拼接替代。供应商仍需证明发行和真实性，HTTP 自报与摘要均不足。
