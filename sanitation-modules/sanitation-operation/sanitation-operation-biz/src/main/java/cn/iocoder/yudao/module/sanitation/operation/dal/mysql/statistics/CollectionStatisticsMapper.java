package cn.iocoder.yudao.module.sanitation.operation.dal.mysql.statistics;

import cn.iocoder.yudao.module.sanitation.operation.service.statistics.StatisticsQuery.Filter;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.SelectProvider;

import java.util.List;
import java.util.Map;

@Mapper
public interface CollectionStatisticsMapper {
    enum View {
        OVERVIEW, WASTE, QUALITY, TREND, PRODUCER_TREND, PRODUCERS, PRODUCER_DETAILS, VEHICLES, VEHICLE_DETAILS
    }

    @SelectProvider(type = StatisticsSql.class, method = "select")
    List<Map<String, Object>> select(@Param("f") Filter filter, @Param("view") View view,
                                     @Param("count") boolean count);
}
