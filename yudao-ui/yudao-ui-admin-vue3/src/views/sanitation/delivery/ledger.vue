<template>
  <ContentWrap>
    <el-form inline>
      <el-form-item label="项目编号"><el-input v-model="query.projectId" clearable /></el-form-item>
      <el-form-item label="车辆编号"><el-input v-model="query.vehicleId" clearable /></el-form-item>
      <el-form-item label="设施编号"
        ><el-input v-model="query.facilityId" clearable
      /></el-form-item>
      <el-form-item label="垃圾类别">
        <el-select v-model="query.wasteType" clearable class="!w-28">
          <el-option v-for="(name, code) in waste" :key="code" :value="code" :label="name" />
        </el-select>
      </el-form-item>
      <el-form-item label="业务日期">
        <el-date-picker v-model="query.dateFrom" type="date" value-format="YYYY-MM-DD" />
        <el-date-picker v-model="query.dateTo" type="date" value-format="YYYY-MM-DD" />
      </el-form-item>
      <el-form-item label="交付状态">
        <el-select v-model="query.status" clearable class="!w-28">
          <el-option
            v-for="(status, i) in deliveryStatus"
            :key="i"
            :value="i"
            :label="i === 0 ? '未登记/草稿' : status"
          />
        </el-select>
      </el-form-item>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button
        v-if="!registration"
        v-hasPermi="['sanitation:delivery:export']"
        :loading="exporting"
        @click="exportRows"
        >导出 Excel</el-button
      >
    </el-form>
    <div class="text-sm text-gray-600">已接收按接收业务日查询，其他状态按装载开始业务日查询。</div>
  </ContentWrap>
  <ContentWrap>
    <el-table v-loading="loading" :data="rows" row-key="batchId">
      <el-table-column label="批次 / 交付" width="145">
        <template #default="{ row }"
          >B-{{ row.batchId }}<br />{{
            row.deliveryId ? 'D-' + row.deliveryId : '未登记'
          }}</template
        >
      </el-table-column>
      <el-table-column prop="plate" label="车辆快照" min-width="120" />
      <el-table-column prop="facility" label="设施快照" min-width="130" />
      <el-table-column label="业务时间" min-width="175">
        <template #default="{ row }">{{
          row.deliveryStatus === 2 ? timeText(row.businessTime) : row.workDate
        }}</template>
      </el-table-column>
      <el-table-column label="交付状态" width="100">
        <template #default="{ row }">{{
          row.deliveryStatus == null ? '未登记' : deliveryStatus[row.deliveryStatus]
        }}</template>
      </el-table-column>
      <el-table-column label="设施净重 kg" width="110"
        ><template #default="{ row }">{{ row.receivedKg ?? '—' }}</template></el-table-column
      >
      <el-table-column label="确认收运 kg" width="110"
        ><template #default="{ row }">{{ row.snapshotKg ?? '—' }}</template></el-table-column
      >
      <el-table-column label="当前收运 kg" width="110"
        ><template #default="{ row }">{{ row.currentKg ?? '—' }}</template></el-table-column
      >
      <el-table-column label="对账 / 差异 kg" min-width="150">
        <template #default="{ row }"
          >{{ row.preview.basisChanged ? '依据变化' : quality[row.reconciliationStatus ?? 0] }} ·
          {{ row.preview.differenceKg ?? '—' }}</template
        >
      </el-table-column>
      <el-table-column label="操作" width="100">
        <template #default="{ row }"
          ><el-button link @click="detail?.open(row.batchId, true)">{{
            registration ? '交付登记' : '对账详情'
          }}</el-button></template
        >
      </el-table-column>
    </el-table>
    <Pagination
      v-model:page="query.pageNo"
      v-model:limit="query.pageSize"
      :total="total"
      @pagination="load"
    />
  </ContentWrap>
  <DeliveryDetail ref="detail" @saved="load" />
</template>

<script setup lang="ts">
import download from '@/utils/download'
import { DeliveryApi, type LedgerRow } from '@/api/sanitation/delivery'
import DeliveryDetail from './DeliveryDetail.vue'
import { deliveryStatus, filters, quality, timeText, waste } from './labels'
defineOptions({ name: 'SanitationDeliveryLedger' })
const props = defineProps<{ registration?: boolean }>()
const query = reactive(filters())
const rows = ref<LedgerRow[]>([])
const total = ref(0)
const loading = ref(false)
const exporting = ref(false)
const detail = ref<InstanceType<typeof DeliveryDetail>>()
const activeFilters = () => ({
  ...query,
  projectId: query.projectId || undefined,
  vehicleId: query.vehicleId || undefined,
  facilityId: query.facilityId || undefined,
  wasteType: query.wasteType || undefined
})
async function load() {
  loading.value = true
  try {
    const page = await DeliveryApi.ledger(activeFilters(), props.registration)
    rows.value = page.list
    total.value = page.total
  } finally {
    loading.value = false
  }
}
function search() {
  query.pageNo = 1
  void load()
}
async function exportRows() {
  exporting.value = true
  try {
    download.excel(await DeliveryApi.export(activeFilters()), '交付与计量对账.xlsx')
  } finally {
    exporting.value = false
  }
}
onMounted(load)
</script>
