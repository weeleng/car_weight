package cn.iocoder.yudao.module.sanitation.base.service;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.module.sanitation.base.api.ProjectAccessApi;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.producer.ProducerDO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.project.ProjectDO;
import cn.iocoder.yudao.module.sanitation.base.dal.dataobject.servicepoint.ServicePointDO;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.producer.ProducerMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.project.ProjectMapper;
import cn.iocoder.yudao.module.sanitation.base.dal.mysql.servicepoint.ServicePointMapper;
import cn.iocoder.yudao.module.sanitation.base.service.producer.ProducerServiceImpl;
import cn.iocoder.yudao.module.sanitation.base.service.servicepoint.ServicePointServiceImpl;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ArchiveLookupServiceTest {

    @Mock
    private ProjectAccessApi access;
    @Mock
    private ProjectMapper projects;
    @Mock
    private ProducerMapper producers;
    @Mock
    private ServicePointMapper points;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, ProducerDO.class);
        TableInfoHelper.initTableInfo(assistant, ProjectDO.class);
        TableInfoHelper.initTableInfo(assistant, ServicePointDO.class);
    }

    @Test
    void producerSearchMapsProjectNameWithinAuthorizedProject() {
        when(access.currentScope()).thenReturn(Optional.of(new ProjectAccessApi.Scope(7L, Set.of(11L))));
        ProducerDO producer = new ProducerDO();
        producer.setId(31L);
        producer.setProjectId(11L);
        producer.setProducerCode("PR-31");
        producer.setProducerName("绿洁产废单位");
        producer.setStatus(0);
        when(producers.selectList(any())).thenReturn(List.of(producer));
        ProjectDO project = new ProjectDO();
        project.setId(11L);
        project.setProjectName("绿洁项目");
        when(projects.selectList(any())).thenReturn(List.of(project));

        var result = new ProducerServiceImpl(producers, access, projects).search("绿洁", 11L);

        assertEquals(1, result.size());
        assertEquals("绿洁项目", result.get(0).projectName());
        verify(access).requireProject(11L);
    }

    @Test
    void producerSearchRejectsOneCharacterBeforeQuerying() {
        ProducerServiceImpl service = new ProducerServiceImpl(producers, access, projects);
        ServiceException exception = assertThrows(ServiceException.class,
                () -> service.search("绿", null));
        assertEquals(GlobalErrorCodeConstants.BAD_REQUEST.getCode(), exception.getCode());
        verify(producers, never()).selectList(any());
    }

    @Test
    void servicePointSearchMapsProjectAndProducerNames() {
        when(access.currentScope()).thenReturn(Optional.of(new ProjectAccessApi.Scope(7L, Set.of(11L))));
        ServicePointDO point = new ServicePointDO();
        point.setId(41L);
        point.setProjectId(11L);
        point.setProducerId(31L);
        point.setPointCode("SP-41");
        point.setPointName("绿洁收集点");
        point.setStatus(0);
        when(points.selectList(any())).thenReturn(List.of(point));
        ProjectDO project = new ProjectDO();
        project.setId(11L);
        project.setProjectName("绿洁项目");
        when(projects.selectList(any())).thenReturn(List.of(project));
        ProducerDO producer = new ProducerDO();
        producer.setId(31L);
        producer.setProducerName("绿洁产废单位");
        when(producers.selectList(any())).thenReturn(List.of(producer));

        var result = new ServicePointServiceImpl(points, access, projects, producers)
                .search("收集", 11L, 31L);

        assertEquals(1, result.size());
        assertEquals("绿洁项目", result.get(0).projectName());
        assertEquals("绿洁产废单位", result.get(0).producerName());
    }
}
