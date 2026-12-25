<template>
  <ContentWrap title="异常待办">
    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="按需求查询现有业务事实，不运行全量扫描，也不自动创建工单。必须选择项目、单一来源类型和左闭右开日期窗口（含起日、不含止日）。"
    />
    <el-alert
      class="mt-12px"
      type="info"
      :closable="false"
      title="时间口径：称重按收件时间；任务按数据库 UTC 截止时间判断计划截止已过；任务对象按上海自然日；交付按最新有效修订的业务时间。正常待审核、运输中及待人工对账记录不自动视为异常。"
    />
    <el-alert
      v-if="!queryPermitted"
      class="mt-12px"
      type="warning"
      :closable="false"
      title="当前账号没有异常查询权限，不发起候选或事件请求。"
    />
    <template v-else>
      <el-alert
        v-if="!allowedCandidateTypes.length"
        class="mt-12px"
        type="warning"
        :closable="false"
        title="当前账号没有可查询的来源业务权限；仍可按权限进行人工现场登记。"
      />
      <el-form
        v-if="allowedCandidateTypes.length"
        inline
        class="mt-16px"
        @submit.prevent="runQuery"
      >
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
          <el-select v-model="query.sourceType" class="w-180px">
            <el-option
              v-for="type in allowedCandidateTypes"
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
        <el-form-item label="每页">
          <el-select v-model="query.pageSize" class="w-100px" @change="search">
            <el-option :value="20" label="20" />
            <el-option :value="50" label="50" />
            <el-option :value="100" label="100" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" native-type="submit" :loading="loading">查询候选</el-button>
          <el-button v-if="canCreate" @click="openManual">人工登记</el-button>
        </el-form-item>
      </el-form>
      <div v-else-if="canCreate" class="mt-12px">
        <el-button @click="openManual">人工登记</el-button>
      </div>
      <div v-if="projectNotice" class="mt-8px text-13px text-orange-600">{{ projectNotice }}</div>
      <div v-if="pagingNotice" class="mt-8px text-13px text-orange-600">{{ pagingNotice }}</div>
    </template>
  </ContentWrap>

  <ContentWrap v-if="queryPermitted && allowedCandidateTypes.length">
    <div class="mb-12px text-13px text-gray-500">
      候选分页上限为 100 条；每次查询获取新的只读快照。登记时服务器会重新核验来源摘要。
    </div>
    <el-table v-loading="loading" :data="rows" row-key="canonicalDigest">
      <el-table-column type="expand" width="48">
        <template #default="{ row }">
          <pre class="max-h-320px overflow-auto whitespace-pre-wrap break-all">{{
            JSON.stringify(row.sourceSnapshot, null, 2)
          }}</pre>
        </template>
      </el-table-column>
      <el-table-column label="来源类型" width="110">
        <template #default="{ row }">{{ sourceTypeLabels[row.sourceType] }}</template>
      </el-table-column>
      <el-table-column prop="sourceId" label="来源编号" width="110" />
      <el-table-column label="异常类型" min-width="170">
        <template #default="{ row }">
          {{ exceptionTypeLabels[row.exceptionType] ?? row.exceptionType }}
        </template>
      </el-table-column>
      <el-table-column prop="sourceVersion" label="来源版本" width="85" />
      <el-table-column label="业务时间（上海）" width="180">
        <template #default="{ row }">{{ shanghaiTime(row.sourceBusinessTime) }}</template>
      </el-table-column>
      <el-table-column prop="observedBasis" label="观察口径" min-width="210" />
      <el-table-column label="快照摘要" min-width="190">
        <template #default="{ row }">
          <span class="break-all">{{ row.canonicalDigest }}</span>
        </template>
      </el-table-column>
      <el-table-column label="活动事件" width="150">
        <template #default="{ row }">
          <el-button v-if="row.activeEventId" link type="primary" @click="openEvent(row)">
            查看 #{{ row.activeEventId }}
          </el-button>
          <span v-else>无</span>
        </template>
      </el-table-column>
      <el-table-column v-if="canCreate" label="操作" width="130" fixed="right">
        <template #default="{ row }">
          <el-button
            v-if="row.activeEventId"
            link
            type="primary"
            @click="openEvent(row)"
          >
            进入事件
          </el-button>
          <el-button v-else link type="primary" @click="openRegister(row)">登记事件</el-button>
        </template>
      </el-table-column>
    </el-table>
    <Pagination
      v-model:page="query.pageNo"
      v-model:limit="query.pageSize"
      :total="total"
      @pagination="loadCandidates"
    />
    <el-empty v-if="loaded && !rows.length && !loading" description="所选范围没有来源异常候选" />
  </ContentWrap>

  <Dialog v-model="registerVisible" title="登记来源异常事件" width="680px">
    <template v-if="registerCandidate">
      <el-descriptions border :column="2">
        <el-descriptions-item label="项目编号">
          {{ registerCandidate.projectId }}
        </el-descriptions-item>
        <el-descriptions-item label="来源">
          {{ sourceTypeLabels[registerCandidate.sourceType] }} #{{ registerCandidate.sourceId }}
        </el-descriptions-item>
        <el-descriptions-item label="异常类型">
          {{ exceptionTypeLabels[registerCandidate.exceptionType] }}
        </el-descriptions-item>
        <el-descriptions-item label="来源版本">
          {{ registerCandidate.sourceVersion }}
        </el-descriptions-item>
        <el-descriptions-item label="登记时来源摘要" :span="2">
          <span class="break-all">{{ registerCandidate.canonicalDigest }}</span>
        </el-descriptions-item>
      </el-descriptions>
      <el-form class="mt-16px" label-width="90px">
        <el-form-item label="标题" required>
          <el-input
            v-model="registerForm.title"
            maxlength="128"
            show-word-limit
            @input="registrationChanged"
          />
        </el-form-item>
        <el-form-item label="描述" required>
          <el-input
            v-model="registerForm.description"
            type="textarea"
            :rows="4"
            maxlength="512"
            show-word-limit
            @input="registrationChanged"
          />
        </el-form-item>
        <el-form-item label="严重度" required>
          <el-select v-model="registerForm.severity" class="w-180px" @change="registrationChanged">
            <el-option :value="1" :label="severityLabels[1]" />
            <el-option :value="2" :label="severityLabels[2]" />
            <el-option :value="3" :label="severityLabels[3]" />
          </el-select>
        </el-form-item>
      </el-form>
      <el-alert
        type="warning"
        :closable="false"
        title="登记只保存当前来源事实快照，不修正原业务数据；服务器将在登记事务内重新核验异常条件与摘要。"
      />
    </template>
    <template #footer>
      <el-button @click="registerVisible = false">取消</el-button>
      <el-button
        type="primary"
        :loading="registering"
        :disabled="!validRegistration"
        @click="submitRegistration"
      >
        登记事件
      </el-button>
    </template>
  </Dialog>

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
  type CandidateRow,
  type SourceType
} from '@/api/sanitation/exceptioncase'
import ExceptionDetail from '../ExceptionDetail.vue'

defineOptions({ name: 'SanitationExceptionCandidates' })

type CandidateSourceType = Exclude<SourceType, 'MANUAL'>

const query = reactive<{
  projectId: string
  sourceType: CandidateSourceType | ''
  from: string
  to: string
  pageNo: number
  pageSize: number
}>({
  projectId: '',
  sourceType: '',
  from: shanghaiDay(-6),
  to: shanghaiDay(1),
  pageNo: 1,
  pageSize: 20
})
const projects = ref<Array<{ id: string; label: string }>>([])
const projectSelectable = ref(false)
const projectNotice = ref('')
const pagingNotice = ref('')
const rows = ref<CandidateRow[]>([])
const total = ref(0)
const loading = ref(false)
const loaded = ref(false)
const detail = ref<InstanceType<typeof ExceptionDetail>>()
const registerVisible = ref(false)
const registering = ref(false)
const registerCandidate = ref<CandidateRow>()
const registerForm = reactive({ title: '', description: '', severity: 1, requestId: '' })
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
const allowedCandidateTypes = computed<CandidateSourceType[]>(() => {
  if (!queryPermitted.value) return []
  const types: CandidateSourceType[] = []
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
const validProject = computed(() => validId(query.projectId))
const validWindow = computed(() => validDateWindow(query.from, query.to))
const canQuery = computed(
  () =>
    queryPermitted.value &&
    allowedCandidateTypes.value.includes(query.sourceType as CandidateSourceType) &&
    validProject.value &&
    validWindow.value
)
const validRegistration = computed(
  () =>
    !!registerCandidate.value &&
    textLength(registerForm.title) >= 1 &&
    textLength(registerForm.title) <= 128 &&
    textLength(registerForm.description) >= 1 &&
    textLength(registerForm.description) <= 512 &&
    registerForm.severity >= 1 &&
    registerForm.severity <= 3 &&
    !!registerForm.requestId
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
  allowedCandidateTypes,
  (types) => {
    if (!query.sourceType || !types.includes(query.sourceType as CandidateSourceType)) {
      query.sourceType = types[0] ?? ''
    }
  },
  { immediate: true }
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
    else if (!allowedCandidateTypes.value.length) message.warning('当前账号没有来源查询权限')
    return
  }
  query.pageNo = 1
  await loadCandidates()
}

async function loadCandidates() {
  if (!canQuery.value) return
  const ticket = ++generation
  const snapshot = {
    projectId: query.projectId.trim(),
    sourceType: query.sourceType as CandidateSourceType,
    from: query.from,
    to: query.to,
    pageNo: query.pageNo,
    pageSize: query.pageSize
  }
  loading.value = true
  try {
    const page = await ExceptionCaseApi.candidates(snapshot)
    if (ticket !== generation || disposed) return
    rows.value = page.list
    total.value = page.total
    loaded.value = true
    pagingNotice.value =
      Number(page.total) > 9007199254740991 ? '候选总数超过浏览器安全整数范围，请缩小日期范围。' : ''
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

function openRegister(row: CandidateRow) {
  registerCandidate.value = row
  registerForm.title = exceptionTypeLabels[row.exceptionType] ?? '运营异常'
  registerForm.description = `发现${sourceTypeLabels[row.sourceType]}来源 ${row.sourceId} 的${exceptionTypeLabels[row.exceptionType] ?? row.exceptionType}，请核查并处置。`
  registerForm.severity = 1
  registerForm.requestId = newRequestId()
  registerVisible.value = true
}

function registrationChanged() {
  if (!registering.value) registerForm.requestId = newRequestId()
}

async function submitRegistration() {
  const candidate = registerCandidate.value
  if (!candidate || !validRegistration.value) return
  registering.value = true
  try {
    const result = await ExceptionCaseApi.create({
      projectId: candidate.projectId,
      sourceType: candidate.sourceType,
      sourceId: candidate.sourceId,
      exceptionType: candidate.exceptionType,
      expectedDigest: candidate.canonicalDigest,
      requestId: registerForm.requestId,
      title: registerForm.title.trim(),
      description: registerForm.description.trim(),
      severity: registerForm.severity
    })
    registerVisible.value = false
    message.success(`异常事件 #${result.id} 已登记`)
    await loadCandidates()
    detail.value?.open(candidate.projectId, result.id)
  } catch {
    // Keep requestId for a retry of the exact same action.
  } finally {
    registering.value = false
  }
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
    detail.value?.open(manualForm.projectId.trim(), result.id)
  } catch {
    // Keep requestId for a retry of the exact same action.
  } finally {
    manualSubmitting.value = false
  }
}

function openEvent(row: CandidateRow) {
  if (row.activeEventId) detail.value?.open(row.projectId, row.activeEventId)
}

function refreshAfterEventChange() {
  if (loaded.value && canQuery.value) void loadCandidates()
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
