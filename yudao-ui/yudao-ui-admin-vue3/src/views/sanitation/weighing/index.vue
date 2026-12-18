<template>
  <WeighingReview v-if="reviewMode" @exit="reviewMode = false" />
  <ContentWrap v-else>
    <el-form inline label-width="90px" @submit.prevent="search">
      <el-form-item label="项目 ID">
        <el-input v-model.trim="projectText" clearable inputmode="numeric" maxlength="19" />
      </el-form-item>
      <el-form-item label="车辆 ID">
        <el-input v-model.trim="vehicleText" clearable inputmode="numeric" maxlength="19" />
      </el-form-item>
      <el-form-item label="责任主体 ID">
        <el-input v-model.trim="producerText" clearable inputmode="numeric" maxlength="19" />
      </el-form-item>
      <el-form-item label="来源单元 ID">
        <el-input v-model.trim="sourceText" clearable inputmode="numeric" maxlength="19" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" native-type="submit" v-hasPermi="['sanitation:weighing:query']">
          查询
        </el-button>
        <el-button @click="reset">重置</el-button>
        <el-button v-if="canReview" @click="reviewMode = true">审核工作台</el-button>
      </el-form-item>
    </el-form>
    <el-row v-if="summary" :gutter="16" class="pb-16px">
      <el-col :span="8">
        <p class="m-0 text-14px">记录数</p>
        <p class="m-0 text-20px">{{ summary.recordCount }}</p>
      </el-col>
      <el-col :span="8">
        <p class="m-0 text-14px">{{ attributionFiltered ? '归属净重合计 (kg)' : '原始事件上报净重合计 (kg)' }}</p>
        <p v-if="attributionFiltered && summary.reportedNetWeight == null" class="m-0 text-12px">
          匹配记录包含无法分摊或缺少净重的明细
        </p>
        <p class="m-0 text-20px">{{ summary.reportedNetWeight ?? '—' }}</p>
      </el-col>
      <el-col :span="8">
        <p class="m-0 text-14px">确认计量记录数</p>
        <p class="m-0 text-20px">{{ summary.confirmedCount }}</p>
      </el-col>
    </el-row>
    <el-table v-loading="loading" :data="records" row-key="id">
      <el-table-column label="称重 ID" prop="id" min-width="130" />
      <el-table-column label="项目 ID" prop="projectId" min-width="110" />
      <el-table-column label="车辆 ID" prop="vehicleId" min-width="110" />
      <el-table-column label="项目快照" min-width="130">
        <template #default="{ row }">{{ row.projectNameSnapshot ?? '—' }}</template>
      </el-table-column>
      <el-table-column label="垃圾类别" min-width="110">
        <template #default="{ row }">{{ row.wasteType ?? '—' }}</template>
      </el-table-column>
      <el-table-column label="称重时间" min-width="160">
        <template #default="{ row }">{{ dateText(row.occurredAt) }}</template>
      </el-table-column>
      <el-table-column label="接收时间" min-width="160">
        <template #default="{ row }">{{ dateText(row.receivedAt) }}</template>
      </el-table-column>
      <el-table-column label="上报净重 (kg)" min-width="125">
        <template #default="{ row }">{{ row.netWeight ?? '—' }}</template>
      </el-table-column>
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <el-button
            link
            type="primary"
            v-hasPermi="['sanitation:weighing:query']"
            @click="detail?.open(row.id)"
          >
            详情
          </el-button>
          <el-button
            link
            type="primary"
            v-hasPermi="['sanitation:weighing:original']"
            @click="original?.open(row.id)"
          >
            原件
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    <Pagination v-model:page="pageNo" v-model:limit="pageSize" :total="total" @pagination="load" />
    <WeighingDetail ref="detail" />
    <WeighingOriginal ref="original" />
  </ContentWrap>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { checkPermi } from '@/utils/permission'
import { useMessage } from '@/hooks/web/useMessage'
import { formatDate } from '@/utils/formatTime'
import {
  WeighingApi,
  type WeighingQuery,
  type WeighingRecord,
  type WeighingSummary,
  type WeighingTime
} from '@/api/sanitation/weighing'
import WeighingDetail from './WeighingDetail.vue'
import WeighingOriginal from './WeighingOriginal.vue'
import WeighingReview from './WeighingReview.vue'

defineOptions({ name: 'SanitationWeighing' })
const message = useMessage()
const reviewMode = ref(false)
const canReview = checkPermi(['sanitation:weighing:query']) && checkPermi(['sanitation:weighing-review:query'])
const projectText = ref('')
const vehicleText = ref('')
const producerText = ref('')
const sourceText = ref('')
const pageNo = ref(1)
const pageSize = ref(10)
const total = ref(0)
const records = ref<WeighingRecord[]>([])
const summary = ref<WeighingSummary>()
const loading = ref(false)
const attributionFiltered = ref(false)
const detail = ref<InstanceType<typeof WeighingDetail>>()
const original = ref<InstanceType<typeof WeighingOriginal>>()
let filters: Pick<WeighingQuery, 'projectId' | 'vehicleId' | 'producerId' | 'servicePointId'> = {}
let requestNumber = 0

const dateText = (time: WeighingTime) => (time == null ? '—' : formatDate(time))
const validId = (value: string) =>
  !value || (/^[1-9]\d{0,18}$/.test(value) && BigInt(value) <= 9223372036854775807n)

async function load() {
  if (!checkPermi(['sanitation:weighing:query'])) return
  const number = ++requestNumber
  loading.value = true
  try {
    const [page, totals] = await Promise.all([
      WeighingApi.page({ ...filters, pageNo: pageNo.value, pageSize: pageSize.value }),
      WeighingApi.summary(filters)
    ])
    if (number !== requestNumber) return
    records.value = page.list
    total.value = page.total
    summary.value = totals
    attributionFiltered.value = Boolean(filters.producerId || filters.servicePointId)
  } finally {
    if (number === requestNumber) loading.value = false
  }
}

function search() {
  if (
    ![projectText.value, vehicleText.value, producerText.value, sourceText.value].every(validId)
  ) {
    message.warning('筛选 ID 必须是正整数')
    return
  }
  filters = {
    projectId: projectText.value || undefined,
    vehicleId: vehicleText.value || undefined,
    producerId: producerText.value || undefined,
    servicePointId: sourceText.value || undefined
  }
  pageNo.value = 1
  return load()
}

function reset() {
  projectText.value = ''
  vehicleText.value = ''
  producerText.value = ''
  sourceText.value = ''
  return search()
}

onMounted(load)
</script>
