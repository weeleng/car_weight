package cn.iocoder.yudao.module.sanitation.operation.controller.admin.statistics;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.statistics.CollectionStatisticsMapper.View;
import cn.iocoder.yudao.module.sanitation.operation.service.statistics.CollectionStatisticsService;
import cn.iocoder.yudao.module.sanitation.operation.service.statistics.CollectionStatisticsService.Result;
import cn.iocoder.yudao.module.sanitation.operation.service.statistics.StatisticsQuery;
import cn.iocoder.yudao.module.sanitation.operation.service.statistics.StatisticsQuery.Grain;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/sanitation/statistics")
@PreAuthorize(CollectionStatisticsController.QUERY)
public class CollectionStatisticsController {
    static final String QUERY = "@ss.hasPermission('sanitation:weighing:query')"
            + " && @ss.hasPermission('sanitation:weighing-review:query')"
            + " && @ss.hasPermission('sanitation:statistics:query')";
    private static final String EXPORT = QUERY + " && @ss.hasPermission('sanitation:statistics:export')";

    private final CollectionStatisticsService service;

    public CollectionStatisticsController(CollectionStatisticsService service) {
        this.service = service;
    }

    @GetMapping("/overview")
    public CommonResult<Result> overview(@ModelAttribute StatisticsQuery query) {
        return success(service.overview(query));
    }

    @GetMapping("/quality")
    public CommonResult<Result> quality(@ModelAttribute StatisticsQuery query) {
        return success(service.quality(query));
    }

    @GetMapping("/trend")
    public CommonResult<Result> trend(@ModelAttribute StatisticsQuery query) {
        return success(service.trend(query));
    }

    @GetMapping("/producer/page")
    public CommonResult<Result> producers(@ModelAttribute StatisticsQuery query) {
        return success(service.page(query, View.PRODUCERS));
    }

    @GetMapping("/producer/detail-page")
    public CommonResult<Result> producerDetails(@ModelAttribute StatisticsQuery query) {
        return success(service.page(query, View.PRODUCER_DETAILS));
    }

    @GetMapping("/vehicle/page")
    public CommonResult<Result> vehicles(@ModelAttribute StatisticsQuery query) {
        return success(service.page(query, View.VEHICLES));
    }

    @GetMapping("/vehicle/detail-page")
    public CommonResult<Result> vehicleDetails(@ModelAttribute StatisticsQuery query) {
        return success(service.page(query, View.VEHICLE_DETAILS));
    }

    @PreAuthorize(EXPORT)
    @GetMapping("/producer/export")
    public void exportProducers(@ModelAttribute StatisticsQuery query, @RequestParam Grain grain,
                                HttpServletResponse response) throws IOException {
        var view = grain == Grain.summary ? View.PRODUCERS : View.PRODUCER_DETAILS;
        CollectionStatisticsExcel.write(response, query, view, service.export(query, view));
    }

    @PreAuthorize(EXPORT)
    @GetMapping("/vehicle/export")
    public void exportVehicles(@ModelAttribute StatisticsQuery query, @RequestParam Grain grain,
                               HttpServletResponse response) throws IOException {
        var view = grain == Grain.summary ? View.VEHICLES : View.VEHICLE_DETAILS;
        CollectionStatisticsExcel.write(response, query, view, service.export(query, view));
    }
}
