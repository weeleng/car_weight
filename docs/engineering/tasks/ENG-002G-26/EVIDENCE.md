# ENG-002G-26 证据索引

## CP-00

- 固定设计七个文件及 `SHA256SUMS` 校验通过；`SHA256SUMS` 自身 SHA-256 `4fb1dfad27204f13877c40ebe6aaff9b16397d4711cb2874402a0cf4b99f32b1`。
- 生效授权文件 SHA-256 `34baf28a33e734c5b37c3c5edf172fc027536cffdad94c610d9942b0a46eef11`。
- 业务 Base 与 Tree 实查一致；白名单核查 44 条（35A/9M）、Base 路径 12,511、保护路径 12,502，全部通过。
- 当前会话日志：provider `deepseek`，model `deepseek-flash`，effort `max`；精确上游后缀未知。

后续证据将在实际 CP/AC 验证完成后追加；不会记录凭据或真实客户数据。

## CP-01

- V0014 SHA-256 `15ba23cff79317cae0b56897f24352ce0a2cc9ba3dd079e86cc67b81e4ab2768`，与固定附件 A 逐字节一致；菜单种子 SHA-256 `cbec023bab91b7afa00b8b2e405a0672b1a43fcdd2a6b56d1dada9e05dd39b72`，与附件 E 逐字节一致。
- Fresh：`eng26-fresh-3aaa184d` / MySQL 8.4.13 / baseline 0→validate→migrate→validate→重复 migrate 全部退出 0；57 表，15 条历史。
- 非空升级：55→57 表，0～13→0～14 历史；既有 55 表逐表结构/行数/确定性内容摘要保持，新增 `sanitation_geofence` 与 `sanitation_geofence_version` 均为空；完整 JSON 证据暂存于本轮临时证据目录。
- 首次夹具失败：V0013 `ck_splv_position` 拒绝 `source_provider=PROJECT_DOCUMENT`（MySQL 3819）；事务回滚为零，改用 `OTHER` 后复验 PASS。
- 菜单：历史种子顺序执行后确认父 `341000`，G26 候选 ID/path/component/permission 预先均不存在；四行精确匹配附件 E，自动角色授权 0。
