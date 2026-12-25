<template>
  <ContentWrap>
    <el-form :model="query" inline>
      <el-form-item label="项目">
        <el-select v-model="query.projectId" filterable style="min-width: 220px" @change="search">
          <el-option
            v-for="p in projects"
            :key="p.id"
            :value="String(p.id)"
            :label="String(p.projectName)"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="query.enabled" clearable style="width: 110px">
          <el-option label="启用" :value="1" />
          <el-option label="停用" :value="0" />
        </el-select>
      </el-form-item>
      <el-form-item label="名称"
        ><el-input v-model="query.name" clearable maxlength="128"
      /></el-form-item>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button v-hasPermi="['sanitation:collection:schedule-manage']" @click="dialog?.open()"
        >新建班次</el-button
      >
    </el-form>
  </ContentWrap>
  <ContentWrap>
    <el-table v-loading="loading" :data="rows" row-key="id">
      <el-table-column prop="id" label="班次编号" width="110" />
      <el-table-column prop="name" label="班次名称" min-width="170" />
      <el-table-column prop="routeName" label="固定线路" min-width="160" />
      <el-table-column label="车辆" min-width="150"
        ><template #default="{ row }">{{ vehicleLabel(row.vehicleId) }}</template></el-table-column
      >
      <el-table-column label="星期" width="150"
        ><template #default="{ row }">{{ weekLabel(row.weekMask) }}</template></el-table-column
      >
      <el-table-column label="有效期" min-width="190"
        ><template #default="{ row }"
          >{{ row.validFrom }} 至 {{ row.validTo || '无上限' }}</template
        ></el-table-column
      >
      <el-table-column label="时间窗口" width="150"
        ><template #default="{ row }">{{ timeWindow(row) }}</template></el-table-column
      >
      <el-table-column label="状态" width="85"
        ><template #default="{ row }"
          ><el-tag :type="row.enabled ? 'success' : 'info'">{{
            row.enabled ? '启用' : '停用'
          }}</el-tag></template
        ></el-table-column
      >
      <el-table-column label="操作" min-width="230">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row)">详情/版本</el-button>
          <el-button
            v-if="row.enabled"
            v-hasPermi="['sanitation:collection:schedule-manage']"
            link
            type="primary"
            @click="dialog?.open(row)"
            >编辑</el-button
          >
          <el-button
            v-hasPermi="['sanitation:collection:schedule-manage']"
            link
            :type="row.enabled ? 'danger' : 'success'"
            @click="toggle(row)"
            >{{ row.enabled ? '停用' : '启用' }}</el-button
          >
        </template>
      </el-table-column>
    </el-table>
    <Pagination
      v-model:page="query.pageNo"
      v-model:limit="query.pageSize"
      :total="total"
      @pagination="load"
    />
  </ContentWrap>

  <el-dialog v-model="detailVisible" title="周期班次详情与版本" width="1040px">
    <template v-if="detail">
      <el-descriptions border :column="3">
        <el-descriptions-item label="班次编号">{{ detail.id }}</el-descriptions-item>
        <el-descriptions-item label="版本号">{{ detail.version }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{
          detail.enabled ? '启用' : '停用'
        }}</el-descriptions-item>
        <el-descriptions-item label="班次名称">{{ detail.name }}</el-descriptions-item>
        <el-descriptions-item label="线路"
          >{{ detail.routeName }}（{{ detail.routeId }} / 版本
          {{ detail.routeVersionId }}）</el-descriptions-item
        >
        <el-descriptions-item label="垃圾类别">{{
          wasteLabels[detail.wasteType] || detail.wasteType
        }}</el-descriptions-item>
        <el-descriptions-item label="车辆">{{
          vehicleLabel(detail.vehicleId)
        }}</el-descriptions-item>
        <el-descriptions-item label="星期">{{ weekLabel(detail.weekMask) }}</el-descriptions-item>
        <el-descriptions-item label="时间窗口">{{ timeWindow(detail) }}</el-descriptions-item>
        <el-descriptions-item label="有效期"
          >{{ detail.validFrom }} 至 {{ detail.validTo || '无上限' }}</el-descriptions-item
        >
        <el-descriptions-item label="操作人">{{ detail.actorId }}</el-descriptions-item>
        <el-descriptions-item label="操作时间">{{
          displayTime(detail.actedAt)
        }}</el-descriptions-item>
      </el-descriptions>
      <el-divider content-position="left">版本历史</el-divider>
      <el-table :data="versions" max-height="300">
        <el-table-column prop="version" label="版本" width="70" />
        <el-table-column prop="versionId" label="版本编号" width="110" />
        <el-table-column label="状态" width="80"
          ><template #default="{ row }">{{
            row.enabled ? '启用' : '停用'
          }}</template></el-table-column
        >
        <el-table-column prop="name" label="名称" min-width="150" />
        <el-table-column label="星期" width="130"
          ><template #default="{ row }">{{ weekLabel(row.weekMask) }}</template></el-table-column
        >
        <el-table-column label="时间窗口" width="140"
          ><template #default="{ row }">{{ timeWindow(row) }}</template></el-table-column
        >
        <el-table-column prop="reason" label="原因" show-overflow-tooltip />
        <el-table-column label="操作" width="80"
          ><template #default="{ row }"
            ><el-button link type="primary" @click="selectVersion(row.versionId)"
              >查看</el-button
            ></template
          ></el-table-column
        >
      </el-table>
    </template>
  </el-dialog>
  <ScheduleVersionDialog ref="dialog" @saved="load" />
</template>

<script setup lang="ts">
import { ElMessageBox } from 'element-plus'
import {
  CollectionTemplateApi,
  type ScheduleDetail,
  type ScheduleSummary,
  type ScheduleVersionSummary
} from '@/api/sanitation/collection/templates'
import { ArchiveApi as ProjectApi, type ArchiveRow } from '@/api/sanitation/project'
import { ArchiveApi as VehicleApi } from '@/api/sanitation/vehicle'
import ScheduleVersionDialog from './ScheduleVersionDialog.vue'
import { displayTime } from './labels'

defineOptions({ name: 'SanitationCollectionSchedule' })

const wasteLabels: Record<string, string> = {
  OTHER: '其他垃圾',
  KITCHEN: '厨余垃圾',
  RECYCLABLE: '可回收物',
  HAZARDOUS: '有害垃圾'
}
const weekOptions = [
  { label: '周一', bit: 1 },
  { label: '周二', bit: 2 },
  { label: '周三', bit: 4 },
  { label: '周四', bit: 8 },
  { label: '周五', bit: 16 },
  { label: '周六', bit: 32 },
  { label: '周日', bit: 64 }
]
const projects = ref<ArchiveRow[]>([])
const vehicles = ref<ArchiveRow[]>([])
const rows = ref<ScheduleSummary[]>([])
const total = ref(0)
const loading = ref(false)
const detailVisible = ref(false)
const detail = ref<ScheduleDetail>()
const versions = ref<ScheduleVersionSummary[]>([])
const dialog = ref<InstanceType<typeof ScheduleVersionDialog>>()
const query = reactive({
  projectId: '',
  enabled: undefined as number | undefined,
  name: '',
  pageNo: 1,
  pageSize: 20
})
const vehicleMap = computed(() => {
  const map: Record<string, string> = {}
  for (const vehicle of vehicles.value) {
    const id = String(vehicle.vehicleId ?? vehicle.id)
    const label = vehicle.plateNumber ?? vehicle.vehicleCode
    map[id] = label ? `${label}（${id}）` : id
  }
  return map
})
function vehicleLabel(id: string) {
  return vehicleMap.value[id] || id
}
function weekLabel(mask: number) {
  if (mask === 127) return '每天'
  return weekOptions
    .filter((day) => (mask & day.bit) !== 0)
    .map((day) => day.label)
    .join('、')
}
function timeWindow(row: { startTime: string; endTime: string; endDayOffset: number }) {
  return `${row.startTime}–${row.endDayOffset ? '次日 ' : ''}${row.endTime}`
}
async function loadProjects() {
  projects.value = (await ProjectApi.page({ pageNo: 1, pageSize: 100, status: 0 })).list
  if (!query.projectId && projects.value.length) query.projectId = String(projects.value[0].id)
}
async function loadVehicles() {
  if (!query.projectId) return
  vehicles.value = (
    await VehicleApi.page({ pageNo: 1, pageSize: 100, projectId: query.projectId, status: 0 })
  ).list
}
async function load() {
  if (!query.projectId) {
    rows.value = []
    total.value = 0
    return
  }
  loading.value = true
  try {
    const page = await CollectionTemplateApi.schedulePage({
      projectId: query.projectId,
      enabled: query.enabled,
      name: query.name.trim() || undefined,
      pageNo: query.pageNo,
      pageSize: query.pageSize
    })
    rows.value = page.list
    total.value = page.total
  } finally {
    loading.value = false
  }
}
function search() {
  query.pageNo = 1
  void loadVehicles()
  void load()
}
async function openDetail(row: ScheduleSummary) {
  const [current, history] = await Promise.all([
    CollectionTemplateApi.scheduleGet({ projectId: row.projectId, id: row.id }),
    CollectionTemplateApi.scheduleVersions({
      projectId: row.projectId,
      id: row.id,
      pageNo: 1,
      pageSize: 100
    })
  ])
  detail.value = current
  versions.value = history.list
  detailVisible.value = true
}
async function selectVersion(versionId: string) {
  if (!detail.value) return
  detail.value = await CollectionTemplateApi.scheduleGet({
    projectId: detail.value.projectId,
    id: detail.value.id,
    versionId
  })
}
async function toggle(row: ScheduleSummary) {
  const action = row.enabled ? '停用' : '启用'
  const answer = await ElMessageBox.prompt(
    `确认${action}班次 ${row.name}？将追加不可变版本。`,
    `${action}班次`,
    {
      inputValidator: (value) => !!value?.trim() && value.trim().length <= 512
    }
  )
  await CollectionTemplateApi.scheduleSetEnabled({
    projectId: row.projectId,
    requestId: crypto.randomUUID(),
    id: row.id,
    expectedVersion: row.currentVersion,
    enabled: row.enabled ? 0 : 1,
    reason: answer.value.trim()
  })
  await load()
}
onMounted(async () => {
  await loadProjects()
  await Promise.all([loadVehicles(), load()])
})
</script>
