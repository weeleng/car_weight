package cn.iocoder.yudao.module.sanitation.base.service.producer;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.producer.vo.ProducerPageReqVO;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.producer.vo.ProducerSaveReqVO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.producer.ProducerDO;

public interface ProducerService {
    long create(ProducerSaveReqVO input);
    void update(ProducerSaveReqVO input);
    ProducerDO get(long id);
    PageResult<ProducerDO> page(ProducerPageReqVO filter);
}
