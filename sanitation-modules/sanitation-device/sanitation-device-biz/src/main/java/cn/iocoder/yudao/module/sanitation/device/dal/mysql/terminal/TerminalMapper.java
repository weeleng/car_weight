package cn.iocoder.yudao.module.sanitation.device.dal.mysql.terminal;

import cn.iocoder.yudao.module.sanitation.device.dal.dataobject.terminal.TerminalDO;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TerminalMapper extends BaseMapperX<TerminalDO> {
    default TerminalDO findByDigest(byte[] digest) {
        return selectOne(Wrappers.<TerminalDO>lambdaQuery()
                .select(TerminalDO::getId, TerminalDO::getTerminalUid, TerminalDO::getTenantId,
                        TerminalDO::getCredentialVersion, TerminalDO::getExpiresAt, TerminalDO::getEnabled)
                .eq(TerminalDO::getTokenSha256, digest));
    }

    default TerminalDO lockById(long terminalId) {
        return selectOne(Wrappers.<TerminalDO>lambdaQuery()
                .select(TerminalDO::getId, TerminalDO::getTerminalUid, TerminalDO::getTenantId,
                        TerminalDO::getCredentialVersion, TerminalDO::getExpiresAt, TerminalDO::getEnabled)
                .eq(TerminalDO::getId, terminalId).last("FOR UPDATE"));
    }
}
