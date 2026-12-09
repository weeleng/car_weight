# 0. 新会话恢复提示词

实查 weeleng/car_weight 的 master-jdk17（88b7a0bd07338531b029be3aad65d414d7c799cc）、engineering/eng-002g-10-auth-core 和工作区。读取 [检查点](CHECKPOINT.md)、[授权](TASK.md)、[证据](EVIDENCE.md)。09A 新批准关闭，历史原件未恢复。漂移或证据冲突时暂停。

## CP-01

限定设计与风险边界已归档，下一步 CP-02。上一个远端检查点 22ff755c124260e1ff25a9994def182c0ec0b610；本提交 SHA 从实际分支回读。

## CP-02

身份与凭据测试通过，使用完整 JDK21；运行时环境编译失败日志保留。下一步 CP-03。上一个远端检查点 87c19dcb85857912410f882b61f0daa10680a98f；本提交 SHA 从实际分支回读。

## CP-03

认证 SPI、可信主体和失败关闭已定向测试，下一步 CP-04。上一个远端检查点 6718bbab99af87daa71d819efc6f71bad116d971；本提交 SHA 从实际分支回读。

## CP-04

授权及可信上下文定向测试通过，下一步 CP-05。上一个远端检查点 54d3c7fe8b03866efb8e7216d721d7dac9b7ff59；本提交 SHA 从实际分支回读。

## CP-05

JDK21 与 JDK17 隔离测试、既有组件回归及默认 Reactor 已执行，下一步 CP-06。上一个远端检查点 ad7882e23d29904d8dfb73a0585e812fbd746bba；本提交 SHA 从实际分支回读。

## CP-06

依赖、构件、历史回归及治理范围完成核查，下一步 CP-FINAL。上一个远端检查点 47dca43890e3f22ef9ad420abb0a9f6850850777；本提交 SHA 从实际分支回读。

## CP-FINAL

REVIEW_PENDING，等待主控独立审核。最终远端与 Draft PR 以提交后实际回读为准。上一个远端检查点 2eb2135722ffd9ec60687b93566397a964165fcc；本提交 SHA 从实际分支回读。
