<template>
  <ContentWrap title="异常事件管理">
    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="查询登记时观察到的异常事件及其处置历史。事件状态与来源业务事实独立；关闭事件不会自动修复、修改或回写原业务记录。"
    />
    <el-alert
      v-if="!queryPermitted"
      class="mt-12px"
      type="warning"
      :closable="false"
      title="当前账号没有异常查询权限，不发起事件请求。"
    />
    <template v-else>
      <el-alert
        v-if="!allowedSourceTypes.length"
        class="mt-12px"
        type="warning"
        :closable="false"
        title="当前账号没有来源查询权限，无法查看对应来源事件。"
      />
      <el-form v-else inline class="mt-16px" @submit.prevent="runQuery">
        <el-form-item label="项目" required>
          <el-select
            v-if="projectSelectable && projects.length"
            v-model="query.projectId"
            filterable
            clearable
            class="w-260px"
            placeholder="选择授权项目"
          >
            <el-option
              v-for="project in projects"
              :key="project.id"
              :label="project.label"
              :value="project.id"
            />
          </el-select>
          <el-input
            v-else
            v-model.trim="query.projectId"
            clearable
            maxlength="19"
            inputmode="numeric"
            placeholder="项目编号"
            class="w-220px"
          />
        </el-form-item>
        <el-form-item label="来源类型" required>
          <el-select v-model="query.sourceType" class="w-160px">
            <el-option
              v-for="type in allowedSourceTypes"
              :key="type"
              :label="sourceTypeLabels[type]"
              :value="type"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="起日（含）" required>
          <el-date-picker
            v-model="query.from"
            type="date"
            value-format="YYYY-MM-DD"
            format="YYYY-MM-DD"
            class="w-150px"
            :clearable="false"
          />
        </el-form-item>
        <el-form-item label="止日（不含）" required>
          <el-date-picker
            v-model="query.to"
            type="date"
            value-format="YYYY-MM-DD"
            format="YYYY-MM-DD"
            class="w-150px"
            :clearable="false"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable placeholder="全部" class="w-150px">
            <el-option
              v-for="(label, index) in statusLabels"
              :key="label"
              :label="label"
              :value="index"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="异常类型">
          <el-select v-model="query.exceptionType" clearable placeholder="全部" class="w-190px">
            <el-option
              v-for="type in exceptionTypes"
              :key="type"
              :label="exceptionTypeLabels[type]"
              :value="type"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="每页">
          <el-select v-model="query.pageSize" class="w-100px" @change="search">
            <el-option :value="20" label="20" />
            <el-option :value="50" label="50" />
            <el-option :value="100" label="100" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" native-type="submit" :loading="loading">查询事件</el-button>
          <el-button v-if="canCreate" @click="openManual">人工登记</el-button>
        </el-form-item>
      </el-form>
      <div v-if="projectNotice" class="mt-8px text-13px text-orange-600">{{ projectNotice }}</div>
      <div v-if="pagingNotice" class="mt-8px text-13px text-orange-600">{{ pagingNotice }}</div>
    </template>
  </ContentWrap>

  <ContentWrap v-if="queryPermitted && allowedSourceTypes.length">
    <el-table v-loading="loading" :data="rows" row-key="id">
      <el-table-column prop="id" label="事件编号" width="105" />
      <el-table-column label="来源类型" width="105">
        <template #default="{ row }">{{ sourceTypeLabels[row.sourceType] }}</template>
      </el-table-column>
      <el-table-column label="来源编号" width="105">
        <template #default="{ row }">{{ row.sourceId ?? '—' }}</template>
      </el-table-column>
      <el-table-column label="异常类型" min-width="170">
        <template #default="{ row }">
          {{ exceptionTypeLabels[row.exceptionType] ?? row.exceptionType }}
        </template>
      </el-table-column>
      <el-table-column prop="title" label="标题" min-width="180" />
      <el-table-column label="严重度" width="85">
        <template #default="{ row }">{{ severityLabels[row.severity] }}</template>
      </el-table-column>
      <el-table-column label="状态" width="130">
        <template #default="{ row }">{{ statusLabels[row.status] }}</template>
      </el-table-column>
      <el-table-column prop="version" label="版本" width="70" />
      <el-table-column label="观察时间（上海）" width="180">
        <template #default="{ row }">{{ shanghaiTime(row.observedAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row)">详情与处置</el-button>
        </template>
      </el-table-column>
    </el-table>
    <Pagination
      v-model:page="query.pageNo"
      v-model:limit="query.pageSize"
      :total="total"
      @pagination="loadEvents"
    />
    <el-empty v-if="loaded && !rows.length && !loading" description="所选范围没有异常事件" />
  </ContentWrap>

  <Dialog v-model="manualVisible" title="人工登记现场运营问题" width="680px">
    <el-form label-width="90px">
      <el-form-item label="项目编号" required>
        <el-input
          v-model.trim="manualForm.projectId"
          maxlength="19"
          inputmode="numeric"
          @input="manualChanged"
        />
      </el-form-item>
      <el-form-item label="标题" required>
        <el-input
          v-model="manualForm.title"
          maxlength="128"
          show-word-limit
          @input="manualChanged"
        />
      </el-form-item>
      <el-form-item label="描述" required>
        <el-input
          v-model="manualForm.description"
          type="textarea"
          :rows="4"
          maxlength="512"
          show-word-limit
          @input="manualChanged"
        />
      </el-form-item>
      <el-form-item label="严重度" required>
        <el-select v-model="manualForm.severity" class="w-180px" @change="manualChanged">
          <el-option :value="1" :label="severityLabels[1]" />
          <el-option :value="2" :label="severityLabels[2]" />
          <el-option :value="3" :label="severityLabels[3]" />
        </el-select>
      </el-form-item>
    </el-form>
    <el-alert
      type="info"
      :closable="false"
      title="人工登记不对应称重、任务或交付事实，不参与来源异常去重，也不会自动评价违规。"
    />
    <template #footer>
      <el-button @click="manualVisible = false">取消</el-button>
      <el-button
        type="primary"
        :loading="manualSubmitting"
        :disabled="!validManual"
        @click="submitManual"
      >
        人工登记
      </el-button>
    </template>
  </Dialog>

  <ExceptionDetail ref="detail" @updated="refreshAfterEventChange" />
</template>

<script setup lang="ts">
import { ArchiveApi } from '@/api/sanitation/project'
import { checkPermi } from '@/utils/permission'
import {
  ExceptionCaseApi,
  exceptionTypeLabels,
  newRequestId,
  severityLabels,
  sourceTypeLabels,
  statusLabels,
  type EventRow,
  type ExceptionType,
  type SourceType
} from '@/api/sanitation/exceptioncase'
import ExceptionDetail from '../ExceptionDetail.vue'

defineOptions({ name: 'SanitationExceptionEvents' })

const query = reactive<{
  projectId: string
  sourceType: SourceType | ''
  from: string
  to: string
  status?: number
  exceptionType?: ExceptionType
  pageNo: number
  pageSize: number
}>({
  projectId: '',
  sourceType: '',
  from: shanghaiDay(-6),
  to: shanghaiDay(1),
  status: undefined,
  exceptionType: undefined,
  pageNo: 1,
  pageSize: 20
})
const projects = ref<Array<{ id: string; label: string }>>([])
const projectSelectable = ref(false)
const projectNotice = ref('')
const pagingNotice = ref('')
const rows = ref<EventRow[]>([])
const total = ref(0)
const loading = ref(false)
const loaded = ref(false)
const detail = ref<InstanceType<typeof ExceptionDetail>>()
const manualVisible = ref(false)
const manualSubmitting = ref(false)
const manualForm = reactive({
  projectId: '',
  title: '',
  description: '',
  severity: 1,
  requestId: ''
})
const message = useMessage()
let disposed = false
let generation = 0

const queryPermitted = computed(() => checkPermi(['sanitation:exception:query']))
const canCreate = computed(
  () => queryPermitted.value && checkPermi(['sanitation:exception:create'])
)
const allowedSourceTypes = computed<SourceType[]>(() => {
  if (!queryPermitted.value) return []
  const types: SourceType[] = ['MANUAL']
  if (
    checkPermi(['sanitation:weighing:query']) &&
    checkPermi(['sanitation:weighing-review:query'])
  ) {
    types.push('WEIGHING')
  }
  if (checkPermi(['sanitation:collection:query'])) types.push('TASK', 'TASK_POINT')
  if (
    checkPermi(['sanitation:delivery:query']) &&
    checkPermi(['sanitation:weighing:query']) &&
    checkPermi(['sanitation:weighing-review:query'])
  ) {
    types.push('DELIVERY')
  }
  return types
})
const exceptionTypes = computed<ExceptionType[]>(() => {
  switch (query.sourceType) {
    case 'WEIGHING':
      return ['WEIGHING_NEEDS_EVIDENCE', 'WEIGHING_QUALITY', 'WEIGHING_UNRESOLVED']
    case 'TASK':
      return ['TASK_OVERDUE']
    case 'TASK_POINT':
      return ['TASK_POINT_INCOMPLETE']
    case 'DELIVERY':
      return ['DELIVERY_UNCOMPUTABLE', 'DELIVERY_DIFFERENCE']
    case 'MANUAL':
      return ['MANUAL']
    default:
      return []
  }
})
const validProject = computed(() => validId(query.projectId))
const validWindow = computed(() => validDateWindow(query.from, query.to))
const canQuery = computed(
  () =>
    queryPermitted.value &&
    allowedSourceTypes.value.includes(query.sourceType as SourceType) &&
    validProject.value &&
    validWindow.value
)
const validManual = computed(
  () =>
    validId(manualForm.projectId) &&
    textLength(manualForm.title) >= 1 &&
    textLength(manualForm.title) <= 128 &&
    textLength(manualForm.description) >= 1 &&
    textLength(manualForm.description) <= 512 &&
    manualForm.severity >= 1 &&
    manualForm.severity <= 3 &&
    !!manualForm.requestId
)

watch(
  allowedSourceTypes,
  (types) => {
    if (!query.sourceType || !types.includes(query.sourceType as SourceType)) {
      query.sourceType = types[0] ?? ''
      query.exceptionType = undefined
    }
  },
  { immediate: true }
)

watch(
  () => query.sourceType,
  () => {
    if (query.exceptionType && !exceptionTypes.value.includes(query.exceptionType)) {
      query.exceptionType = undefined
    }
  }
)

watch(
  () => [query.projectId, query.sourceType, query.from, query.to].join('|'),
  () => {
    generation += 1
    loaded.value = false
    rows.value = []
    total.value = 0
  }
)

async function loadProjects() {
  if (!checkPermi(['sanitation:project:query'])) return
  try {
    const page = await ArchiveApi.page({ pageNo: 1, pageSize: 100 })
    if (disposed) return
    if (Number(page.total) > page.list.length) {
      projectNotice.value = '授权项目超过 100 条，请手工输入项目编号，避免遗漏。'
      return
    }
    const options = page.list.flatMap((row) => {
      const id = String(row.id)
      if (!validId(id)) return []
      return [{ id, label: `${String(row.projectName ?? id)}（${id}）` }]
    })
    if (options.length) {
      projects.value = options
      projectSelectable.value = true
    }
  } catch {
    projectSelectable.value = false
  }
}

function search() {
  query.pageNo = 1
  return runQuery()
}

async function runQuery() {
  if (!canQuery.value) {
    if (!validProject.value) message.warning('请输入有效的项目编号')
    else if (!validWindow.value) message.warning('日期窗口须左闭右开且最多 31 天')
    else if (!allowedSourceTypes.value.length) message.warning('当前账号没有来源查询权限')
    return
  }
  query.pageNo = 1
  await loadEvents()
}

async function loadEvents() {
  if (!canQuery.value) return
  const ticket = ++generation
  const parameters = {
    projectId: query.projectId.trim(),
    sourceType: query.sourceType as SourceType,
    from: query.from,
    to: query.to,
    status: query.status,
    exceptionType: query.exceptionType,
    pageNo: query.pageNo,
    pageSize: query.pageSize
  }
  loading.value = true
  try {
    const page = await ExceptionCaseApi.page(parameters)
    if (ticket !== generation || disposed) return
    rows.value = page.list
    total.value = page.total
    loaded.value = true
    pagingNotice.value =
      Number(page.total) > 9007199254740991 ? '事件总数超过浏览器安全整数范围，请缩小查询范围。' : ''
  } catch {
    if (ticket === generation) {
      rows.value = []
      total.value = 0
      loaded.value = false
    }
  } finally {
    if (ticket === generation) loading.value = false
  }
}

function openDetail(row: EventRow) {
  detail.value?.open(row.projectId, row.id)
}

function refreshAfterEventChange() {
  if (loaded.value && canQuery.value) void loadEvents()
}

function openManual() {
  manualForm.projectId = validId(query.projectId) ? query.projectId.trim() : ''
  manualForm.title = ''
  manualForm.description = ''
  manualForm.severity = 1
  manualForm.requestId = newRequestId()
  manualVisible.value = true
}

function manualChanged() {
  if (!manualSubmitting.value) manualForm.requestId = newRequestId()
}

async function submitManual() {
  if (!validManual.value) return
  manualSubmitting.value = true
  try {
    const result = await ExceptionCaseApi.create({
      projectId: manualForm.projectId.trim(),
      sourceType: 'MANUAL',
      requestId: manualForm.requestId,
      title: manualForm.title.trim(),
      description: manualForm.description.trim(),
      severity: manualForm.severity
    })
    manualVisible.value = false
    message.success(`人工异常事件 #${result.id} 已登记`)
    if (query.sourceType === 'MANUAL' && validProject.value && query.projectId.trim() === manualForm.projectId.trim()) {
      await loadEvents()
    }
    detail.value?.open(manualForm.projectId.trim(), result.id)
  } catch {
    // Keep requestId for a retry of the exact same action.
  } finally {
    manualSubmitting.value = false
  }
}

function validId(value: string) {
  const normalized = String(value ?? '').trim()
  if (!/^[1-9][0-9]{0,18}$/.test(normalized)) return false
  try {
    return BigInt(normalized) <= 9223372036854775807n
  } catch {
    return false
  }
}

function validDateWindow(from: string, to: string) {
  const start = dateMillis(from)
  const end = dateMillis(to)
  if (start === null || end === null || end <= start) return false
  const days = (end - start) / 86_400_000
  return Number.isInteger(days) && days >= 1 && days <= 31
}

function dateMillis(value: string) {
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(value ?? '')
  if (!match) return null
  const year = Number(match[1])
  const month = Number(match[2])
  const day = Number(match[3])
  const valueMillis = Date.UTC(year, month - 1, day)
  const parsed = new Date(valueMillis)
  if (
    parsed.getUTCFullYear() !== year ||
    parsed.getUTCMonth() !== month - 1 ||
    parsed.getUTCDate() !== day
  ) {
    return null
  }
  return valueMillis
}

function shanghaiDay(offset: number) {
  return new Date(Date.now() + 8 * 3_600_000 + offset * 86_400_000).toISOString().slice(0, 10)
}

function shanghaiTime(value: string) {
  return new Intl.DateTimeFormat('zh-CN', {
    dateStyle: 'short',
    timeStyle: 'medium',
    timeZone: 'Asia/Shanghai'
  }).format(new Date(value))
}

function textLength(value: string) {
  return Array.from((value ?? '').trim()).length
}

onMounted(loadProjects)
onBeforeUnmount(() => {
  disposed = true
  generation += 1
})
</script>
