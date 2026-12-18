package cn.iocoder.yudao.module.sanitation.device.service.device;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.device.controller.admin.device.vo.*;

public interface DeviceService {
    long create(DeviceSaveReqVO input);
    void update(DeviceSaveReqVO input);
    long install(DeviceSaveReqVO input);
    void uninstall(DeviceSaveReqVO input);
    PageResult<DeviceRespVO> page(DevicePageReqVO input, boolean history);
}
