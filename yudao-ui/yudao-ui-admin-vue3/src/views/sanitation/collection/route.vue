<template>
  <ContentWrap>
    <el-form :model="query" inline>
      <el-form-item label="项目">
        <el-select v-model="query.projectId" filterable style="min-width: 220px" @change="search">
          <el-option
            v-for="p in projects"
            :key="p.id"
            :value="String(p.id)"
            :label="String(p.projectName)"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="query.enabled" clearable style="width: 110px">
          <el-option label="启用" :value="1" />
          <el-option label="停用" :value="0" />
        </el-select>
      </el-form-item>
      <el-form-item label="名称"
        ><el-input v-model="query.name" clearable maxlength="128"
      /></el-form-item>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button v-hasPermi="['sanitation:collection:route-manage']" @click="dialog?.open()"
        >新建线路</el-button
      >
    </el-form>
  </ContentWrap>
  <ContentWrap>
    <el-table v-loading="loading" :data="rows" row-key="id">
      <el-table-column prop="id" label="线路编号" width="110" />
      <el-table-column prop="name" label="线路名称" min-width="180" />
      <el-table-column prop="wasteType" label="垃圾类别" width="110">
        <template #default="{ row }">{{ wasteLabels[row.wasteType] || row.wasteType }}</template>
      </el-table-column>
      <el-table-column prop="currentVersion" label="当前版本" width="95" />
      <el-table-column prop="pointCount" label="点位数" width="85" />
      <el-table-column label="状态" width="85">
        <template #default="{ row }"
          ><el-tag :type="row.enabled ? 'success' : 'info'">{{
            row.enabled ? '启用' : '停用'
          }}</el-tag></template
        >
      </el-table-column>
      <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip />
      <el-table-column label="操作" min-width="230">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row)">详情/版本</el-button>
          <el-button
            v-if="row.enabled"
            v-hasPermi="['sanitation:collection:route-manage']"
            link
            type="primary"
            @click="dialog?.open(row)"
            >编辑</el-button
          >
          <el-button
            v-hasPermi="['sanitation:collection:route-manage']"
            link
            :type="row.enabled ? 'danger' : 'success'"
            @click="toggle(row)"
            >{{ row.enabled ? '停用' : '启用' }}</el-button
          >
        </template>
      </el-table-column>
    </el-table>
    <Pagination
      v-model:page="query.pageNo"
      v-model:limit="query.pageSize"
      :total="total"
      @pagination="load"
    />
  </ContentWrap>

  <el-dialog v-model="detailVisible" title="固定线路详情与版本" width="980px">
    <template v-if="detail">
      <el-descriptions border :column="3">
        <el-descriptions-item label="线路编号">{{ detail.id }}</el-descriptions-item>
        <el-descriptions-item label="版本编号">{{ detail.versionId }}</el-descriptions-item>
        <el-descriptions-item label="版本号">{{ detail.version }}</el-descriptions-item>
        <el-descriptions-item label="线路名称">{{ detail.name }}</el-descriptions-item>
        <el-descriptions-item label="垃圾类别">{{
          wasteLabels[detail.wasteType] || detail.wasteType
        }}</el-descriptions-item>
        <el-descriptions-item label="当前状态">{{
          detail.currentEnabled ? '启用' : '停用'
        }}</el-descriptions-item>
        <el-descriptions-item label="操作人">{{ detail.actorId }}</el-descriptions-item>
        <el-descriptions-item label="操作时间">{{
          displayTime(detail.actedAt)
        }}</el-descriptions-item>
        <el-descriptions-item label="原因">{{ detail.reason || '—' }}</el-descriptions-item>
      </el-descriptions>
      <el-table :data="detail.points" border class="mt-4">
        <el-table-column prop="sequenceNo" label="顺序" width="70" />
        <el-table-column prop="producerId" label="责任主体编号" width="130" />
        <el-table-column prop="producerName" label="责任主体快照" />
        <el-table-column prop="servicePointId" label="来源单元编号" width="130"
          ><template #default="{ row }">{{
            row.servicePointId || '整个主体'
          }}</template></el-table-column
        >
        <el-table-column prop="pointName" label="来源单元快照"
          ><template #default="{ row }">{{ row.pointName || '—' }}</template></el-table-column
        >
      </el-table>
      <el-divider content-position="left">版本历史</el-divider>
      <el-table :data="versions" max-height="260">
        <el-table-column prop="version" label="版本" width="70" />
        <el-table-column prop="versionId" label="版本编号" width="110" />
        <el-table-column label="状态" width="80"
          ><template #default="{ row }">{{
            row.enabled ? '启用' : '停用'
          }}</template></el-table-column
        >
        <el-table-column prop="actorId" label="操作人" width="90" />
        <el-table-column label="操作时间" width="180"
          ><template #default="{ row }">{{ displayTime(row.actedAt) }}</template></el-table-column
        >
        <el-table-column prop="reason" label="原因" show-overflow-tooltip />
        <el-table-column label="操作" width="90"
          ><template #default="{ row }"
            ><el-button link type="primary" @click="selectVersion(row.versionId)"
              >查看</el-button
            ></template
          ></el-table-column
        >
      </el-table>
    </template>
  </el-dialog>
  <RouteVersionDialog ref="dialog" @saved="load" />
</template>

<script setup lang="ts">
import { ElMessageBox } from 'element-plus'
import {
  CollectionTemplateApi,
  type RouteDetail,
  type RouteSummary,
  type RouteVersionSummary
} from '@/api/sanitation/collection/templates'
import { ArchiveApi as ProjectApi, type ArchiveRow } from '@/api/sanitation/project'
import RouteVersionDialog from './RouteVersionDialog.vue'
import { displayTime } from './labels'

defineOptions({ name: 'SanitationCollectionRoute' })

const wasteLabels: Record<string, string> = {
  OTHER: '其他垃圾',
  KITCHEN: '厨余垃圾',
  RECYCLABLE: '可回收物',
  HAZARDOUS: '有害垃圾'
}
const projects = ref<ArchiveRow[]>([])
const rows = ref<RouteSummary[]>([])
const total = ref(0)
const loading = ref(false)
const detailVisible = ref(false)
const detail = ref<RouteDetail>()
const versions = ref<RouteVersionSummary[]>([])
const dialog = ref<InstanceType<typeof RouteVersionDialog>>()
const query = reactive({
  projectId: '',
  enabled: undefined as number | undefined,
  name: '',
  pageNo: 1,
  pageSize: 20
})

async function loadProjects() {
  projects.value = (await ProjectApi.page({ pageNo: 1, pageSize: 100, status: 0 })).list
  if (!query.projectId && projects.value.length) query.projectId = String(projects.value[0].id)
}
async function load() {
  if (!query.projectId) {
    rows.value = []
    total.value = 0
    return
  }
  loading.value = true
  try {
    const page = await CollectionTemplateApi.routePage({
      projectId: query.projectId,
      enabled: query.enabled,
      name: query.name.trim() || undefined,
      pageNo: query.pageNo,
      pageSize: query.pageSize
    })
    rows.value = page.list
    total.value = page.total
  } finally {
    loading.value = false
  }
}
function search() {
  query.pageNo = 1
  void load()
}
async function openDetail(row: RouteSummary) {
  const [current, history] = await Promise.all([
    CollectionTemplateApi.routeGet({ projectId: row.projectId, id: row.id }),
    CollectionTemplateApi.routeVersions({
      projectId: row.projectId,
      id: row.id,
      pageNo: 1,
      pageSize: 100
    })
  ])
  detail.value = current
  versions.value = history.list
  detailVisible.value = true
}
async function selectVersion(versionId: string) {
  if (!detail.value) return
  detail.value = await CollectionTemplateApi.routeGet({
    projectId: detail.value.projectId,
    id: detail.value.id,
    versionId
  })
}
async function toggle(row: RouteSummary) {
  const action = row.enabled ? '停用' : '启用'
  const answer = await ElMessageBox.prompt(
    `确认${action}线路 ${row.name}？将追加不可变版本。`,
    `${action}线路`,
    {
      inputValidator: (value) => !!value?.trim() && value.trim().length <= 512
    }
  )
  await CollectionTemplateApi.routeSetEnabled({
    projectId: row.projectId,
    requestId: crypto.randomUUID(),
    id: row.id,
    expectedVersion: row.currentVersion,
    enabled: row.enabled ? 0 : 1,
    reason: answer.value.trim()
  })
  await load()
}
onMounted(async () => {
  await loadProjects()
  await load()
})
</script>
