<template>
  <Dialog
    v-model="visible"
    :title="detail ? `异常事件 #${detail.id}` : '异常事件详情'"
    width="1050px"
  >
    <div v-loading="loading">
      <el-alert
        type="warning"
        :closable="false"
        show-icon
        title="异常事件与来源业务事实相互独立。关闭或判定误报不会修改、修复或回写称重、收运、交付等原业务记录。"
      />
      <template v-if="detail">
        <div v-if="availableActions.length" class="mt-16px flex flex-wrap gap-8px">
          <el-button
            v-for="item in availableActions"
            :key="item.action"
            :type="item.type"
            @click="openAction(item.action)"
          >
            {{ item.label }}
          </el-button>
        </div>
        <el-alert
          v-else
          class="mt-12px"
          type="info"
          :closable="false"
          :title="
            detail.status >= 3
              ? '事件已终结，仅可查看原始证据与处理历史；如需继续处置，请新建独立事件。'
              : '当前账号没有该状态下可执行的处置或关闭权限。'
          "
        />

        <el-descriptions class="mt-16px" border :column="3">
          <el-descriptions-item label="事件编号">{{ detail.id }}</el-descriptions-item>
          <el-descriptions-item label="项目编号">{{ detail.projectId }}</el-descriptions-item>
          <el-descriptions-item label="事件状态">
            {{ statusLabels[detail.status] ?? detail.status }}
          </el-descriptions-item>
          <el-descriptions-item label="异常类型">
            {{ exceptionTypeLabels[detail.exceptionType] ?? detail.exceptionType }}
          </el-descriptions-item>
          <el-descriptions-item label="严重度">
            {{ severityLabels[detail.severity] ?? detail.severity }}
          </el-descriptions-item>
          <el-descriptions-item label="事件版本">{{ detail.version }}</el-descriptions-item>
          <el-descriptions-item label="来源类型">
            {{ sourceTypeLabels[detail.sourceType] ?? detail.sourceType }}
          </el-descriptions-item>
          <el-descriptions-item label="来源业务编号">
            {{ detail.sourceId ?? '无（人工登记）' }}
          </el-descriptions-item>
          <el-descriptions-item label="来源版本">
            {{ detail.sourceVersion ?? '无' }}
          </el-descriptions-item>
          <el-descriptions-item label="观察时间（上海）">
            {{ shanghaiTime(detail.observedAt) }}
          </el-descriptions-item>
          <el-descriptions-item label="登记人编号">
            {{ detail.createdByUserId }}
          </el-descriptions-item>
          <el-descriptions-item label="标题">{{ detail.title }}</el-descriptions-item>
          <el-descriptions-item label="描述" :span="3">{{ detail.description }}</el-descriptions-item>
          <el-descriptions-item label="原业务来源" :span="3">
            {{ sourceReference }}
          </el-descriptions-item>
          <el-descriptions-item label="来源快照摘要" :span="3">
            <span class="break-all">{{ detail.sourceSha256 ?? '无（人工登记）' }}</span>
          </el-descriptions-item>
        </el-descriptions>

        <el-tabs v-model="tab" class="mt-16px">
          <el-tab-pane label="登记时来源快照" name="snapshot">
            <el-alert
              type="info"
              :closable="false"
              title="此处保存登记时观察到的业务事实，仅代表观察时状态；后续来源变化不会改写该快照。请到原业务模块核验并按业务规则处理。"
            />
            <pre v-if="detail.sourceSnapshot" class="mt-12px max-h-380px overflow-auto whitespace-pre-wrap break-all">{{
              JSON.stringify(detail.sourceSnapshot, null, 2)
            }}</pre>
            <el-empty v-else description="人工登记无来源业务快照" />
          </el-tab-pane>
          <el-tab-pane label="处理历史" name="logs">
            <el-table v-loading="logLoading" :data="logs" row-key="id">
              <el-table-column label="动作" width="140">
                <template #default="{ row }">
                  {{ actionLabels[row.actionType] ?? row.actionType }}
                </template>
              </el-table-column>
              <el-table-column label="状态变化" width="190">
                <template #default="{ row }">
                  {{ row.fromStatus === null ? '—' : statusLabels[row.fromStatus] }} →
                  {{ statusLabels[row.toStatus] }}
                </template>
              </el-table-column>
              <el-table-column prop="resultVersion" label="结果版本" width="90" />
              <el-table-column prop="actorUserId" label="操作人" width="110" />
              <el-table-column label="处理时间（上海）" width="180">
                <template #default="{ row }">{{ shanghaiTime(row.actedAt) }}</template>
              </el-table-column>
              <el-table-column prop="reason" label="处理说明" min-width="180" />
              <el-table-column prop="requestId" label="请求标识" min-width="210" />
            </el-table>
            <Pagination
              v-model:page="logPage"
              v-model:limit="logPageSize"
              :total="logTotal"
              @pagination="loadLogs"
            />
          </el-tab-pane>
        </el-tabs>
      </template>
      <el-empty v-else-if="!loading" description="请输入项目编号并查看异常事件详情" />
    </div>
  </Dialog>

  <Dialog v-model="actionVisible" :title="actionTitle" width="540px">
    <el-form label-width="100px">
      <el-form-item label="当前状态">
        {{ detail ? statusLabels[detail.status] : '' }}
      </el-form-item>
      <el-form-item label="事件版本">{{ actionContext.expectedVersion }}</el-form-item>
      <el-form-item label="处理说明" required>
        <el-input
          v-model="actionContext.reason"
          type="textarea"
          :rows="4"
          maxlength="512"
          show-word-limit
          placeholder="填写处置依据、结果或关闭/误报判定（1～512 字符）"
          @input="inputChanged"
        />
      </el-form-item>
      <el-alert
        v-if="actionContext.action === 'CLOSE' || actionContext.action === 'DISMISS'"
        type="warning"
        :closable="false"
        title="终结事件仅结束异常处置流程，不会自动修正原业务事实。"
      />
    </el-form>
    <template #footer>
      <el-button @click="actionVisible = false">取消</el-button>
      <el-button
        type="primary"
        :loading="actionSubmitting"
        :disabled="!validReason"
        @click="submitAction"
      >
        {{ actionTitle }}
      </el-button>
    </template>
  </Dialog>
</template>

<script setup lang="ts">
import { checkPermi } from '@/utils/permission'
import {
  ExceptionCaseApi,
  actionLabels,
  exceptionTypeLabels,
  newRequestId,
  severityLabels,
  sourceTypeLabels,
  statusLabels,
  type EventDetail,
  type LogRow,
  type TransitionAction
} from '@/api/sanitation/exceptioncase'

defineOptions({ name: 'SanitationExceptionDetail' })

const emit = defineEmits<{ updated: [] }>()
const message = useMessage()
const visible = ref(false)
const loading = ref(false)
const logLoading = ref(false)
const projectId = ref('')
const eventId = ref('')
const detail = ref<EventDetail>()
const tab = ref('snapshot')
const logs = ref<LogRow[]>([])
const logPage = ref(1)
const logPageSize = ref(20)
const logTotal = ref(0)
const actionVisible = ref(false)
const actionSubmitting = ref(false)
const actionContext = reactive<{
  action: TransitionAction
  expectedVersion: number
  requestId: string
  reason: string
}>({ action: 'START', expectedVersion: 1, requestId: '', reason: '' })

const queryPermitted = computed(() => checkPermi(['sanitation:exception:query']))
const handlePermitted = computed(() => checkPermi(['sanitation:exception:handle']))
const closePermitted = computed(() => checkPermi(['sanitation:exception:close']))
const availableActions = computed<
  Array<{ action: TransitionAction; label: string; type: 'primary' | 'success' | 'warning' | 'danger' }>
>(() => {
  if (!detail.value || !queryPermitted.value) return []
  const actions: Array<{
    action: TransitionAction
    label: string
    type: 'primary' | 'success' | 'warning' | 'danger'
  }> = []
  if (detail.value.status === 0 && handlePermitted.value) {
    actions.push({ action: 'START', label: actionLabels.START, type: 'primary' })
  }
  if (detail.value.status === 1 && handlePermitted.value) {
    actions.push({ action: 'NOTE', label: actionLabels.NOTE, type: 'primary' })
    actions.push({ action: 'RESOLVE', label: actionLabels.RESOLVE, type: 'success' })
  }
  if (detail.value.status === 2 && handlePermitted.value) {
    actions.push({ action: 'RESUME', label: actionLabels.RESUME, type: 'warning' })
  }
  if (detail.value.status === 2 && closePermitted.value) {
    actions.push({ action: 'CLOSE', label: actionLabels.CLOSE, type: 'success' })
  }
  if (detail.value.status <= 2 && closePermitted.value) {
    actions.push({ action: 'DISMISS', label: actionLabels.DISMISS, type: 'danger' })
  }
  return actions
})
const actionTitle = computed(() => actionLabels[actionContext.action] ?? '处置事件')
const validReason = computed(() => {
  const length = Array.from(actionContext.reason.trim()).length
  return length >= 1 && length <= 512
})
const sourceReference = computed(() => {
  if (!detail.value) return ''
  const id = detail.value.sourceId ? `编号 ${detail.value.sourceId}` : '无来源业务编号'
  switch (detail.value.sourceType) {
    case 'WEIGHING':
      return `称重审核（称重${id}）；原业务记录保持不变。`
    case 'TASK':
      return `收运任务（任务${id}）；原业务记录保持不变。`
    case 'TASK_POINT':
      return `收运任务对象（任务对象${id}）；原业务记录保持不变。`
    case 'DELIVERY':
      return `运输交付（交付记录${id}）；原业务记录保持不变。`
    default:
      return '现场人工登记，不对应既有来源业务记录。'
  }
})

async function open(scopeProjectId: string, id: string) {
  projectId.value = scopeProjectId
  eventId.value = id
  detail.value = undefined
  logs.value = []
  logPage.value = 1
  logTotal.value = 0
  tab.value = 'snapshot'
  visible.value = true
  await loadDetail()
}

async function loadDetail() {
  loading.value = true
  try {
    detail.value = await ExceptionCaseApi.get({ projectId: projectId.value, id: eventId.value })
    await loadLogs()
  } catch {
    detail.value = undefined
    logs.value = []
    logTotal.value = 0
  } finally {
    loading.value = false
  }
}

async function loadLogs() {
  if (!detail.value) return
  logLoading.value = true
  try {
    const page = await ExceptionCaseApi.logs({
      projectId: detail.value.projectId,
      id: detail.value.id,
      pageNo: logPage.value,
      pageSize: logPageSize.value
    })
    logs.value = page.list
    logTotal.value = page.total
  } finally {
    logLoading.value = false
  }
}

function openAction(action: TransitionAction) {
  if (!detail.value) return
  actionContext.action = action
  actionContext.expectedVersion = detail.value.version
  actionContext.requestId = newRequestId()
  actionContext.reason = ''
  actionVisible.value = true
}

function inputChanged() {
  if (!actionSubmitting.value) actionContext.requestId = newRequestId()
}

async function submitAction() {
  if (!detail.value || !validReason.value || !actionContext.requestId) return
  actionSubmitting.value = true
  try {
    await ExceptionCaseApi.transition({
      projectId: detail.value.projectId,
      id: detail.value.id,
      expectedVersion: actionContext.expectedVersion,
      action: actionContext.action,
      requestId: actionContext.requestId,
      reason: actionContext.reason.trim()
    })
    actionVisible.value = false
    message.success('异常事件已更新')
    await loadDetail()
    emit('updated')
  } catch {
    // Keep the same requestId and payload so an uncertain retry remains idempotent.
  } finally {
    actionSubmitting.value = false
  }
}

function shanghaiTime(value: string) {
  if (!value) return '—'
  return new Intl.DateTimeFormat('zh-CN', {
    dateStyle: 'short',
    timeStyle: 'medium',
    timeZone: 'Asia/Shanghai'
  }).format(new Date(value))
}

defineExpose({ open })
</script>
