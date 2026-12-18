package cn.iocoder.yudao.module.sanitation.base.controller.admin.producer.vo;

import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.producer.ProducerDO;

public record ProducerRespVO(Long id, Long projectId, String producerCode, String producerName, String producerType, String creditCode, String contactName, String contactPhone, String address, Integer status, String remark) {
    public static ProducerRespVO from(ProducerDO row) {
        return new ProducerRespVO(row.getId(), row.getProjectId(), row.getProducerCode(), row.getProducerName(), row.getProducerType(), row.getCreditCode(), row.getContactName(), row.getContactPhone(), row.getAddress(), row.getStatus(), row.getRemark());
    }
}
