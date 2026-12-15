# 后端验收矩阵

## 原验收要求
- BE-AC-01 固定基线及样本摘要一致；证据：输入清单；状态 NOT_RUN
- BE-AC-02 V0001、V0002字节不变；证据：SHA-256；状态 NOT_RUN
- BE-AC-03 V0003隔离迁移成功；证据：MySQL迁移记录；状态 NOT_RUN
- BE-AC-04 RuoYi公共字段符合规范；证据：Schema查询；状态 NOT_RUN
- BE-AC-05 全局事件唯一键保持；证据：唯一约束测试；状态 NOT_RUN
- BE-AC-06 样本A完整原件保存；证据：字节比对；状态 NOT_RUN
- BE-AC-07 样本B完整前缀保存；证据：字节比对；状态 NOT_RUN
- BE-AC-08 Token及SourceGrant验证；证据：集成测试；状态 NOT_RUN
- BE-AC-09 未授权设备拒绝；证据：负向测试；状态 NOT_RUN
- BE-AC-10 隔离接入默认关闭；证据：启动及路由测试；状态 NOT_RUN
- BE-AC-11 多事件报文明确拒绝；证据：负向测试；状态 NOT_RUN
- BE-AC-12 两个样本重量转换正确；证据：精确数值断言；状态 NOT_RUN
- BE-AC-13 RFID信息正确保留；证据：投影断言；状态 NOT_RUN
- BE-AC-14 无RFID记录正常保留；证据：投影断言；状态 NOT_RUN
- BE-AC-15 未知时区不伪造UTC；证据：时间字段断言；状态 NOT_RUN
- BE-AC-16 未知厂商状态不认定有效计量；证据：状态断言；状态 NOT_RUN
- BE-AC-17 单桶称重模型通过；证据：人工测试向量；状态 NOT_RUN
- BE-AC-18 双桶独立称重模型通过；证据：人工测试向量；状态 NOT_RUN
- BE-AC-19 双桶合计不虚构单桶重量；证据：人工测试向量；状态 NOT_RUN
- BE-AC-20 重复上传不重复持久化；证据：MySQL集成测试；状态 NOT_RUN
- BE-AC-21 同身份不同原件拒绝；证据：冲突测试；状态 NOT_RUN
- BE-AC-22 Relay并发领取安全；证据：并发测试；状态 NOT_RUN
- BE-AC-23 Relay领取过期恢复；证据：故障注入；状态 NOT_RUN
- BE-AC-24 Confirm丢失恢复；证据：故障注入；状态 NOT_RUN
- BE-AC-25 不可路由消息正确处理；证据：RabbitMQ测试；状态 NOT_RUN
- BE-AC-26 旧领取者更新被拒绝；证据：并发测试；状态 NOT_RUN
- BE-AC-27 重复消费不重复生成称重；证据：重投测试；状态 NOT_RUN
- BE-AC-28 并发消费幂等；证据：并发测试；状态 NOT_RUN
- BE-AC-29 BUSINESS事务失败整体回滚；证据：MySQL故障注入；状态 NOT_RUN
- BE-AC-30 提交后重投一致性；证据：故障恢复测试；状态 NOT_RUN
- BE-AC-31 永久解析失败持久化；证据：拒绝记录；状态 NOT_RUN
- BE-AC-32 租户缺失或不一致拒绝；证据：安全测试；状态 NOT_RUN
- BE-AC-33 查询租户及项目隔离；证据：安全集成测试；状态 NOT_RUN
- BE-AC-34 原件追溯及独立权限；证据：权限测试；状态 NOT_RUN
- BE-AC-35 统计不重复累计主明细；证据：SQL及API断言；状态 NOT_RUN
- BE-AC-36 不生成自动计费结果；证据：业务范围核查；状态 NOT_RUN
- BE-AC-37 JDK17实际测试通过；证据：JUnit XML及日志；状态 NOT_RUN
- BE-AC-38 ENG-002G-12必要回归通过；证据：历史回归证据；状态 NOT_RUN

## CP-00

BE-AC-01 的基线与样本预检和 BE-AC-02 的历史迁移基准摘要已建立，最终二次核查待执行。
