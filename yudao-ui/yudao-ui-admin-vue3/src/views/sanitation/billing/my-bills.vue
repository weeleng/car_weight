<template>
  <ContentWrap>
    <el-alert v-if="!queryPermitted" type="warning" :closable="false" title="当前账号没有客户账单查询权限。" />
    <template v-else>
      <el-alert v-if="errorMessage" type="error" :closable="false" :title="errorMessage" class="mb-3" />
      <el-form inline @submit.prevent="search">
        <el-form-item label="授权范围">
          <el-select v-model="selectedKey" filterable placeholder="请选择已授权项目和责任主体" style="min-width: 360px" @change="onScopeChange">
            <el-option v-for="scope in scopes" :key="scopeKey(scope)"
                       :label="`${scope.projectName} / ${scope.producerName}`" :value="scopeKey(scope)" />
          </el-select>
        </el-form-item>
        <el-form-item label="账期">
          <el-date-picker v-model="month" type="month" value-format="YYYY-MM" placeholder="选择月份" />
        </el-form-item>
        <el-button :loading="loading" native-type="submit">查询</el-button>
        <el-button link type="primary" @click="loadScopes">刷新授权范围</el-button>
      </el-form>
      <el-pagination v-if="scopeTotal > scopePageSize" small background layout="prev, next"
                     :current-page="scopePageNo" :page-size="scopePageSize" :total="scopeTotal"
                     @current-change="changeScopePage" class="mb-3" />
      <el-empty v-if="!scopeLoading && !scopes.length" description="当前账号暂无有效的责任主体账单授权" />

      <el-descriptions v-if="billPage" border :column="3" class="mb-3">
        <el-descriptions-item label="已确认原计费及补充（元）">{{ billPage.confirmedOriginal }}</el-descriptions-item>
        <el-descriptions-item label="签名调整（元）">{{ billPage.confirmedAdjustment }}</el-descriptions-item>
        <el-descriptions-item label="已确认应收（元）">{{ billPage.confirmedReceivable }}</el-descriptions-item>
      </el-descriptions>

      <el-table v-if="billPage" v-loading="loading" :data="billPage.list">
        <el-table-column prop="id" label="账单编号" />
        <el-table-column prop="month" label="账期" />
        <el-table-column label="账单类型"><template #default="{ row }">{{ runTypeLabels[row.runType] }}</template></el-table-column>
        <el-table-column prop="producerNameSnapshot" label="责任主体" />
        <el-table-column prop="amount" label="账单金额（元）" />
        <el-table-column label="结算适用"><template #default="{ row }">{{ row.applicable ? '适用' : '不适用' }}</template></el-table-column>
        <el-table-column label="收款状态"><template #default="{ row }">{{ statusLabel(row, 'paid') }}</template></el-table-column>
        <el-table-column label="开票状态"><template #default="{ row }">{{ statusLabel(row, 'invoice') }}</template></el-table-column>
        <el-table-column label="操作">
          <template #default="{ row }"><el-button link type="primary" @click="openDetail(row)">账单明细</el-button></template>
        </el-table-column>
      </el-table>
      <Pagination v-if="billPage" v-model:page="pageNo" v-model:limit="pageSize" :total="billPage.total" @pagination="loadBills" />
    </template>

    <Dialog v-model="detailVisible" title="月度账单明细" width="860px">
      <template v-if="detail">
        <el-descriptions border :column="3">
          <el-descriptions-item label="账单编号">{{ detail.customerBill.id }}</el-descriptions-item>
          <el-descriptions-item label="账期">{{ detail.customerBill.month }}</el-descriptions-item>
          <el-descriptions-item label="责任主体">{{ detail.customerBill.producerNameSnapshot }}</el-descriptions-item>
          <el-descriptions-item label="账单类型">{{ runTypeLabels[detail.customerBill.runType] }}</el-descriptions-item>
          <el-descriptions-item label="账单金额（元）">{{ detail.customerBill.amount }}</el-descriptions-item>
          <el-descriptions-item label="收款/开票">
            {{ statusLabel(detail.customerBill, 'paid') }} / {{ statusLabel(detail.customerBill, 'invoice') }}
          </el-descriptions-item>
        </el-descriptions>
        <el-table :data="detail.lines.list" class="mt-4">
          <el-table-column prop="id" label="费用行编号" />
          <el-table-column label="费用类型"><template #default="{ row }">{{ lineTypeLabels[row.lineType] || row.lineType }}</template></el-table-column>
          <el-table-column prop="wasteType" label="垃圾类别" />
          <el-table-column label="计费重量（kg）"><template #default="{ row }">{{ row.weightKg || '—' }}</template></el-table-column>
          <el-table-column label="单价（元/kg）"><template #default="{ row }">{{ row.unitPrice || '—' }}</template></el-table-column>
          <el-table-column prop="amount" label="金额（元）" />
        </el-table>
        <Pagination v-model:page="detailPage" :limit="20" :total="detail.lines.total" @pagination="loadDetail" />
      </template>
    </Dialog>
  </ContentWrap>
</template>

<script setup lang="ts">
import {
  CustomerBillApi,
  lineTypeLabels,
  runTypeLabels,
  type CustomerBill,
  type CustomerBillPage,
  type CustomerScope
} from '@/api/sanitation/billing/settlement'
import { checkPermi } from '@/utils/permission'

const queryPermitted = computed(() => checkPermi(['sanitation:billing:customer-query']))
const scopes = ref<CustomerScope[]>([])
const scopeTotal = ref(0)
const scopePageNo = ref(1)
const scopePageSize = 20
const scopeLoading = ref(false)
const selectedKey = ref('')
const month = ref('')
const pageNo = ref(1)
const pageSize = ref(20)
const billPage = ref<CustomerBillPage>()
const loading = ref(false)
const errorMessage = ref('')
const detailVisible = ref(false)
const detail = ref<Awaited<ReturnType<typeof CustomerBillApi.detail>>>()
const detailPage = ref(1)
const detailBillId = ref('')
let scopeSequence = 0
let billSequence = 0
let detailSequence = 0

const selectedScope = computed(() => scopes.value.find((item) => scopeKey(item) === selectedKey.value))

function scopeKey(scope: CustomerScope) { return `${scope.projectId}:${scope.producerId}` }
function inlineScope(): CustomerScope | undefined { return selectedScope.value }
function statusLabel(row: CustomerBill, kind: 'paid' | 'invoice') {
  if (!row.applicable) return '不适用'
  const value = kind === 'paid' ? row.paidStatus : row.invoiceStatus
  if (kind === 'paid') return value === 1 ? '已收款' : '未收款'
  return value === 1 ? '已开票' : '未开票'
}

function resetVisibleData() {
  billPage.value = undefined
  detail.value = undefined
  detailVisible.value = false
  pageNo.value = 1
  detailPage.value = 1
}

function clearBusinessData() {
  ++billSequence
  ++detailSequence
  resetVisibleData()
}

async function loadScopes() {
  if (!queryPermitted.value) return
  const sequence = ++scopeSequence
  scopeLoading.value = true
  try {
    const result = await CustomerBillApi.scopes({ pageNo: scopePageNo.value, pageSize: scopePageSize })
    if (sequence !== scopeSequence) return
    scopes.value = result.list
    scopeTotal.value = result.total
    const previousKey = selectedKey.value
    if (!scopes.value.some((item) => scopeKey(item) === selectedKey.value)) {
      selectedKey.value = ''
      if (previousKey) clearBusinessData()
    }
  } catch {
    if (sequence === scopeSequence) {
      scopes.value = []
      scopeTotal.value = 0
      selectedKey.value = ''
      errorMessage.value = '授权范围加载失败，旧数据已清除'
      clearBusinessData()
    }
  } finally {
    if (sequence === scopeSequence) scopeLoading.value = false
  }
}

function changeScopePage(page: number) {
  scopePageNo.value = page
  return loadScopes()
}

function onScopeChange() {
  errorMessage.value = ''
  clearBusinessData()
  if (month.value) return loadBills()
}

function search() {
  errorMessage.value = ''
  pageNo.value = 1
  return loadBills()
}

async function loadBills() {
  const scope = inlineScope()
  if (!scope) {
    errorMessage.value = '请选择有效的授权范围'
    return
  }
  if (!/^[0-9]{4}-(0[1-9]|1[0-2])$/.test(month.value)) {
    errorMessage.value = '请选择有效账期'
    return
  }
  const sequence = ++billSequence
  const requestScope = scopeKey(scope)
  const requestMonth = month.value
  loading.value = true
  billPage.value = undefined
  try {
    const result = await CustomerBillApi.bills({ projectId: scope.projectId, producerId: scope.producerId,
      month: requestMonth, pageNo: pageNo.value, pageSize: pageSize.value })
    if (sequence !== billSequence || requestScope !== selectedKey.value || requestMonth !== month.value) return
    billPage.value = result
    errorMessage.value = ''
  } catch {
    if (sequence !== billSequence) return
    resetVisibleData()
    errorMessage.value = '账单查询失败或授权已变化，旧数据已清除'
    void loadScopes()
  } finally {
    if (sequence === billSequence) loading.value = false
  }
}

async function openDetail(row: CustomerBill) {
  const scope = inlineScope()
  if (!scope) return
  detailBillId.value = row.id
  detailPage.value = 1
  detail.value = undefined
  await loadDetail()
  if (detail.value) detailVisible.value = true
}

async function loadDetail() {
  const scope = inlineScope()
  if (!scope || !detailBillId.value) return
  const sequence = ++detailSequence
  try {
    const result = await CustomerBillApi.detail({ projectId: scope.projectId, producerId: scope.producerId,
      billId: detailBillId.value, pageNo: detailPage.value, pageSize: 20 })
    if (sequence !== detailSequence) return
    detail.value = result
  } catch {
    if (sequence !== detailSequence) return
    detail.value = undefined
    detailVisible.value = false
    errorMessage.value = '该账单当前不可访问，旧明细已清除'
    void loadBills()
  }
}

watch(() => month.value, () => { errorMessage.value = ''; clearBusinessData() })
onMounted(loadScopes)
</script>
