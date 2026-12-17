package cn.iocoder.yudao.module.sanitation.base.dal.mysql.servicepoint;

import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.servicepoint.ServicePointDO;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ServicePointMapper extends BaseMapperX<ServicePointDO> {
    @org.apache.ibatis.annotations.Select("""
            SELECT EXISTS(SELECT 1 FROM sanitation_rfid_binding WHERE tenant_id=#{tenant}
                AND project_id=#{project} AND service_point_id=#{id} AND valid_to IS NULL)
            """)
    boolean hasDependency(@org.apache.ibatis.annotations.Param("tenant") long tenant,
                          @org.apache.ibatis.annotations.Param("project") long project,
                          @org.apache.ibatis.annotations.Param("id") long id);
}
