package cn.iocoder.yudao.module.sanitation.base.dal.mysql.facility;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.facility.DisposalFacilityDO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DisposalFacilityMapper extends BaseMapperX<DisposalFacilityDO> {

    default DisposalFacilityDO lock(long project, long id) {
        return selectOne(Wrappers.<DisposalFacilityDO>lambdaQuery().eq(DisposalFacilityDO::getProjectId, project)
                .eq(DisposalFacilityDO::getId, id).last("FOR UPDATE"));
    }
}
