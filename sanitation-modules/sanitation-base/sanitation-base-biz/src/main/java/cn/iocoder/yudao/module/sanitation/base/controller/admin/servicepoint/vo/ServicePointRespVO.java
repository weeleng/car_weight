package cn.iocoder.yudao.module.sanitation.base.controller.admin.servicepoint.vo;

import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.servicepoint.ServicePointDO;
import cn.iocoder.yudao.module.sanitation.base.service.servicepoint.ServicePointService.ServicePointView;

public record ServicePointRespVO(Long id, Long projectId, String projectName, Long producerId, String producerName,
                                 String pointCode, String pointName, String pointType, String address,
                                 Integer status, String remark) {
    public static ServicePointRespVO from(ServicePointDO row) {
        return new ServicePointRespVO(row.getId(), row.getProjectId(), null, row.getProducerId(), null,
                row.getPointCode(), row.getPointName(), row.getPointType(), row.getAddress(),
                row.getStatus(), row.getRemark());
    }

    public static ServicePointRespVO from(ServicePointView view) {
        ServicePointDO row = view.point();
        return new ServicePointRespVO(row.getId(), row.getProjectId(), view.projectName(), row.getProducerId(),
                view.producerName(), row.getPointCode(), row.getPointName(), row.getPointType(),
                row.getAddress(), row.getStatus(), row.getRemark());
    }
}
