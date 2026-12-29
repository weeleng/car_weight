package cn.iocoder.yudao.module.sanitation.base.service.rfidbinding;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.api.RfidAttributionApi.Identification;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.rfidbinding.vo.RfidBindingPageReqVO;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.rfidbinding.vo.RfidBindingSaveReqVO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.rfidbinding.RfidBindingDO;

public interface RfidBindingService {
    record BindingView(RfidBindingDO binding, String projectName, String producerName, String servicePointName) {
    }

    long bind(RfidBindingSaveReqVO request, Identification identification);
    void unbind(RfidBindingSaveReqVO request, Identification identification);
    PageResult<RfidBindingDO> page(RfidBindingPageReqVO request, Identification identification, boolean current);
    PageResult<BindingView> pageView(RfidBindingPageReqVO request, Identification identification, boolean current);
}
