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
        <el-button @click="toggleHistory">{{ history ? '当前档案' : '历史记录' }}</el-button>
        <el-button
          v-hasPermi="['sanitation:device:create']"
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
      <el-table-column label="项目名称" min-width="150">
        <template #default="{ row }">{{ row.projectName ?? '—' }}</template>
      </el-table-column>
      <el-table-column label="设备编码" prop="deviceCode" min-width="105" />
      <el-table-column label="设备名称" prop="deviceName" min-width="105" />
      <el-table-column label="设备 UID" prop="deviceUid" min-width="105" />
      <el-table-column label="车牌号" min-width="130">
        <template #default="{ row }">{{ row.vehiclePlateNumber ?? '—' }}</template>
      </el-table-column>
      <el-table-column label="终端 ID" prop="terminalId" min-width="105" />
      <el-table-column label="状态" min-width="115">
        <template #default="{ row }">{{ valueLabel('status', row['status']) }}</template>
      </el-table-column>
      <el-table-column label="历史版本" prop="version" min-width="105" />
      <el-table-column
        label="生效时间"
        prop="validFrom"
        :formatter="dateFormatter"
        min-width="164"
      />
      <el-table-column label="结束时间" prop="validTo" :formatter="dateFormatter" min-width="164" />
      <el-table-column v-if="!history" fixed="right" label="操作" min-width="220">
        <template #default="{ row }">
          <el-button
            link
            v-hasPermi="['sanitation:device:update']"
            @click="form?.open('update', row)"
            >修改</el-button
          >
          <el-button
            link
            v-hasPermi="['sanitation:device:install']"
            @click="form?.open('install', row)"
            >安装／换装</el-button
          >
          <el-button
            link
            v-hasPermi="['sanitation:device:install']"
            @click="form?.open('uninstall', row)"
            >卸载</el-button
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
import { ArchiveApi, type ArchiveRow } from '@/api/sanitation/device'
import { ArchiveApi as ProjectApi, type ProjectSearchOption } from '@/api/sanitation/project'
import RemoteEntitySelect from '@/components/RemoteEntitySelect/index.vue'
import ArchiveForm from './ArchiveForm.vue'

const projectId = ref('')
const projectLabel = ref('')

const form = ref<InstanceType<typeof ArchiveForm>>()
const history = ref(false)
const page = ref(1)
const limit = ref(10)
const records = ref<ArchiveRow[]>([])
const total = ref(0)
const loading = ref(false)
let sequence = 0

const options: Record<string, Array<[number | string, string]>> = {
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
    const data = await ArchiveApi.page(
      { pageNo: page.value, pageSize: limit.value, projectId: projectId.value || undefined },
      history.value
    )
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

function toggleHistory() {
  history.value = !history.value
  search()
}

onMounted(load)
</script>
