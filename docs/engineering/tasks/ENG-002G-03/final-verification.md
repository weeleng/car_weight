# CP-FINAL 最终校验

2026-12-03 Asia/Shanghai，Cloud Linux。目标 `e51025c9082cfaa0cea57a9f731875342fad4a9b`，恢复点 `79fbe81c6a3de091a201d3211dd899b2318ab8df`，其父为 `b1c660c5abc433405b8ae01e9ed84c687e217b30`。本地、远端相同，ahead 10 / behind 0。工作树、暂存区开工前干净。同头分支的 PR 查询返回空列表。

| 方法 | 判定及限制 |
| --- | --- |
| `git status --short --branch`、`git diff --cached --exit-code`、`git ls-remote origin refs/heads/master-jdk17 refs/heads/engineering/eng-002g-03-decision-preparation`、`git rev-list --left-right --count e51025c..HEAD` | 退出 0。恢复点、目标、起始工作区和暂存区匹配。 |
| `gh pr list --repo weeleng/car_weight --state all --head engineering/eng-002g-03-decision-preparation --json number,state,isDraft,headRefOid,baseRefName` | 退出 0，开工无同任务 PR。 |
| `git diff --exit-code e51025c -- docs/architecture`、ADR 逐文档状态检查、ACR、DEC 与 BLOCK 正文回读 | 退出 0，C-01～06 及正式登记与目标一致。40 Proposed、ACR-001 待导入、DEC 开放、BLOCK-001～007 保留。APR-GOV-001 与 CP-07 内容一致。 |
| `git diff --name-status e51025c` 及按提交路径检查 | 退出 0。逐路径见[清单](final-changed-paths.txt)，仅授权文档及原始证据。 |
| `git diff --check e51025c -- . ':(exclude,glob)**/evidence/**/*.log'` 与 `git -c core.whitespace=-blank-at-eol diff --check e51025c` | 退出 0。原始日志保留行尾空格以维持字节哈希，第二遍仅放宽原始格式相关检查。提交前检查暂存差异。 |
| Python 3 检查相对链接、任务内章节锚点、固定 SHA 引用、矩阵行数和范围 | 退出 0。覆盖本任务和改动的治理链接；对外部页面限核对引证对象及必要 GitHub 元数据。未遍历外站网页。 |
| `sha256sum -c SHA256SUMS` 在治理证据目录及 V1～V5 各目录 | 六组退出 0，47 项匹配。解析 10 份原始 XML，按阶段复算 35/14/43/15/18，分别 0 FAIL/ERROR/SKIPPED。此次未重跑 JUnit。 |
| 全分支新增内容的凭据模式扫描与路径检查 | 无命中私钥、Token、密码赋值或认证头模式。证据为宿主日志、合成数据与治理记录。检查范围为实际变更及当前交付文件。 |

PR #25 和 Run 46845558645 用 `gh api repos/weeleng/car_weight/pulls/25` 及 `gh api repos/weeleng/car_weight/actions/runs/46845558645` 复核元数据，退出 0。交付不包含正式实现、硬件试验或生产验证。
