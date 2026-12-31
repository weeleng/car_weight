<template>
  <WeighingReview v-if="reviewMode" @exit="reviewMode = false" />
  <ContentWrap v-else>
    <el-form inline label-width="90px" @submit.prevent="search">
      <el-form-item label="项目">
        <RemoteEntitySelect
          v-model="projectId"
          v-model:selected-label="projectLabel"
          :remote-method="ProjectApi.search"
          :label-formatter="projectLabelText"
          :scope-key="projectScopeKey"
          class="w-280px"
          placeholder="输入项目编号或名称搜索"
          @selected="clearVehicleAndBelow"
          @cleared="clearVehicleAndBelow"
        />
      </el-form-item>
      <el-form-item label="车牌号">
        <RemoteEntitySelect
          v-model="vehicleId"
          v-model:selected-label="vehicleLabel"
          :remote-method="searchVehicles"
          :label-formatter="vehicleLabelText"
          :scope-key="vehicleScopeKey"
          class="w-250px"
          placeholder="输入车牌号搜索"
        />
      </el-form-item>
      <el-form-item label="责任主体">
        <RemoteEntitySelect
          v-model="producerId"
          v-model:selected-label="producerLabel"
          :remote-method="searchProducers"
          :label-formatter="producerLabelText"
          :scope-key="producerScopeKey"
          class="w-280px"
          placeholder="输入责任主体编码或名称搜索"
          @selected="clearServicePoint"
          @cleared="clearServicePoint"
        />
      </el-form-item>
      <el-form-item label="来源单元">
        <RemoteEntitySelect
          v-model="servicePointId"
          v-model:selected-label="servicePointLabel"
          :remote-method="searchServicePoints"
          :label-formatter="servicePointLabelText"
          :scope-key="servicePointScopeKey"
          class="w-280px"
          placeholder="输入来源单元编码或名称搜索"
        />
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
        <p class="m-0 text-14px">{{
          attributionFiltered ? '归属净重合计 (kg)' : '原始事件上报净重合计 (kg)'
        }}</p>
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
      <el-table-column label="项目" min-width="150">
        <template #default="{ row }">{{ row.projectNameSnapshot ?? '—' }}</template>
      </el-table-column>
      <el-table-column label="车牌号" min-width="130">
        <template #default="{ row }">{{ row.vehiclePlateSnapshot ?? '—' }}</template>
      </el-table-column>
      <el-table-column label="垃圾类别" min-width="120">
        <template #default="{ row }">{{ wasteTypeLabel(row.wasteType) }}</template>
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
import { formatDate } from '@/utils/formatTime'
import { ArchiveApi as ProjectApi, type ProjectSearchOption } from '@/api/sanitation/project'
import { ArchiveApi as ProducerApi, type ProducerSearchOption } from '@/api/sanitation/producer'
import {
  ArchiveApi as ServicePointApi,
  type ServicePointSearchOption
} from '@/api/sanitation/service-point'
import { ArchiveApi as VehicleApi, type VehicleSearchOption } from '@/api/sanitation/vehicle'
import RemoteEntitySelect from '@/components/RemoteEntitySelect/index.vue'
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
const reviewMode = ref(false)
const canReview =
  checkPermi(['sanitation:weighing:query']) && checkPermi(['sanitation:weighing-review:query'])
const projectId = ref('')
const projectLabel = ref('')
const vehicleId = ref('')
const vehicleLabel = ref('')
const producerId = ref('')
const producerLabel = ref('')
const servicePointId = ref('')
const servicePointLabel = ref('')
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
const contextVersion = ref(0)

const projectScopeKey = computed(() => `project:${contextVersion.value}`)
const vehicleScopeKey = computed(
  () => `vehicle:${contextVersion.value}:${projectId.value || 'none'}`
)
const producerScopeKey = computed(
  () => `producer:${contextVersion.value}:${projectId.value || 'none'}`
)
const servicePointScopeKey = computed(
  () =>
    `service-point:${contextVersion.value}:${projectId.value || 'none'}:${
      producerId.value || 'none'
    }`
)

const dateText = (time: WeighingTime) => (time == null ? '—' : formatDate(time))
const wasteTypes: Record<string, string> = {
  KITCHEN: '餐厨垃圾',
  OTHER: '其他垃圾',
  RECYCLABLE: '可回收物',
  HAZARDOUS: '有害垃圾'
}
const wasteTypeLabel = (value: string | null) => (value ? (wasteTypes[value] ?? value) : '—')
const projectLabelText = (option: ProjectSearchOption) =>
  option.projectName || option.projectCode || '—'
const vehicleLabelText = (option: VehicleSearchOption) =>
  option.plateNumber || option.vehicleCode || '—'
const producerLabelText = (option: ProducerSearchOption) =>
  option.producerName || option.producerCode || '—'
const servicePointLabelText = (option: ServicePointSearchOption) =>
  option.pointName || option.pointCode || '—'

const searchVehicles = (keyword: string) =>
  VehicleApi.historySearch(keyword, projectId.value || undefined)
const searchProducers = (keyword: string) =>
  ProducerApi.search(keyword, projectId.value || undefined)
const searchServicePoints = (keyword: string) =>
  ServicePointApi.search(keyword, projectId.value || undefined, producerId.value || undefined)

function clearServicePoint() {
  servicePointId.value = ''
  servicePointLabel.value = ''
}

function clearVehicleAndBelow() {
  vehicleId.value = ''
  vehicleLabel.value = ''
  producerId.value = ''
  producerLabel.value = ''
  clearServicePoint()
}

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
  filters = {
    projectId: projectId.value || undefined,
    vehicleId: vehicleId.value || undefined,
    producerId: producerId.value || undefined,
    servicePointId: servicePointId.value || undefined
  }
  pageNo.value = 1
  return load()
}

function reset() {
  contextVersion.value++
  projectId.value = ''
  projectLabel.value = ''
  vehicleId.value = ''
  vehicleLabel.value = ''
  producerId.value = ''
  producerLabel.value = ''
  servicePointId.value = ''
  servicePointLabel.value = ''
  return search()
}

onMounted(load)
</script>
