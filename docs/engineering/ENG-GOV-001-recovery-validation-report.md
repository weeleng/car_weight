# ENG-GOV-001 隔离恢复演练

## 环境和版本

2026-12-02 Asia/Shanghai，Codex Cloud，Git 2.56.1、Python 3 标准库。两次使用全新的目录和 Git 初始化，通过 GitHub HTTPS 拉取原任务分支。各次 `git ls-remote`、本地已推送 SHA、新检出 HEAD 与检查点文件内容一致。隔离目录的读取对象为远端跟踪提交，无本地对象共享。演练只使用[合成任务](tasks/ENG-GOV-001/drill/TASK.md)与[验证脚本](tasks/ENG-GOV-001/drill/verify.py)。

| 起点 | 远程核实 SHA | 夹具状态 |
| --- | --- | --- |
| CP-H-DEMO-A | `81a7861f3189b64d7a316097595cb14ed222c0bf` | A=DONE、B=TODO、C=BLOCKED |
| CP-H-DEMO-B | `a7752d5106b09b8e27d073501afbdb37424621c1` | A=DONE、B=WIP、C=BLOCKED |

## 实际结果

| 场景 | 预期 | 实际和退出码 |
| --- | --- | --- |
| H-01 初始恢复 | 找回任务、跳过已完成 A、下一步 B、识别 C 未完成 | 远端 A SHA 的新检出验证返回 0，A=DONE、B=NEXT、C=BLOCKED |
| H-02 WIP 恢复 | 取得草稿且保留待复验 | 远端 B SHA 的第二独立检出验证返回 0，WIP 文件与重新验证引用可读 |
| H-03 证据恢复 | 同一文件和 SHA-256 | 两个检出均验证实际 result.txt 的 SHA-256，返回 0。[证据](tasks/ENG-GOV-001/drill/EVIDENCE.md) |
| H-04 临时证据丢失 | 仅临时目录原件不随 Git 恢复，提示复验 | 原演练临时文件存在，隔离工作区对应临时位置不存在。标记 EVIDENCE_PARTIAL，检查返回 0 |
| H-05 状态冲突 | 阻止继续 | 复制夹具后改仅该副本的证据，实际返回 2，`BLOCKED: EVIDENCE_HASH_CONFLICT`，外层断言返回 0 |
| H-06 审批阻断 | C 仍待批准 | 检查两阶段均保留 C=BLOCKED 与 DEMO-DEC PENDING，返回 0 |
| H-07 远程持久化 | 远端、本地、隔离 SHA 与记录相符 | 两次 GitHub HTTPS 拉取均成功，SHA 和四份夹具文档可读，退出 0 |
| H-08 目标分支变化 | 保留原任务基线，识别影响 | 本地合成 Git 仓库从 `220a8673ba6a9382a6f84a06726ce82420c16c98` 变至 `ddaf1547ded139e86aa5280e0f983366d0df6622`。查出 fixture.txt 变化与复验需要。任务 HEAD 仍为原基线，退出 0 |
| H-09 自身恢复 | 读取真实任务完整授权和下一步 | 第二远程检出定位完整 GOV-001 指令、进度 A～G 完成、H/I 未完成、EV-G01 和 CP-H-DEMO-B 下一步，退出 0 |

仓库级恢复 9/9 符合预期，失败 0、跳过 0。H-05 故意拒绝属于通过的负例。真实独立 Codex 会话和新 ChatGPT 对话均未执行，需要人工触发。治理演练仅验证数据可获取和检查流程。

## 复验命令

实际远端开发分支在两次检出之间推进。以后复验历史检查点时，先拉取包含历史的任务分支，再在隔离仓库创建对应 SHA 的 detached checkout。

```bash
repo=https://github.com/weeleng/car_weight.git
branch=engineering/eng-gov-001-persistence
p=docs/engineering/tasks/ENG-GOV-001
# 每个阶段独立执行。使用真实远端 SHA 或上表的已保存历史 SHA
d=$(mktemp -d)
git -C "$d" init -q
git -C "$d" remote add origin "$repo"
git -C "$d" fetch --no-tags origin "refs/heads/$branch"
git -C "$d" switch --detach <已验证检查点SHA>
git -C "$d" rev-parse HEAD
python3 "$d/$p/drill/verify.py" <initial或wip> --temporary "$d/transient"
# H-05 仅对合成副本注入冲突
cp -a "$d/$p/drill" "$d/conflict"
printf '%s\n' 'synthetic divergence' > "$d/conflict/result.txt"
python3 "$d/$p/drill/verify.py" wip --root "$d/conflict" --temporary "$d/transient"
# 预期退出 2，主检出无需修改
```

H-08 使用 `git init -q -b target-fixture`、`git commit --allow-empty`、`git branch task-fixture`、更改 fixture.txt 后 commit、`git switch task-fixture`，然后核对 `git merge-base --is-ancestor "$old" "$new"`、`git diff --name-only "$old" "$new"`、`git rev-parse HEAD`。H-09 对五份任务文件按检查点顺序读取，看实际阶段、证据和下一行动。

一级证据是上表、原 Git 检查点、演练源码和 result.txt。临时日志与隔离检出在 `/workspace/eng-gov-001-evidence/`，保留期限未知，恢复按 Git 路径复验。
