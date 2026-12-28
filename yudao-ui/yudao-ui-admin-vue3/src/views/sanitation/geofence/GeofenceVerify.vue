<template>
  <div class="geofence-verify">
    <el-empty
      v-if="!area"
      description="请先在区域列表选择一块区域，再执行只读空间核验。"
      :image-size="70"
    />
    <template v-else>
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="核验是逐点名义关系，不判断进出、停留、偏离、违规或实际合规；结果不会写回轨迹、任务、称重或账单。"
      />
      <el-form label-width="110px" class="mt-12px" @submit.prevent="runVerification">
        <el-form-item label="区域">
          <strong
            >{{ area.geofenceId }} · {{ area.code }} · {{ areaTypeLabels[area.areaType] }}</strong
          >
        </el-form-item>
        <el-form-item label="版本" required>
          <el-select v-model="selectedVersion" class="w-300px" :loading="versionLoading">
            <el-option
              v-for="version in versions"
              :key="version.version"
              :value="version.version"
              :label="`v${version.version} · ${areaStatusLabels[version.areaStatus]} · ${actionTypeLabels[version.actionType]}`"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="核验方式" required>
          <el-radio-group v-model="mode">
            <el-radio-button value="LATEST">最新定位</el-radio-button>
            <el-radio-button value="HISTORY">历史轨迹</el-radio-button>
            <el-radio-button value="LOCATION">对象位置</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <template v-if="mode === 'LATEST' || mode === 'HISTORY'">
          <el-form-item label="车辆ID" required>
            <el-input v-model="vehicleId" class="w-230px" placeholder="G20 当前或历史车辆ID" />
            <el-button
              v-if="canVehicleList"
              class="ml-8px"
              :loading="vehicleLoading"
              @click="loadVehicles"
              >读取当前车辆</el-button
            >
            <el-select
              v-if="vehicles.length"
              v-model="vehicleId"
              class="w-230px ml-8px"
              placeholder="选择已读取车辆"
            >
              <el-option
                v-for="vehicle in vehicles"
                :key="vehicle.vehicleId"
                :value="vehicle.vehicleId"
                :label="`${vehicle.plate} · ${vehicle.positionState}`"
              />
            </el-select>
          </el-form-item>
          <el-alert
            v-if="!canTrack"
            type="warning"
            :closable="false"
            show-icon
            title="当前账号缺少空间核验、轨迹查询或项目读取所需权限，服务端会拒绝请求。"
          />
        </template>
        <template v-if="mode === 'HISTORY'">
          <el-form-item label="UTC 开始" required
            ><el-input v-model="from" class="w-320px" placeholder="2026-12-28T00:00:00.000Z"
          /></el-form-item>
          <el-form-item label="UTC 结束" required
            ><el-input v-model="to" class="w-320px" placeholder="2026-12-28T01:00:00.000Z"
          /></el-form-item>
          <el-form-item label="游标"
            ><el-input v-model="cursor" class="w-520px" placeholder="可选；仅使用上页返回的游标"
          /></el-form-item>
          <el-form-item label="每页数量"
            ><el-input-number v-model="limit" :min="1" :max="500"
          /></el-form-item>
        </template>
        <template v-if="mode === 'LOCATION'">
          <el-form-item label="对象类型" required>
            <el-radio-group v-model="objectType">
              <el-radio-button value="PRODUCER">责任主体</el-radio-button>
              <el-radio-button value="SERVICE_POINT">服务点</el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="主体ID" required
            ><el-input v-model="producerId" class="w-230px"
          /></el-form-item>
          <el-form-item v-if="objectType === 'SERVICE_POINT'" label="服务点ID" required>
            <el-input v-model="servicePointId" class="w-230px" />
          </el-form-item>
          <el-alert
            v-if="!canLocation"
            type="warning"
            :closable="false"
            show-icon
            title="当前账号缺少空间档案、责任主体或服务点查询权限；服务端会拒绝请求。"
          />
        </template>
        <el-form-item>
          <el-button type="primary" native-type="submit" :loading="loading" :disabled="!canRun"
            >执行只读核验</el-button
          >
          <el-button @click="clearResponse">清空结果</el-button>
        </el-form-item>
      </el-form>
      <el-alert v-if="error" type="warning" :closable="false" :title="error" show-icon />
      <template v-if="response">
        <el-alert
          class="mt-12px"
          :type="response.mode === 'LATEST' || response.mode === 'LOCATION' ? 'info' : 'success'"
          :closable="false"
          show-icon
          :title="`${response.mode === 'LATEST' ? '当前定位' : response.mode === 'HISTORY' ? '历史轨迹' : '对象位置'}核验结果 · ${response.interpretation}`"
        />
        <el-descriptions border :column="4" class="mt-8px">
          <el-descriptions-item label="查询时刻（UTC）">{{
            formatUtc(response.queriedAt)
          }}</el-descriptions-item>
          <el-descriptions-item label="区域版本"
            >v{{ response.areaVersion.version }}</el-descriptions-item
          >
          <el-descriptions-item label="区域状态">{{
            areaStatusLabels[response.areaVersion.areaStatus]
          }}</el-descriptions-item>
          <el-descriptions-item label="结果统计"
            >内 {{ response.summary.inside }} / 外 {{ response.summary.outside }} / 边
            {{ response.summary.boundary }} / 未知
            {{ response.summary.unknown }}</el-descriptions-item
          >
        </el-descriptions>
        <div class="map-mode">
          <span class="cell-note">地图视图（只展示同 CRS 且已由服务端返回的点）：</span>
          <el-radio-group v-model="mapMode" size="small">
            <el-radio-button value="WGS84">WGS84</el-radio-button>
            <el-radio-button value="CGCS2000">CGCS2000</el-radio-button>
          </el-radio-group>
        </div>
        <SpatialMap
          class="mt-8px"
          :mode="mapMode"
          :title="`区域 ${response.geofenceId} · 版本 v${response.areaVersion.version}`"
          :locations="[]"
          :area-polygons="mapAreas"
          :verification-points="mapPoints"
          :map-config="mapConfig"
          :picking="false"
        />
        <el-table :data="response.items" border class="mt-12px">
          <el-table-column label="结果" width="100">
            <template #default="{ row }"
              ><el-tag :type="resultTag(row.result)">{{
                verificationResultLabels[row.result]
              }}</el-tag></template
            >
          </el-table-column>
          <el-table-column label="原因" width="210"
            ><template #default="{ row }">{{
              row.reasonCode ? reasonCodeLabels[row.reasonCode] || row.reasonCode : '—'
            }}</template></el-table-column
          >
          <el-table-column label="质量" width="210"
            ><template #default="{ row }">{{ row.quality }}</template></el-table-column
          >
          <el-table-column label="来源与原始值" min-width="420"
            ><template #default="{ row }">{{ sourceText(row.source) }}</template></el-table-column
          >
        </el-table>
        <el-button
          v-if="response.nextCursor"
          class="mt-10px"
          @click="cursor = response.nextCursor || ''"
          >使用下一页游标</el-button
        >
        <p v-if="response.mode === 'HISTORY'" class="source-note"
          >历史核验仅覆盖本页样本，不是连续路径、完整轨迹或冻结全集；迟到定位可能在下一次查询出现。</p
        >
      </template>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import {
  GeofenceApi,
  type GeofenceArea,
  type GeofenceMode,
  type GeofenceObjectPoint,
  type GeofenceResult,
  type GeofenceVersion,
  type GeofenceVerificationResponse,
  type GeofenceVehiclePoint
} from '@/api/sanitation/geofence'
import { SpatialApi, type SpatialVehicle } from '@/api/sanitation/spatial'
import SpatialMap from '@/views/sanitation/spatial/SpatialMap.vue'
import { readSpatialMapConfig } from '@/views/sanitation/spatial/mapConfig'
import {
  actionTypeLabels,
  areaStatusLabels,
  areaTypeLabels,
  formatUtc,
  hasAllPermissions,
  reasonCodeLabels,
  verificationMapPoints,
  verificationResultLabels,
  versionMapLayer
} from './geofenceModel'

defineOptions({ name: 'SanitationGeofenceVerify' })

const props = defineProps<{ projectId: string; area: GeofenceArea | null }>()
const mapConfig = readSpatialMapConfig()
const versions = ref<GeofenceVersion[]>([])
const selectedVersion = ref(1)
const versionLoading = ref(false)
const versionReady = ref(false)
const mode = ref<GeofenceMode>('LATEST')
const vehicleId = ref('')
const from = ref('')
const to = ref('')
const cursor = ref('')
const limit = ref(100)
const objectType = ref<'PRODUCER' | 'SERVICE_POINT'>('PRODUCER')
const producerId = ref('')
const servicePointId = ref('')
const loading = ref(false)
const vehicleLoading = ref(false)
const vehicles = ref<SpatialVehicle[]>([])
const response = ref<GeofenceVerificationResponse | null>(null)
const error = ref('')
const mapMode = ref<'WGS84' | 'CGCS2000'>('WGS84')
let versionGeneration = 0
let verificationGeneration = 0
let vehicleGeneration = 0

const canTrack = computed(() =>
  hasAllPermissions([
    'sanitation:geofence:query',
    'sanitation:geofence:verify',
    'sanitation:track:query'
  ])
)
const canVehicleList = computed(() =>
  hasAllPermissions(['sanitation:spatial:query', 'sanitation:track:query'])
)
const canLocation = computed(
  () =>
    hasAllPermissions([
      'sanitation:geofence:query',
      'sanitation:geofence:verify',
      'sanitation:spatial:query',
      'sanitation:producer:query'
    ]) &&
    (objectType.value === 'PRODUCER' || hasAllPermissions(['sanitation:service-point:query']))
)
const canRun = computed(
  () =>
    (mode.value === 'LOCATION' ? canLocation.value : canTrack.value) &&
    Boolean(props.area) &&
    versionReady.value &&
    !versionLoading.value
)
const selectedVersionView = computed(
  () => versions.value.find((item) => item.version === selectedVersion.value) || null
)
const mapAreas = computed(() => {
  const version = response.value?.areaVersion || selectedVersionView.value
  if (!version || !props.area) return []
  const layer = versionMapLayer(
    props.area.geofenceId,
    version,
    version.version !== props.area.latestVersion.version || version.areaStatus === 'DISABLED'
  )
  return layer ? [layer] : []
})
const mapPoints = computed(() => (response.value ? verificationMapPoints(response.value) : []))

watch(
  () => props.area,
  async (area) => {
    const ticket = ++versionGeneration
    vehicleGeneration += 1
    clearResponse()
    vehicles.value = []
    versions.value = []
    versionReady.value = false
    versionLoading.value = false
    vehicleLoading.value = false
    if (!area) return
    selectedVersion.value = area.latestVersion.version
    mapMode.value = area.latestVersion.coordinateSystem
    versionLoading.value = true
    try {
      const result = await GeofenceApi.history({
        projectId: props.projectId,
        geofenceId: area.geofenceId,
        pageNo: 1,
        pageSize: 100
      })
      if (ticket !== versionGeneration) return
      versions.value = result.list
      if (!result.list.some((version) => version.version === selectedVersion.value)) {
        throw new Error('区域版本历史未包含当前区域版本。')
      }
      versionReady.value = true
    } catch (cause) {
      if (ticket !== versionGeneration) return
      versions.value = []
      versionReady.value = false
      clearResponse()
      error.value =
        (cause as { response?: { data?: { msg?: string } } }).response?.data?.msg ||
        '区域版本读取失败。'
    } finally {
      if (ticket === versionGeneration) versionLoading.value = false
    }
  },
  { immediate: true }
)

watch(selectedVersion, () => {
  clearResponse()
  const version = selectedVersionView.value
  if (version) mapMode.value = version.coordinateSystem
})

watch([vehicleId, from, to, limit], () => clearResponse())
watch([objectType, producerId, servicePointId], () => clearResponse())
watch(mode, () => clearResponse())
watch(canRun, (allowed) => {
  if (!allowed) clearResponse()
})
watch(canVehicleList, (allowed) => {
  if (allowed) return
  vehicleGeneration += 1
  vehicles.value = []
  vehicleLoading.value = false
  clearResponse()
})

function clearResponse() {
  verificationGeneration += 1
  response.value = null
  error.value = ''
  cursor.value = ''
  loading.value = false
}

async function loadVehicles() {
  if (!canVehicleList.value || !props.projectId) return
  const ticket = ++vehicleGeneration
  vehicles.value = []
  vehicleLoading.value = true
  try {
    const result = await SpatialApi.vehicles({
      projectId: props.projectId,
      pageNo: 1,
      pageSize: 20
    })
    if (ticket !== vehicleGeneration) return
    vehicles.value = result.list
    if (!vehicleId.value && result.list[0]) vehicleId.value = result.list[0].vehicleId
  } catch (cause) {
    if (ticket !== vehicleGeneration) return
    clearResponse()
    error.value =
      (cause as { response?: { data?: { msg?: string } } }).response?.data?.msg ||
      '当前车辆读取失败或权限不足。'
  } finally {
    if (ticket === vehicleGeneration) vehicleLoading.value = false
  }
}

async function runVerification() {
  if (!props.area || !canRun.value) return
  const ticket = ++verificationGeneration
  loading.value = true
  error.value = ''
  try {
    let result: GeofenceVerificationResponse
    if (mode.value === 'LOCATION') {
      result = await GeofenceApi.verifyLocation({
        projectId: props.projectId,
        geofenceId: props.area.geofenceId,
        version: selectedVersion.value,
        type: objectType.value,
        producerId: producerId.value,
        servicePointId: objectType.value === 'SERVICE_POINT' ? servicePointId.value : null
      })
    } else if (mode.value === 'HISTORY') {
      result = await GeofenceApi.verifyHistory({
        projectId: props.projectId,
        geofenceId: props.area.geofenceId,
        version: selectedVersion.value,
        vehicleId: vehicleId.value,
        from: from.value,
        to: to.value,
        ...(cursor.value ? { cursor: cursor.value } : {}),
        limit: limit.value
      })
    } else {
      result = await GeofenceApi.verifyLatest({
        projectId: props.projectId,
        geofenceId: props.area.geofenceId,
        version: selectedVersion.value,
        vehicleId: vehicleId.value
      })
    }
    if (ticket !== verificationGeneration) return
    response.value = result
    mapMode.value = result.areaVersion.coordinateSystem
  } catch (cause) {
    if (ticket === verificationGeneration) {
      response.value = null
      error.value =
        (cause as { response?: { data?: { msg?: string } } }).response?.data?.msg ||
        '核验请求被拒绝或失败，请核对权限、版本时间和输入。'
    }
  } finally {
    if (ticket === verificationGeneration) loading.value = false
  }
}

function resultTag(result: GeofenceResult): 'success' | 'danger' | 'warning' | 'info' {
  if (result === 'INSIDE') return 'success'
  if (result === 'OUTSIDE') return 'danger'
  if (result === 'BOUNDARY') return 'warning'
  return 'info'
}

function sourceText(source: GeofenceVehiclePoint | GeofenceObjectPoint): string {
  if (source.kind === 'VEHICLE_POINT') {
    return `${source.vehicleId} / ${source.historyId} / ${source.positionState} / ${source.coordinateSystem || '无 CRS'} / ${source.longitude || '—'}, ${source.latitude || '—'} / 精度 ${source.accuracyM || '未知'}`
  }
  return `${source.type} ${source.producerId}${source.servicePointId ? ` / ${source.servicePointId}` : ''} / ${source.locationState} / 版本 ${source.locationVersion} / ${source.coordinateSystem || '无 CRS'} / ${source.longitude || '—'}, ${source.latitude || '—'} / 精度 ${source.accuracyM || '未知'}`
}

onBeforeUnmount(() => {
  versionGeneration += 1
  vehicleGeneration += 1
  clearResponse()
  vehicles.value = []
  vehicleLoading.value = false
  versionLoading.value = false
  versionReady.value = false
})
</script>

<style scoped>
.geofence-verify {
  width: 100%;
}
.map-mode {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 10px;
}
.source-note {
  color: #64748b;
  font-size: 12px;
}
.cell-note {
  color: #64748b;
  font-size: 12px;
}
.ml-8px {
  margin-left: 8px;
}
.mt-8px {
  margin-top: 8px;
}
.mt-10px {
  margin-top: 10px;
}
.mt-12px {
  margin-top: 12px;
}
</style>
