# CP-FINAL-A 最小核查

执行 git status -sb、git ls-remote、git log -3、gh api repos/weeleng/car_weight/pulls/29，实际工作区和 PR 元数据见基线。按目录对 CP-01～05 及 CP-FINAL 执行 sha256sum -c SHA256SUMS。使用 git show 起始 SHA:路径与工作树原字节比较，Python 静态检查历史验收、模板与链接，执行 git diff --check 及 git diff --cached --check。执行结果和实际范围见本目录。GitHub 固定回读从 Contents API 解码 Base64 并逐字节比较 Git Blob，实际结果在 PR 正文和最终回报。技术故障实验、数据库及真实双会话恢复均 NOT_RUN。
