package cn.iocoder.yudao.module.sanitation.operation.controller.admin.statistics;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.sanitation.operation.dal.mysql.statistics.CollectionStatisticsMapper.View;
import cn.iocoder.yudao.module.sanitation.operation.service.statistics.CollectionStatisticsService;
import cn.iocoder.yudao.module.sanitation.operation.service.statistics.CollectionStatisticsService.Result;
import cn.iocoder.yudao.module.sanitation.operation.service.statistics.StatisticsQuery;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/sanitation/statistics")
@PreAuthorize("@ss.hasPermission('sanitation:weighing:query')"
        + " && @ss.hasPermission('sanitation:weighing-review:query')"
        + " && @ss.hasPermission('sanitation:statistics:query')")
public class CollectionStatisticsController {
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
}
