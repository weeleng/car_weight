package cn.iocoder.yudao.module.sanitation.base.controller.admin.projectuser;

import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.projectuser.vo.ProjectUserPageReqVO;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.projectuser.vo.ProjectUserRespVO;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.projectuser.vo.ProjectUserSaveReqVO;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.projectuser.vo.ProjectUserUserSearchRespVO;
import cn.iocoder.yudao.module.sanitation.base.service.projectuser.ProjectUserService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/sanitation/project-user")
public class ProjectUserController {
    private final ProjectUserService service;

    public ProjectUserController(ProjectUserService service) {
        this.service = service;
    }

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('sanitation:project-user:query')")
    public CommonResult<PageResult<ProjectUserRespVO>> page(@Valid ProjectUserPageReqVO filter) {
        var page = service.historyView(filter.getProjectId(), filter.getUserId(), filter);
        return success(new PageResult<>(page.getList().stream().map(ProjectUserRespVO::from).toList(), page.getTotal()));
    }

    @GetMapping("/user-search")
    @PreAuthorize("@ss.hasPermission('sanitation:project-user:grant')")
    public CommonResult<List<ProjectUserUserSearchRespVO>> searchUsers(@RequestParam("projectId") Long projectId,
                                                                       @RequestParam("keyword") String keyword) {
        return success(service.searchUsers(projectId, keyword).stream()
                .map(user -> new ProjectUserUserSearchRespVO(user.id(), user.username(), user.nickname()))
                .toList());
    }

    @PostMapping("/grant")
    @PreAuthorize("@ss.hasPermission('sanitation:project-user:grant')")
    public CommonResult<Boolean> grant(@Valid @RequestBody ProjectUserSaveReqVO input) {
        if (input.accessRole() == null) throw exception(GlobalErrorCodeConstants.BAD_REQUEST);
        service.changeMembership(input.projectId(), input.userId(), input.expectedVersion(), input.accessRole());
        return success(true);
    }

    @PostMapping("/revoke")
    @PreAuthorize("@ss.hasPermission('sanitation:project-user:revoke')")
    public CommonResult<Boolean> revoke(@Valid @RequestBody ProjectUserSaveReqVO input) {
        service.changeMembership(input.projectId(), input.userId(), input.expectedVersion(), null);
        return success(true);
    }
}
