package cn.iocoder.yudao.module.sanitation.base.service.servicepoint;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.servicepoint.vo.ServicePointPageReqVO;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.servicepoint.vo.ServicePointSaveReqVO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.servicepoint.ServicePointDO;

import java.util.List;

public interface ServicePointService {
    record ServicePointView(ServicePointDO point, String projectName, String producerName) {
    }

    long create(ServicePointSaveReqVO input);
    void update(ServicePointSaveReqVO input);
    ServicePointDO get(long id);
    PageResult<ServicePointDO> page(ServicePointPageReqVO filter);
    PageResult<ServicePointView> pageView(ServicePointPageReqVO filter);
    List<ServicePointView> search(String keyword, Long projectId, Long producerId);
}
