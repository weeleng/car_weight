# CP-02 审计

平台服务端为允许、拒绝和不可用记录 auditId、requestId、terminalId（仅已核验主体）、credentialId 或安全指纹、tenantId、projectId、sourceDeviceRef（均为已授权引用）、action、authorizationResult、internalReasonCode、bindingVersion 或历史证据引用、serverTime、traceId。未核验引用使用空值，不将正文直接复制入日志。授权审计与管理员操作审计以 traceId 关联，持久化失败时关键管理操作停止，数据接入审计可靠性留正式验证。

凭据、私钥、完整令牌、称重原件、操作员敏感信息不得进入审计、一般日志或错误。限制日志访问、跨租户查询和导出，审计访问也需留痕。热存与归档期限、不可篡改存储、告警阈值和清除策略继续 PENDING。
