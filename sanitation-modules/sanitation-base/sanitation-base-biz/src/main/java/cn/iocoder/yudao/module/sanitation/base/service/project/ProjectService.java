package cn.iocoder.yudao.module.sanitation.base.service.project;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.project.vo.ProjectPageReqVO;
import cn.iocoder.yudao.module.sanitation.base.controller.admin.project.vo.ProjectSaveReqVO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.project.ProjectDO;

import java.util.List;

public interface ProjectService {
    long create(ProjectSaveReqVO input);
    void update(ProjectSaveReqVO input);
    ProjectDO get(long id);
    PageResult<ProjectDO> page(ProjectPageReqVO filter);
    List<ProjectDO> search(String keyword);
}
