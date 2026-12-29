package cn.iocoder.yudao.module.sanitation.base.controller.admin.project;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.service.project.ProjectService;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.project.vo.ProjectPageReqVO;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.project.vo.ProjectRespVO;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.project.vo.ProjectSaveReqVO;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.project.vo.ProjectSearchRespVO;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/sanitation/project")
public class ProjectController {
    private final ProjectService service;

    public ProjectController(ProjectService service) {
        this.service = service;
    }

    @PostMapping("/create")
    @PreAuthorize("@ss.hasPermission('sanitation:project:create')")
    public CommonResult<Long> create(@Valid @RequestBody ProjectSaveReqVO input) {
        return success(service.create(input));
    }

    @PutMapping("/update")
    @PreAuthorize("@ss.hasPermission('sanitation:project:update')")
    public CommonResult<Boolean> update(@Valid @RequestBody ProjectSaveReqVO input) {
        service.update(input);
        return success(true);
    }

    @GetMapping("/get")
    @PreAuthorize("@ss.hasPermission('sanitation:project:query')")
    public CommonResult<ProjectRespVO> get(@RequestParam long id) {
        return success(ProjectRespVO.from(service.get(id)));
    }

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('sanitation:project:query')")
    public CommonResult<PageResult<ProjectRespVO>> page(@Valid ProjectPageReqVO filter) {
        var page = service.page(filter);
        return success(new PageResult<>(page.getList().stream().map(ProjectRespVO::from).toList(), page.getTotal()));
    }

    @GetMapping("/search")
    @PreAuthorize("@ss.hasAnyPermissions('sanitation:project:query','sanitation:project:create','sanitation:project:update','sanitation:project-user:query','sanitation:project-user:grant','sanitation:producer:query','sanitation:producer:create','sanitation:producer:update','sanitation:service-point:query','sanitation:service-point:create','sanitation:service-point:update','sanitation:rfid:query','sanitation:rfid:bind','sanitation:vehicle:query','sanitation:vehicle:create','sanitation:vehicle:update','sanitation:vehicle:assign','sanitation:device:query','sanitation:device:create','sanitation:device:update','sanitation:device:install','sanitation:weighing:query')")
    public CommonResult<List<ProjectSearchRespVO>> search(@RequestParam("keyword") String keyword) {
        return success(service.search(keyword).stream().map(ProjectSearchRespVO::from).toList());
    }
}
