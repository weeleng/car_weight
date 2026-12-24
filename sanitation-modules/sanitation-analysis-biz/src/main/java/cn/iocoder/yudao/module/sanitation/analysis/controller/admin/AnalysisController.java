package cn.iocoder.yudao.module.sanitation.analysis.controller.admin;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.sanitation.analysis.controller.admin.vo.AnalysisVO;
import cn.iocoder.yudao.module.sanitation.analysis.service.AnalysisService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/sanitation/analysis")
public class AnalysisController {
    static final String QUERY = "@ss.hasPermission('sanitation:analysis:query')";
    static final String EXPORT = QUERY + " && @ss.hasPermission('sanitation:analysis:export')";

    private final AnalysisService service;

    public AnalysisController(AnalysisService service) {
        this.service = service;
    }

    @GetMapping("/monthly")
    @PreAuthorize(QUERY)
    public CommonResult<AnalysisVO.MonthlyResp> monthly(@RequestParam String projectId,
                                                        @RequestParam String month,
                                                        @RequestParam List<String> sections) {
        return success(service.monthly(new AnalysisVO.Query(projectId, month, sections)));
    }

    @GetMapping("/export")
    @PreAuthorize(EXPORT)
    public void export(@RequestParam String projectId, @RequestParam String month,
                       @RequestParam List<String> sections, HttpServletResponse response) throws IOException {
        var result = service.export(new AnalysisVO.Query(projectId, month, sections));
        AnalysisExcel.write(response, result);
    }
}
