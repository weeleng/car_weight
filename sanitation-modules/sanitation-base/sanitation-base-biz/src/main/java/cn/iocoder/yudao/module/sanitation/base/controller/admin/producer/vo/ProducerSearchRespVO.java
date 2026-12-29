package cn.iocoder.yudao.module.sanitation.base.controller.admin.producer.vo;

import cn.iocoder.yudao.module.sanitation.base.service.producer.ProducerService.ProducerView;

public record ProducerSearchRespVO(Long id, String producerCode, String producerName, Long projectId,
                                  String projectName, Integer status) {

    public static ProducerSearchRespVO from(ProducerView view) {
        var row = view.producer();
        return new ProducerSearchRespVO(row.getId(), row.getProducerCode(), row.getProducerName(),
                row.getProjectId(), view.projectName(), row.getStatus());
    }

}
