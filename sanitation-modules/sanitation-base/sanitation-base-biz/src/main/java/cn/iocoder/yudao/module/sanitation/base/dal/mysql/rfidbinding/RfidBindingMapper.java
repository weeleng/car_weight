package cn.iocoder.yudao.module.sanitation.base.dal.mysql.rfidbinding;

import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.rfidbinding.RfidBindingDO;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import org.apache.ibatis.annotations.Mapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;

@Mapper
public interface RfidBindingMapper extends BaseMapperX<RfidBindingDO> {
    default RfidBindingDO lockLatest(long tenant, String type, String namespace, byte[] value) {
        return selectOne(Wrappers.<RfidBindingDO>lambdaQuery().eq(RfidBindingDO::getTenantId, tenant)
                .eq(RfidBindingDO::getIdentificationType, type)
                .eq(RfidBindingDO::getIdentificationNamespace, namespace)
                .eq(RfidBindingDO::getIdentificationValue, value)
                .orderByDesc(RfidBindingDO::getVersion).last("LIMIT 1 FOR UPDATE"));
    }

}
