# 原始证据交付索引

CHANNEL_VERIFIED。初始化 README 与交付分支由 ChatGPT GitHub Integration 执行，负责人明确接受。探针由 Codex 提交，ChatGPT 工程主控独立读回并复算，负责人实际下载并通过 PowerShell 校验。负责人确认按 OWNER_CONFIRMATION_VIA_CHATGPT 记录。正式包仍待生成和容量核验。

[固定探针提交](https://github.com/weeleng/car_weight_evidence/commit/75bf658d47741c64d4c49ef7aa0b522415477791)

本轮命令包括 gh api 仓库、分支、提交、Tree、Tag、Release、contents 和 PR 查询，git ls-remote、git rev-parse、git log、git status，sha256sum -c 及 git push --dry-run，退出码均为 0。业务 HEAD e266735b10e51dc8fffad1dd5f50d2f68ce4179c，Tree 1d458bf0a4fb451d6a2a5e5db68ac4cb605232ca，Base fcafe5c318fad4b8142e2f815ea7514a06072b2a，Base Tree 270288cafe3349e2837fa46520c25217963c1ca0。PR #41 Open / Draft / Unmerged，6 提交、64 路径，工作区起始干净。工具为 Microsoft JDK 17.0.21.1、Debian JDK 21.0.13、Maven 3.9.12。

```text
["weeleng/car_weight_evidence","weeleng","private","main",true,true]
["delivery/eng-002g-11-r1-evidence","75bf658d47741c64d4c49ef7aa0b522415477791"]
["main","aaa6d4125abab82e13e2f82b1f6011ca9d3500b3"]
["c7b1bdc49706bad88152e45664187d4774bfc670","aaa6d4125abab82e13e2f82b1f6011ca9d3500b3"]
["README.md","c7d6cb8805af8b6ce7f4aa73b5e270236471a758"]
["eng-002g-11-r1-channel-probe.txt","86c0fe8c7ad42a9033a7a9f4fbff45e93a9b4eea"]
["eng-002g-11-r1-channel-probe.txt.sha256","61cc67fd1f861a74bb04ab6006beb2459fb43f2f"]
[][]53 eng-002g-11-r1-channel-probe.txt
4c574498c250fdac589c226c39a79330a7ea74b61802ed05d379c2fcfc27665a  eng-002g-11-r1-channel-probe.txt
eng-002g-11-r1-channel-probe.txt: OK
[true,"fcafe5c318fad4b8142e2f815ea7514a06072b2a"]
c45c5b85b83000665fc7ac4b6abab7d9d1fedc8c fcafe5c318fad4b8142e2f815ea7514a06072b2a
2a1792d9f8c9c2a625a4962c84d23c90b8242573 c45c5b85b83000665fc7ac4b6abab7d9d1fedc8c
83b5ca9001f5f4b0c30b175caf3e498953c56ebd 2a1792d9f8c9c2a625a4962c84d23c90b8242573
7a12eddf9fb20a86de2ebbff3a54f8a5763a4a9d 83b5ca9001f5f4b0c30b175caf3e498953c56ebd
3ce820332a586940ac16a3af65fea615eb74a703 7a12eddf9fb20a86de2ebbff3a54f8a5763a4a9d
e266735b10e51dc8fffad1dd5f50d2f68ce4179c 3ce820332a586940ac16a3af65fea615eb74a703
Everything up-to-date
25:## CP-FINAL
```

## R1-CP-02 构件和正式证据

B01 跳测打包产物为 sanitation-ingress-core-2026.10-SNAPSHOT.jar，15,728 字节，SHA-256 `44d0490d9ad025754014874e11a2179d9b5ee6391edd41e3d773ca6a61320fbf`。全部 13 个 classfile major 61。JAR 清单检查未发现测试类、嵌入 JAR 或 BOOT-INF。jdeps --multi-release 17 指向 java.base 和三个获批基础模块。

完整 Effective POM 2,401,417 字节，包含六个 Reactor 项目。依赖树中生产编译依赖为三个基础模块，Jackson 由 codec 传递。JUnit 在 test scope。Spring Boot configuration processor、Lombok、Lombok MapStruct binding 和 MapStruct processor 位于继承的构建期处理器路径。依赖和构件命令退出 0。

证据仓库交付 Commit `18c74d9934e32e58d80b35dc82283473eb4ced90`，Parent `75bf658d47741c64d4c49ef7aa0b522415477791`，Tree `fbfb947c32346c3d015468539aa5028a3c667e47`。压缩包 333,402 字节，SHA-256 `929db70f31754d6795be819ae192334e99ad8d20129cd353f1bf641be402b2d0`。包含 120 个原始记录文件及 manifest.json、SHA256SUMS。解压后 121 条内部 SHA-256 均匹配。通过凭据模式及 JAR 内容检查，未归档 Maven settings 文件本体。普通 Git 大小限制内，仅向已批准私有交付分支追加两个文件。远端读回逐字节相同。

- [正式压缩包](https://github.com/weeleng/car_weight_evidence/blob/18c74d9934e32e58d80b35dc82283473eb4ced90/eng-002g-11-r1-evidence.tar.gz)，Blob `7259ce261ae0fd42d99c16f0da3692d53514d9e4`
- [SHA-256 摘要](https://github.com/weeleng/car_weight_evidence/blob/18c74d9934e32e58d80b35dc82283473eb4ced90/eng-002g-11-r1-evidence.tar.gz.sha256)，Blob `be62f0ddbcd49702947f5b2a6500e08d4b8a1008`

证据仓库 main 和探针保持原值，Tag 和 Release 均为零。实际上传与 Codex 回读已完成，负责人下载及主控独立复算待确认。

## R1-CP-FINAL 回读

负责人下载校验及 ChatGPT 双来源独立复算已确认，详见 independent-review.md。Codex 本轮重新下载固定包，外层及 121 条内部摘要一致。证据仓库交付分支仍为 18c74d9934e32e58d80b35dc82283473eb4ced90，main 仍为 aaa6d4125abab82e13e2f82b1f6011ca9d3500b3，PRIVATE，无 Tag 或 Release。本轮仅只读回查。
