package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.delivery;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.sanitation.operation.dal.dataobject.delivery.DeliveryAttachmentDO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DeliveryAttachmentMapper extends BaseMapperX<DeliveryAttachmentDO> {
    @org.apache.ibatis.annotations.Select("""
            SELECT file_content FROM sanitation_delivery_attachment
            WHERE tenant_id=#{tenant} AND project_id=#{project} AND delivery_id=#{delivery} AND id=#{id} AND deleted=0
            """)
    @org.apache.ibatis.annotations.Results(@org.apache.ibatis.annotations.Result(column = "file_content",
            property = "fileContent", typeHandler = org.apache.ibatis.type.ByteArrayTypeHandler.class))
    DeliveryAttachmentDO content(@org.apache.ibatis.annotations.Param("tenant") long tenant,
                   @org.apache.ibatis.annotations.Param("project") long project,
                   @org.apache.ibatis.annotations.Param("delivery") long delivery,
                   @org.apache.ibatis.annotations.Param("id") long id);
}
