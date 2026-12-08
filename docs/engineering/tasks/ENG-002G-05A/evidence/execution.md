# 实际核查方法

在独立分支用 git ls-remote、git show -s --format='%H %T %P'、git merge-base --is-ancestor、git diff --exit-code、git rev-list --count 核对基线、合并树和 208 路径。用 gh api 读取 pulls/29、commits 合并对象、两个 SHA 的 Actions 和 Check Runs，用 gh run view 48063380807 --log 提取实际跳测和 BUILD SUCCESS。用 sha256sum -c 复算 CP-01～05、CP-FINAL 与 CP-FINAL-A。结果及时间见证据文件；上述有效查询退出码 0。未主动触发 CI，未重跑技术测试或新会话验收。

提交前检查暂存范围、链接锚点、追加保护和凭据模式，执行 git diff --check、git diff --cached --check 与 git status --short。推送后用 GitHub Contents API 对固定 SHA 内容解码并与 Git Blob 做字节比较。远端验收实际结果追加在 Draft PR 正文和交付报告。
