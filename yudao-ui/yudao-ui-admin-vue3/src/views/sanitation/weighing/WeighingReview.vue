<template>
  <ContentWrap>
    <el-form inline label-width="90px" @submit.prevent="search">
      <el-form-item label="项目 ID">
        <el-input v-model.trim="form.projectId" maxlength="19" clearable />
      </el-form-item>
      <el-form-item label="车辆 ID">
        <el-input v-model.trim="form.vehicleId" maxlength="19" clearable />
      </el-form-item>
      <el-form-item label="起始 UTC">
        <el-input v-model.trim="form.receivedFrom" placeholder="2026-01-01T00:00:00Z" clearable />
      </el-form-item>
      <el-form-item label="结束 UTC">
        <el-input v-model.trim="form.receivedTo" placeholder="2026-01-02T00:00:00Z" clearable />
      </el-form-item>
      <el-form-item label="审核状态">
        <el-select v-model="form.reviewStatus" clearable class="w-160px!">
          <el-option v-for="(name, key) in reviewLabels" :key="key" :label="name" :value="key" />
        </el-select>
      </el-form-item>
      <el-form-item label="原始异常">
        <el-select v-model="form.exceptionType" clearable class="w-180px!">
          <el-option v-for="(name, key) in exceptionLabels" :key="key" :label="name" :value="key" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button native-type="submit" type="primary">查询审核</el-button>
        <el-button @click="reset">重置</el-button>
        <el-button @click="$emit('exit')">返回原始称重统计</el-button>
      </el-form-item>
    </el-form>
    <el-descriptions v-if="summary" title="审核有效重量" :column="3" class="pb-16px">
      <el-descriptions-item label="有效净重 (kg)">{{ summary.effectiveNetWeight }}</el-descriptions-item>
      <el-descriptions-item label="有效记录">{{ summary.acceptedCount }}</el-descriptions-item>
      <el-descriptions-item label="全部记录">{{ summary.recordCount }}</el-descriptions-item>
      <el-descriptions-item label="未审核">{{ summary.pendingCount }}</el-descriptions-item>
      <el-descriptions-item label="确认">{{ summary.confirmedCount }}</el-descriptions-item>
      <el-descriptions-item label="修正">{{ summary.correctedCount }}</el-descriptions-item>
      <el-descriptions-item label="排除">{{ summary.excludedCount }}</el-descriptions-item>
      <el-descriptions-item label="待补充依据">{{ summary.needsEvidenceCount }}</el-descriptions-item>
      <el-descriptions-item label="有效但不可分摊">{{ summary.unallocatableAcceptedCount }}</el-descriptions-item>
      <el-descriptions-item label="有效但归属未解决">{{ summary.unresolvedAcceptedCount }}</el-descriptions-item>
    </el-descriptions>
    <el-table v-loading="loading" :data="list" row-key="weighingId">
      <el-table-column label="称重 ID" prop="weighingId" min-width="130" />
      <el-table-column label="项目 ID" prop="projectId" min-width="100" />
      <el-table-column label="车辆 ID" prop="vehicleId" min-width="100" />
      <el-table-column label="接收时间 (UTC)" prop="receivedAt" min-width="200" />
      <el-table-column label="原始净重 (kg)" min-width="120">
        <template #default="{ row }">{{ row.netWeight ?? '—' }}</template>
      </el-table-column>
      <el-table-column label="有效净重 (kg)" min-width="120">
        <template #default="{ row }">{{ row.effectiveNetWeight ?? '—' }}</template>
      </el-table-column>
      <el-table-column label="审核状态" min-width="130">
        <template #default="{ row }">{{ reviewLabels[row.reviewStatus as ReviewStatus] }} · v{{ row.revision }}</template>
      </el-table-column>
      <el-table-column label="原始异常" min-width="220">
        <template #default="{ row }">
          <el-tag v-for="item in row.exceptions" :key="item" type="warning" class="mr-4px mb-4px">
            {{ exceptionLabels[item as ReviewException] }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="dialog?.open(row.weighingId)">审核详情</el-button>
        </template>
      </el-table-column>
    </el-table>
    <Pagination v-model:page="pageNo" v-model:limit="pageSize" :total="total" @pagination="load" />
    <WeighingReviewDialog ref="dialog" @updated="load" />
  </ContentWrap>
</template>

<script lang="ts" setup>
import {
  exceptionLabels,
  reviewLabels,
  WeighingReviewApi,
  type ReviewException,
  type ReviewFilters,
  type ReviewRow,
  type ReviewStatus,
  type ReviewSummary
} from '@/api/sanitation/weighing/review'
import WeighingReviewDialog from './WeighingReviewDialog.vue'

defineEmits<{ exit: [] }>()
const message = useMessage()
const form = reactive<ReviewFilters>({})
const applied = ref<ReviewFilters>({})
const pageNo = ref(1)
const pageSize = ref(10)
const total = ref(0)
const list = ref<ReviewRow[]>([])
const summary = ref<ReviewSummary>()
const loading = ref(false)
const dialog = ref<InstanceType<typeof WeighingReviewDialog>>()
let sequence = 0

async function load() {
  const call = ++sequence
  loading.value = true
  try {
    const [page, stats] = await Promise.all([
      WeighingReviewApi.page({ ...applied.value, pageNo: pageNo.value, pageSize: pageSize.value }),
      WeighingReviewApi.summary(applied.value)
    ])
    if (call !== sequence) return
    list.value = page.list
    // Element Plus expects a numeric page count. Business IDs, counters and weights stay strings.
    total.value = Math.min(Number(page.total), Number.MAX_SAFE_INTEGER)
    summary.value = stats
  } finally {
    if (call === sequence) loading.value = false
  }
}

function search() {
  if ([form.projectId, form.vehicleId].some((v) => v &&
      (!/^[1-9]\d{0,18}$/.test(v) || BigInt(v) > 9223372036854775807n))) {
    message.warning('项目和车辆 ID 必须是有效正整数')
    return
  }
  applied.value = Object.fromEntries(Object.entries(form).filter(([, value]) => value))
  pageNo.value = 1
  return load()
}

function reset() {
  for (const key of Object.keys(form) as (keyof ReviewFilters)[]) delete form[key]
  return search()
}

onMounted(load)
</script>
