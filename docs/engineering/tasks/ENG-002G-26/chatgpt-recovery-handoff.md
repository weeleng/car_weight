# ENG-002G-26 ChatGPT 恢复入口

接收方：ChatGPT 工程主控会话。

当前状态：`IN_PROGRESS`（CP-00 完成，等待 Codex 继续 CP-01～CP-FINAL）。

固定 Base：`952171c492a6c79ec5e2ed4b84bb2e57adfa2fe8` / Tree `ca2368f2966837e893e63a1c68ae3b2439fc0e42`。

固定设计：`weeleng/car_weight_evidence@b65cffb9efa45e9c98438fd485a18ba5c0152b0b` / Tree `cb3cff66a2e483491d88671f9f8bda3fca6993bb`。

正式生效授权：`weeleng/car_weight_evidence@8c3fbae3ae29c13a2915a376fa0f2e6040f1e067` / Tree `fcbb48b1840e6c08937754ef3ec36b8d3a093845`。

任务分支：`engineering/eng-002g-26-geofence`。CP-00 白名单为 44 条（35A/9M），保护路径 12,502 条。

可直接恢复的提示词：

```text
请继续 ENG-002G-26 项目服务区域、电子围栏及空间核验一期实施。固定 Base 952171c492a6c79ec5e2ed4b84bb2e57adfa2fe8 / Tree ca2368f2966837e893e63a1c68ae3b2439fc0e42，固定设计 b65cffb9efa45e9c98438fd485a18ba5c0152b0b / Tree cb3cff66a2e483491d88671f9f8bda3fca6993bb，生效授权 8c3fbae3ae29c13a2915a376fa0f2e6040f1e067 / Tree fcbb48b1840e6c08937754ef3ec36b8d3a093845，任务分支 engineering/eng-002g-26-geofence。先读取 CP-00 检查点与固定附件 A～E，继续 CP-01 至 CP-FINAL；严格遵守 44 条白名单、隔离 MySQL 8.4、AC-01～26 与 STOP-01～12，不重复历史任务，不扩大到白名单外路径，最终保持 REVIEW_PENDING。
```
