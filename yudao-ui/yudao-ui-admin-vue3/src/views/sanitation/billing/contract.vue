<template>
  <ContentWrap>
    <el-form inline @submit.prevent="search">
      <el-form-item label="项目编号"><el-input v-model.trim="query.projectId" /></el-form-item>
      <el-button type="primary" native-type="submit">查询</el-button>
      <el-button v-hasPermi="['sanitation:billing:contract']" @click="edit()">新增合同</el-button>
    </el-form>
    <el-table v-loading="loading" :data="rows">
      <el-table-column prop="contractCode" label="合同编码" />
      <el-table-column prop="revision" label="版本" width="72" />
      <el-table-column prop="producerNameSnapshot" label="责任主体" />
      <el-table-column prop="wasteType" label="垃圾类别" />
          <el-table-column prop="title" label="合同名称" />
      <el-table-column prop="validFrom" label="生效日" /><el-table-column prop="validUntil" label="失效日（不含）" />
      <el-table-column label="操作" width="112"><template #default="{ row }">
        <el-button v-hasPermi="['sanitation:billing:contract']" link type="primary" @click="edit(row)">追加版本</el-button>
      </template></el-table-column>
    </el-table>
    <Pagination v-model:page="query.pageNo" v-model:limit="query.pageSize" :total="total" @pagination="load" />
  </ContentWrap>
  <Dialog v-model="visible" :title="selected ? '追加合同版本' : '新增合同'" width="620px">
    <el-form label-width="132px" @submit.prevent="save">
      <el-form-item label="合同编码"><el-input v-model.trim="draft.code" :disabled="!!selected" /></el-form-item>
      <el-form-item label="责任主体编号"><el-input v-model.trim="draft.producerId" :disabled="!!selected" /></el-form-item>
      <el-form-item label="垃圾类别"><el-select v-model="draft.wasteType" :disabled="!!selected">
        <el-option v-for="(text,key) in wasteLabels" :key="key" :value="key" :label="text" />
      </el-select></el-form-item>
      <el-form-item label="合同名称"><el-input v-model="draft.title" /></el-form-item>
      <el-form-item label="生效日"><el-date-picker v-model="draft.validFrom" value-format="YYYY-MM-DD" /></el-form-item>
      <el-form-item label="失效日（不含）"><el-date-picker v-model="draft.validUntil" value-format="YYYY-MM-DD" /></el-form-item>
      <el-form-item label="证据编号"><el-input v-model.trim="draft.evidenceRef" /></el-form-item>
      <el-form-item label="变更理由"><el-input v-model.trim="reason" type="textarea" /></el-form-item>
    </el-form>
    <template #footer><el-button type="primary" :loading="saving" @click="save">保存</el-button><el-button @click="visible=false">取消</el-button></template>
  </Dialog>
</template>

<script setup lang="ts">
import { BillingApi, newCommand, wasteLabels, type Contract, type Query } from '@/api/sanitation/billing'
const query = reactive<Query>({ projectId: '', pageNo: 1, pageSize: 20 })
const rows = ref<Contract[]>([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const visible = ref(false)
const selected = ref<Contract>()
const draft = reactive({ code: '', producerId: '', wasteType: 'OTHER', validFrom: '', validUntil: '', evidenceRef: '', title: '' })
const reason = ref('')
const targetProject = ref('')
const message = useMessage()
async function load() {
  if (!query.projectId) return message.warning('请输入项目编号')
  loading.value = true
  try {
    const page = await BillingApi.contracts(query)
    rows.value = page.list
    total.value = page.total
  } finally { loading.value = false }
}
function search() { query.pageNo = 1; return load() }
function edit(row?: Contract) {
  if (!query.projectId) return message.warning('请输入项目编号')
  targetProject.value = query.projectId
  selected.value = row
  Object.assign(draft, {
    code: row?.contractCode ?? '', producerId: row?.producerId ?? '', wasteType: row?.wasteType ?? 'OTHER',
    validFrom: '', validUntil: row?.validUntil ?? '', evidenceRef: '', title: row?.title ?? ''
  })
  reason.value = ''
  visible.value = true
}
async function save() {
  const command = newCommand(targetProject.value, reason.value)
  if (selected.value) { command.id = selected.value.id; command.expectedVersion = selected.value.revision }
  const data = { ...draft, producerId: draft.producerId || undefined, command } as Record<string, unknown>

  saving.value = true
  try { await BillingApi.saveContract(!!selected.value, data); visible.value = false; await load() }
  finally { saving.value = false }
}
</script>
