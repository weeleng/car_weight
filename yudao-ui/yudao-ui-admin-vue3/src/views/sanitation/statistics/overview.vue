<template>
  <ContentWrap>
    <CollectionFilters @search="load" />
    <div v-loading="loading">
      <el-descriptions v-if="overview" title="收运运营概览" border :column="3">
        <el-descriptions-item v-for="[key, label] in indicators" :key="key" :label="label">
          {{ overview.summary[key] ?? '—' }}
        </el-descriptions-item>
        <el-descriptions-item label="查询时间">{{ shanghaiTime(overview.window.queriedAt) }}</el-descriptions-item>
      </el-descriptions>
      <el-alert v-if="Number(overview?.summary.conservationErrorCount) > 0" type="warning" :closable="false"
        :title="`存在无法满足重量守恒的记录，差额 ${overview?.summary.conservationDifferenceKg} kg`" />
      <Echart v-if="trend.length" :options="chart" :height="300" />
    </div>
  </ContentWrap>
  <ContentWrap v-if="overview">
    <el-table :data="overview.list">
      <el-table-column label="垃圾类别"><template #default="{ row }">{{ wasteNames[row.wasteType] ?? row.wasteType }}</template></el-table-column>
      <el-table-column label="称重记录数" prop="recordCount" />
      <el-table-column label="有效重量 (kg)"><template #default="{ row }">{{ row.effectiveKg ?? '—' }}</template></el-table-column>
    </el-table>
  </ContentWrap>
  <ContentWrap v-if="quality">
    <el-descriptions title="数据质量" border :column="3">
      <el-descriptions-item v-for="[key, label] in qualityIndicators" :key="key" :label="label">
        {{ quality.summary[key] }}
      </el-descriptions-item>
    </el-descriptions>
    <p>可信记录按作业时间统计。不可信记录按接收时间统计，仅列入质量。质量指标可能重叠。</p>
    <el-button link type="primary" @click="router.push('/sanitation-archives/weighing')">前往称重审核</el-button>
  </ContentWrap>
</template>

<script setup lang="ts">
import type { EChartsOption } from 'echarts'
import { CollectionStatisticsApi, type StatisticsQuery, type StatisticsResult, type StatisticsRow } from '@/api/sanitation/statistics'
import CollectionFilters from './CollectionFilters.vue'
import { shanghaiTime, wasteNames } from './labels'

defineOptions({ name: 'SanitationCollectionOverview' })
const router = useRouter()
const loading = ref(false)
const overview = ref<StatisticsResult>()
const quality = ref<StatisticsResult>()
const trend = ref<StatisticsRow[]>([])
let generation = 0
const indicators = [
  ['effectiveKg', '有效重量 (kg)'], ['recordCount', '称重记录数'], ['vehicleCount', '去重车辆数'],
  ['producerCount', '去重责任主体数'], ['detailCount', '称重明细数'], ['rfidDetailCount', '可信 RFID 明细数'],
  ['assignedKg', '已归属 (kg)'], ['unassignedKg', '可分配但未归属 (kg)'], ['unallocatableKg', '不可分摊 (kg)']
]
const qualityIndicators = [
  ['untrustedTimeCount', '作业时间或车辆历史不可信'], ['unknownWasteCount', '未知垃圾类别'],
  ['unresolvedCount', '未解决归属'], ['unallocatableCount', '不可分摊'], ['conservationErrorCount', '守恒异常'],
  ['pendingCount', '未审核'], ['confirmedCount', '确认'], ['correctedCount', '修正'], ['excludedCount', '排除'],
  ['needsEvidenceCount', '待补充依据']
]
const chart = computed<EChartsOption>(() => ({
  tooltip: {
    trigger: 'axis',
    valueFormatter: (_, index) => `${trend.value[index ?? 0]?.effectiveKg ?? '—'} kg`
  },
  xAxis: { type: 'category', data: trend.value.map((row) => row.period ?? '') },
  yAxis: { type: 'value', name: '有效重量 (kg)' },
  series: [{ name: '收运趋势', type: 'line', data: trend.value.map((row) => row.effectiveKg == null ? null : Number(row.effectiveKg)) }]
}))

async function load(query: StatisticsQuery) {
  const call = ++generation
  loading.value = true
  try {
    const [summary, qualityResult, trendResult] = await Promise.all([
      CollectionStatisticsApi.overview(query), CollectionStatisticsApi.quality(query), CollectionStatisticsApi.trend(query)
    ])
    if (call !== generation) return
    overview.value = summary
    quality.value = qualityResult
    trend.value = trendResult.list
  } finally {
    if (call === generation) loading.value = false
  }
}
</script>
