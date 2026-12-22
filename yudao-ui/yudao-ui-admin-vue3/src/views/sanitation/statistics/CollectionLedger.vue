<template>
  <ContentWrap>
    <CollectionFilters :kind="kind" @search="search" />
    <el-radio-group v-model="view" class="mb-12px" @change="showPage">
      <el-radio-button value="summary">汇总</el-radio-button>
      <el-radio-button value="detail">称重明细</el-radio-button>
    </el-radio-group>
    <el-button v-hasPermi="['sanitation:statistics:export']" class="ml-12px"
      :disabled="!current" :loading="exporting" @click="exportLedger">导出当前{{ view === 'summary' ? '汇总' : '明细' }}</el-button>
    <el-table v-loading="loading" :data="rows">
      <el-table-column v-if="view === 'detail'" label="称重 ID" prop="weighingId" min-width="150" />
      <el-table-column v-if="kind === 'producer'" label="责任主体" min-width="160">
        <template #default="{ row }">
          {{ row.producerName ?? row.producerId }}<span v-if="flag(row.multipleProducerNames)">（多个历史名称）</span>
        </template>
      </el-table-column>
      <el-table-column v-if="kind === 'producer' && (view === 'detail' || current?.byServicePoint)" label="来源单元" min-width="160">
        <template #default="{ row }">
          {{ row.servicePointName ?? row.servicePointId ?? '—' }}<span v-if="flag(row.multipleServicePointNames)">（多个历史名称）</span>
        </template>
      </el-table-column>
      <el-table-column v-if="kind === 'vehicle' || view === 'detail'" label="车辆" min-width="120">
        <template #default="{ row }">
          {{ row.vehicleLabel ?? row.vehicleId }}<span v-if="flag(row.multipleVehicleLabels)">（多个历史名称）</span>
        </template>
      </el-table-column>
      <el-table-column v-if="kind === 'vehicle' || view === 'detail'" label="垃圾类别">
        <template #default="{ row }">{{ wasteNames[row.wasteType] ?? row.wasteType ?? '未知' }}</template>
      </el-table-column>
      <el-table-column v-if="view === 'summary'" label="称重记录数" prop="recordCount" />
      <el-table-column v-if="view === 'summary'" label="明细数" prop="detailCount" />
      <el-table-column v-if="view === 'summary'" label="可信 RFID 明细数" prop="rfidDetailCount" min-width="130" />
      <el-table-column v-if="view === 'detail'" label="作业时间" min-width="160">
        <template #default="{ row }">{{ shanghaiTime(row.occurredAt) }}</template>
      </el-table-column>
      <el-table-column v-if="view === 'detail'" label="最新审核" min-width="115">
        <template #default="{ row }">{{ reviewNames[row.reviewStatus] ?? '—' }}<span v-if="row.revision"> · {{ row.revision }}</span></template>
      </el-table-column>
      <el-table-column label="有效重量 (kg)" min-width="120">
        <template #default="{ row }">{{ row.effectiveKg ?? '—' }}</template>
      </el-table-column>
      <el-table-column v-if="view === 'detail'" label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="detail?.open(row.weighingId)">详情</el-button>
          <el-button v-hasPermi="['sanitation:weighing:original']" link type="primary" @click="original?.open(row.weighingId)">原件</el-button>
          <el-button link type="primary" @click="review?.open(row.weighingId)">审核</el-button>
        </template>
      </el-table-column>
    </el-table>
    <Pagination v-model:page="pageNo" v-model:limit="pageSize" :total="total" @pagination="load" />
    <div v-if="queriedAt" class="text-13px">查询时间 {{ shanghaiTime(queriedAt) }} · 按可信作业时间统计</div>
    <Echart v-if="kind === 'producer' && (current?.producerId || current?.servicePointId) && trend.length"
      :options="chart" :height="250" />
    <WeighingDetail ref="detail" /><WeighingOriginal ref="original" /><WeighingReviewDialog ref="review" @updated="load" />
  </ContentWrap>
</template>

<script setup lang="ts">
import type { EChartsOption } from 'echarts'
import { CollectionStatisticsApi, type Cell, type Ledger, type LedgerGrain, type StatisticsQuery, type StatisticsRow } from '@/api/sanitation/statistics'
import download from '@/utils/download'
import CollectionFilters from './CollectionFilters.vue'
import { reviewNames, shanghaiTime, wasteNames } from './labels'
import WeighingDetail from '../weighing/WeighingDetail.vue'
import WeighingOriginal from '../weighing/WeighingOriginal.vue'
import WeighingReviewDialog from '../weighing/WeighingReviewDialog.vue'

const props = defineProps<{ kind: Ledger }>()
const detail = ref<InstanceType<typeof WeighingDetail>>()
const original = ref<InstanceType<typeof WeighingOriginal>>()
const review = ref<InstanceType<typeof WeighingReviewDialog>>()
const current = ref<StatisticsQuery>()
const view = ref<LedgerGrain>('summary')
const exporting = ref(false)
const loading = ref(false)
const pageNo = ref(1)
const pageSize = ref(20)
const rows = ref<StatisticsRow[]>([])
const trend = ref<StatisticsRow[]>([])
const total = ref(0)
const queriedAt = ref('')
let generation = 0
const flag = (cell: Cell) => cell === true || cell === '1'
const chart = computed<EChartsOption>(() => ({
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'category', data: trend.value.map((row) => row.period ?? '') },
  yAxis: { type: 'value', name: '归属有效重量 (kg)' },
  series: [{ name: '企业归属趋势', type: 'line', data: trend.value.map((row) => row.effectiveKg == null ? null : Number(row.effectiveKg)) }]
}))

function search(query: StatisticsQuery) {
  current.value = query
  showPage()
}

function showPage() {
  pageNo.value = 1
  rows.value = []
  total.value = 0
  void load()
}

async function exportLedger() {
  if (!current.value || exporting.value) return
  const grain = view.value
  const query = { ...current.value }
  exporting.value = true
  try {
    const workbook = await CollectionStatisticsApi.exportLedger(props.kind, grain, query)
    const title = props.kind === 'producer' ? '企业收运台账' : '车辆收运台账'
    download.excel(workbook, title + (grain === 'summary' ? '汇总' : '明细') + '.xlsx')
  } finally {
    exporting.value = false
  }
}

async function load() {
  if (!current.value) return
  const query = { ...current.value, pageNo: pageNo.value, pageSize: pageSize.value }
  const call = ++generation
  loading.value = true
  try {
    const page = view.value === 'detail' ? CollectionStatisticsApi.detail : CollectionStatisticsApi.summary
    const [data, trendResult] = await Promise.all([
      page(props.kind, query),
      props.kind === 'producer' && (query.producerId || query.servicePointId)
        ? CollectionStatisticsApi.trend(query)
        : undefined
    ])
    if (call !== generation) return
    rows.value = data.list
    total.value = Number(data.total ?? 0)
    queriedAt.value = data.window.queriedAt
    trend.value = trendResult?.list ?? []
  } finally {
    if (call === generation) loading.value = false
  }
}
</script>
