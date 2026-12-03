# ENG-002G-03 证据

| 编号 | 对象和方法 | 实际结果 |
| --- | --- | --- |
| EV-G03-000A | Git ls-remote 查询目标及任务 ref；git rev-parse HEAD；git status --porcelain=v1；git diff --cached --exit-code | 成功。目标及本地均为 e51025c9082cfaa0cea57a9f731875342fad4a9b，任务 ref 缺失，工作树与暂存区干净。 |
| EV-G03-000B | cmp 上传件与 TASK.md；sha256sum TASK.md | 成功。完整授权 SHA-256 6a6716e242f2144f77185edfcd7a2b5ff3ed3f6a58f66ea4362d09dce2255966。 |

证据保存在 Git。业务、硬件、定向 JUnit 均未执行。
