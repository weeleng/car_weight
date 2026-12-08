# 实际执行范围

git status、git ls-remote、GitHub PR #30 REST、git show 双父/树、git diff --exit-code 同树、gh run view 48068940253 --log。实际日志证实 -Dmaven.test.skip=true。静态工具及实际结果见 static-check.txt。执行 git diff --check、git diff --cached --check、范围、链接和凭据模式检查，及 sha256sum -c SHA256SUMS。阶段提交用 GitHub Contents API 返回 Base64 与本地字节 cmp；远端 PR 核查在提交后执行。没有启动数据库、硬件、真实 Spring 主链或故障实验。
