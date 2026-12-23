<template>
  <Dialog v-model="visible" :title="row ? '编辑运输批次' : '新建运输批次'" width="720px">
    <el-form label-width="145px">
      <el-form-item label="项目" required>
        <el-select v-model="data.projectId" :disabled="!!row" filterable @change="projectChanged">
          <el-option
            v-for="item in projects"
            :key="item.id"
            :label="String(item.projectName)"
            :value="String(item.id)"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="装载开始" required
        ><el-date-picker v-model="data.from" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss.SSS"
      /></el-form-item>
      <el-form-item label="装载结束" required
        ><el-date-picker v-model="data.to" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss.SSS"
      /></el-form-item>
      <el-form-item label="人工登记出发时间" required
        ><el-date-picker
          v-model="data.departure"
          type="datetime"
          value-format="YYYY-MM-DDTHH:mm:ss.SSS"
      /></el-form-item>
      <el-form-item label="车辆（历史归属）" required>
        <el-select v-model="data.vehicleId" filterable :disabled="!!row" class="!w-64">
          <el-option
            v-for="item in vehicleOptions"
            :key="item.id"
            :label="item.plate"
            :value="item.id"
          />
        </el-select>
        <el-button class="ml-2" :disabled="!!row || !data.projectId" @click="loadVehicles"
          >查询历史车辆</el-button
        >
      </el-form-item>
      <el-form-item label="目标设施" required>
        <el-select v-model="data.facilityId" filterable>
          <el-option
            v-for="item in facilities"
            :key="item.id"
            :label="item.facilityName"
            :value="item.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="说明"
        ><el-input
          v-model="data.reason"
          maxlength="512"
          type="textarea"
          placeholder="编辑或补录时填写原因"
      /></el-form-item>
      <el-form-item label="备注"><el-input v-model="data.remark" maxlength="512" /></el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="save">保存</el-button>
    </template>
  </Dialog>
</template>

<script setup lang="ts">
import { DeliveryApi, type Batch, type Window } from '@/api/sanitation/delivery'
import { FacilityApi, type Facility } from '@/api/sanitation/facility'
import { ArchiveApi, type ArchiveRow } from '@/api/sanitation/project'
import { command, iso, localTime } from './labels'
const visible = ref(false)
const saving = ref(false)
const row = ref<Batch>()
const projects = ref<ArchiveRow[]>([])
const facilities = ref<Facility[]>([])
const vehicleOptions = ref<Array<{ id: string; plate: string }>>([])
const data = reactive({
  projectId: '',
  vehicleId: '',
  facilityId: '',
  from: '',
  to: '',
  departure: '',
  reason: '',
  remark: ''
})
const message = useMessage()
const emit = defineEmits<{ saved: [] }>()
const businessWindow = (): Window | undefined => {
  const windowStart = iso(data.from),
    windowEnd = iso(data.to),
    departedAt = iso(data.departure)
  return windowStart && windowEnd && departedAt ? { windowStart, windowEnd, departedAt } : undefined
}
async function projectChanged() {
  data.vehicleId = ''
  data.facilityId = ''
  vehicleOptions.value = []
  facilities.value = data.projectId ? (await FacilityApi.options(data.projectId)).list : []
}
async function loadVehicles() {
  const dates = businessWindow()
  if (!dates) {
    message.warning('请填写装载窗口和出发时间')
    return
  }
  vehicleOptions.value = (await DeliveryApi.vehicles({ ...dates, projectId: data.projectId })).list
  if (!vehicleOptions.value.length) message.warning('该窗口内没有匹配的历史车辆')
}
async function open(batch?: Batch) {
  row.value = batch
  const now = new Date()
  Object.assign(data, {
    projectId: batch?.projectId ?? '',
    vehicleId: batch?.vehicleId ?? '',
    facilityId: batch?.facilityId ?? '',
    from: localTime(batch?.windowStart ?? new Date(now.getTime() - 3600000).toISOString()),
    to: localTime(batch?.windowEnd ?? now.toISOString()),
    departure: localTime(batch?.departedAt ?? now.toISOString()),
    reason: '',
    remark: batch?.remark ?? ''
  })
  vehicleOptions.value = batch ? [{ id: batch.vehicleId, plate: batch.plateSnapshot }] : []
  visible.value = true
  projects.value = (await ArchiveApi.page({ pageNo: 1, pageSize: 100 })).list
  facilities.value = data.projectId ? (await FacilityApi.options(data.projectId)).list : []
}
async function save() {
  const dates = businessWindow()
  if (!dates || !data.projectId || !data.facilityId || !data.vehicleId) {
    message.warning('请填写时间、项目、车辆和设施')
    return
  }
  saving.value = true
  try {
    await DeliveryApi.saveBatch({
      ...dates,
      command: command(data.projectId, data.reason, row.value?.id, row.value?.version),
      vehicleId: data.vehicleId,
      facilityId: data.facilityId,
      remark: data.remark
    })
    visible.value = false
    emit('saved')
  } finally {
    saving.value = false
  }
}
defineExpose({ open })
</script>
