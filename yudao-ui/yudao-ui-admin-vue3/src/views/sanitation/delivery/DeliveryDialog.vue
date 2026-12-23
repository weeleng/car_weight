<template>
  <Dialog v-model="visible" :title="titles[action]" width="720px">
    <el-form label-width="140px">
      <template v-if="withFacts">
        <el-form-item label="接收业务时间">
          <el-date-picker
            v-model="data.at"
            type="datetime"
            value-format="YYYY-MM-DDTHH:mm:ss.SSS"
          />
        </el-form-item>
        <el-form-item label="凭证来源">
          <el-select v-model="data.sourceType">
            <el-option
              v-for="(label, i) in ['纸质凭证', '电子凭证', '人工声明']"
              :key="i"
              :value="i"
              :label="label"
            />
          </el-select>
        </el-form-item>
        <el-form-item v-if="action !== 'reject'" label="计量方式">
          <el-select v-model="data.weightMode">
            <el-option v-for="(label, i) in weightModes" :key="i" :value="i" :label="label" />
          </el-select>
        </el-form-item>
        <template v-if="action !== 'reject' && data.weightMode === 1">
          <el-form-item label="毛重 / 皮重 (kg)">
            <el-input v-model="data.grossWeight" class="!w-40 mr-3" placeholder="毛重" />
            <el-input v-model="data.tareWeight" class="!w-40" placeholder="皮重" />
          </el-form-item>
          <el-form-item label="毛重 / 皮重时间">
            <el-date-picker
              v-model="data.grossTime"
              type="datetime"
              value-format="YYYY-MM-DDTHH:mm:ss.SSS"
            />
            <el-date-picker
              v-model="data.tareTime"
              type="datetime"
              value-format="YYYY-MM-DDTHH:mm:ss.SSS"
            />
          </el-form-item>
        </template>
        <el-form-item v-if="action !== 'reject' && data.weightMode === 2" label="实收净重 (kg)">
          <el-input v-model="data.netWeight" placeholder="最多三位小数" />
        </el-form-item>
        <el-form-item label="磅单编号 / 日期">
          <el-input v-model="data.ticketNumber" maxlength="128" class="!w-52 mr-2" />
          <el-date-picker v-model="data.ticketDate" type="date" value-format="YYYY-MM-DD" />
        </el-form-item>
        <el-form-item label="设施接收人"
          ><el-input v-model="data.receiverName" maxlength="128"
        /></el-form-item>
        <el-form-item v-if="attachments.length" label="已上传凭证">
          <el-select
            v-model="data.attachmentIds"
            multiple
            :multiple-limit="3"
            placeholder="选择本版本的凭证"
          >
            <el-option
              v-for="file in attachments"
              :key="file.id"
              :value="file.id"
              :label="file.fileName"
            />
          </el-select>
        </el-form-item>
      </template>
      <el-form-item v-if="action === 'reconcile'" label="提示百分比阈值">
        <el-input v-model="reminderPct" placeholder="0 至 1000，留空不提示" />
      </el-form-item>
      <el-form-item label="说明" required
        ><el-input v-model="reason" maxlength="512" type="textarea"
      /></el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="save">提交</el-button>
    </template>
  </Dialog>
</template>

<script setup lang="ts">
import {
  DeliveryApi,
  type Attachment,
  type Detail,
  type Facts,
  type RecordAction
} from '@/api/sanitation/delivery'
import { command, iso, localTime, weightModes } from './labels'
const titles: Record<RecordAction, string> = {
  create: '创建交付草稿',
  'save-draft': '保存交付草稿',
  reject: '人工登记拒收',
  accept: '人工确认接收',
  correct: '更正交付记录',
  void: '作废有效接收',
  reconcile: '确认计量核对'
}
const action = ref<RecordAction>('create')
const withFacts = computed(() =>
  ['save-draft', 'reject', 'accept', 'correct'].includes(action.value)
)
const current = ref<Detail>()
const attachments = ref<Attachment[]>([])
const visible = ref(false)
const saving = ref(false)
const reason = ref('')
const reminderPct = ref('')
const data = reactive({
  at: '',
  weightMode: 0,
  sourceType: 2,
  grossWeight: '',
  tareWeight: '',
  netWeight: '',
  grossTime: '',
  tareTime: '',
  ticketNumber: '',
  ticketDate: '',
  receiverName: '',
  attachmentIds: [] as string[]
})
const emit = defineEmits<{ saved: [] }>()
const message = useMessage()
function open(detail: Detail, operation: RecordAction, files: Attachment[]) {
  current.value = detail
  action.value = operation
  attachments.value = files
  const revision = detail.latest
  const chosen: Array<{ id: string }> = revision ? JSON.parse(revision.attachmentData) : []
  Object.assign(data, {
    at: localTime(revision?.businessTime ?? new Date().toISOString()),
    weightMode: operation === 'reject' ? 0 : (revision?.weightMode ?? 0),
    sourceType: revision?.sourceType ?? 2,
    grossWeight: revision?.grossWeight ?? '',
    tareWeight: revision?.tareWeight ?? '',
    netWeight: revision?.weightMode === 2 ? (revision.receivedNetWeight ?? '') : '',
    grossTime: localTime(revision?.grossAt),
    tareTime: localTime(revision?.tareAt),
    ticketNumber: revision?.ticketNumber ?? '',
    ticketDate: revision?.ticketDate ?? '',
    receiverName: revision?.receiverName ?? '',
    attachmentIds: chosen.map((x) => x.id)
  })
  reason.value = ''
  reminderPct.value = ''
  visible.value = true
}
async function save() {
  const detail = current.value
  if (!detail) return
  if (!reason.value.trim()) {
    message.warning('请填写操作说明')
    return
  }
  saving.value = true
  try {
    const mode = data.weightMode
    const facts: Facts | undefined = withFacts.value
      ? {
          weightMode: mode,
          sourceType: data.sourceType,
          businessTime: iso(data.at),
          grossWeight: mode === 1 ? data.grossWeight || undefined : undefined,
          tareWeight: mode === 1 ? data.tareWeight || undefined : undefined,
          netWeight: mode === 2 ? data.netWeight || undefined : undefined,
          grossAt: mode === 1 ? iso(data.grossTime) : undefined,
          tareAt: mode === 1 ? iso(data.tareTime) : undefined,
          ticketNumber: data.ticketNumber || undefined,
          ticketDate: data.ticketDate || undefined,
          receiverName: data.receiverName || undefined,
          attachmentIds: data.attachmentIds
        }
      : undefined
    await DeliveryApi.recordAction(action.value, {
      command: command(
        detail.batch.projectId,
        reason.value,
        detail.delivery?.id,
        detail.delivery?.version
      ),
      batchId: detail.batch.id,
      batchVersion: detail.batch.version,
      facts,
      expectedBasisSha256: action.value === 'reconcile' ? detail.preview.digest : undefined,
      reminderPct: reminderPct.value || undefined
    })
    visible.value = false
    emit('saved')
  } finally {
    saving.value = false
  }
}
defineExpose({ open })
</script>
