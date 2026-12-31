package cn.iocoder.yudao.module.sanitation.base.controller.admin.servicepoint.vo;

import cn.iocoder.yudao.module.sanitation.base.service.servicepoint.ServicePointService.ServicePointView;

public record ServicePointSearchRespVO(Long id, String pointCode, String pointName, Long projectId,
                                      String projectName, Long producerId, String producerName, Integer status) {

    public static ServicePointSearchRespVO from(ServicePointView view) {
        var row = view.point();
        return new ServicePointSearchRespVO(row.getId(), row.getPointCode(), row.getPointName(),
                row.getProjectId(), view.projectName(), row.getProducerId(), view.producerName(), row.getStatus());
    }

}
