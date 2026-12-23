<template>
  <ContentWrap>
    <el-form inline @submit.prevent="load">
      <el-form-item label="项目编号"><el-input v-model.trim="query.projectId" @change="clear" /></el-form-item>
      <el-form-item label="服务月"><el-date-picker v-model="query.month" type="month" value-format="YYYY-MM" @change="clear" /></el-form-item>
      <el-button type="primary" native-type="submit">查询批次</el-button>
      <el-select v-model="runType" class="!w-28" @change="clear">
        <el-option :value="0" label="普通月结" /><el-option :value="1" label="迟到补充" />
      </el-select>
      <el-button v-hasPermi="['sanitation:billing:preview']" @click="preview(1)">预览计费</el-button>
      <el-button v-hasPermi="['sanitation:billing:adjust']" @click="startAdjustment">签名金额调整</el-button>
    </el-form>
    <template v-if="plan">
      <el-descriptions border :column="4">
        <el-descriptions-item label="待生成金额（元）">{{ plan.amount }}</el-descriptions-item>
        <el-descriptions-item label="合格来源">{{ plan.qualified }}</el-descriptions-item>
        <el-descriptions-item label="审核排除">{{ plan.excluded }}</el-descriptions-item>
        <el-descriptions-item label="待处理原因">{{ plan.totalBlocked }}</el-descriptions-item>
      </el-descriptions>
      <el-table v-if="plan.totalBlocked" :data="plan.blocked">
        <el-table-column prop="weighingId" label="称重编号" />
        <el-table-column label="阻断原因"><template #default="{row}">{{ reasons[row.reason] ?? row.reason }}</template></el-table-column>
      </el-table>
      <Pagination v-if="plan.totalBlocked" v-model:page="previewPage" :limit="20" :total="plan.totalBlocked" @pagination="preview(previewPage)" />
      <el-checkbox v-if="plan.totalBlocked" v-model="acknowledge">仅处理合格来源，待处理项继续保留</el-checkbox>
      <el-button v-hasPermi="['sanitation:billing:generate']" type="primary" :disabled="!plan.basisCount || (!!plan.totalBlocked && !acknowledge)" @click="generate">生成草稿</el-button>
    </template>
    <el-table v-loading="loading" :data="rows">
      <el-table-column prop="id" label="批次编号" /><el-table-column prop="version" label="版本" />
      <el-table-column label="类型"><template #default="{row}">{{ runTypes[row.runType] }}</template></el-table-column>
      <el-table-column label="状态"><template #default="{row}">{{ statuses[row.status] }}</template></el-table-column>
      <el-table-column label="操作">
        <template #default="{row}">
          <template v-if="row.status === 0">
            <el-button v-hasPermi="['sanitation:billing:confirm']" link type="primary" @click="transition(row,true)">确认</el-button>
            <el-button v-hasPermi="['sanitation:billing:void']" link type="danger" @click="transition(row,false)">作废草稿</el-button>
          </template>
        </template>
      </el-table-column>
    </el-table>
    <Pagination v-model:page="query.pageNo" v-model:limit="query.pageSize" :total="total" @pagination="load" />
  </ContentWrap>
  <Dialog v-model="adjustVisible" title="签名金额调整" width="620px">
    <el-form label-width="145px">
      <el-form-item label="原确认行编号"><el-input v-model.trim="adjustment.originalLineId" @change="adjustPlan=undefined" /></el-form-item>
      <el-form-item label="重量变化参考（kg）"><el-input v-model.trim="weightDifference" @change="adjustPlan=undefined" /></el-form-item>
      <el-button v-hasPermi="['sanitation:billing:preview']" @click="readAdjustment">校验原行</el-button>
      <el-form-item v-if="adjustPlan?.estimatedDifference != null" label="按原价估算（元）">{{ adjustPlan.estimatedDifference }}</el-form-item>
      <el-form-item v-if="adjustPlan" label="原行剩余金额（元）">{{ adjustPlan.balance }}</el-form-item>
      <el-form-item label="调整金额（元）"><el-input v-model.trim="adjustment.amount" placeholder="补收填正数，冲减填负数" /></el-form-item>
      <el-form-item label="调整编号"><el-input v-model.trim="adjustment.reference" /></el-form-item>
      <el-form-item label="证据编号"><el-input v-model.trim="adjustment.evidence" /></el-form-item>
      <el-form-item label="当前依据参考"><el-input v-model.trim="adjustment.currentSourceReference" /></el-form-item>
      <el-form-item label="理由"><el-input v-model.trim="adjustment.reason" type="textarea" /></el-form-item>
    </el-form>
    <template #footer><el-button type="primary" :disabled="!adjustPlan" @click="adjust">生成调整草稿</el-button></template>
  </Dialog>
</template>
<script setup lang="ts">
import { BillingApi, newCommand, runTypes, statuses, type Preview, type Query, type Run } from '@/api/sanitation/billing'
const query = reactive<Query>({ projectId: '', month: '', pageNo: 1, pageSize: 20 })
const checkedQuery = ref<Query>()
const rows = ref<Run[]>([])
const total = ref(0)
const loading = ref(false)
const runType = ref(0)
const plan = ref<Preview>()
const previewPage = ref(1)
const acknowledge = ref(false)
const adjustVisible = ref(false)
const adjustProject = ref('')
const weightDifference = ref('')
const adjustPlan = ref<Awaited<ReturnType<typeof BillingApi.adjustmentPreview>>>()
const adjustment = reactive({ originalLineId: '', amount: '', reference: '', evidence: '', currentSourceReference: '', reason: '' })
const message = useMessage()
const reasons: Record<string, string> = {
  PENDING_REVIEW: '待计量审核', NEEDS_EVIDENCE: '待补充依据', NO_RULE: '未配置适用规则', RULE_CONFLICT: '规则冲突',
  UNTRUSTED_TIME_RECEIPT_MONTH_ONLY: '无可信发生时间（按接收月提示）', UNTRUSTED_VEHICLE_HISTORY: '缺少可信车辆历史',
  INCOMPLETE_SOURCE_ATTRIBUTION: '源单桶归属不完整', INVALID_CHILD_WEIGHTS: '单桶重量与主记录不符',
  AGGREGATE_MULTIPLE_PRODUCERS: '跨主体合计重量待人工处置', DELIVERY_REQUIRED: '缺少有效设施交付',
  ALREADY_BILLED_SOURCE_CHANGED: '已确认来源变化，待调整'
}
function clear() { plan.value = undefined; checkedQuery.value = undefined; acknowledge.value = false; rows.value = [] }
function valid() {
  if (query.projectId && query.month) return true
  message.warning('请输入项目编号并选择服务月')
  return false
}
async function load() {
  if (!valid()) return
  loading.value = true
  try { const page = await BillingApi.runs(query); rows.value = page.list; total.value = page.total }
  finally { loading.value = false }
}
async function preview(page: number) {
  if (!valid()) return
  previewPage.value = page
  if (page === 1) acknowledge.value = false
  checkedQuery.value = { ...query }
  plan.value = await BillingApi.preview({ ...query, runType: runType.value, pageNo: page, pageSize: 20 })
}
async function generate() {
  const p = plan.value, selected = checkedQuery.value
  if (!p || !selected) return
  const reason = await message.prompt('说明本次生成理由及待处理项的安排', '生成草稿')
  await BillingApi.generate({ command: { ...newCommand(selected.projectId, reason.value), expectedDigest: p.digest },
    month: selected.month, runType: runType.value, acknowledgeBlocked: acknowledge.value })
  clear()
  await load()
}
async function transition(row: Run, confirm: boolean) {
  const project = query.projectId
  const reason = await message.prompt(confirm ? '确认本批次全部账单并填写理由' : '填写作废理由', '账单操作')
  await BillingApi.transition(confirm, { ...newCommand(project, reason.value), id: row.id,
    expectedVersion: row.version, expectedDigest: row.basisSha256 })
  await load()
}
function startAdjustment() {
  if (!query.projectId) return message.warning('请输入项目编号')
  adjustProject.value = query.projectId
  adjustPlan.value = undefined
  weightDifference.value = ''
  Object.assign(adjustment, { originalLineId: '', amount: '', reference: '', evidence: '', currentSourceReference: '', reason: '' })
  adjustVisible.value = true
}
async function readAdjustment() {
  adjustPlan.value = await BillingApi.adjustmentPreview({ ...query, projectId: adjustProject.value, originalLineId: adjustment.originalLineId, weightDifference: weightDifference.value || undefined })
}
async function adjust() {
  const p = adjustPlan.value
  if (!p) return
  await BillingApi.adjust({ ...adjustment, command: { ...newCommand(adjustProject.value, adjustment.reason), expectedDigest: p.digest },
    expectedBalance: p.balance })
  adjustVisible.value = false
  query.month = p.serviceMonth
  await load()
}
</script>
