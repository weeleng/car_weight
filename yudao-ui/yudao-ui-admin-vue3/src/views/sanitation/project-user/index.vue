<template>
  <ContentWrap>
    <el-form inline @submit.prevent="search">
      <el-form-item label="项目 ID">
        <el-input v-model.trim="projectId" clearable inputmode="numeric" @keyup.enter="search" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" native-type="submit">查询</el-button>

        <el-button
          v-hasPermi="['sanitation:project-user:grant']"
          @click="form?.open('grant', { projectId: projectId || undefined })"
          >授权</el-button
        >
      </el-form-item>
    </el-form>
    <el-table v-loading="loading" :data="records" row-key="id">
      <el-table-column label="项目 ID" prop="projectId" min-width="105" />
      <el-table-column label="用户 ID" prop="userId" min-width="105" />
      <el-table-column label="成员角色" min-width="115">
        <template #default="{ row }">{{ valueLabel('accessRole', row['accessRole']) }}</template>
      </el-table-column>
      <el-table-column label="历史版本" prop="version" min-width="105" />
      <el-table-column label="生效时间" prop="validFrom" :formatter="dateFormatter" min-width="164" />
      <el-table-column label="结束时间" prop="validTo" :formatter="dateFormatter" min-width="164" />
      <el-table-column fixed="right" label="操作" min-width="220">
        <template #default="{ row }">
          <el-button
            link
            v-hasPermi="['sanitation:project-user:grant']"
            @click="form?.open('grant', row)"
            >授权</el-button
          >
          <el-button
            link
            v-hasPermi="['sanitation:project-user:revoke']"
            @click="form?.open('revoke', row)"
            >撤权</el-button
          >
        </template>
      </el-table-column>
    </el-table>
    <Pagination v-model:page="page" v-model:limit="limit" :total="total" @pagination="load" />
    <ArchiveForm ref="form" @saved="load" />
  </ContentWrap>
</template>

<script setup lang="ts">
import { dateFormatter } from '@/utils/formatTime'
import { ArchiveApi, type ArchiveRow } from '@/api/sanitation/project-user'
import ArchiveForm from './ArchiveForm.vue'

const projectId = ref('')

const form = ref<InstanceType<typeof ArchiveForm>>()
const page = ref(1)
const limit = ref(10)
const records = ref<ArchiveRow[]>([])
const total = ref(0)
const loading = ref(false)
let sequence = 0

const options: Record<string, Array<[number | string, string]>> = {
  accessRole: [
    [0, '成员'],
    [1, '管理员']
  ]
}
function valueLabel(field: string, value: string | number | null | undefined) {
  return options[field]?.find(([candidate]) => candidate === value)?.[1] ?? value ?? '—'
}
async function load() {
  if (!projectId.value) {
    records.value = []
    total.value = 0
    return
  }
  const id = ++sequence
  loading.value = true
  try {
    const data = await ArchiveApi.page({
      pageNo: page.value,
      pageSize: limit.value,
      projectId: projectId.value || undefined
    })
    if (sequence !== id) return
    records.value = data.list
    total.value = data.total
  } finally {
    if (sequence === id) loading.value = false
  }
}
function search() {
  page.value = 1
  void load()
}

onMounted(load)
</script>
