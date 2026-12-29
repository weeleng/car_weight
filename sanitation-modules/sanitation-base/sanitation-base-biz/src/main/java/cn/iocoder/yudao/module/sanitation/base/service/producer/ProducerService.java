package cn.iocoder.yudao.module.sanitation.base.service.producer;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.producer.vo.ProducerPageReqVO;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.producer.vo.ProducerSaveReqVO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.producer.ProducerDO;

import java.util.List;

public interface ProducerService {
    record ProducerView(ProducerDO producer, String projectName) {
    }

    long create(ProducerSaveReqVO input);
    void update(ProducerSaveReqVO input);
    ProducerDO get(long id);
    PageResult<ProducerDO> page(ProducerPageReqVO filter);
    PageResult<ProducerView> pageView(ProducerPageReqVO filter);
    List<ProducerView> search(String keyword, Long projectId);
}
