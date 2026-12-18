<template>
  <Dialog v-model="visible" title="称重审核详情" width="1000px">
    <template v-if="current">
      <el-descriptions title="原始称重" :column="3" border>
        <el-descriptions-item label="称重 ID">{{ current.record.weighingId }}</el-descriptions-item>
        <el-descriptions-item label="项目／车辆">
          {{ current.record.projectId }}／{{ current.record.vehicleId }}
        </el-descriptions-item>
        <el-descriptions-item label="计量模式">{{ modes[current.record.mode] ?? current.record.mode }}</el-descriptions-item>
        <el-descriptions-item label="设备发生时间">{{ current.record.occurredAt ?? '—' }}</el-descriptions-item>
        <el-descriptions-item label="接收时间">{{ current.record.receivedAt }}</el-descriptions-item>
        <el-descriptions-item label="原始净重 (kg)">{{ current.record.netWeight ?? '—' }}</el-descriptions-item>
      </el-descriptions>
      <el-button
        v-if="checkPermi(['sanitation:weighing:original'])"
        class="my-8px"
        link
        type="primary"
        @click="original?.open(current.record.weighingId)"
      >查看原件</el-button>
      <el-table :data="current.details">
        <el-table-column prop="detailNo" label="明细" width="60" />
        <el-table-column prop="weighingDetailId" label="明细 ID" min-width="130" />
        <el-table-column label="原始净重 (kg)" min-width="110">
          <template #default="{ row }">{{ row.netWeight ?? '—' }}</template>
        </el-table-column>
        <el-table-column label="原始主体快照">
          <template #default="{ row }">{{ row.producerName ?? '—' }}</template>
        </el-table-column>
        <el-table-column label="原始来源快照">
          <template #default="{ row }">{{ row.servicePointName ?? '—' }}</template>
        </el-table-column>
      </el-table>
      <el-descriptions title="当前审核" :column="3" class="mt-12px">
        <el-descriptions-item label="状态">{{ reviewLabels[current.record.reviewStatus] }}</el-descriptions-item>
        <el-descriptions-item label="版本">{{ current.record.revision }}</el-descriptions-item>
        <el-descriptions-item label="有效净重 (kg)">{{ current.record.effectiveNetWeight ?? '—' }}</el-descriptions-item>
        <el-descriptions-item v-if="current.latest" label="原因">{{ current.latest.reason }}</el-descriptions-item>
        <el-descriptions-item v-if="current.latest" label="证据说明">{{ current.latest.evidenceRef ?? '—' }}</el-descriptions-item>
      </el-descriptions>
      <el-collapse>
        <el-collapse-item title="审核版本历史" name="history">
          <el-table :data="history">
            <el-table-column type="expand">
              <template #default="{ row }">
                <el-descriptions :column="2">
                  <el-descriptions-item label="证据说明">{{ row.evidenceRef ?? '—' }}</el-descriptions-item>
                  <el-descriptions-item label="审核人">{{ row.reviewerUserId }}</el-descriptions-item>
                </el-descriptions>
                <el-table :data="row.details">
                  <el-table-column prop="detailNo" label="明细" width="70" />
                  <el-table-column label="审核净重 (kg)" min-width="120">
                    <template #default="{ row: item }">{{ item.reviewedNetWeight ?? '—' }}</template>
                  </el-table-column>
                  <el-table-column label="主体快照">
                    <template #default="{ row: item }">{{ item.producerName ?? '—' }}</template>
                  </el-table-column>
                  <el-table-column label="来源快照">
                    <template #default="{ row: item }">{{ item.servicePointName ?? '—' }}</template>
                  </el-table-column>
                  <el-table-column prop="attributionOrigin" label="归属依据" />
                </el-table>
              </template>
            </el-table-column>
            <el-table-column prop="revision" label="版本" width="70" />
            <el-table-column label="审核结果" min-width="120">
              <template #default="{ row }">{{ reviewLabels[row.decision as ReviewDecision] }}</template>
            </el-table-column>
            <el-table-column label="审核净重 (kg)" min-width="120">
              <template #default="{ row }">{{ row.reviewedNetWeight ?? '—' }}</template>
            </el-table-column>
            <el-table-column prop="reason" label="原因" />
            <el-table-column prop="reviewedAt" label="审核时间 (UTC)" min-width="205" />
          </el-table>
          <Pagination v-model:page="historyPage" v-model:limit="historySize" :total="historyTotal" @pagination="loadHistory" />
        </el-collapse-item>
      </el-collapse>
      <el-form v-if="canSubmit" class="mt-16px" label-width="120px" @submit.prevent="submit">
        <el-alert v-if="conflictRevision !== null" :closable="false" type="warning"
          :title="`记录已更新至版本 ${conflictRevision}。请载入最新版本并复核后提交。`" />
        <el-form-item label="审核结果">
          <el-select v-model="decision">
            <el-option v-for="value in decisions" :key="value" :label="reviewLabels[value]" :value="value" />
          </el-select>
        </el-form-item>
        <el-form-item label="审核原因" required>
          <el-input v-model="reason" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="证据说明" :required="accepted">
          <el-input v-model="evidenceRef" type="textarea" :rows="2" />
        </el-form-item>
        <template v-if="accepted">
          <el-form-item label="审核净重 (kg)" required>
            <el-input v-model.trim="weight" inputmode="decimal" :disabled="decision === 'CONFIRMED'" />
          </el-form-item>
          <p v-if="!allocated">此计量模式只核实总重，明细净重不可分摊。</p>
          <div v-for="(item, index) in draft" :key="item.source.weighingDetailId">
            <el-form-item :label="`明细 ${item.source.detailNo}`">
              <el-input v-if="allocated" v-model.trim="item.weight" class="w-130px!"
                placeholder="明细净重 (kg)" inputmode="decimal" :disabled="decision === 'CONFIRMED'" />
              <el-select v-model="item.action" class="ml-8px w-168px!">
                <el-option v-if="item.source.keepAllowed" label="保留原归属" value="KEEP" />
                <el-option v-if="decision === 'CORRECTED' || !item.source.keepAllowed"
                  label="保留未解决状态" value="UNRESOLVED" />
                <el-option v-if="decision === 'CORRECTED' && item.source.manualAllowed && canSelectProducer"
                  label="按证据人工修正" value="MANUAL" />
              </el-select>
              <template v-if="item.action === 'MANUAL'">
                <el-select v-model="item.producer" placeholder="选择责任主体" filterable class="ml-8px w-180px!"
                  @change="loadPoints(index)">
                  <el-option v-for="option in producers" :key="option.id" :label="option.name" :value="option.id" />
                </el-select>
                <el-select v-if="canSelectPoint" v-model="item.point" placeholder="来源单元（可选）"
                  clearable filterable class="ml-8px w-185px!">
                  <el-option v-for="option in item.points" :key="option.id" :label="option.name" :value="option.id" />
                </el-select>
              </template>
            </el-form-item>
          </div>
        </template>
        <el-form-item>
          <el-button type="primary" native-type="submit" :loading="saving" :disabled="conflictRevision !== null">提交审核</el-button>
          <el-button v-if="conflictRevision !== null" @click="open(current.record.weighingId)">载入最新版本</el-button>
        </el-form-item>
      </el-form>
      <WeighingOriginal ref="original" />
    </template>
  </Dialog>
</template>

<script lang="ts" setup>
import { checkPermi } from '@/utils/permission'
import { ArchiveApi as ProducerApi } from '@/api/sanitation/producer'
import { ArchiveApi as PointApi } from '@/api/sanitation/service-point'
import {
  reviewLabels,
  WeighingReviewApi,
  type AttributionAction,
  type OriginDetail,
  type RecordForReview,
  type ReviewDecision,
  type ReviewSubmission,
  type WeighingReview
} from '@/api/sanitation/weighing/review'
import WeighingOriginal from './WeighingOriginal.vue'

const emit = defineEmits<{ updated: [] }>()
const message = useMessage()
const canSubmit = checkPermi(['sanitation:weighing-review:submit'])
const canSelectProducer = checkPermi(['sanitation:producer:query'])
const canSelectPoint = checkPermi(['sanitation:service-point:query'])
const original = ref<InstanceType<typeof WeighingOriginal>>()
const visible = ref(false)
const current = ref<RecordForReview>()
const history = ref<WeighingReview[]>([])
const historyPage = ref(1)
const historySize = ref(10)
const historyTotal = ref(0)
const saving = ref(false)
const conflictRevision = ref<number | null>(null)
const decisions: ReviewDecision[] = ['CONFIRMED', 'CORRECTED', 'EXCLUDED', 'NEEDS_EVIDENCE']
const modes: Record<string, string> = {
  SINGLE_BIN: '单桶', DOUBLE_BIN_INDEPENDENT: '双桶独立', DOUBLE_BIN_AGGREGATE: '双桶合计', UNKNOWN: '未知'
}
const decision = ref<ReviewDecision>('CONFIRMED')
const reason = ref('')
const evidenceRef = ref('')
const weight = ref('')
type Option = { id: string; name: string }
type DraftDetail = {
  source: OriginDetail
  weight: string
  action: AttributionAction
  producer: string
  point: string
  points: Option[]
}
const draft = ref<DraftDetail[]>([])
const producers = ref<Option[]>([])
const allocated = computed(() => ['SINGLE_BIN', 'DOUBLE_BIN_INDEPENDENT'].includes(current.value?.record.mode ?? ''))
const accepted = computed(() => decision.value === 'CONFIRMED' || decision.value === 'CORRECTED')
const weightSyntax = /^(0|[1-9][0-9]{0,8})(\.\d{1,3})?$/
let attempt: { body: string; token: string } | undefined
let generation = 0

function options(rows: Awaited<ReturnType<typeof ProducerApi.page>>['list'], name: 'producerName' | 'pointName'): Option[] {
  return rows.filter((row) => (row.status === 0 || row.status === '0') &&
    (typeof row.id === 'string' || Number.isSafeInteger(row.id)))
    .map((row) => ({ id: String(row.id), name: String(row[name] ?? row.id) }))
}

async function open(id: string) {
  const call = ++generation
  visible.value = true
  current.value = undefined
  const data = await WeighingReviewApi.get(id)
  if (call !== generation) return
  current.value = data
  conflictRevision.value = null
  attempt = undefined
  historyPage.value = 1
  reason.value = ''
  evidenceRef.value = ''
  decision.value = 'CONFIRMED'
  resetDraft()
  producers.value = []
  const projectId = data.record.projectId
  await Promise.all([
    loadHistory(),
    canSubmit && canSelectProducer
      ? ProducerApi.page({ pageNo: 1, pageSize: 100, projectId }).then((page) => {
          if (call === generation) producers.value = options(page.list, 'producerName')
        })
      : undefined
  ])
}

function resetDraft() {
  weight.value = current.value?.record.netWeight ?? ''
  draft.value = (current.value?.details ?? []).map((source) => ({
    source,
    weight: source.netWeight ?? '',
    action: source.keepAllowed ? 'KEEP' : 'UNRESOLVED',
    producer: '',
    point: '',
    points: []
  }))
}

watch(decision, (value) => {
  if (value === 'CONFIRMED') resetDraft()
})

async function loadHistory() {
  const id = current.value?.record.weighingId
  if (!id) return
  const call = generation
  const page = await WeighingReviewApi.history(id, historyPage.value, historySize.value)
  if (call !== generation) return
  history.value = page.list
  historyTotal.value = Math.min(Number(page.total), Number.MAX_SAFE_INTEGER)
}

async function loadPoints(index: number) {
  const item = draft.value[index]
  if (!item) return
  item.point = ''
  item.points = []
  const projectId = current.value?.record.projectId
  const producerId = item.producer
  if (!canSelectPoint || !projectId || !producerId) return
  const page = await PointApi.page({ pageNo: 1, pageSize: 100, projectId, producerId })
  if (item === draft.value[index] && item.producer === producerId) item.points = options(page.list, 'pointName')
}

async function submit() {
  const record = current.value?.record
  if (!record || saving.value || conflictRevision.value !== null) return
  const rationale = reason.value.trim()
  const evidence = evidenceRef.value.trim()
  if (!rationale || [...rationale].length > 512 || [...evidence].length > 512 || accepted.value && !evidence) {
    message.warning('请填写有效的原因及接受审核所需的证据说明')
    return
  }
  const main = weight.value.trim()
  if (accepted.value && (!weightSyntax.test(main) ||
      draft.value.some((item) => allocated.value && !weightSyntax.test(item.weight) ||
        item.action === 'MANUAL' && !item.producer))) {
    message.warning('请输入有效的审核净重并完成归属选择')
    return
  }
  const value: Omit<ReviewSubmission, 'requestId'> = {
    weighingId: record.weighingId, expectedRevision: record.revision,
    decision: decision.value, reason: rationale, evidenceRef: evidence || undefined
  }
  if (accepted.value) {
    value.reviewedNetWeight = main
    value.details = draft.value.map((item) => ({
      weighingDetailId: item.source.weighingDetailId,
      reviewedNetWeight: allocated.value ? item.weight : null,
      attributionAction: item.action,
      producerId: item.action === 'MANUAL' ? item.producer : undefined,
      servicePointId: item.action === 'MANUAL' ? item.point || undefined : undefined
    }))
  }
  const body = JSON.stringify(value)
  if (attempt?.body !== body) attempt = { body, token: crypto.randomUUID() }
  saving.value = true
  try {
    await WeighingReviewApi.submit({ ...value, requestId: attempt.token })
    message.success('审核已保存')
    emit('updated')
    await open(record.weighingId)
  } catch {
    // The shared client displays business errors and drops their numeric codes.
    // Check the actual revision and require explicit review before resubmission.
    try {
      const latest = await WeighingReviewApi.get(record.weighingId)
      if (latest.record.revision !== record.revision) conflictRevision.value = latest.record.revision
    } catch {
      // Retain the pending request ID so an unchanged retry is idempotent.
    }
  } finally {
    saving.value = false
  }
}
defineExpose({ open })
</script>
