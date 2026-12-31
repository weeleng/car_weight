<template>
  <ContentWrap>
    <el-form inline @submit.prevent="search">
      <el-form-item label="项目">
        <RemoteEntitySelect
          v-model="projectId"
          v-model:selected-label="projectLabel"
          :remote-method="ProjectApi.search"
          :label-formatter="projectLabelText"
          class="w-320px"
          placeholder="输入项目编号或名称搜索"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" native-type="submit">查询</el-button>

        <el-button
          v-hasPermi="['sanitation:service-point:create']"
          @click="
            form?.open('create', {
              projectId: projectId || undefined,
              projectName: projectLabel || undefined
            })
          "
          >新增</el-button
        >
      </el-form-item>
    </el-form>
    <el-table v-loading="loading" :data="records" row-key="id">
      <el-table-column label="项目 ID" prop="projectId" min-width="105" />
      <el-table-column label="责任主体 ID" prop="producerId" min-width="105" />
      <el-table-column label="单元编码" prop="pointCode" min-width="105" />
      <el-table-column label="单元名称" prop="pointName" min-width="105" />
      <el-table-column label="单元分类" min-width="115">
        <template #default="{ row }">{{ valueLabel('pointType', row['pointType']) }}</template>
      </el-table-column>
      <el-table-column label="状态" min-width="115">
        <template #default="{ row }">{{ valueLabel('status', row['status']) }}</template>
      </el-table-column>
      <el-table-column fixed="right" label="操作" min-width="220">
        <template #default="{ row }">
          <el-button
            link
            v-hasPermi="['sanitation:service-point:update']"
            @click="form?.open('update', row)"
            >修改</el-button
          >
        </template>
      </el-table-column>
    </el-table>
    <Pagination v-model:page="page" v-model:limit="limit" :total="total" @pagination="load" />
    <ArchiveForm ref="form" @saved="load" />
  </ContentWrap>
</template>

<script setup lang="ts">
import { ArchiveApi, type ArchiveRow } from '@/api/sanitation/service-point'
import { ArchiveApi as ProjectApi, type ProjectSearchOption } from '@/api/sanitation/project'
import RemoteEntitySelect from '@/components/RemoteEntitySelect/index.vue'
import ArchiveForm from './ArchiveForm.vue'

const projectId = ref('')
const projectLabel = ref('')

const form = ref<InstanceType<typeof ArchiveForm>>()
const page = ref(1)
const limit = ref(10)
const records = ref<ArchiveRow[]>([])
const total = ref(0)
const loading = ref(false)
let sequence = 0

const options: Record<string, Array<[number | string, string]>> = {
  pointType: [
    ['TENANT_UNIT', '租住户／产生单位'],
    ['COLLECTION_POINT', '收集点'],
    ['OTHER', '其他']
  ],
  status: [
    [0, '启用'],
    [1, '停用']
  ]
}
function valueLabel(field: string, value: string | number | null | undefined) {
  return options[field]?.find(([candidate]) => candidate === value)?.[1] ?? value ?? '—'
}
function projectLabelText(option: ProjectSearchOption) {
  return option.projectName || option.projectCode || '—'
}
async function load() {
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
