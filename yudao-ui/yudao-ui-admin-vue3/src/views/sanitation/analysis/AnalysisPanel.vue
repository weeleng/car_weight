<template>
  <ContentWrap :title="sectionLabels[section]">
    <template v-if="section === 'WEIGHING' && weighing">
      <el-alert
        type="info"
        :closable="false"
        title="可信作业时间口径：occurred_at 在 [月度起点, 截止) 内；质量指标中不可信时间按接收时间统计，与发生口径并列且不可相加。"
      />
      <el-descriptions class="mt-12px" title="称重计量概览" border :column="3">
        <el-descriptions-item label="称重记录数">{{ weighing.overview.recordCount }}</el-descriptions-item>
        <el-descriptions-item label="有效审核数">{{ weighing.overview.effectiveCount }}</el-descriptions-item>
        <el-descriptions-item label="有效重量 (kg)">
          {{ weighing.overview.effectiveKg ?? '—（全部未知）' }}
        </el-descriptions-item>
        <el-descriptions-item label="已归属重量 (kg)">{{ weighing.overview.assignedKg }}</el-descriptions-item>
        <el-descriptions-item label="可分配但未归属 (kg)">{{ weighing.overview.unassignedKg }}</el-descriptions-item>
        <el-descriptions-item label="不可分摊重量 (kg)">{{ weighing.overview.unallocatableKg }}</el-descriptions-item>
        <el-descriptions-item label="重量已知记录数">{{ weighing.overview.effectiveWeightKnownCount }}</el-descriptions-item>
        <el-descriptions-item label="重量未知记录数">{{ weighing.overview.effectiveWeightUnknownCount }}</el-descriptions-item>
        <el-descriptions-item label="守恒异常数">{{ weighing.overview.conservationErrorCount }}</el-descriptions-item>
        <el-descriptions-item label="守恒差额 (kg)">{{ weighing.overview.conservationDifferenceKg }}</el-descriptions-item>
      </el-descriptions>
      <p class="text-13px text-gray-600">
        有效重量为已知审核重量合计；非空记录全部未知时为 null（显示“全部未知”），无记录或真实零值为 0.000。
        已知/未知记录数说明覆盖范围；父子称重按既有统计口径归集，不重复汇总单桶与主表。
      </p>
      <el-row :gutter="12" class="mt-12px">
        <el-col :xs="24" :lg="14">
          <Echart v-if="weighing.trend.length" :options="weighingTrendChart" :height="300" />
          <el-empty v-else description="当前发生窗口无日趋势记录" :image-size="80" />
        </el-col>
        <el-col :xs="24" :lg="10">
          <Echart v-if="weighing.waste.length" :options="weighingWasteChart" :height="300" />
          <el-empty v-else description="当前发生窗口无垃圾类别记录" :image-size="80" />
        </el-col>
      </el-row>
      <el-table class="mt-12px" :data="weighing.trend" max-height="320" border>
        <el-table-column prop="period" label="日期" />
        <el-table-column prop="recordCount" label="称重记录数" />
        <el-table-column label="有效重量 (kg)">
          <template #default="{ row }">{{ row.effectiveKg ?? '全部未知' }}</template>
        </el-table-column>
      </el-table>
      <el-table class="mt-12px" :data="weighing.waste" border>
        <el-table-column label="垃圾类别">
          <template #default="{ row }">{{ wasteLabels[row.wasteType] ?? row.wasteType }}</template>
        </el-table-column>
        <el-table-column prop="recordCount" label="称重记录数" />
        <el-table-column label="有效重量 (kg)">
          <template #default="{ row }">{{ row.effectiveKg ?? '全部未知' }}</template>
        </el-table-column>
      </el-table>
      <el-descriptions class="mt-16px" title="数据质量（与发生口径并列，不可相加）" border :column="4">
        <el-descriptions-item label="时间不可信">{{ weighing.quality.untrustedTimeCount }}</el-descriptions-item>
        <el-descriptions-item label="未知垃圾类别">{{ weighing.quality.unknownWasteCount }}</el-descriptions-item>
        <el-descriptions-item label="未审核">{{ weighing.quality.pendingCount }}</el-descriptions-item>
        <el-descriptions-item label="已确认">{{ weighing.quality.confirmedCount }}</el-descriptions-item>
        <el-descriptions-item label="已修正">{{ weighing.quality.correctedCount }}</el-descriptions-item>
        <el-descriptions-item label="已排除">{{ weighing.quality.excludedCount }}</el-descriptions-item>
        <el-descriptions-item label="待补依据">{{ weighing.quality.needsEvidenceCount }}</el-descriptions-item>
        <el-descriptions-item label="不可分摊">{{ weighing.quality.unallocatableCount }}</el-descriptions-item>
      </el-descriptions>
    </template>

    <template v-if="section === 'TASK' && task">
      <el-alert
        type="info"
        :closable="false"
        title="任务状态按 work_date 全月统计（含当前月已存在的未来计划）；点位仅统计未删除、active=1 且父任务未取消的任务对象结果。"
      />
      <el-descriptions class="mt-12px" title="收运任务状态" border :column="3">
        <el-descriptions-item label="待执行">{{ task.overview.waitingCount }}</el-descriptions-item>
        <el-descriptions-item label="执行中">{{ task.overview.runningCount }}</el-descriptions-item>
        <el-descriptions-item label="已完成">{{ task.overview.completedCount }}</el-descriptions-item>
        <el-descriptions-item label="已取消">{{ task.overview.cancelledCount }}</el-descriptions-item>
        <el-descriptions-item label="任务总数">{{ task.overview.totalCount }}</el-descriptions-item>
        <el-descriptions-item label="完成率">{{ percentText(task.overview.completionRate) }}</el-descriptions-item>
      </el-descriptions>
      <p class="text-13px text-gray-600">完成率 = 完成 / 非取消任务；分母为 0 时显示“—”。</p>
      <el-descriptions class="mt-12px" title="任务对象结果" border :column="4">
        <el-descriptions-item label="待收运">{{ task.points.pendingCount }}</el-descriptions-item>
        <el-descriptions-item label="已收运">{{ task.points.collectedCount }}</el-descriptions-item>
        <el-descriptions-item label="无垃圾">{{ task.points.noWasteCount }}</el-descriptions-item>
        <el-descriptions-item label="未营业/关闭">{{ task.points.closedCount }}</el-descriptions-item>
        <el-descriptions-item label="未完成">{{ task.points.incompleteCount }}</el-descriptions-item>
        <el-descriptions-item label="有效对象次数">{{ task.points.eligibleCount }}</el-descriptions-item>
        <el-descriptions-item label="结果率">{{ percentText(task.points.resultRate) }}</el-descriptions-item>
      </el-descriptions>
      <p class="text-13px text-gray-600">
        结果率 =（已收运 + 无垃圾）/ 有效对象次数。点位是任务对象次数，不宣称独立来源对象数，也不以称重推断已收运。
      </p>
      <el-row :gutter="12" class="mt-12px">
        <el-col :xs="24" :lg="12"><Echart :options="taskStatusChart" :height="260" /></el-col>
        <el-col :xs="24" :lg="12"><Echart :options="taskPointChart" :height="260" /></el-col>
      </el-row>
    </template>

    <template v-if="section === 'DELIVERY' && delivery">
      <el-alert
        type="info"
        :closable="false"
        title="批次按 work_date 全月统计；已接受交付事实按当前接受修订的 business_time 在 [月度起点, 截止) 内统计，两种 cohort 分开展示。"
      />
      <el-descriptions class="mt-12px" title="运输批次（work_date 全月）" border :column="3">
        <el-descriptions-item label="草稿">{{ delivery.batches.draftCount }}</el-descriptions-item>
        <el-descriptions-item label="运输中">{{ delivery.batches.transitCount }}</el-descriptions-item>
        <el-descriptions-item label="已交付">{{ delivery.batches.deliveredCount }}</el-descriptions-item>
        <el-descriptions-item label="已取消">{{ delivery.batches.cancelledCount }}</el-descriptions-item>
        <el-descriptions-item label="批次总数">{{ delivery.batches.totalCount }}</el-descriptions-item>
      </el-descriptions>
      <el-descriptions class="mt-12px" title="已接受交付事实（当前接受修订）" border :column="3">
        <el-descriptions-item label="接受交付数">{{ delivery.accepted.acceptedCount }}</el-descriptions-item>
        <el-descriptions-item label="地磅已知数">{{ delivery.accepted.receivedNetKnownCount }}</el-descriptions-item>
        <el-descriptions-item label="地磅未知数">{{ delivery.accepted.receivedNetUnknownCount }}</el-descriptions-item>
        <el-descriptions-item label="地磅已知合计 (kg)">
          {{ delivery.accepted.receivedNetKnownKg ?? '—（全部未知）' }}
        </el-descriptions-item>
        <el-descriptions-item label="已对账数">{{ delivery.accepted.reconciledCount }}</el-descriptions-item>
        <el-descriptions-item label="待对账数">{{ delivery.accepted.pendingReconciliationCount }}</el-descriptions-item>
        <el-descriptions-item label="不可计算数">{{ delivery.accepted.uncomputableCount }}</el-descriptions-item>
        <el-descriptions-item label="已对账有效重量 (kg)">
          {{ delivery.accepted.reconciledEffectiveKg ?? '—' }}
        </el-descriptions-item>
        <el-descriptions-item label="已对账接收重量 (kg)">
          {{ delivery.accepted.reconciledReceivedKg ?? '—' }}
        </el-descriptions-item>
        <el-descriptions-item label="已对账差异 (kg，源符号)">
          {{ delivery.accepted.reconciledDifferenceKg ?? '—' }}
        </el-descriptions-item>
      </el-descriptions>
      <p class="text-13px text-gray-600">
        地磅合计为空值表示有接受交付但全部地磅重量未知，无接受交付时为 0.000。仅经过对账且字段完整的当前接受修订进入已对账重量与差异；
        差异保留 G18 源字段符号，不可用当前称重覆盖历史对账快照。
      </p>
      <el-row :gutter="12" class="mt-12px">
        <el-col :xs="24" :lg="12"><Echart :options="deliveryBatchChart" :height="260" /></el-col>
        <el-col :xs="24" :lg="12"><Echart :options="deliveryReconcileChart" :height="260" /></el-col>
      </el-row>
      <el-descriptions class="mt-12px" title="设施分组" border :column="3">
        <el-descriptions-item label="设施分组数">{{ delivery.facilityGroupCount }}</el-descriptions-item>
        <el-descriptions-item label="去重设施 ID 数">{{ delivery.distinctFacilityIdCount }}</el-descriptions-item>
        <el-descriptions-item label="分组说明">{{ delivery.facilityGroupNote }}</el-descriptions-item>
      </el-descriptions>
      <el-table class="mt-12px" :data="delivery.facilities" max-height="360" border>
        <el-table-column prop="facilityId" label="设施编号" width="130" />
        <el-table-column prop="facilityName" label="设施历史名称快照" min-width="200" />
        <el-table-column prop="acceptedCount" label="接受数" width="90" />
        <el-table-column prop="receivedNetKnownCount" label="地磅已知数" width="110" />
        <el-table-column prop="receivedNetUnknownCount" label="地磅未知数" width="110" />
        <el-table-column label="地磅已知合计 (kg)" min-width="150">
          <template #default="{ row }">{{ row.receivedNetKnownKg ?? '全部未知' }}</template>
        </el-table-column>
      </el-table>
    </template>

    <template v-if="section === 'BILLING' && billing">
      <el-alert
        type="info"
        :closable="false"
        title="按账单服务月 service_month 全月统计，不按确认时间归月；仅已确认账单计入应收，草稿与作废分列。"
      />
      <el-descriptions class="mt-12px" title="确认应收（元）" border :column="3">
        <el-descriptions-item label="原始及迟到补充已确认">{{ billing.confirmedBaseAmount }}</el-descriptions-item>
        <el-descriptions-item label="调整已确认（带符号）">{{ billing.confirmedAdjustmentAmount }}</el-descriptions-item>
        <el-descriptions-item label="已确认应收">{{ billing.confirmedReceivableAmount }}</el-descriptions-item>
      </el-descriptions>
      <p class="text-13px text-gray-600">
        应收仅汇总已确认账单快照：原始及迟到补充确认金额 + 调整确认带符号金额；不重新套用合同或规则，不按重量推断，也不表示实收或收入。
      </p>
      <Echart :options="billingChart" :height="280" />
      <el-table class="mt-12px" :data="billing.types" border>
        <el-table-column label="账单类型">
          <template #default="{ row }">{{ billingTypeLabels[row.runTypeName] ?? row.runTypeName }}</template>
        </el-table-column>
        <el-table-column prop="confirmedCount" label="已确认数量" />
        <el-table-column prop="confirmedAmount" label="已确认金额 (元)" />
        <el-table-column prop="draftCount" label="草稿数量" />
        <el-table-column prop="voidCount" label="作废数量" />
        <el-table-column prop="totalCount" label="总数量" />
      </el-table>
    </template>

    <div class="mt-16px flex flex-wrap items-center gap-12px">
      <el-button type="primary" link @click="goDetail">{{ businessLinkLabels[section] }}</el-button>
      <span class="text-12px text-gray-500">
        既有业务页面未读取本页项目与月份参数，跳转后请按当前项目与月份重新筛选，避免误认为已自动过滤。
      </span>
    </div>
  </ContentWrap>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import type { EChartsOption } from 'echarts'
import type { AnalysisSection, MonthlyAnalysis } from '@/api/sanitation/analysis'

const props = defineProps<{ section: AnalysisSection; result: MonthlyAnalysis }>()
const router = useRouter()

const sectionLabels: Record<AnalysisSection, string> = {
  WEIGHING: '称重计量统计',
  TASK: '收运任务及对象结果',
  DELIVERY: '运输交付及差异对账',
  BILLING: '确认账单及应收'
}
const businessLinkLabels: Record<AnalysisSection, string> = {
  WEIGHING: '前往称重归属/审核业务页',
  TASK: '前往车辆作业任务业务页',
  DELIVERY: '前往交付及计量对账业务页',
  BILLING: '前往账单及应收台账业务页'
}
const businessRoutes: Record<AnalysisSection, string> = {
  WEIGHING: '/sanitation-archives/weighing',
  TASK: '/sanitation-archives/collection-task',
  DELIVERY: '/sanitation-archives/delivery-ledger',
  BILLING: '/sanitation-archives/billing-ledger'
}
const wasteLabels: Record<string, string> = {
  OTHER: '其他垃圾',
  KITCHEN: '厨余垃圾',
  RECYCLABLE: '可回收物',
  HAZARDOUS: '有害垃圾',
  UNKNOWN: '未知'
}
const billingTypeLabels: Record<string, string> = {
  ORIGINAL: '原始',
  SUPPLEMENT: '迟到补充',
  ADJUSTMENT: '调整'
}

const weighing = computed(() => props.result.weighing)
const task = computed(() => props.result.task)
const delivery = computed(() => props.result.delivery)
const billing = computed(() => props.result.billing)

function num(value?: string | null) {
  if (value == null || value === '') return null
  const parsed = Number(value)
  return Number.isFinite(parsed) ? parsed : null
}
function percentText(value?: string | null) {
  return value == null ? '—' : `${value}%`
}

const weighingTrendChart = computed<EChartsOption>(() => {
  const rows = weighing.value?.trend ?? []
  return {
    tooltip: { trigger: 'axis' },
    legend: { data: ['称重记录数', '有效重量 (kg)'] },
    grid: { left: 55, right: 65, bottom: 45 },
    xAxis: { type: 'category', data: rows.map((row) => row.period) },
    yAxis: [
      { type: 'value', name: '记录数' },
      { type: 'value', name: '有效重量 (kg)' }
    ],
    series: [
      { name: '称重记录数', type: 'bar', data: rows.map((row) => num(row.recordCount)) },
      {
        name: '有效重量 (kg)',
        type: 'line',
        yAxisIndex: 1,
        connectNulls: false,
        data: rows.map((row) => num(row.effectiveKg))
      }
    ]
  }
})

const weighingWasteChart = computed<EChartsOption>(() => {
  const rows = weighing.value?.waste ?? []
  return {
    tooltip: { trigger: 'axis' },
    legend: { data: ['有效重量 (kg)', '称重记录数'] },
    grid: { left: 55, right: 60, bottom: 45 },
    xAxis: {
      type: 'category',
      data: rows.map((row) => wasteLabels[row.wasteType] ?? row.wasteType)
    },
    yAxis: [
      { type: 'value', name: '有效重量 (kg)' },
      { type: 'value', name: '记录数' }
    ],
    series: [
      {
        name: '有效重量 (kg)',
        type: 'bar',
        data: rows.map((row) => num(row.effectiveKg))
      },
      {
        name: '称重记录数',
        type: 'line',
        yAxisIndex: 1,
        data: rows.map((row) => num(row.recordCount))
      }
    ]
  }
})

const taskStatusChart = computed<EChartsOption>(() => {
  const overview = task.value?.overview
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 55, right: 30, bottom: 45 },
    xAxis: { type: 'category', data: ['待执行', '执行中', '已完成', '已取消'] },
    yAxis: { type: 'value', name: '任务数' },
    series: [
      {
        type: 'bar',
        data: [
          num(overview?.waitingCount),
          num(overview?.runningCount),
          num(overview?.completedCount),
          num(overview?.cancelledCount)
        ]
      }
    ]
  }
})

const taskPointChart = computed<EChartsOption>(() => {
  const points = task.value?.points
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 55, right: 30, bottom: 45 },
    xAxis: { type: 'category', data: ['待收运', '已收运', '无垃圾', '未营业', '未完成'] },
    yAxis: { type: 'value', name: '对象次数' },
    series: [
      {
        type: 'bar',
        data: [
          num(points?.pendingCount),
          num(points?.collectedCount),
          num(points?.noWasteCount),
          num(points?.closedCount),
          num(points?.incompleteCount)
        ]
      }
    ]
  }
})

const deliveryBatchChart = computed<EChartsOption>(() => {
  const batches = delivery.value?.batches
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 55, right: 30, bottom: 45 },
    xAxis: { type: 'category', data: ['草稿', '运输中', '已交付', '已取消'] },
    yAxis: { type: 'value', name: '批次数' },
    series: [
      {
        type: 'bar',
        data: [
          num(batches?.draftCount),
          num(batches?.transitCount),
          num(batches?.deliveredCount),
          num(batches?.cancelledCount)
        ]
      }
    ]
  }
})

const deliveryReconcileChart = computed<EChartsOption>(() => {
  const accepted = delivery.value?.accepted
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 55, right: 30, bottom: 45 },
    xAxis: { type: 'category', data: ['已对账', '待对账', '不可计算'] },
    yAxis: { type: 'value', name: '交付数' },
    series: [
      {
        type: 'bar',
        data: [
          num(accepted?.reconciledCount),
          num(accepted?.pendingReconciliationCount),
          num(accepted?.uncomputableCount)
        ]
      }
    ]
  }
})

const billingChart = computed<EChartsOption>(() => {
  const rows = billing.value?.types ?? []
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 70, right: 30, bottom: 45 },
    xAxis: {
      type: 'category',
      data: rows.map((row) => billingTypeLabels[row.runTypeName] ?? row.runTypeName)
    },
    yAxis: { type: 'value', name: '已确认金额 (元)' },
    series: [
      {
        type: 'bar',
        data: rows.map((row) => num(row.confirmedAmount)),
        label: { show: true, position: 'top' }
      }
    ]
  }
})

function goDetail() {
  router.push(businessRoutes[props.section])
}
</script>
