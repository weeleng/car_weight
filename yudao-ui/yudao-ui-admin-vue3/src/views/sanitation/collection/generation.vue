<template>
  <ContentWrap>
    <el-form :model="query" inline>
      <el-form-item label="项目">
        <el-select
          v-model="query.projectId"
          filterable
          style="min-width: 220px"
          @change="scopeChanged"
        >
          <el-option
            v-for="p in projects"
            :key="p.id"
            :value="String(p.id)"
            :label="String(p.projectName)"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="作业日期">
        <el-date-picker
          v-model="query.workDate"
          type="date"
          value-format="YYYY-MM-DD"
          @change="scopeChanged"
        />
      </el-form-item>
      <el-button type="primary" @click="scopeChanged">查询预览</el-button>
    </el-form>
  </ContentWrap>

  <el-tabs v-model="activeTab" @tab-change="tabChanged">
    <el-tab-pane label="按日预览与生成" name="preview">
      <ContentWrap>
        <div class="mb-3 flex flex-wrap items-center gap-3">
          <span>已选择 {{ selectedRows.length }} 个班次，共 {{ selectedPointCount }} 个对象</span>
          <el-button
            v-if="canGenerate"
            type="primary"
            :disabled="!selectedRows.length"
            @click="openGenerate"
            >生成草稿计划</el-button
          >
          <el-button @click="loadPreview">刷新预览</el-button>
          <el-tag v-if="lastPlanId" type="success"
            >最近生成计划 {{ lastPlanId }}（草稿，未发布）</el-tag
          >
          <el-button v-if="lastPlanId" link type="primary" @click="viewPlan(lastPlanId)"
            >查看原计划</el-button
          >
        </div>
        <el-alert
          v-if="!canGenerate"
          type="warning"
          :closable="false"
          class="mb-3"
          title="当前账号缺少预览与生成所需的完整权限，不能提交生成。"
        />
        <el-table
          ref="previewTable"
          v-loading="previewLoading"
          :data="previewRows"
          :row-key="previewRowKey"
          @select="onRowSelect"
          @select-all="onSelectAll"
        >
          <el-table-column
            type="selection"
            width="48"
            :reserve-selection="true"
            :selectable="isSelectable"
          />
          <el-table-column prop="scheduleName" label="班次" min-width="170" />
          <el-table-column prop="scheduleVersionId" label="班次版本" width="110" />
          <el-table-column prop="routeName" label="线路" min-width="160" />
          <el-table-column label="车辆" min-width="140"
            ><template #default="{ row }">{{
              row.plate ? `${row.plate}（${row.vehicleId}）` : row.vehicleId
            }}</template></el-table-column
          >
          <el-table-column label="垃圾类别" width="100"
            ><template #default="{ row }">{{
              wasteLabels[row.wasteType] || row.wasteType
            }}</template></el-table-column
          >
          <el-table-column label="上海窗口" min-width="230"
            ><template #default="{ row }"
              >{{ displayTime(row.plannedStart) }} 至 {{ displayTime(row.plannedEnd) }}</template
            ></el-table-column
          >
          <el-table-column prop="pointCount" label="对象数" width="80" />
          <el-table-column label="状态" width="105"
            ><template #default="{ row }"
              ><el-tag :type="statusType(row.status)">{{
                statusLabels[row.status] || row.status
              }}</el-tag></template
            ></el-table-column
          >
          <el-table-column label="原因/来源" min-width="190">
            <template #default="{ row }">
              <span>{{ reasonLabels[row.reasonCode] || row.reasonCode }}</span>
              <el-button
                v-if="row.generationId"
                link
                type="primary"
                class="ml-2"
                @click="viewGeneration(row.generationId)"
                >来源 {{ row.generationId }}</el-button
              >
            </template>
          </el-table-column>
        </el-table>
        <Pagination
          v-model:page="previewPageNo"
          v-model:limit="previewPageSize"
          :total="previewTotal"
          @pagination="loadPreview"
        />
      </ContentWrap>
    </el-tab-pane>

    <el-tab-pane label="生成来源记录" name="records">
      <ContentWrap>
        <el-form :model="recordFilters" inline>
          <el-form-item label="作业日期"
            ><el-date-picker
              v-model="recordFilters.workDate"
              type="date"
              value-format="YYYY-MM-DD"
              clearable
          /></el-form-item>
          <el-form-item label="班次编号"
            ><el-input v-model="recordFilters.scheduleId" clearable
          /></el-form-item>
          <el-form-item label="计划编号"
            ><el-input v-model="recordFilters.planId" clearable
          /></el-form-item>
          <el-form-item label="任务编号"
            ><el-input v-model="recordFilters.taskId" clearable
          /></el-form-item>
          <el-form-item label="请求编号"
            ><el-input v-model="recordFilters.requestId" clearable style="width: 300px"
          /></el-form-item>
          <el-button type="primary" @click="searchRecords">查询</el-button>
        </el-form>
        <el-alert
          type="info"
          :closable="false"
          class="mb-3"
          title="生成记录是不可变来源，不代表当前任务状态；任务后续状态请查看原 G17 计划/任务。"
        />
        <el-table v-loading="recordLoading" :data="recordRows" row-key="id">
          <el-table-column prop="id" label="来源编号" width="105" />
          <el-table-column prop="workDate" label="作业日期" width="115" />
          <el-table-column prop="scheduleId" label="班次编号" width="105" />
          <el-table-column prop="scheduleName" label="班次名称" min-width="150" />
          <el-table-column prop="routeName" label="线路名称" min-width="150" />
          <el-table-column prop="planId" label="原计划" width="100" />
          <el-table-column prop="taskId" label="原任务" width="100" />
          <el-table-column
            prop="requestId"
            label="请求编号"
            min-width="270"
            show-overflow-tooltip
          />
          <el-table-column label="生成时间" width="180"
            ><template #default="{ row }">{{
              displayTime(row.generatedAt)
            }}</template></el-table-column
          >
          <el-table-column label="操作" width="100"
            ><template #default="{ row }"
              ><el-button link type="primary" @click="viewPlan(row.planId, row.workDate)"
                >查看原计划</el-button
              ></template
            ></el-table-column
          >
        </el-table>
        <Pagination
          v-model:page="recordFilters.pageNo"
          v-model:limit="recordFilters.pageSize"
          :total="recordTotal"
          @pagination="loadRecords"
        />
      </ContentWrap>
    </el-tab-pane>
  </el-tabs>

  <el-dialog v-model="generateVisible" title="生成草稿计划" width="620px">
    <el-alert
      type="info"
      :closable="false"
      class="mb-3"
      title="只生成一份草稿计划及待执行任务，不发布、不自动调度。"
    />
    <el-descriptions border :column="2" class="mb-3">
      <el-descriptions-item label="作业日期">{{ query.workDate }}</el-descriptions-item>
      <el-descriptions-item label="已选班次">{{ selectedRows.length }}</el-descriptions-item>
      <el-descriptions-item label="对象总数">{{ selectedPointCount }}</el-descriptions-item>
      <el-descriptions-item label="项目编号">{{ query.projectId }}</el-descriptions-item>
    </el-descriptions>
    <el-form :model="generateForm" label-width="95px">
      <el-form-item label="计划名称" required
        ><el-input v-model="generateForm.planName" maxlength="128"
      /></el-form-item>
      <el-form-item label="备注"
        ><el-input v-model="generateForm.remark" maxlength="512"
      /></el-form-item>
      <el-form-item label="操作说明"
        ><el-input v-model="generateForm.reason" maxlength="512"
      /></el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="generateVisible = false">取消</el-button>
      <el-button type="primary" :loading="generating" @click="submitGenerate"
        >确认生成草稿</el-button
      >
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { checkPermi } from '@/utils/permission'
import {
  CollectionTemplateApi,
  type GenerationRow,
  type PreviewRow
} from '@/api/sanitation/collection/templates'
import { ArchiveApi as ProjectApi, type ArchiveRow } from '@/api/sanitation/project'
import { businessDate, displayTime } from './labels'
import { useRouter } from 'vue-router'

defineOptions({ name: 'SanitationCollectionGeneration' })

const requiredPermissions = [
  'sanitation:collection:route-query',
  'sanitation:collection:schedule-query',
  'sanitation:collection:generation-query',
  'sanitation:collection:generate',
  'sanitation:collection:plan',
  'sanitation:collection:dispatch',
  'sanitation:collection:query'
]
const canGenerate = computed(() => requiredPermissions.every((p) => checkPermi([p])))
const wasteLabels: Record<string, string> = {
  OTHER: '其他垃圾',
  KITCHEN: '厨余垃圾',
  RECYCLABLE: '可回收物',
  HAZARDOUS: '有害垃圾'
}
const statusLabels: Record<string, string> = {
  READY: '可生成',
  BLOCKED: '不可选',
  GENERATED: '已生成',
  STALE: '需刷新'
}
const reasonLabels: Record<string, string> = {
  OK: '校验通过',
  ALREADY_GENERATED: '本日已生成',
  ROUTE_DISABLED_OR_INVALID: '线路已停用或版本无效',
  VEHICLE_UNAVAILABLE_OR_WRONG_CATEGORY: '车辆不可用或类别不符',
  POINT_UNAVAILABLE: '收运对象不可用',
  TIME_CONFLICT: '车辆时间冲突',
  DATE_OR_VERSION_CHANGED: '日期或版本已变化，请刷新'
}
const router = useRouter()
const projects = ref<ArchiveRow[]>([])
const activeTab = ref('preview')
const query = reactive({ projectId: '', workDate: businessDate() })
const previewRows = ref<PreviewRow[]>([])
const previewTotal = ref(0)
const previewPageNo = ref(1)
const previewPageSize = ref(50)
const previewLoading = ref(false)
const previewTable = ref()
const selectedMap = reactive(new Map<string, PreviewRow>())
const selectedRows = computed(() =>
  Array.from(selectedMap.values()).sort((a, b) => a.scheduleId.localeCompare(b.scheduleId))
)
const selectedPointCount = computed(() =>
  selectedRows.value.reduce((sum, row) => sum + row.pointCount, 0)
)
const lastPlanId = ref('')
const generateVisible = ref(false)
const generating = ref(false)
const generateRequestId = ref('')
const generateRequestKey = ref('')
const generateForm = reactive({ planName: '', remark: '', reason: '' })
const recordFilters = reactive({
  workDate: businessDate(),
  scheduleId: '',
  planId: '',
  taskId: '',
  requestId: '',
  pageNo: 1,
  pageSize: 20
})
const recordRows = ref<GenerationRow[]>([])
const recordTotal = ref(0)
const recordLoading = ref(false)

function previewRowKey(row: PreviewRow) {
  return `${row.scheduleId}:${row.scheduleVersionId}:${row.routeVersionId}`
}
function statusType(status: PreviewRow['status']) {
  return status === 'READY'
    ? 'success'
    : status === 'BLOCKED'
      ? 'danger'
      : status === 'STALE'
        ? 'warning'
        : 'info'
}
function isSelectable(row: PreviewRow) {
  return canGenerate.value && row.status === 'READY'
}
function onRowSelect(selection: PreviewRow[], row: PreviewRow) {
  const key = previewRowKey(row)
  if (selection.some((item) => previewRowKey(item) === key) && row.status === 'READY')
    selectedMap.set(key, row)
  else selectedMap.delete(key)
}
function onSelectAll(selection: PreviewRow[]) {
  const current = previewRows.value.filter((row) => row.status === 'READY')
  const selectedKeys = new Set(selection.map(previewRowKey))
  const anySelected = current.some((row) => selectedKeys.has(previewRowKey(row)))
  for (const row of current) {
    if (anySelected) selectedMap.set(previewRowKey(row), row)
    else selectedMap.delete(previewRowKey(row))
  }
}
async function loadProjects() {
  projects.value = (await ProjectApi.page({ pageNo: 1, pageSize: 100, status: 0 })).list
  if (!query.projectId && projects.value.length) query.projectId = String(projects.value[0].id)
}
async function loadPreview() {
  if (!query.projectId || !query.workDate) return
  previewLoading.value = true
  try {
    const page = await CollectionTemplateApi.generationPreview({
      projectId: query.projectId,
      workDate: query.workDate,
      pageNo: previewPageNo.value,
      pageSize: previewPageSize.value
    })
    previewRows.value = page.list
    previewTotal.value = page.total
  } finally {
    previewLoading.value = false
  }
}
function scopeChanged() {
  previewPageNo.value = 1
  recordFilters.workDate = query.workDate
  recordFilters.pageNo = 1
  selectedMap.clear()
  previewTable.value?.clearSelection()
  lastPlanId.value = ''
  void loadPreview()
}
function openGenerate() {
  if (!selectedRows.value.length) return
  Object.assign(generateForm, { planName: '', remark: '', reason: '' })
  generateRequestId.value = ''
  generateRequestKey.value = ''
  generateVisible.value = true
}
function generationIdentity() {
  return JSON.stringify({
    projectId: query.projectId,
    workDate: query.workDate,
    planName: generateForm.planName.trim(),
    remark: generateForm.remark.trim(),
    reason: generateForm.reason.trim(),
    selections: selectedRows.value.map((row) => ({
      scheduleId: row.scheduleId,
      scheduleVersionId: row.scheduleVersionId,
      routeVersionId: row.routeVersionId
    }))
  })
}
async function submitGenerate() {
  if (!generateForm.planName.trim()) {
    useMessage().warning('请输入计划名称')
    return
  }
  const key = generationIdentity()
  if (generateRequestKey.value !== key || !generateRequestId.value) {
    generateRequestKey.value = key
    generateRequestId.value = crypto.randomUUID()
  }
  generating.value = true
  try {
    const result = await CollectionTemplateApi.generationGenerate({
      projectId: query.projectId,
      requestId: generateRequestId.value,
      workDate: query.workDate,
      planName: generateForm.planName.trim(),
      remark: generateForm.remark.trim() || undefined,
      reason: generateForm.reason.trim() || undefined,
      selections: selectedRows.value.map((row) => ({
        scheduleId: row.scheduleId,
        scheduleVersionId: row.scheduleVersionId,
        routeVersionId: row.routeVersionId
      }))
    })
    generateVisible.value = false
    generateRequestId.value = ''
    generateRequestKey.value = ''
    lastPlanId.value = result.id
    selectedMap.clear()
    previewTable.value?.clearSelection()
    useMessage().success(`已生成草稿计划 ${result.id}，尚未发布`)
    await loadPreview()
    if (activeTab.value === 'records') await loadRecords()
  } finally {
    generating.value = false
  }
}
function searchRecords() {
  recordFilters.pageNo = 1
  void loadRecords()
}
async function loadRecords() {
  const hasFilter = !!(
    recordFilters.workDate ||
    recordFilters.scheduleId.trim() ||
    recordFilters.planId.trim() ||
    recordFilters.taskId.trim() ||
    recordFilters.requestId.trim()
  )
  if (!hasFilter) {
    useMessage().warning('生成来源查询至少填写日期或一个编号')
    return
  }
  recordLoading.value = true
  try {
    const page = await CollectionTemplateApi.generationPage({
      projectId: query.projectId,
      workDate: recordFilters.workDate || undefined,
      scheduleId: recordFilters.scheduleId.trim() || undefined,
      planId: recordFilters.planId.trim() || undefined,
      taskId: recordFilters.taskId.trim() || undefined,
      requestId: recordFilters.requestId.trim() || undefined,
      pageNo: recordFilters.pageNo,
      pageSize: recordFilters.pageSize
    })
    recordRows.value = page.list
    recordTotal.value = page.total
  } finally {
    recordLoading.value = false
  }
}
function tabChanged(name: string | number) {
  if (name === 'records') void loadRecords()
}
function viewPlan(planId: string, workDate = query.workDate) {
  void router.push({
    path: '/sanitation-archives/collection-plan',
    query: { projectId: query.projectId, planId, workDate }
  })
}
async function viewGeneration(id: string) {
  const source = await CollectionTemplateApi.generationGet({ projectId: query.projectId, id })
  recordFilters.workDate = source.workDate
  recordFilters.scheduleId = source.scheduleId
  recordFilters.planId = source.planId
  recordFilters.taskId = ''
  recordFilters.requestId = ''
  recordFilters.pageNo = 1
  activeTab.value = 'records'
  await loadRecords()
}

watch(activeTab, (tab) => {
  if (tab === 'records' && recordRows.value.length === 0) void loadRecords()
})
onMounted(async () => {
  await loadProjects()
  if (query.projectId) await loadPreview()
})
</script>
