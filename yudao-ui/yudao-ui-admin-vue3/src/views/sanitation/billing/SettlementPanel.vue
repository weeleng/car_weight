<template>
  <Dialog v-model="visible" title="收款、开票状态及操作记录" width="980px">
    <el-descriptions v-if="status" border :column="4">
      <el-descriptions-item label="状态版本">{{ status.version }}</el-descriptions-item>
      <el-descriptions-item label="收款状态">
        {{ status.paidStatus === 1 ? '已收款' : '未收款' }}
        <span v-if="status.receiptDate">（{{ status.receiptDate }}）</span>
      </el-descriptions-item>
      <el-descriptions-item label="开票状态">
        {{ status.invoiceStatus === 1 ? '已开票' : '未开票' }}
        <span v-if="status.invoiceDate">（{{ status.invoiceDate }}）</span>
      </el-descriptions-item>
      <el-descriptions-item label="外部参考">
        {{ status.receiptRef || status.invoiceRef || '—' }}
      </el-descriptions-item>
    </el-descriptions>

    <el-form v-if="availableActions.length" class="mt-4" label-width="112px">
      <el-form-item label="操作类型">
        <el-radio-group v-model="form.action">
          <el-radio v-for="item in availableActions" :key="item.value" :value="item.value">
            {{ item.label }}
          </el-radio>
        </el-radio-group>
      </el-form-item>
      <template v-if="form.action === 1">
        <el-form-item label="实际收款日期">
          <el-date-picker v-model="form.receiptDate" type="date" value-format="YYYY-MM-DD" />
        </el-form-item>
        <el-form-item label="收款方式">
          <el-select v-model="form.receiptMethod" placeholder="请选择">
            <el-option v-for="method in [1, 2]" :key="method" :label="paymentMethods[method]" :value="method" />
          </el-select>
        </el-form-item>
        <el-form-item label="收款参考"><el-input v-model="form.receiptRef" maxlength="128" clearable /></el-form-item>
      </template>
      <template v-if="form.action === 3">
        <el-form-item label="实际开票日期">
          <el-date-picker v-model="form.invoiceDate" type="date" value-format="YYYY-MM-DD" />
        </el-form-item>
        <el-form-item label="开票参考"><el-input v-model="form.invoiceRef" maxlength="128" clearable /></el-form-item>
      </template>
      <el-form-item label="操作说明">
        <el-input v-model="form.reason" type="textarea" :rows="2" maxlength="512" show-word-limit
                  placeholder="必填，说明实际核实或纠错原因" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="submitting" @click="submit">提交</el-button>
      </el-form-item>
    </el-form>
    <el-alert v-else type="info" :closable="false" title="当前账号没有该账单可执行的收款或开票操作权限。" />

    <el-divider content-position="left">追加式操作记录</el-divider>
    <el-table v-loading="logLoading" :data="logs">
      <el-table-column type="expand">
        <template #default="{ row }">
          <pre class="whitespace-pre-wrap break-all">操作前：{{ pretty(row.before) }}
操作后：{{ pretty(row.after) }}</pre>
        </template>
      </el-table-column>
      <el-table-column prop="actedAt" label="操作时间（UTC）" width="190" />
      <el-table-column label="动作" width="125"><template #default="{ row }">{{ actions[row.action] }}</template></el-table-column>
      <el-table-column prop="actorUserId" label="操作人" width="90" />
      <el-table-column prop="billAmount" label="账单金额（元）" width="120" />
      <el-table-column label="版本" width="95"><template #default="{ row }">{{ row.fromVersion }} → {{ row.toVersion }}</template></el-table-column>
      <el-table-column prop="reason" label="说明" min-width="180" />
    </el-table>
    <Pagination v-model:page="logPage" :limit="20" :total="logTotal" @pagination="loadLogs" />
  </Dialog>
</template>

<script setup lang="ts">
import { BillingSettlementApi, actions, paymentMethods, type SettlementLog, type SettlementStatus } from '@/api/sanitation/billing/settlement'
import { checkPermi } from '@/utils/permission'

const props = defineProps<{ modelValue: boolean; projectId: string; billId: string; status?: SettlementStatus }>()
const emit = defineEmits<{
  (event: 'update:modelValue', value: boolean): void
  (event: 'updated'): void
}>()
const message = useMessage()
const visible = computed({ get: () => props.modelValue, set: (value: boolean) => emit('update:modelValue', value) })
const form = reactive({ action: 1, reason: '', receiptDate: '', receiptMethod: undefined as number | undefined,
  receiptRef: '', invoiceDate: '', invoiceRef: '' })
const submitting = ref(false)
const requestKey = ref('')
const requestId = ref('')
const logs = ref<SettlementLog[]>([])
const logTotal = ref(0)
const logPage = ref(1)
const logLoading = ref(false)
let logSequence = 0

const canReceipt = computed(() => checkPermi(['sanitation:billing:receipt']))
const canInvoice = computed(() => checkPermi(['sanitation:billing:invoice']))
const canCorrect = computed(() => checkPermi(['sanitation:billing:correct']))
const availableActions = computed(() => {
  const result: Array<{ value: number; label: string }> = []
  const paid = props.status?.paidStatus
  const invoice = props.status?.invoiceStatus
  if (canReceipt.value && paid === 0) result.push({ value: 1, label: '标记已收款' })
  if (canReceipt.value && canCorrect.value && paid === 1) result.push({ value: 2, label: '纠错：重置收款' })
  if (canInvoice.value && invoice === 0) result.push({ value: 3, label: '标记已开票' })
  if (canInvoice.value && canCorrect.value && invoice === 1) result.push({ value: 4, label: '纠错：重置开票' })
  return result
})

function resetForm() {
  const first = availableActions.value[0]?.value ?? 1
  Object.assign(form, { action: first, reason: '', receiptDate: '', receiptMethod: undefined,
    receiptRef: '', invoiceDate: '', invoiceRef: '' })
  requestKey.value = ''
  requestId.value = ''
}

function payload() {
  const common = { projectId: props.projectId, billId: props.billId,
    expectedVersion: props.status?.version ?? '0', action: form.action, reason: form.reason }
  if (form.action === 1) {
    return { ...common, receiptDate: form.receiptDate || undefined,
      receiptMethod: form.receiptMethod, receiptRef: form.receiptRef || undefined }
  }
  if (form.action === 3) {
    return { ...common, invoiceDate: form.invoiceDate || undefined, invoiceRef: form.invoiceRef || undefined }
  }
  return common
}

async function submit() {
  const body = payload()
  const key = JSON.stringify(body)
  if (requestKey.value !== key || !requestId.value) {
    requestKey.value = key
    requestId.value = crypto.randomUUID()
  }
  submitting.value = true
  try {
    await BillingSettlementApi.transition({ ...body, requestId: requestId.value })
    message.success('状态已更新')
    requestKey.value = ''
    requestId.value = ''
    emit('updated')
    await loadLogs()
  } catch (error: any) {
    if (error === 'error') {
      requestKey.value = ''
      requestId.value = ''
      emit('updated')
    }
  } finally {
    submitting.value = false
  }
}

async function loadLogs() {
  if (!props.projectId || !props.billId) return
  const sequence = ++logSequence
  logLoading.value = true
  try {
    const result = await BillingSettlementApi.logs({
      projectId: props.projectId, billId: props.billId, pageNo: logPage.value, pageSize: 20
    })
    if (sequence !== logSequence) return
    logs.value = result.list
    logTotal.value = result.total
  } finally {
    if (sequence === logSequence) logLoading.value = false
  }
}

function pretty(value: Record<string, unknown>) { return JSON.stringify(value, null, 2) }

watch(() => form.action, (value) => {
  if (!availableActions.value.some((item) => item.value === value)) form.action = availableActions.value[0]?.value ?? 1
})
watch(() => [props.modelValue, props.billId, props.status?.version] as const, ([open]) => {
  if (!open) return
  logs.value = []
  logTotal.value = 0
  logPage.value = 1
  resetForm()
  loadLogs()
}, { immediate: true })
</script>
