package cn.iocoder.yudao.module.sanitation.base.dal.mysql.producer;

import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.producer.ProducerDO;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ProducerMapper extends BaseMapperX<ProducerDO> {
    @org.apache.ibatis.annotations.Select("""
            SELECT EXISTS(SELECT 1 FROM sanitation_rfid_binding WHERE tenant_id=#{tenant}
                AND project_id=#{project} AND producer_id=#{id} AND valid_to IS NULL)

            OR EXISTS(SELECT 1 FROM sanitation_service_point WHERE tenant_id=#{tenant}
                AND project_id=#{project} AND producer_id=#{id} AND status=0 AND deleted=0)
            """)
    boolean hasDependency(@org.apache.ibatis.annotations.Param("tenant") long tenant,
                          @org.apache.ibatis.annotations.Param("project") long project,
                          @org.apache.ibatis.annotations.Param("id") long id);
}
