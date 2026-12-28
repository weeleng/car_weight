<template>
  <ContentWrap title="项目服务区域与电子围栏">
    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="区域是人工声明的已知边界与不可变版本，不关联车辆、任务、路线、计费或异常事件；空间核验只给出逐点名义关系，不能替代行政、计量或安全事实。"
    />
    <el-alert
      v-if="!projectQuery"
      class="mt-12px"
      type="warning"
      :closable="false"
      show-icon
      title="当前账号没有项目查询权限，不能猜测或代填默认项目。"
    />
    <el-form inline class="project-form" @submit.prevent="reload">
      <el-form-item label="项目" required>
        <el-select
          v-model="projectId"
          filterable
          clearable
          class="w-300px"
          :disabled="!projectQuery || !projects.length"
          placeholder="请选择有权限的项目"
          @change="onProjectChange"
        >
          <el-option
            v-for="project in projects"
            :key="project.id"
            :label="project.label"
            :value="project.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" native-type="submit" :disabled="!projectId" :loading="loading"
          >刷新</el-button
        >
      </el-form-item>
    </el-form>
    <el-alert
      v-if="projectNotice"
      class="mt-8px"
      type="warning"
      :closable="false"
      :title="projectNotice"
      show-icon
    />
  </ContentWrap>

  <template v-if="projectId">
    <ContentWrap title="区域档案">
      <div class="area-toolbar">
        <el-select v-model="filters.areaType" class="w-160px" @change="applyFilters">
          <el-option label="全部类型" value="ALL" />
          <el-option label="服务区域" value="SERVICE_AREA" />
          <el-option label="作业区域" value="OPERATION_AREA" />
        </el-select>
        <el-select v-model="filters.areaStatus" class="w-150px" @change="applyFilters">
          <el-option label="全部状态" value="ALL" />
          <el-option label="启用" value="ENABLED" />
          <el-option label="停用" value="DISABLED" />
        </el-select>
        <el-input
          v-model="filters.name"
          clearable
          maxlength="128"
          class="w-230px"
          placeholder="按当前版本名称字面搜索"
          @keyup.enter="applyFilters"
        />
        <el-button type="primary" @click="applyFilters">查询</el-button>
        <el-button v-if="canManage" type="primary" @click="openCreate">登记区域</el-button>
      </div>
      <el-alert
        v-if="!canQuery"
        type="warning"
        :closable="false"
        show-icon
        title="当前账号缺少电子围栏查询权限，服务端将拒绝列表请求。"
      />
      <el-alert
        v-if="error"
        class="mt-8px"
        type="warning"
        :closable="false"
        :title="error"
        show-icon
      />
      <el-table
        v-loading="loading"
        :data="areas"
        row-key="geofenceId"
        border
        class="mt-12px"
        highlight-current-row
        @current-change="onCurrentChange"
      >
        <el-table-column prop="geofenceId" label="区域ID" width="110" />
        <el-table-column prop="code" label="编码" min-width="150" show-overflow-tooltip />
        <el-table-column label="类型" width="110"
          ><template #default="{ row }">{{
            areaTypeLabels[row.areaType]
          }}</template></el-table-column
        >
        <el-table-column label="当前版本" width="120">
          <template #default="{ row }">
            <el-tag :type="row.latestVersion.areaStatus === 'ENABLED' ? 'success' : 'info'">{{
              areaStatusLabels[row.latestVersion.areaStatus]
            }}</el-tag>
            <span> v{{ row.latestVersion.version }}</span>
          </template>
        </el-table-column>
        <el-table-column
          prop="latestVersion.areaName"
          label="当前名称"
          min-width="180"
          show-overflow-tooltip
        />
        <el-table-column label="坐标系" width="180"
          ><template #default="{ row }">{{
            crsLabels[row.latestVersion.coordinateSystem]
          }}</template></el-table-column
        >
        <el-table-column label="生效时间（UTC）" min-width="230"
          ><template #default="{ row }">{{
            formatUtc(row.latestVersion.effectiveFrom)
          }}</template></el-table-column
        >
        <el-table-column label="操作" min-width="310" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click.stop="openHistory(row)">历史</el-button>
            <el-button v-if="canVerify" link type="primary" @click.stop="selectForVerify(row)"
              >核验</el-button
            >
            <el-button
              v-if="canManage && row.latestVersion.areaStatus === 'ENABLED'"
              link
              type="primary"
              @click.stop="openRevise(row)"
              >修改</el-button
            >
            <el-button
              v-if="canManage && row.latestVersion.areaStatus === 'ENABLED'"
              link
              type="warning"
              @click.stop="changeStatus(row, 'DISABLE')"
              >停用</el-button
            >
            <el-button
              v-if="canManage && row.latestVersion.areaStatus === 'DISABLED'"
              link
              type="success"
              @click.stop="changeStatus(row, 'ENABLE')"
              >启用</el-button
            >
          </template>
        </el-table-column>
      </el-table>
      <el-empty
        v-if="!loading && !areas.length"
        description="当前页没有符合条件的区域"
        :image-size="70"
      />
      <div class="pagination">
        <el-pagination
          v-model:current-page="pageNo"
          :page-size="pageSize"
          :total="total"
          layout="total, prev, pager, next"
          @current-change="loadAreas"
        />
      </div>
    </ContentWrap>

    <ContentWrap title="区域地图预览">
      <SpatialMap
        v-if="selectedArea"
        :mode="mapMode"
        :title="`区域 ${selectedArea.code} · v${selectedArea.latestVersion.version}`"
        :locations="[]"
        :area-polygons="areaMap"
        :verification-points="[]"
        :map-config="mapConfig"
        :picking="false"
      />
      <div v-if="selectedArea" class="map-mode-inline">
        <el-radio-group v-model="mapMode" size="small">
          <el-radio-button value="WGS84">WGS84 视图</el-radio-button>
          <el-radio-button value="CGCS2000">CGCS2000 独立视图</el-radio-button>
        </el-radio-group>
        <span class="source-note">仅同坐标系区域参与绘制；历史或停用版本不视为当前有效区域。</span>
      </div>
      <el-empty v-else description="从区域列表选择一行以查看同坐标系示意图。" :image-size="70" />
    </ContentWrap>

    <ContentWrap v-if="verifyArea" title="只读空间核验">
      <GeofenceVerify :project-id="projectId" :area="verifyArea" />
    </ContentWrap>

    <ContentWrap v-if="verifyArea && canExecutionReview" title="车辆作业空间执行复核">
      <GeofenceExecutionReview :project-id="projectId" :area="verifyArea" />
    </ContentWrap>
  </template>
  <el-empty v-else description="请先选择有权限的项目，页面不会默认选择项目。" />

  <GeofenceEditor ref="editorRef" :project-id="projectId" @saved="onSaved" />
  <GeofenceHistory ref="historyRef" :project-id="projectId" />
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import ContentWrap from '@/components/ContentWrap/src/ContentWrap.vue'
import { ArchiveApi as ProjectApi, type ArchiveRow } from '@/api/sanitation/project'
import {
  GeofenceApi,
  type GeofenceArea,
  type GeofenceAreaStatus,
  type GeofenceAreaType
} from '@/api/sanitation/geofence'
import SpatialMap from '@/views/sanitation/spatial/SpatialMap.vue'
import { readSpatialMapConfig } from '@/views/sanitation/spatial/mapConfig'
import GeofenceEditor from './GeofenceEditor.vue'
import GeofenceHistory from './GeofenceHistory.vue'
import GeofenceVerify from './GeofenceVerify.vue'
import GeofenceExecutionReview from './GeofenceExecutionReview.vue'
import {
  areaMapLayer,
  areaStatusLabels,
  areaTypeLabels,
  crsLabels,
  formatUtc,
  hasAllPermissions,
  newRequestId
} from './geofenceModel'

defineOptions({ name: 'SanitationGeofence' })

const mapConfig = readSpatialMapConfig()
const projectId = ref('')
const projects = ref<Array<{ id: string; label: string }>>([])
const projectNotice = ref('')
const projectQuery = computed(() => hasAllPermissions(['sanitation:project:query']))
const canQuery = computed(() => hasAllPermissions(['sanitation:geofence:query']))
const canManage = computed(() =>
  hasAllPermissions(['sanitation:geofence:query', 'sanitation:geofence:manage'])
)
const canVerify = computed(() =>
  hasAllPermissions(['sanitation:geofence:query', 'sanitation:geofence:verify'])
)
const canExecutionReview = computed(() =>
  hasAllPermissions([
    'sanitation:geofence:query',
    'sanitation:geofence:verify',
    'sanitation:track:query'
  ])
)
const filters = reactive<{
  areaType: GeofenceAreaType | 'ALL'
  areaStatus: GeofenceAreaStatus | 'ALL'
  name: string
}>({
  areaType: 'ALL',
  areaStatus: 'ALL',
  name: ''
})
const areas = ref<GeofenceArea[]>([])
const total = ref(0)
const pageNo = ref(1)
const pageSize = 20
const loading = ref(false)
const error = ref('')
const selectedArea = ref<GeofenceArea | null>(null)
const verifyArea = ref<GeofenceArea | null>(null)
const mapMode = ref<'WGS84' | 'CGCS2000'>('WGS84')
const editorRef = ref<InstanceType<typeof GeofenceEditor>>()
const historyRef = ref<InstanceType<typeof GeofenceHistory>>()
let projectGeneration = 0
let disposed = false

const areaMap = computed(() => {
  const layer = selectedArea.value ? areaMapLayer(selectedArea.value) : null
  return layer ? [layer] : []
})

async function loadProjects() {
  if (!projectQuery.value) return
  try {
    const result = await ProjectApi.page({ pageNo: 1, pageSize: 100 })
    if (disposed) return
    projects.value = result.list.flatMap((row: ArchiveRow) => {
      const id = row.id === null || row.id === undefined ? '' : String(row.id)
      return id ? [{ id, label: `${String(row.projectName ?? id)}（${id}）` }] : []
    })
    if (result.total > result.list.length)
      projectNotice.value = '可访问项目超过 100 条，页面只列出当前安全页。'
  } catch {
    if (!disposed) projectNotice.value = '项目列表读取失败或无权访问。'
  }
}

function onProjectChange() {
  projectGeneration += 1
  clearProjectState()
  if (projectId.value) void loadAreas()
}

function clearProjectState() {
  areas.value = []
  total.value = 0
  pageNo.value = 1
  clearSelection()
  error.value = ''
}

function clearSelection() {
  selectedArea.value = null
  verifyArea.value = null
  mapMode.value = 'WGS84'
}

function applyFilters() {
  pageNo.value = 1
  void loadAreas()
}

async function loadAreas() {
  if (!projectId.value || !canQuery.value) {
    clearSelection()
    return
  }
  const ticket = ++projectGeneration
  loading.value = true
  error.value = ''
  try {
    const name = filters.name.trim()
    const result = await GeofenceApi.page({
      projectId: projectId.value,
      pageNo: pageNo.value,
      pageSize,
      areaType: filters.areaType === 'ALL' ? undefined : filters.areaType,
      areaStatus: filters.areaStatus === 'ALL' ? undefined : filters.areaStatus,
      ...(name ? { name } : {})
    })
    if (ticket !== projectGeneration) return
    areas.value = result.list
    total.value = result.total
    const selectedId = selectedArea.value?.geofenceId
    const verifyId = verifyArea.value?.geofenceId
    selectedArea.value = selectedId
      ? result.list.find((item) => item.geofenceId === selectedId) || null
      : null
    verifyArea.value =
      selectedArea.value && verifyId
        ? result.list.find((item) => item.geofenceId === verifyId) || null
        : null
    if (selectedArea.value) mapMode.value = selectedArea.value.latestVersion.coordinateSystem
  } catch (cause) {
    if (ticket === projectGeneration) {
      areas.value = []
      total.value = 0
      clearSelection()
      error.value =
        (cause as { response?: { data?: { msg?: string } } }).response?.data?.msg ||
        '区域列表读取失败或权限不足。'
    }
  } finally {
    if (ticket === projectGeneration) loading.value = false
  }
}

async function reload() {
  pageNo.value = 1
  await loadAreas()
}

function onCurrentChange(row: GeofenceArea | null) {
  selectedArea.value = row
  if (!row) {
    verifyArea.value = null
    mapMode.value = 'WGS84'
    return
  }
  mapMode.value = row.latestVersion.coordinateSystem
}

function openCreate() {
  editorRef.value?.open(null)
}
function openRevise(row: GeofenceArea) {
  editorRef.value?.open(row)
}
function openHistory(row: GeofenceArea) {
  historyRef.value?.open(row)
}
function selectForVerify(row: GeofenceArea) {
  verifyArea.value = row
  selectedArea.value = row
  mapMode.value = row.latestVersion.coordinateSystem
}

async function onSaved(result: { geofenceId: string; version: number }) {
  await loadAreas()
  const row = areas.value.find((item) => item.geofenceId === result.geofenceId)
  if (row) {
    selectedArea.value = row
    mapMode.value = row.latestVersion.coordinateSystem
  } else {
    clearSelection()
  }
}

async function changeStatus(row: GeofenceArea, action: 'DISABLE' | 'ENABLE') {
  try {
    const prompt = await ElMessageBox.prompt(
      `${action === 'DISABLE' ? '停用' : '启用'}区域 ${row.code} 的原因`,
      '操作确认',
      {
        inputPattern: /\S+/,
        inputErrorMessage: '原因不能为空',
        confirmButtonText: '提交',
        cancelButtonText: '取消'
      }
    )
    const reason = typeof prompt.value === 'string' ? prompt.value : ''
    const command = {
      projectId: projectId.value,
      geofenceId: row.geofenceId,
      expectedVersion: row.latestVersion.version,
      requestId: newRequestId(),
      reason
    }
    if (action === 'DISABLE') await GeofenceApi.disable(command)
    else await GeofenceApi.enable(command)
    ElMessage.success(
      action === 'DISABLE' ? '区域已停用，新版本已追加' : '区域已启用，新版本已追加'
    )
    await loadAreas()
  } catch (cause) {
    if (cause === 'cancel' || cause === 'close') return
    const reply = cause as { response?: { data?: { msg?: string } }; message?: string }
    ElMessage.error(
      reply?.response?.data?.msg || reply?.message || '状态转换失败，请核对权限、版本及输入。'
    )
  }
}

onMounted(() => {
  void loadProjects()
})
watch(projectQuery, (allowed) => {
  if (allowed) return
  projects.value = []
  projectId.value = ''
  projectGeneration += 1
  clearProjectState()
  projectNotice.value = '当前账号缺少项目查询权限，已清除项目、区域和核验展示。'
})
watch(canQuery, (allowed) => {
  if (allowed) return
  projectGeneration += 1
  areas.value = []
  total.value = 0
  clearSelection()
})
onBeforeUnmount(() => {
  disposed = true
  projectGeneration += 1
})
</script>

<style scoped>
.project-form {
  margin-top: 12px;
}
.area-toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}
.pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}
.map-mode-inline {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 10px;
}
.source-note {
  color: #64748b;
  font-size: 12px;
}
.mt-8px {
  margin-top: 8px;
}
.mt-12px {
  margin-top: 12px;
}
</style>
