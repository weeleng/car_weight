<template>
  <ContentWrap>
    <el-form inline @submit.prevent="search">
      <el-form-item label="项目编号"><el-input v-model.trim="query.projectId" /></el-form-item>
      <el-form-item label="服务月"><el-date-picker v-model="query.month" type="month" value-format="YYYY-MM" /></el-form-item>
      <el-form-item label="责任主体编号"><el-input v-model.trim="query.producerId" clearable /></el-form-item>
      <el-button type="primary" native-type="submit">查询</el-button>
      <el-button v-hasPermi="['sanitation:billing:export']" @click="exportSheet">导出 Excel</el-button>
    </el-form>
    <el-descriptions v-if="totals" border :column="3">
      <el-descriptions-item label="已确认原计费（元）">{{ totals.confirmedOriginal }}</el-descriptions-item>
      <el-descriptions-item label="已确认调整（元）">{{ totals.confirmedAdjustment }}</el-descriptions-item>
      <el-descriptions-item label="已确认应收（元）">{{ totals.confirmedReceivable }}</el-descriptions-item>
    </el-descriptions>
    <el-table v-loading="loading" :data="rows">
      <el-table-column prop="id" label="账单编号" />
      <el-table-column prop="producer" label="责任主体" />
      <el-table-column prop="month" label="服务月" />
      <el-table-column label="状态"><template #default="{row}">{{ statuses[row.status] }}</template></el-table-column>
      <el-table-column prop="originalAmount" label="原计费金额（元）" />
      <el-table-column prop="adjustmentAmount" label="签名调整（元）" />
      <el-table-column label="收款状态" width="110">
        <template #default="{row}">
          <span v-if="!statusByBillId[row.id]">—</span>
          <span v-else-if="!statusByBillId[row.id].applicable">不适用</span>
          <el-tag v-else :type="statusByBillId[row.id].paidStatus === 1 ? 'success' : 'info'">
            {{ statusByBillId[row.id].paidStatus === 1 ? '已收款' : '未收款' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="开票状态" width="110">
        <template #default="{row}">
          <span v-if="!statusByBillId[row.id]">—</span>
          <span v-else-if="!statusByBillId[row.id].applicable">不适用</span>
          <el-tag v-else :type="statusByBillId[row.id].invoiceStatus === 1 ? 'success' : 'info'">
            {{ statusByBillId[row.id].invoiceStatus === 1 ? '已开票' : '未开票' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="155">
        <template #default="{row}">
          <el-button link type="primary" @click="openBill(row.id)">明细</el-button>
          <el-button v-if="statusByBillId[row.id]?.applicable"
                     link type="primary" @click="openSettlement(row.id)">结算详情/处置</el-button>
        </template>
      </el-table-column>
    </el-table>
    <Pagination v-model:page="query.pageNo" v-model:limit="query.pageSize" :total="total" @pagination="load" />
  </ContentWrap>
  <Dialog v-model="detailVisible" title="账单明细" width="900px">
    <el-table :data="lines">
      <el-table-column prop="id" label="行编号" /><el-table-column prop="ruleId" label="规则版本编号" />
      <el-table-column prop="wasteType" label="垃圾类别" /><el-table-column prop="weightKg" label="计费重量（kg）" />
      <el-table-column prop="unitPrice" label="单价（元/kg）" /><el-table-column prop="amount" label="金额（元）" />
      <el-table-column label="操作"><template #default="{row}"><el-button link type="primary" @click="openBasis(row)">查看依据</el-button></template></el-table-column>
    </el-table>
    <Pagination v-model:page="detailPage" :limit="20" :total="lineTotal" @pagination="loadBill" />
    <template v-if="selected">
      <el-descriptions border :column="2">
        <el-descriptions-item label="规则与计费快照"><pre class="whitespace-pre-wrap break-all">{{ readable(selected.ruleSnapshot) }}</pre></el-descriptions-item>
      </el-descriptions>
      <el-table :data="basis">
        <el-table-column prop="basis.sourceKey" label="计费来源" /><el-table-column prop="basis.weightKg" label="计费重量（kg）" />
        <el-table-column prop="originalReviewVersion" label="原审核版本" /><el-table-column prop="currentReviewVersion" label="当前审核版本" />
        <el-table-column label="状态"><template #default="{row}">{{ row.changed ? '依据变化待处理' : '无变化' }}</template></el-table-column>
        <el-table-column type="expand"><template #default="{row}"><pre class="whitespace-pre-wrap break-all">{{ readable(row.basis.sourceSnapshot) }}</pre></template></el-table-column>
      </el-table>
      <Pagination v-model:page="basisPage" :limit="20" :total="basisTotal" @pagination="loadBasis" />
    </template>
  </Dialog>
  <SettlementPanel v-model="settlementVisible" :project-id="loadedQuery?.projectId || ''"
                   :bill-id="settlementBillId" :status="selectedStatus" @updated="reloadStatuses" />
</template>
<script setup lang="ts">
import { BillingApi, statuses, type Basis, type BillRow, type Line, type Query } from '@/api/sanitation/billing'
import { BillingSettlementApi, type SettlementStatus } from '@/api/sanitation/billing/settlement'
import SettlementPanel from './SettlementPanel.vue'
import { checkPermi } from '@/utils/permission'
import download from '@/utils/download'

const query = reactive<Query>({ projectId: '', month: '', producerId: '', pageNo: 1, pageSize: 20 })
const rows = ref<BillRow[]>([])
const totals = ref<Awaited<ReturnType<typeof BillingApi.bills>>>()
const total = ref(0)
const loadedQuery = ref<Query>()
const loading = ref(false)
const detailVisible = ref(false)
const billId = ref('')
const detailPage = ref(1)
const lineTotal = ref(0)
const lines = ref<Line[]>([])
const selected = ref<Line>()
const basisPage = ref(1)
const basisTotal = ref(0)
const basis = ref<Basis[]>([])
const statusByBillId = ref<Record<string, SettlementStatus>>({})
const settlementVisible = ref(false)
const settlementBillId = ref('')
const selectedStatus = computed(() => statusByBillId.value[settlementBillId.value])
const message = useMessage()
let listSequence = 0
let statusSequence = 0

function params() { return { ...query, producerId: query.producerId || undefined } }
function valid() {
  if (query.projectId && query.month) return true
  message.warning('请输入项目编号并选择服务月')
  return false
}
async function load() {
  if (!valid()) return
  const sequence = ++listSequence
  loading.value = true
  statusByBillId.value = {}
  settlementVisible.value = false
  try {
    const filters = params()
    const result = await BillingApi.bills(filters)
    if (sequence !== listSequence) return
    totals.value = result
    rows.value = result.list
    total.value = result.total
    loadedQuery.value = filters
    await loadStatuses(filters.projectId, result.list.map((row) => row.id))
  } catch {
    if (sequence === listSequence) {
      rows.value = []
      totals.value = undefined
      total.value = 0
      loadedQuery.value = undefined
      statusByBillId.value = {}
      settlementVisible.value = false
    }
  } finally {
    if (sequence === listSequence) loading.value = false
  }
}
async function loadStatuses(projectId: string, billIds: string[]) {
  const sequence = ++statusSequence
  if (!billIds.length || !checkPermi(['sanitation:billing:query'])) {
    statusByBillId.value = {}
    return
  }
  try {
    const list = await BillingSettlementApi.statusBatch({ projectId, billIds })
    if (sequence !== statusSequence || projectId !== loadedQuery.value?.projectId) return
    statusByBillId.value = Object.fromEntries(list.map((row) => [row.billId, row]))
  } catch {
    if (sequence === statusSequence) statusByBillId.value = {}
  }
}
function reloadStatuses() {
  if (!loadedQuery.value) return
  return loadStatuses(loadedQuery.value.projectId, rows.value.map((row) => row.id))
}
function search() { query.pageNo = 1; return load() }
async function exportSheet() { if (valid()) download.excel(await BillingApi.export(params()), '计费应收台账.xlsx') }
async function openBill(id: string) {
  selected.value = undefined
  billId.value = id
  detailPage.value = 1
  await loadBill()
  detailVisible.value = true
}
async function loadBill() {
  if (!loadedQuery.value) return
  const result = await BillingApi.bill({ ...loadedQuery.value, id: billId.value, pageNo: detailPage.value, pageSize: 20 })
  lines.value = result.lines.list
  lineTotal.value = result.lines.total
}
async function openBasis(line: Line) { selected.value = line; basisPage.value = 1; await loadBasis() }
async function loadBasis() {
  if (!loadedQuery.value || !selected.value) return
  const result = await BillingApi.basis({ ...loadedQuery.value, lineId: selected.value.id, pageNo: basisPage.value, pageSize: 20 })
  basis.value = result.list
  basisTotal.value = result.total
}
function openSettlement(id: string) { settlementBillId.value = id; settlementVisible.value = true }
function readable(json: string) { try { return JSON.stringify(JSON.parse(json), null, 2) } catch { return json } }
</script>
