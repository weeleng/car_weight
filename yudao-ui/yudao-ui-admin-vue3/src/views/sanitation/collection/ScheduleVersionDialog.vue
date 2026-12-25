<template>
  <Dialog v-model="visible" :title="row ? '编辑周期班次' : '新建周期班次'" width="900px">
    <el-form ref="form" :model="data" label-width="110px" :rules="rules">
      <el-form-item label="项目" prop="projectId">
        <el-select v-model="data.projectId" filterable :disabled="!!row" @change="projectChanged">
          <el-option
            v-for="p in projects"
            :key="p.id"
            :value="String(p.id)"
            :label="String(p.projectName)"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="班次名称" prop="name"
        ><el-input v-model="data.name" maxlength="128"
      /></el-form-item>
      <el-form-item label="固定线路" prop="routeId">
        <el-select v-model="data.routeId" filterable @change="routeChanged">
          <el-option
            v-for="r in routes"
            :key="r.id"
            :value="r.id"
            :label="`${r.name}（线路 ${r.id}）`"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="线路版本" prop="routeVersionId">
        <el-select v-model="data.routeVersionId" filterable>
          <el-option
            v-for="v in routeVersions"
            :key="v.versionId"
            :value="v.versionId"
            :disabled="v.enabled !== 1"
            :label="`v${v.version} · ${v.enabled === 1 ? '启用' : '停用'} · ${v.name}`"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="车辆" prop="vehicleId">
        <el-select v-model="data.vehicleId" filterable>
          <el-option
            v-for="v in vehicles"
            :key="v.id"
            :value="String(v.id)"
            :label="String(v.plateNumber ?? v.vehicleCode ?? v.id)"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="星期" prop="weekdays">
        <el-checkbox-group v-model="data.weekdays">
          <el-checkbox v-for="day in weekOptions" :key="day.value" :value="day.value">{{
            day.label
          }}</el-checkbox>
        </el-checkbox-group>
      </el-form-item>
      <el-form-item label="生效日期" prop="validFrom">
        <el-date-picker v-model="data.validFrom" type="date" value-format="YYYY-MM-DD" />
        <span class="mx-2">至</span>
        <el-date-picker
          v-model="data.validTo"
          type="date"
          value-format="YYYY-MM-DD"
          clearable
          placeholder="无截止日期"
        />
      </el-form-item>
      <el-form-item label="时间窗口" required>
        <el-input v-model="data.startTime" placeholder="HH:mm" maxlength="5" style="width: 110px" />
        <span class="mx-2">至</span>
        <el-input v-model="data.endTime" placeholder="HH:mm" maxlength="5" style="width: 110px" />
        <el-select v-model="data.endDayOffset" style="width: 130px; margin-left: 12px">
          <el-option label="当日结束" :value="0" />
          <el-option label="次日结束" :value="1" />
        </el-select>
      </el-form-item>
      <el-form-item label="备注"><el-input v-model="data.remark" maxlength="512" /></el-form-item>
      <el-form-item v-if="row" label="变更原因" prop="reason"
        ><el-input v-model="data.reason" maxlength="512"
      /></el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="submit">保存班次版本</el-button>
    </template>
  </Dialog>
</template>

<script setup lang="ts">
import type { FormInstance } from 'element-plus'
import {
  CollectionTemplateApi,
  type RouteSummary,
  type RouteVersionSummary,
  type ScheduleCommand,
  type ScheduleSummary
} from '@/api/sanitation/collection/templates'
import { ArchiveApi as ProjectApi, type ArchiveRow } from '@/api/sanitation/project'
import { ArchiveApi as VehicleApi } from '@/api/sanitation/vehicle'

const weekOptions = [
  { label: '周一', value: 1 },
  { label: '周二', value: 2 },
  { label: '周三', value: 4 },
  { label: '周四', value: 8 },
  { label: '周五', value: 16 },
  { label: '周六', value: 32 },
  { label: '周日', value: 64 }
]
const timePattern = /^(?:[01][0-9]|2[0-3]):[0-5][0-9]$/
const visible = ref(false)
const saving = ref(false)
const row = ref<ScheduleSummary>()
const form = ref<FormInstance>()
const projects = ref<ArchiveRow[]>([])
const routes = ref<RouteSummary[]>([])
const routeVersions = ref<RouteVersionSummary[]>([])
const vehicles = ref<ArchiveRow[]>([])
const requestId = ref('')
const requestKey = ref('')
const emit = defineEmits<{ saved: [] }>()
const data = reactive({
  projectId: '',
  name: '',
  routeId: '',
  routeVersionId: '',
  vehicleId: '',
  weekdays: [] as number[],
  validFrom: '',
  validTo: '',
  startTime: '08:00',
  endTime: '09:00',
  endDayOffset: 0,
  remark: '',
  reason: ''
})
const rules = {
  projectId: [{ required: true, message: '请选择项目', trigger: 'change' }],
  name: [{ required: true, message: '请输入班次名称', trigger: 'blur' }],
  routeId: [{ required: true, message: '请选择固定线路', trigger: 'change' }],
  routeVersionId: [{ required: true, message: '请选择线路版本', trigger: 'change' }],
  vehicleId: [{ required: true, message: '请选择车辆', trigger: 'change' }],
  weekdays: [{ type: 'array', required: true, min: 1, message: '至少选择一天', trigger: 'change' }],
  validFrom: [{ required: true, message: '请选择生效日期', trigger: 'change' }],
  startTime: [{ required: true, pattern: timePattern, message: '请输入 HH:mm', trigger: 'blur' }],
  endTime: [{ required: true, pattern: timePattern, message: '请输入 HH:mm', trigger: 'blur' }],
  reason: [{ required: true, message: '请输入变更原因', trigger: 'blur' }]
}
const weekMask = () => data.weekdays.reduce((mask, bit) => mask | bit, 0)
const bits = (mask: number) => weekOptions.map((d) => d.value).filter((bit) => (mask & bit) !== 0)

async function loadProjects() {
  projects.value = (await ProjectApi.page({ pageNo: 1, pageSize: 100, status: 0 })).list
}
async function loadOptions() {
  if (!data.projectId) {
    routes.value = []
    vehicles.value = []
    return
  }
  const [routePage, vehiclePage] = await Promise.all([
    CollectionTemplateApi.routePage({
      projectId: data.projectId,
      enabled: 1,
      pageNo: 1,
      pageSize: 100
    }),
    VehicleApi.page({ pageNo: 1, pageSize: 100, projectId: data.projectId, status: 0 })
  ])
  routes.value = routePage.list
  vehicles.value = vehiclePage.list
}
async function loadRouteVersions() {
  if (!data.projectId || !data.routeId) {
    routeVersions.value = []
    return
  }
  routeVersions.value = (
    await CollectionTemplateApi.routeVersions({
      projectId: data.projectId,
      id: data.routeId,
      pageNo: 1,
      pageSize: 100
    })
  ).list
  const selected = routeVersions.value.find((v) => v.versionId === data.routeVersionId)
  if (!selected && routeVersions.value.length) {
    const current = routeVersions.value.find((v) => v.enabled === 1)
    data.routeVersionId = current?.versionId ?? ''
  }
}
function projectChanged() {
  data.routeId = ''
  data.routeVersionId = ''
  data.vehicleId = ''
  requestId.value = ''
  void loadOptions()
}
function routeChanged() {
  data.routeVersionId = ''
  requestId.value = ''
  void loadRouteVersions()
}
function buildPayload(): ScheduleCommand {
  return {
    projectId: data.projectId,
    requestId: requestId.value,
    ...(row.value ? { id: row.value.id, expectedVersion: row.value.currentVersion } : {}),
    name: data.name.trim(),
    routeId: data.routeId,
    routeVersionId: data.routeVersionId,
    vehicleId: data.vehicleId,
    weekMask: weekMask(),
    validFrom: data.validFrom,
    validTo: data.validTo || undefined,
    startTime: data.startTime.trim(),
    endTime: data.endTime.trim(),
    endDayOffset: data.endDayOffset,
    remark: data.remark.trim() || undefined,
    reason: data.reason.trim() || undefined
  }
}
function identity(payload: ScheduleCommand) {
  const { requestId: ignored, ...content } = payload
  return JSON.stringify(content)
}
async function open(target?: ScheduleSummary) {
  row.value = target
  requestId.value = ''
  requestKey.value = ''
  Object.assign(data, {
    projectId: target?.projectId ?? '',
    name: target?.name ?? '',
    routeId: target?.routeId ?? '',
    routeVersionId: target?.routeVersionId ?? '',
    vehicleId: target?.vehicleId ?? '',
    weekdays: target ? bits(target.weekMask) : [],
    validFrom: target?.validFrom ?? '',
    validTo: target?.validTo ?? '',
    startTime: target?.startTime ?? '08:00',
    endTime: target?.endTime ?? '09:00',
    endDayOffset: target?.endDayOffset ?? 0,
    remark: target?.remark ?? '',
    reason: ''
  })
  await loadProjects()
  if (target) {
    const detail = await CollectionTemplateApi.scheduleGet({
      projectId: target.projectId,
      id: target.id
    })
    Object.assign(data, {
      name: detail.name,
      routeId: detail.routeId,
      routeVersionId: detail.routeVersionId,
      vehicleId: detail.vehicleId,
      weekdays: bits(detail.weekMask),
      validFrom: detail.validFrom,
      validTo: detail.validTo ?? '',
      startTime: detail.startTime,
      endTime: detail.endTime,
      endDayOffset: detail.endDayOffset,
      remark: detail.remark ?? ''
    })
  }
  await loadOptions()
  await loadRouteVersions()
  visible.value = true
}
async function submit() {
  await form.value?.validate()
  const payloadKey = identity({ ...buildPayload(), requestId: '' })
  if (requestKey.value !== payloadKey || !requestId.value) {
    requestKey.value = payloadKey
    requestId.value = crypto.randomUUID()
  }
  saving.value = true
  try {
    const payload = buildPayload()
    if (row.value) await CollectionTemplateApi.scheduleUpdate(payload)
    else await CollectionTemplateApi.scheduleCreate(payload)
    visible.value = false
    requestId.value = ''
    requestKey.value = ''
    emit('saved')
  } finally {
    saving.value = false
  }
}
defineExpose({ open })
</script>
