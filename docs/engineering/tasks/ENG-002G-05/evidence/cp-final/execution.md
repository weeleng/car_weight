# CP-FINAL 核查命令

路径从任务目录计算。

```sh
git status --porcelain -b
git ls-remote origin refs/heads/master-jdk17 refs/heads/engineering/eng-002g-05-http-ingest
git log -6 --format='%H %P'
git rev-list --left-right --count 93e9b988..HEAD
git diff --name-only HEAD^ HEAD
gh pr list -R weeleng/car_weight --state all --head engineering/eng-002g-05-http-ingest --json number
for n in 01 02 03 04 05; do (cd "evidence/cp-$n" && sha256sum -c SHA256SUMS) || exit; done
for n in 01 02 03; do (cd "evidence/cp-$n" && PYTHONPATH=/workspace/work/g0501/tools PYTHONDONTWRITEBYTECODE=1 python3 validate.py) || exit; done
(cd evidence/cp-04 && PYTHONPATH=/workspace/work/g0501/tools PYTHONDONTWRITEBYTECODE=1 python3 validate_contract.py)
git diff --check
git diff --cached --check
```

基线、哈希和轻量测试退出 0，原始输出在本目录。按固定树解析历史矩阵和哈希路径，比较旧证据 Blob；暂存白名单、历史追加、链接锚点和常见凭据模式检查退出 0。GitHub 回读使用 Contents API、Base64 解码及逐字节 cmp，实际结果见远端交接记录。未执行访问生产或重跑完整 CP-05 故障探针。
