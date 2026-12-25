package cn.iocoder.yudao.module.sanitation.event.dal.mysql.exceptioncase;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.event.dal.dataobject.exceptioncase.OperationExceptionLogDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface OperationExceptionLogMapper extends BaseMapperX<OperationExceptionLogDO> {

    @Select("SELECT * FROM sanitation_operation_exception_log WHERE tenant_id=#{tenant} "
            + "AND project_id=#{project} AND request_id=#{requestId} AND deleted=0 FOR UPDATE")
    OperationExceptionLogDO selectByRequestIdForUpdate(@Param("tenant") long tenant,
                                                       @Param("project") long project,
                                                       @Param("requestId") String requestId);

    @Select("SELECT * FROM sanitation_operation_exception_log WHERE tenant_id=#{tenant} "
            + "AND project_id=#{project} AND exception_id=#{exceptionId} AND deleted=0 "
            + "ORDER BY id DESC LIMIT #{limit} OFFSET #{offset}")
    List<OperationExceptionLogDO> page(@Param("tenant") long tenant, @Param("project") long project,
                                       @Param("exceptionId") long exceptionId,
                                       @Param("limit") int limit, @Param("offset") long offset);

    @Select("SELECT COUNT(*) FROM sanitation_operation_exception_log WHERE tenant_id=#{tenant} "
            + "AND project_id=#{project} AND exception_id=#{exceptionId} AND deleted=0")
    long count(@Param("tenant") long tenant, @Param("project") long project,
               @Param("exceptionId") long exceptionId);
}
