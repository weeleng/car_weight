package cn.iocoder.yudao.module.sanitation.base.controller.admin.producer;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.service.producer.ProducerService;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.producer.vo.ProducerPageReqVO;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.producer.vo.ProducerRespVO;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.producer.vo.ProducerSaveReqVO;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.producer.vo.ProducerSearchRespVO;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/sanitation/producer")
public class ProducerController {
    private final ProducerService service;

    public ProducerController(ProducerService service) {
        this.service = service;
    }

    @PostMapping("/create")
    @PreAuthorize("@ss.hasPermission('sanitation:producer:create')")
    public CommonResult<Long> create(@Valid @RequestBody ProducerSaveReqVO input) {
        return success(service.create(input));
    }

    @PutMapping("/update")
    @PreAuthorize("@ss.hasPermission('sanitation:producer:update')")
    public CommonResult<Boolean> update(@Valid @RequestBody ProducerSaveReqVO input) {
        service.update(input);
        return success(true);
    }

    @GetMapping("/get")
    @PreAuthorize("@ss.hasPermission('sanitation:producer:query')")
    public CommonResult<ProducerRespVO> get(@RequestParam long id) {
        return success(ProducerRespVO.from(service.get(id)));
    }

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('sanitation:producer:query')")
    public CommonResult<PageResult<ProducerRespVO>> page(@Valid ProducerPageReqVO filter) {
        var page = service.pageView(filter);
        return success(new PageResult<>(page.getList().stream().map(ProducerRespVO::from).toList(), page.getTotal()));
    }

    @GetMapping("/search")
    @PreAuthorize("@ss.hasAnyPermissions('sanitation:producer:query','sanitation:producer:create','sanitation:producer:update','sanitation:service-point:query','sanitation:service-point:create','sanitation:service-point:update','sanitation:rfid:query','sanitation:rfid:bind','sanitation:weighing:query')")
    public CommonResult<List<ProducerSearchRespVO>> search(@RequestParam("keyword") String keyword,
                                                            @RequestParam(value = "projectId", required = false) Long projectId) {
        return success(service.search(keyword, projectId).stream().map(ProducerSearchRespVO::from).toList());
    }
}
