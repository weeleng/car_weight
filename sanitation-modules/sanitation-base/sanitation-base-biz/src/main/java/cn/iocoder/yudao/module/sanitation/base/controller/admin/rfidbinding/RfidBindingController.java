package cn.iocoder.yudao.module.sanitation.base.controller.admin.rfidbinding;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.api.RfidAttributionApi.Identification;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.rfidbinding.vo.*;
import cn.iocoder.yudao.module.sanitation.base.service.rfidbinding.RfidBindingService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HexFormat;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/sanitation/rfid")
public class RfidBindingController {
    private static final ErrorCode INVALID_UID = new ErrorCode(400, "请输入 E0 开头的 16 位大写十六进制 ISO15693 UID");
    private final RfidBindingService service;

    public RfidBindingController(RfidBindingService service) {
        this.service = service;
    }

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('sanitation:rfid:query')")
    public CommonResult<PageResult<RfidBindingRespVO>> current(@Valid RfidBindingPageReqVO req) {
        return page(req, true);
    }

    @GetMapping("/history-page")
    @PreAuthorize("@ss.hasPermission('sanitation:rfid:query')")
    public CommonResult<PageResult<RfidBindingRespVO>> history(@Valid RfidBindingPageReqVO req) {
        return page(req, false);
    }

    @PostMapping("/bind")
    @PreAuthorize("@ss.hasPermission('sanitation:rfid:bind')")
    public CommonResult<Long> bind(@Valid @RequestBody RfidBindingSaveReqVO req) {
        return success(service.bind(req, key(req.identificationType(), req.identificationNamespace(), req.identificationValue())));
    }

    @PostMapping("/unbind")
    @PreAuthorize("@ss.hasPermission('sanitation:rfid:unbind')")
    public CommonResult<Boolean> unbind(@Valid @RequestBody RfidBindingSaveReqVO req) {
        service.unbind(req, key(req.identificationType(), req.identificationNamespace(), req.identificationValue()));
        return success(true);
    }

    private CommonResult<PageResult<RfidBindingRespVO>> page(RfidBindingPageReqVO req, boolean current) {
        boolean none = req.getIdentificationType() == null && req.getIdentificationNamespace() == null
                && req.getIdentificationValue() == null;
        var rows = service.pageView(req, none ? null : key(req.getIdentificationType(), req.getIdentificationNamespace(),
                req.getIdentificationValue()), current);
        return success(new PageResult<>(rows.getList().stream().map(RfidBindingRespVO::from).toList(), rows.getTotal()));
    }

    static Identification key(String type, String namespace, String uid) {
        if (!"ISO15693_UID".equals(type) || !"GLOBAL".equals(namespace) || uid == null
                || !uid.matches("E0[0-9A-F]{14}")) {
            throw exception(INVALID_UID);
        }
        return new Identification(type, namespace, HexFormat.of().parseHex(uid));
    }
}
