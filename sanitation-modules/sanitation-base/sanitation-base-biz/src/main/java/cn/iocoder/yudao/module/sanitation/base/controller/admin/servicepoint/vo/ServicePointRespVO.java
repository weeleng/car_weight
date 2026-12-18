package cn.iocoder.yudao.module.sanitation.base.controller.admin.servicepoint.vo;

import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.servicepoint.ServicePointDO;

public record ServicePointRespVO(Long id, Long projectId, Long producerId, String pointCode, String pointName, String pointType, String address, Integer status, String remark) {
    public static ServicePointRespVO from(ServicePointDO row) {
        return new ServicePointRespVO(row.getId(), row.getProjectId(), row.getProducerId(), row.getPointCode(), row.getPointName(), row.getPointType(), row.getAddress(), row.getStatus(), row.getRemark());
    }
}
