<template>
  <Dialog v-model="visible" title="称重详情" width="900px">
    <div v-loading="loading" class="min-h-120px">
      <template v-if="data">
        <el-descriptions border :column="2">
          <el-descriptions-item label="称重 ID">{{ data.record.id }}</el-descriptions-item>
          <el-descriptions-item label="源事件 ID">{{
            data.record.sourceEventId
          }}</el-descriptions-item>
          <el-descriptions-item label="项目 ID">{{ data.record.projectId }}</el-descriptions-item>
          <el-descriptions-item label="车辆 ID">{{ data.record.vehicleId }}</el-descriptions-item>
          <el-descriptions-item label="车辆历史 ID">{{
            data.record.vehicleHistoryId ?? '—'
          }}</el-descriptions-item>
          <el-descriptions-item label="项目名称快照">{{
            data.record.projectNameSnapshot ?? '—'
          }}</el-descriptions-item>
          <el-descriptions-item label="车牌快照">{{
            data.record.vehiclePlateSnapshot ?? '—'
          }}</el-descriptions-item>
          <el-descriptions-item label="垃圾类别">{{
            data.record.wasteType ?? '—'
          }}</el-descriptions-item>
          <el-descriptions-item label="称重时间">{{
            dateText(data.record.occurredAt)
          }}</el-descriptions-item>
          <el-descriptions-item label="接收时间">{{
            dateText(data.record.receivedAt)
          }}</el-descriptions-item>
          <el-descriptions-item label="时间质量">{{
            data.record.timeQuality
          }}</el-descriptions-item>
          <el-descriptions-item label="计量状态">{{
            data.record.measurementStatus
          }}</el-descriptions-item>
          <el-descriptions-item label="称重模式">{{
            data.record.weighingMode
          }}</el-descriptions-item>
          <el-descriptions-item label="毛重 (kg)">{{
            data.record.grossWeight ?? '—'
          }}</el-descriptions-item>
          <el-descriptions-item label="皮重 (kg)">{{
            data.record.tareWeight ?? '—'
          }}</el-descriptions-item>
          <el-descriptions-item label="上报净重 (kg)">{{
            data.record.netWeight ?? '—'
          }}</el-descriptions-item>
        </el-descriptions>
        <h3>单桶明细</h3>
        <el-table :data="data.bins" empty-text="无单桶明细">
          <el-table-column label="绑定历史 ID" prop="rfidBindingId" min-width="130" />
          <el-table-column label="责任主体快照" prop="producerNameSnapshot" min-width="145" />
          <el-table-column label="来源单元快照" prop="servicePointNameSnapshot" min-width="145" />
          <el-table-column label="容量 (L)" prop="capacityLiter" min-width="95" />
          <el-table-column
            label="标准化标识"
            prop="normalizedIdentificationValue"
            min-width="170"
          />
          <el-table-column prop="detailNo" label="序号" width="65" />
          <el-table-column label="桶位"
            ><template #default="{ row }">{{ row.binPosition ?? '—' }}</template></el-table-column
          >
          <el-table-column label="标识类型"
            ><template #default="{ row }">{{
              row.identificationType ?? '—'
            }}</template></el-table-column
          >
          <el-table-column label="标识 (Base64)" min-width="140"
            ><template #default="{ row }">{{
              row.identificationValueBase64 ?? '—'
            }}</template></el-table-column
          >
          <el-table-column label="毛重 (kg)"
            ><template #default="{ row }">{{ row.grossWeight ?? '—' }}</template></el-table-column
          >
          <el-table-column label="皮重 (kg)"
            ><template #default="{ row }">{{ row.tareWeight ?? '—' }}</template></el-table-column
          >
          <el-table-column label="净重 (kg)"
            ><template #default="{ row }">{{ row.netWeight ?? '—' }}</template></el-table-column
          >
        </el-table>
      </template>
    </div>
  </Dialog>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { formatDate } from '@/utils/formatTime'
import {
  WeighingApi,
  type WeighingDetail,
  type WeighingId,
  type WeighingTime
} from '@/api/sanitation/weighing'

const visible = ref(false)
const loading = ref(false)
const data = ref<WeighingDetail>()
let requestNumber = 0
const dateText = (time: WeighingTime) => (time == null ? '—' : formatDate(time))

async function open(id: WeighingId) {
  const number = ++requestNumber
  visible.value = true
  loading.value = true
  data.value = undefined
  try {
    const result = await WeighingApi.get(id)
    if (number === requestNumber && visible.value) data.value = result
  } finally {
    if (number === requestNumber) loading.value = false
  }
}

defineExpose({ open })
</script>
