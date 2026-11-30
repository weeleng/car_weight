# 候选向量 v1

**CANDIDATE / NOT APPROVED / NOT H GOLDEN**

[bootstrap-v1.json](bootstrap-v1.json) 保存 G-01 的 V01、V02 和 V03 双边界反例。字段期望依次为 major、minor、type、flags、total、transport、board、epoch、seq、time、payload length、key version 和 CRC。V02/V03 的原始输入展示故障注入后的候选头和载荷。引导帧的认证输入为空。

`scripts/vectors.py` 使用 Python 标准库独立生成及验证上述文件。认证示例在运行时覆盖五档帧长、四档非零 u64 及错误长度、CRC、认证方向和 tag。两种实现都应复现独立 oracle 指定的字段、接受和拒绝结果。静态数据中只有公开合成输入。
