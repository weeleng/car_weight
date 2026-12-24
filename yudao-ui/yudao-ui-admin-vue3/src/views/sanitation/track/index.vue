<template>
  <ContentWrap>
    <el-form inline @submit.prevent="search">
      <el-form-item label="项目编号"><el-input v-model.trim="project" @change="clear" /></el-form-item>
      <el-button v-hasPermi="['sanitation:track:query']" type="primary" native-type="submit">查询车辆</el-button>
    </el-form>
    <div v-if="serverTime">查询时刻（上海）{{ shanghaiTime(serverTime) }}</div>
    <el-table v-loading="loading" :data="vehicles">
      <el-table-column prop="plate" label="车牌" />
      <el-table-column prop="vehicleId" label="车辆编号" />
      <el-table-column label="位置状态">
        <template #default="{row}">{{ positionStates[row.positionState] }}</template>
      </el-table-column>
      <el-table-column label="来源">
        <template #default="{row}">{{ row.position ? trackSources[row.position.sourceKind] : '—' }}</template>
      </el-table-column>
      <el-table-column label="采集时间（上海）">
        <template #default="{row}">{{ shanghaiTime(row.position?.capturedAt) }}</template>
      </el-table-column>
      <el-table-column label="接收时间（上海）">
        <template #default="{row}">{{ shanghaiTime(row.position?.receivedAt) }}</template>
      </el-table-column>
      <el-table-column label="WGS84 经纬度">
        <template #default="{row}">{{ row.position ? row.position.longitude + ', ' + row.position.latitude : '—' }}</template>
      </el-table-column>
      <el-table-column label="精度">
        <template #default="{row}">{{ row.position?.accuracyM == null ? '未知' : row.position.accuracyM + ' m' }}</template>
      </el-table-column>
      <el-table-column label="最近无效定位">
        <template #default="{row}">
          <span v-if="row.diagnostic">{{ reasons[row.diagnostic.reason] ?? row.diagnostic.reason }} ·
          {{ trackSources[row.diagnostic.sourceKind] }} · {{ shanghaiTime(row.diagnostic.receivedAt) }}</span>
          <span v-else>—</span>
        </template>
      </el-table-column>
      <el-table-column label="操作">
        <template #default="{row}"><el-button link @click="selectVehicle(row.vehicleId)">选择轨迹</el-button></template>
      </el-table-column>
    </el-table>
    <Pagination v-model:page="pageNo" v-model:limit="pageSize" :total="total" @pagination="load" />
  </ContentWrap>

  <ContentWrap>
    <h2>历史轨迹</h2>
    <el-form inline @submit.prevent="history">
      <el-form-item label="车辆编号"><el-input v-model.trim="vehicle" /></el-form-item>
      <el-form-item label="起始（上海）"><el-input v-model.trim="start" placeholder="YYYY-MM-DD HH:mm:ss.sss" /></el-form-item>
      <el-form-item label="截至（上海）"><el-input v-model.trim="end" placeholder="YYYY-MM-DD HH:mm:ss.sss" /></el-form-item>
      <el-button v-hasPermi="['sanitation:track:query']" native-type="submit" :loading="loadingTrace">查询轨迹</el-button>
    </el-form>
    <el-alert v-if="truncated" title="回放已达 2,000 点，请缩小时间范围查看其余位置" type="info" :closable="false" />
    <TrackTrace :points="shown" />
    <el-select v-model="sourceFilter" class="!w-36" aria-label="轨迹来源">
      <el-option label="全部来源" :value="-1" />
      <el-option v-for="(label,i) in trackSources" :key="i" :label="label" :value="i" />
    </el-select>
    <el-table :data="shown.slice((tracePage - 1) * 50,tracePage * 50)">
      <el-table-column label="采集时间（上海）"><template #default="{row}">{{ shanghaiTime(row.capturedAt) }}</template></el-table-column>
      <el-table-column label="接收时间（上海）"><template #default="{row}">{{ shanghaiTime(row.receivedAt) }}</template></el-table-column>
      <el-table-column label="来源"><template #default="{row}">{{ trackSources[row.sourceKind] }}</template></el-table-column>
      <el-table-column prop="longitude" label="经度" /><el-table-column prop="latitude" label="纬度" />
      <el-table-column label="精度"><template #default="{row}">{{ row.accuracyM == null ? '未知' : row.accuracyM + ' m' }}</template></el-table-column>
    </el-table>
    <Pagination v-model:page="tracePage" :limit="50" :total="shown.length" />
  </ContentWrap>

  <ContentWrap v-if="checkPermi(['sanitation:track:query']) && checkPermi(['sanitation:weighing:query'])">
    <h2>称重空间溯源</h2>
    <el-form inline @submit.prevent="findWeighing">
      <el-form-item label="称重编号"><el-input v-model.trim="weighingId" /></el-form-item>
      <el-button native-type="submit">查询称重位置</el-button>
    </el-form>
    <template v-if="location">
      <el-descriptions border :column="2">
        <el-descriptions-item label="位置语义">{{ semantics[location.status] }}</el-descriptions-item>
        <el-descriptions-item label="本次查询时刻（上海）">{{ shanghaiTime(location.queriedAt) }}</el-descriptions-item>
        <el-descriptions-item label="称重发生时刻（上海）">{{ shanghaiTime(location.occurredAt) }}</el-descriptions-item>
        <el-descriptions-item label="原坐标系">{{ location.originalCoordinateSystem ?? '未知' }}</el-descriptions-item>
        <el-descriptions-item label="原经纬度">{{ location.originalLongitude ?? '—' }}, {{ location.originalLatitude ?? '—' }}</el-descriptions-item>
        <el-descriptions-item v-if="location.reason" label="原因">{{ reasons[location.reason] ?? location.reason }}</el-descriptions-item>
        <template v-if="location.auxiliary">
          <el-descriptions-item label="辅助经纬度">{{ location.auxiliary.longitude }}, {{ location.auxiliary.latitude }}</el-descriptions-item>
          <el-descriptions-item label="辅助来源及相差">{{ trackSources[location.auxiliary.sourceKind] }} · {{ location.deltaMillis }} ms</el-descriptions-item>
          <el-descriptions-item label="辅助采集时刻（上海）">{{ shanghaiTime(location.auxiliary.capturedAt) }}</el-descriptions-item>
        </template>
      </el-descriptions>
      <p v-if="location.auxiliary">辅助位置按本次查询时可用的历史点计算，迟到点可能改变结果。</p>
    </template>
  </ContentWrap>
</template>

<script setup lang="ts">
import { checkPermi } from '@/utils/permission'
import { TrackApi, trackSources, shanghaiTime, type TrackVehicle, type TrackPoint, type WeighingLocation } from '@/api/sanitation/track'
import TrackTrace from './TrackTrace.vue'

const project = ref('')
const vehicle = ref('')
const pageNo = ref(1), pageSize = ref(20), total = ref(0)
const serverTime = ref('')
const loading = ref(false), loadingTrace = ref(false), truncated = ref(false)
const vehicles = ref<TrackVehicle[]>([]), trace = ref<TrackPoint[]>([])
const tracePage = ref(1), sourceFilter = ref(-1)
const shown = computed(() => sourceFilter.value < 0 ? trace.value : trace.value.filter(p => p.sourceKind === sourceFilter.value))
const weighingId = ref(''), location = ref<WeighingLocation>()
const local = (value: number) => shanghaiTime(new Date(value).toISOString()).replace(/（上海）$/, '')
const start = ref(local(Date.now() - 3_600_000)), end = ref(local(Date.now()))
const positionStates: Record<string, string> = { FRESH: '新鲜定位', STALE: '过期定位', NO_VALID_POSITION: '无有效定位' }
const semantics: Record<string, string> = {
  ORIGINAL_REPORTED: '原称重上报坐标', AUXILIARY_NEARBY: '历史定位辅助', UNKNOWN_CRS: '原坐标系未核实', UNAVAILABLE: '无可用定位'
}
const reasons: Record<string, string> = {
  INVALID_PAYLOAD: '报文无效', INVALID_TIME: '定位时间无效', INVALID_COORDINATE: '经纬度无效',
  UNSUPPORTED_COORDINATE_SYSTEM: '坐标系未支持', INVALID_FIX: '无有效定位解', INVALID_QUALITY: '定位质量字段无效',
  UNRESOLVED_HISTORY: '无法确认发生时归属', SCOPE_MISMATCH: '历史范围不匹配',
  UNTRUSTED_WEIGHING_TIME: '称重发生时间未核实', NO_TRUSTED_WEIGHING_HISTORY: '称重缺少可信历史归属',
  NO_NEARBY_POINT: '发生前 60 秒内无有效点', UNVERIFIED_ORIGINAL_COORDINATE_SYSTEM: '原坐标系未知'
}
const message = useMessage()
let generation = 0
function clear() {
  generation++
  vehicles.value = []; trace.value = []; location.value = undefined; total.value = 0; serverTime.value = ''
  truncated.value = false
}
watch(sourceFilter, () => { tracePage.value = 1 })
const validId = (value: string) => /^[1-9][0-9]{0,18}$/.test(value)
function selectVehicle(id: string) { vehicle.value = id }
async function load() {
  const id = project.value
  if (!validId(id)) return message.warning('请输入项目编号')
  const revision = generation
  loading.value = true
  try {
    const result = await TrackApi.latest({ projectId: id, pageNo: pageNo.value, pageSize: pageSize.value })
    if (generation === revision && project.value === id) {
      vehicles.value = result.list; total.value = result.total; serverTime.value = result.now
    }
  } finally { loading.value = false }
}
function search() { pageNo.value = 1; return load() }
function inputUtc(value: string) {
  if (!/^\d{4}-\d\d-\d\d \d\d:\d\d:\d\d(?:\.\d{1,3})?$/.test(value)) return undefined
  const date = new Date(value.replace(' ', 'T') + '+08:00')
  return Number.isFinite(date.getTime()) ? date.toISOString() : undefined
}
async function history() {
  if (loadingTrace.value) return
  const id = project.value, target = vehicle.value, from = inputUtc(start.value), to = inputUtc(end.value)
  if (!validId(id) || !validId(target) || !from || !to || from >= to || Date.parse(to) - Date.parse(from) > 86_400_000) {
    return message.warning('请输入项目和车辆编号，并选择不超过 24 小时的有效时间范围')
  }
  const revision = generation
  loadingTrace.value = true
  trace.value = []; truncated.value = false; tracePage.value = 1
  try {
    const collected: TrackPoint[] = []
    let cursor: string | undefined
    do {
      const batch = await TrackApi.history({ projectId: id, vehicleId: target, from, to, cursor, limit: 500 })
      if (revision !== generation || id !== project.value) return
      collected.push(...batch.list)
      cursor = batch.nextCursor ?? undefined
    } while (cursor && collected.length < 2000)
    trace.value = collected.slice(0, 2000)
    truncated.value = !!cursor
  } finally { loadingTrace.value = false }
}
async function findWeighing() {
  const id = project.value, weighing = weighingId.value, revision = generation
  location.value = undefined
  if (!validId(id) || !validId(weighing)) return message.warning('请输入项目和称重编号')
  const result = await TrackApi.weighing({ projectId: id, weighingId: weighing })
  if (revision === generation && id === project.value && weighing === weighingId.value) location.value = result
}
</script>
