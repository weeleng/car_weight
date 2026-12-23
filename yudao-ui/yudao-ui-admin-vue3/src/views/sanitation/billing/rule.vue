<template>
  <ContentWrap>
    <el-form inline @submit.prevent="search">
      <el-form-item label="项目编号"><el-input v-model.trim="query.projectId" /></el-form-item>
      <el-button type="primary" native-type="submit">查询</el-button>
      <el-button v-hasPermi="['sanitation:billing:rule']" @click="edit()">新增规则</el-button>
    </el-form>
    <el-table v-loading="loading" :data="rows">
      <el-table-column prop="ruleCode" label="规则编码" />
      <el-table-column prop="revision" label="版本" width="72" />
      <el-table-column prop="producerNameSnapshot" label="责任主体" />
      <el-table-column prop="wasteType" label="垃圾类别" />

    <el-table-column label="计费方式"><template #default="{ row }">{{ row.pricingMode === 0 ? '按重量' : '固定月费' }}</template></el-table-column>
    <el-table-column prop="unitPrice" label="单价（元/kg）" /><el-table-column prop="monthlyAmount" label="月费（元）" />
      <el-table-column prop="validFrom" label="生效日" /><el-table-column prop="validUntil" label="失效日（不含）" />
      <el-table-column label="操作" width="112"><template #default="{ row }">
        <el-button v-hasPermi="['sanitation:billing:rule']" link type="primary" @click="edit(row)">追加版本</el-button>
      </template></el-table-column>
    </el-table>
    <Pagination v-model:page="query.pageNo" v-model:limit="query.pageSize" :total="total" @pagination="load" />
  </ContentWrap>
  <Dialog v-model="visible" :title="selected ? '追加规则版本' : '新增规则'" width="620px">
    <el-form label-width="132px" @submit.prevent="save">
      <el-form-item label="规则编码"><el-input v-model.trim="draft.code" :disabled="!!selected" /></el-form-item>
      <el-form-item label="责任主体编号"><el-input v-model.trim="draft.producerId" :disabled="!!selected" /></el-form-item>
      <el-form-item label="垃圾类别"><el-select v-model="draft.wasteType" :disabled="!!selected">
        <el-option v-for="(text,key) in wasteLabels" :key="key" :value="key" :label="text" />
      </el-select></el-form-item>

      <el-form-item label="价格依据"><el-radio-group v-model="draft.sourceType"><el-radio :value="0">政府</el-radio><el-radio :value="1">合同</el-radio></el-radio-group></el-form-item>
      <el-form-item v-if="draft.sourceType === 1" label="合同版本编号"><el-input v-model="draft.contractId" /></el-form-item>
      <el-form-item label="计费方式"><el-radio-group v-model="draft.pricingMode"><el-radio :value="0">按重量</el-radio><el-radio :value="1">完整月费</el-radio></el-radio-group></el-form-item>
      <el-form-item v-if="draft.pricingMode === 0" label="单价（元/kg）"><el-input v-model="draft.unitPrice" /></el-form-item>
      <el-form-item v-else label="月费（元）"><el-input v-model="draft.monthlyAmount" /></el-form-item>
      <el-form-item v-if="draft.pricingMode === 0" label="交付必需"><el-switch v-model="draft.deliveryRequired" :active-value="1" :inactive-value="0" /></el-form-item>
      <el-form-item label="生效日"><el-date-picker v-model="draft.validFrom" value-format="YYYY-MM-DD" /></el-form-item>
      <el-form-item label="失效日（不含）"><el-date-picker v-model="draft.validUntil" value-format="YYYY-MM-DD" /></el-form-item>
      <el-form-item label="证据编号"><el-input v-model.trim="draft.evidenceRef" /></el-form-item>
      <el-form-item label="变更理由"><el-input v-model.trim="reason" type="textarea" /></el-form-item>
    </el-form>
    <template #footer><el-button type="primary" :loading="saving" @click="save">保存</el-button><el-button @click="visible=false">取消</el-button></template>
  </Dialog>
</template>

<script setup lang="ts">
import { BillingApi, newCommand, wasteLabels, type Rule, type Query } from '@/api/sanitation/billing'
const query = reactive<Query>({ projectId: '', pageNo: 1, pageSize: 20 })
const rows = ref<Rule[]>([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const visible = ref(false)
const selected = ref<Rule>()
const draft = reactive({ code: '', producerId: '', wasteType: 'OTHER', validFrom: '', validUntil: '', evidenceRef: '', sourceType: 0, contractId: '', pricingMode: 0, unitPrice: '', monthlyAmount: '', deliveryRequired: 0 })
const reason = ref('')
const targetProject = ref('')
const message = useMessage()
async function load() {
  if (!query.projectId) return message.warning('请输入项目编号')
  loading.value = true
  try {
    const page = await BillingApi.rules(query)
    rows.value = page.list
    total.value = page.total
  } finally { loading.value = false }
}
function search() { query.pageNo = 1; return load() }
function edit(row?: Rule) {
  if (!query.projectId) return message.warning('请输入项目编号')
  targetProject.value = query.projectId
  selected.value = row
  Object.assign(draft, {
    code: row?.ruleCode ?? '', producerId: row?.producerId ?? '', wasteType: row?.wasteType ?? 'OTHER',
    validFrom: '', validUntil: row?.validUntil ?? '', evidenceRef: '', sourceType: row?.sourceType ?? 0, contractId: row?.contractId ?? '', pricingMode: row?.pricingMode ?? 0, unitPrice: row?.unitPrice ?? '', monthlyAmount: row?.monthlyAmount ?? '', deliveryRequired: row?.deliveryRequired ?? 0
  })
  reason.value = ''
  visible.value = true
}
async function save() {
  const command = newCommand(targetProject.value, reason.value)
  if (selected.value) { command.id = selected.value.id; command.expectedVersion = selected.value.revision }
  const data = { ...draft, producerId: draft.producerId || undefined, command } as Record<string, unknown>

  data.contractId = data.sourceType === 1 ? data.contractId : undefined
  data.unitPrice = data.pricingMode === 0 ? data.unitPrice : undefined
  data.monthlyAmount = data.pricingMode === 1 ? data.monthlyAmount : undefined
  if (data.pricingMode === 1) data.deliveryRequired = 0
  saving.value = true
  try { await BillingApi.saveRule(!!selected.value, data); visible.value = false; await load() }
  finally { saving.value = false }
}
</script>
