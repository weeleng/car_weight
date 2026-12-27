<template>
  <el-dialog
    v-model="visible"
    :title="area ? `区域版本历史 · ${area.code}` : '区域版本历史'"
    width="1080px"
    destroy-on-close
  >
    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="版本按追加历史保存；停用版本仍可查阅，但不会被当作当前有效区域。"
    />
    <div class="history-toolbar">
      <el-button type="primary" :loading="loading" @click="load">刷新历史</el-button>
      <span v-if="area" class="cell-note"
        >区域 {{ area.geofenceId }} · 当前版本 v{{ area.latestVersion.version }}</span
      >
    </div>
    <el-alert v-if="error" type="warning" :closable="false" :title="error" show-icon />
    <el-table
      v-loading="loading"
      :data="versions"
      border
      class="mt-12px"
      @row-click="selectVersion"
    >
      <el-table-column prop="version" label="版本" width="72" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.areaStatus === 'ENABLED' ? 'success' : 'info'">{{
            areaStatusLabels[row.areaStatus]
          }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="areaName" label="区域名称" min-width="150" show-overflow-tooltip />
      <el-table-column label="操作" width="105">
        <template #default="{ row }">{{ actionTypeLabels[row.actionType] }}</template>
      </el-table-column>
      <el-table-column label="坐标系" width="190">
        <template #default="{ row }">{{ crsLabels[row.coordinateSystem] }}</template>
      </el-table-column>
      <el-table-column prop="vertexCount" label="顶点" width="72" />
      <el-table-column label="生效区间（UTC）" min-width="245">
        <template #default="{ row }">
          <div>{{ formatUtc(row.effectiveFrom) }}</div>
          <div class="cell-note">{{
            row.effectiveTo ? `至 ${formatUtc(row.effectiveTo)}` : '至下一版本生效'
          }}</div>
        </template>
      </el-table-column>
      <el-table-column label="来源" min-width="170" show-overflow-tooltip>
        <template #default="{ row }"
          >{{ sourceProviderLabels[row.sourceProvider] }} · {{ row.sourceReference }}</template
        >
      </el-table-column>
      <el-table-column label="操作" width="90" fixed="right">
        <template #default="{ row }"
          ><el-button link type="primary" @click.stop="selectVersion(row)"
            >详情</el-button
          ></template
        >
      </el-table-column>
    </el-table>
    <div class="history-pagination">
      <el-pagination
        v-model:current-page="pageNo"
        :page-size="pageSize"
        :total="total"
        layout="total, prev, pager, next"
        @current-change="load"
      />
    </div>
    <el-descriptions v-if="selected" title="版本完整信息" border :column="3" class="mt-12px">
      <el-descriptions-item label="版本"
        >v{{ selected.version }} / {{ selected.versionId }}</el-descriptions-item
      >
      <el-descriptions-item label="名称">{{ selected.areaName }}</el-descriptions-item>
      <el-descriptions-item label="状态">{{
        areaStatusLabels[selected.areaStatus]
      }}</el-descriptions-item>
      <el-descriptions-item label="坐标系">{{
        crsLabels[selected.coordinateSystem]
      }}</el-descriptions-item>
      <el-descriptions-item label="操作者">{{ selected.actorUserId }}</el-descriptions-item>
      <el-descriptions-item label="原因">{{ selected.reason }}</el-descriptions-item>
      <el-descriptions-item label="生效" :span="1">{{
        formatUtc(selected.effectiveFrom)
      }}</el-descriptions-item>
      <el-descriptions-item label="结束" :span="1">{{
        selected.effectiveTo ? formatUtc(selected.effectiveTo) : '下一版本生效'
      }}</el-descriptions-item>
      <el-descriptions-item label="来源" :span="1">{{
        sourceProviderLabels[selected.sourceProvider]
      }}</el-descriptions-item>
      <el-descriptions-item label="来源说明" :span="3">{{
        selected.sourceReference
      }}</el-descriptions-item>
      <el-descriptions-item label="闭合边界（原值）" :span="3"
        ><span class="mono">{{ polygonText(selected.polygon) }}</span></el-descriptions-item
      >
    </el-descriptions>
    <el-alert
      v-if="selected"
      class="mt-12px"
      type="warning"
      :closable="false"
      show-icon
      title="版本时间与坐标系按服务端返回展示；历史版本不自动代表当前有效区域。"
    />
  </el-dialog>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { GeofenceApi, type GeofenceArea, type GeofenceVersion } from '@/api/sanitation/geofence'
import {
  actionTypeLabels,
  areaStatusLabels,
  crsLabels,
  formatUtc,
  sourceProviderLabels
} from './geofenceModel'

defineOptions({ name: 'SanitationGeofenceHistory' })

const props = defineProps<{ projectId: string }>()
const visible = ref(false)
const loading = ref(false)
const area = ref<GeofenceArea | null>(null)
const versions = ref<GeofenceVersion[]>([])
const selected = ref<GeofenceVersion | null>(null)
const pageNo = ref(1)
const pageSize = 20
const total = ref(0)
const error = ref('')

function open(target: GeofenceArea) {
  area.value = target
  selected.value = target.latestVersion
  pageNo.value = 1
  visible.value = true
  void load()
}

async function load() {
  if (!area.value) return
  loading.value = true
  error.value = ''
  try {
    const result = await GeofenceApi.history({
      projectId: props.projectId,
      geofenceId: area.value.geofenceId,
      pageNo: pageNo.value,
      pageSize
    })
    versions.value = result.list
    total.value = result.total
  } catch (cause) {
    error.value =
      (cause as { response?: { data?: { msg?: string } } }).response?.data?.msg ||
      '版本历史读取失败或权限不足。'
    versions.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

async function selectVersion(version: GeofenceVersion) {
  selected.value = version
  if (!area.value) return
  try {
    selected.value = await GeofenceApi.version({
      projectId: props.projectId,
      geofenceId: area.value.geofenceId,
      version: version.version
    })
  } catch (cause) {
    error.value =
      (cause as { response?: { data?: { msg?: string } } }).response?.data?.msg ||
      '版本详情读取失败。'
  }
}

function polygonText(polygon: string[][]): string {
  return polygon.map((point) => point.join(', ')).join(' → ')
}

defineExpose({ open })
</script>

<style scoped>
.history-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 12px;
}
.history-pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 10px;
}
.mono {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 12px;
  word-break: break-all;
}
.cell-note {
  color: #64748b;
  font-size: 12px;
}
</style>
