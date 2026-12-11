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
