# ENG-002G-04 证据

[合并及 CI 核查](post-merge-verification.md) · [SHA-256 清单](evidence/SHA256SUMS)。通过 git status、ls-remote、fetch、gh pr list 和台账检查恢复起点。上传授权用 cmp 逐字节核实。由 git diff 检查允许路径及受保护目录，执行 git diff --check 和暂存检查，Python 核对 Markdown 引用，扫描新增内容的常见凭据模式。GitHub 回读命令为 gh api repos/weeleng/car_weight/contents/<path>?ref=<sha>，按固定版本比对内容或 blob。
