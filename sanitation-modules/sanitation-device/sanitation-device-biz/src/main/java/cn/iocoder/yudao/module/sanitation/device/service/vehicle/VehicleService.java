package cn.iocoder.yudao.module.sanitation.device.service.vehicle;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.device.controller.admin.vehicle.vo.*;

public interface VehicleService {
    long create(VehicleSaveReqVO req);
    void update(VehicleSaveReqVO req);
    void assign(VehicleSaveReqVO req);
    PageResult<VehicleRespVO> page(VehiclePageReqVO req, boolean history);
}
