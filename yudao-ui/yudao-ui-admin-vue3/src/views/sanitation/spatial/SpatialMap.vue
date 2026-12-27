<template>
  <div class="spatial-map-shell">
    <div class="spatial-map-heading">
      <div>
        <strong>{{ title }}</strong>
        <span class="spatial-map-caption">{{ activeCaption }}</span>
      </div>
      <el-tag :type="baseTagType" effect="plain">{{ baseTagText }}</el-tag>
    </div>
    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="同一视图只显示同坐标系的当前有效档案；GCJ02、BD09、未知或无位置对象仅在列表保留原值，不叠加、不转换。"
    />
    <el-alert
      v-if="
        mode === 'CGCS2000' &&
        mapConfig.configured &&
        baseState === 'ready' &&
        tileState === 'ready'
      "
      class="mt-8px"
      type="success"
      :closable="false"
      show-icon
      title="当前为隔离回环合成 WMTS，只用于功能验证；不代表真实天地图、测绘资质或生产可用性。"
    />
    <el-alert
      v-if="mode === 'CGCS2000' && baseState === 'unavailable'"
      class="mt-8px"
      type="warning"
      :closable="false"
      show-icon
      title="底图不可用，已回退为经纬度示意；MAP_PICK 已禁用。"
    />
    <div v-if="mapConfig.configured" class="spatial-attribution" role="note">
      底图版权/来源：{{ mapConfig.attribution }}
    </div>
    <div v-if="showOlMap" ref="mapElement" class="spatial-ol-map" :class="{ picking }"></div>
    <div
      v-else-if="
        schematicPoints.length ||
        schematicLines.length ||
        schematicTrackLines.length ||
        schematicAreas.length ||
        schematicVerificationPoints.length
      "
      class="spatial-schematic-wrap"
    >
      <svg
        class="spatial-schematic"
        viewBox="0 0 720 380"
        role="img"
        aria-label="经纬度示意，非测距导航"
      >
        <rect x="20" y="20" width="680" height="340" rx="8" class="schematic-frame" />
        <g v-for="area in schematicAreas" :key="area.id">
          <polygon
            :points="area.points"
            class="schematic-area"
            :class="{ historical: area.historical, disabled: area.disabled }"
          />
        </g>
        <g v-for="line in schematicLines" :key="line.id">
          <polyline
            :points="line.points"
            fill="none"
            stroke="#b05a20"
            stroke-width="2.5"
            stroke-dasharray="8 5"
          />
        </g>
        <g v-for="line in schematicTrackLines" :key="line.id">
          <polyline
            :points="line.points"
            fill="none"
            stroke="#2563a6"
            stroke-width="2"
            stroke-dasharray="4 4"
          />
        </g>
        <g v-for="point in schematicPoints" :key="point.key">
          <circle
            :cx="point.x"
            :cy="point.y"
            :r="point.selected ? 7 : 5"
            :fill="point.color"
            stroke="#fff"
            stroke-width="2"
          />
          <text :x="point.x + 9" :y="point.y - 8" class="schematic-label">{{ point.label }}</text>
        </g>
        <g v-for="point in schematicVerificationPoints" :key="point.id">
          <circle
            :cx="point.x"
            :cy="point.y"
            r="6"
            :fill="verificationColor(point.result)"
            stroke="#fff"
            stroke-width="2"
          />
          <text :x="point.x + 9" :y="point.y - 8" class="schematic-label">{{ point.label }}</text>
        </g>
        <text x="32" y="44" class="schematic-mode">
          {{ mode === 'WGS84' ? 'WGS84 无底图示意' : 'CGCS2000 无底图示意' }}
        </text>
        <text x="32" y="352" class="schematic-note">
          经纬度示意，非测距/导航；线路仅为人工顺序示意，不能作为实际轨迹。
        </text>
      </svg>
    </div>
    <el-empty
      v-else
      description="当前图层没有可上图的同坐标系有效位置；请查看列表，未知 CRS 不会进入地图。"
      :image-size="72"
    />
    <div v-if="picking && mode === 'CGCS2000' && pickAllowed" class="pick-hint">
      <el-icon><Location /></el-icon>
      点击当前合成 CGCS2000 底图有效像素，预览并确认后才会登记
      MAP_PICK；点击空白示意图不会产生坐标。
    </div>
    <div v-else-if="picking && mode === 'CGCS2000' && !pickAllowed" class="pick-hint">
      <el-icon><Location /></el-icon>
      {{ tileStatusMessage || '底图或目标瓦片尚未就绪，MAP_PICK 已取消；仍可人工登记已知坐标。' }}
    </div>
    <div v-if="pickRejectedMessage" class="pick-rejected" role="alert">{{
      pickRejectedMessage
    }}</div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { Location } from '@element-plus/icons-vue'
import 'ol/ol.css'
import Map from 'ol/Map'
import View from 'ol/View'
import Feature from 'ol/Feature'
import Point from 'ol/geom/Point'
import LineString from 'ol/geom/LineString'
import Polygon from 'ol/geom/Polygon'
import Projection from 'ol/proj/Projection'
import { addProjection } from 'ol/proj'
import TileLayer from 'ol/layer/Tile'
import VectorLayer from 'ol/layer/Vector'
import VectorSource from 'ol/source/Vector'
import WMTS from 'ol/source/WMTS'
import WMTSTileGrid from 'ol/tilegrid/WMTS'
import type Tile from 'ol/Tile'
import { defaults as defaultControls, Attribution } from 'ol/control'
import { createEmpty, extend, isEmpty } from 'ol/extent'
import { Circle as CircleStyle, Fill, Stroke, Style, Text } from 'ol/style'
import type { SpatialLocation } from '@/api/sanitation/spatial'
import type { SpatialMapRuntimeConfig } from './mapConfig'
import { canDrawOnMap, keyOf } from './spatialModel'

interface MapLine {
  id: string
  crs: 'WGS84' | 'CGCS2000'
  coordinates: Array<[number, number]>
}

interface MapTrackPoint {
  id: string
  coordinateSystem: 'WGS84'
  longitude: string
  latitude: string
}

interface MapAreaPolygon {
  id: string
  crs: 'WGS84' | 'CGCS2000'
  coordinates: Array<[number, number]>
  historical?: boolean
  disabled?: boolean
}

interface MapVerificationPoint {
  id: string
  crs: 'WGS84' | 'CGCS2000'
  longitude: string
  latitude: string
  label: string
  result: 'INSIDE' | 'OUTSIDE' | 'BOUNDARY' | 'UNKNOWN'
}

interface CapabilityMatrix {
  identifier: string
  resolution: number
}

interface ParsedBaseMap {
  matrixIds: string[]
  resolutions: number[]
  origin: [number, number]
  tileGrid: WMTSTileGrid
}

type BaseState = 'disabled' | 'loading' | 'ready' | 'unavailable'
type TileState = 'idle' | 'loading' | 'ready' | 'failed' | 'timeout'

const CAPABILITIES_TIMEOUT_MS = 5000
const TILE_TIMEOUT_MS = 7000
const GEOGRAPHIC_METERS_PER_DEGREE = 111319.49079327357
const STANDARD_PIXEL_SIZE_M = 0.00028

const props = withDefaults(
  defineProps<{
    mode: 'WGS84' | 'CGCS2000'
    title?: string
    locations: SpatialLocation[]
    routeLines?: MapLine[]
    trackLines?: MapLine[]
    trackPoints?: MapTrackPoint[]
    areaPolygons?: MapAreaPolygon[]
    verificationPoints?: MapVerificationPoint[]
    mapConfig: SpatialMapRuntimeConfig
    picking?: boolean
    selectedKey?: string
  }>(),
  {
    title: '项目空间视图',
    routeLines: () => [],
    trackLines: () => [],
    trackPoints: () => [],
    areaPolygons: () => [],
    verificationPoints: () => [],
    picking: false,
    selectedKey: ''
  }
)

const emit = defineEmits<{
  select: [key: string]
  'map-pick': [value: { longitude: string; latitude: string; coordinateSystem: 'CGCS2000' }]
  'base-status': [ready: boolean]
  'pick-status': [ready: boolean]
}>()

const cgcsProjection = new Projection({
  code: 'EPSG:4490',
  units: 'degrees',
  extent: [-180, -90, 180, 90],
  axisOrientation: 'enu'
})
addProjection(cgcsProjection)

const mapElement = ref<HTMLDivElement>()
const baseState = ref<BaseState>('disabled')
const tileState = ref<TileState>('idle')
const pickRejectedMessage = ref('')
const tileStatusMessage = ref('')
const validTileKeys = new Set<string>()
let baseMap: ParsedBaseMap | undefined
let map: Map | undefined
let locationSource: VectorSource | undefined
let routeSource: VectorSource | undefined
let trackSource: VectorSource | undefined
let areaSource: VectorSource | undefined
let verificationSource: VectorSource | undefined
let tileLayer: TileLayer<WMTS> | undefined
let baseController: AbortController | undefined
let prepareTicket = 0
let tileTimer: number | undefined
let mapGeneration = 0

const activeCaption = computed(() =>
  props.mode === 'WGS84'
    ? 'WGS84 独立视图：车辆与 WGS84 空间档案同坐标系展示，无商业底图'
    : 'CGCS2000 独立视图：仅同 CRS 档案与人工顺序线路，不把 WGS84 近似叠合'
)

const baseTagText = computed(() => {
  if (props.mode === 'WGS84') return 'WGS84 示意'
  if (!props.mapConfig.configured) return '配置不可用'
  if (baseState.value === 'loading') return '能力校验中'
  if (baseState.value === 'unavailable') {
    if (tileState.value === 'timeout') return '瓦片超时'
    if (tileState.value === 'failed') return '瓦片失败'
    return '能力校验失败'
  }
  if (baseState.value === 'ready' && tileState.value === 'ready') return '瓦片有效 · 可点选'
  if (baseState.value === 'ready' && tileState.value === 'loading') return '瓦片加载中'
  return '底图关闭'
})
const baseTagType = computed(() =>
  baseState.value === 'ready' && tileState.value === 'ready'
    ? 'success'
    : baseState.value === 'unavailable' ||
        tileState.value === 'failed' ||
        tileState.value === 'timeout'
      ? 'warning'
      : 'info'
)
const showOlMap = computed(() => props.mode === 'CGCS2000' && baseState.value === 'ready')
const pickAllowed = computed(
  () =>
    props.mode === 'CGCS2000' &&
    props.mapConfig.configured &&
    baseState.value === 'ready' &&
    tileState.value === 'ready' &&
    Boolean(baseMap)
)

watch(
  pickAllowed,
  (ready) => {
    emit('pick-status', ready)
    if (!ready) pickRejectedMessage.value = ''
  },
  { immediate: true }
)

const drawableLocations = computed(() =>
  props.locations.filter((item) => canDrawOnMap(item, props.mode))
)
const activeLines = computed(() =>
  (props.trackLines ?? []).filter((line) => line.crs === props.mode)
)
const activeRoutes = computed(() =>
  (props.routeLines ?? []).filter((line) => line.crs === props.mode)
)
const activeTrackPoints = computed(() => (props.mode === 'WGS84' ? (props.trackPoints ?? []) : []))
const activeAreaPolygons = computed(() =>
  (props.areaPolygons ?? []).filter(
    (area) => area.crs === props.mode && area.coordinates.length >= 4
  )
)
const activeVerificationPoints = computed(() =>
  (props.verificationPoints ?? []).filter(
    (point) =>
      point.crs === props.mode &&
      point.result !== 'UNKNOWN' &&
      Number.isFinite(Number(point.longitude)) &&
      Number.isFinite(Number(point.latitude)) &&
      !(Number(point.longitude) === 0 && Number(point.latitude) === 0)
  )
)

function pointColor(location: SpatialLocation) {
  if (location.latest?.position?.coordinateSystem === 'WGS84') return '#137c8b'
  if (location.latest?.position?.coordinateSystem === 'CGCS2000') return '#9a5b17'
  return '#64748b'
}

function shortLabel(location: SpatialLocation) {
  const suffix = location.type === 'SERVICE_POINT' ? ' / 点' : ''
  return `${location.name.slice(0, 16)}${suffix}`
}

const schematicProjection = computed(() => {
  const raw: Array<[number, number]> = []
  for (const loc of drawableLocations.value) {
    const p = loc.latest?.position
    if (p) raw.push([Number(p.longitude), Number(p.latitude)])
  }
  for (const line of activeRoutes.value) raw.push(...line.coordinates)
  for (const line of activeLines.value) raw.push(...line.coordinates)
  for (const point of activeTrackPoints.value)
    raw.push([Number(point.longitude), Number(point.latitude)])
  for (const area of activeAreaPolygons.value) raw.push(...area.coordinates)
  for (const point of activeVerificationPoints.value)
    raw.push([Number(point.longitude), Number(point.latitude)])
  if (!raw.length) {
    return { project: (_lon: number, _lat: number) => [360, 190] as [number, number] }
  }
  const lons = raw.map(([lon]) => lon),
    lats = raw.map(([, lat]) => lat)
  let minLon = Math.min(...lons),
    maxLon = Math.max(...lons)
  let minLat = Math.min(...lats),
    maxLat = Math.max(...lats)
  if (minLon === maxLon) {
    minLon -= 0.01
    maxLon += 0.01
  }
  if (minLat === maxLat) {
    minLat -= 0.01
    maxLat += 0.01
  }
  return {
    project: (lon: number, lat: number) =>
      [
        40 + ((lon - minLon) / (maxLon - minLon)) * 640,
        340 - ((lat - minLat) / (maxLat - minLat)) * 280
      ] as [number, number]
  }
})

const schematicPoints = computed(() =>
  drawableLocations.value
    .map((loc) => {
      const position = loc.latest?.position
      if (!position) return null
      const [x, y] = schematicProjection.value.project(
        Number(position.longitude),
        Number(position.latitude)
      )
      return {
        key: keyOf(loc),
        x,
        y,
        label: shortLabel(loc),
        color: pointColor(loc),
        selected: keyOf(loc) === props.selectedKey
      }
    })
    .filter((item): item is NonNullable<typeof item> => Boolean(item))
)

const schematicLines = computed(() =>
  activeRoutes.value.map((line) => ({
    id: line.id,
    points: line.coordinates
      .map(([lon, lat]) => schematicProjection.value.project(lon, lat).join(','))
      .join(' ')
  }))
)

const schematicTrackLines = computed(() =>
  activeLines.value.map((line) => ({
    id: line.id,
    points: line.coordinates
      .map(([lon, lat]) => schematicProjection.value.project(lon, lat).join(','))
      .join(' ')
  }))
)

const schematicAreas = computed(() =>
  activeAreaPolygons.value.map((area) => ({
    id: area.id,
    points: area.coordinates
      .map(([lon, lat]) => schematicProjection.value.project(lon, lat).join(','))
      .join(' '),
    historical: Boolean(area.historical),
    disabled: Boolean(area.disabled)
  }))
)

const schematicVerificationPoints = computed(() =>
  activeVerificationPoints.value.map((point) => {
    const [x, y] = schematicProjection.value.project(
      Number(point.longitude),
      Number(point.latitude)
    )
    return { ...point, x, y }
  })
)

function verificationColor(result: MapVerificationPoint['result']) {
  if (result === 'INSIDE') return '#16794b'
  if (result === 'OUTSIDE') return '#b42318'
  if (result === 'BOUNDARY') return '#b05a20'
  return '#64748b'
}

function childElements(parent: Element, localName: string) {
  return Array.from(parent.getElementsByTagNameNS('*', localName))
}

function childText(parent: Element, localName: string) {
  return childElements(parent, localName)[0]?.textContent?.trim() ?? ''
}

function parseCapabilities(xml: string, capabilitiesUrl: string): ParsedBaseMap {
  if (xml.includes('<!DOCTYPE') || xml.includes('<!ENTITY'))
    throw new Error('拒绝含 DTD 的 capabilities')
  const doc = new DOMParser().parseFromString(xml, 'application/xml')
  if (doc.getElementsByTagName('parsererror').length) throw new Error('capabilities XML 无法解析')
  const sets = Array.from(doc.getElementsByTagNameNS('*', 'TileMatrixSet'))
  const matrixSet = sets.find((el) => childText(el, 'Identifier') === props.mapConfig.matrixSet)
  if (!matrixSet) throw new Error('capabilities 缺少 EPSG:4490 矩阵集')
  const crs = childText(matrixSet, 'SupportedCRS')
  if (!/4490$/.test(crs)) throw new Error('矩阵集坐标系不是 EPSG:4490')
  const matrixNodes = matrixSet.getElementsByTagNameNS('*', 'TileMatrix')
  if (!matrixNodes.length) throw new Error('矩阵集没有 TileMatrix')
  let origin: [number, number] | undefined
  const matrices: CapabilityMatrix[] = []
  for (const node of Array.from(matrixNodes)) {
    const identifier = childText(node, 'Identifier')
    const tileWidth = Number(childText(node, 'TileWidth'))
    const tileHeight = Number(childText(node, 'TileHeight'))
    const matrixWidth = Number(childText(node, 'MatrixWidth'))
    const matrixHeight = Number(childText(node, 'MatrixHeight'))
    const scaleDenominator = Number(childText(node, 'ScaleDenominator'))
    const corner = childText(node, 'TopLeftCorner').split(/\s+/).map(Number)
    if (
      !identifier ||
      !Number.isFinite(tileWidth) ||
      tileWidth <= 0 ||
      !Number.isFinite(tileHeight) ||
      tileHeight <= 0 ||
      !Number.isFinite(matrixWidth) ||
      matrixWidth <= 0 ||
      !Number.isFinite(matrixHeight) ||
      matrixHeight <= 0 ||
      !/^(0|[1-9][0-9]*)$/.test(identifier) ||
      !Number.isFinite(scaleDenominator) ||
      scaleDenominator <= 0
    ) {
      throw new Error('TileMatrix 参数无效')
    }
    // OGC geographic CRS axis order is latitude, longitude; OL always uses x=longitude,y=latitude.
    if (
      corner.length !== 2 ||
      !Number.isFinite(corner[0]) ||
      !Number.isFinite(corner[1]) ||
      Math.abs(corner[0]) > 90 ||
      Math.abs(corner[1]) > 180
    ) {
      throw new Error('TopLeftCorner 不符合 EPSG:4490 经纬度轴声明')
    }
    const candidate: [number, number] = [corner[1], corner[0]]
    if (
      origin &&
      (Math.abs(origin[0] - candidate[0]) > 1e-9 || Math.abs(origin[1] - candidate[1]) > 1e-9)
    ) {
      throw new Error('矩阵原点不一致')
    }
    origin ||= candidate
    const resolution = 360 / (matrixWidth * tileWidth)
    if (Math.abs(180 / (matrixHeight * tileHeight) - resolution) > 1e-9) {
      throw new Error('TileMatrix 横纵分辨率不一致')
    }
    const scaleResolution =
      (scaleDenominator * STANDARD_PIXEL_SIZE_M) / GEOGRAPHIC_METERS_PER_DEGREE
    if (Math.abs(scaleResolution - resolution) > Math.max(1e-12, resolution * 1e-9)) {
      throw new Error('TileMatrix ScaleDenominator 与矩阵分辨率不一致')
    }
    matrices.push({ identifier, resolution })
  }
  matrices.sort((a, b) => b.resolution - a.resolution)
  if (
    !origin ||
    matrices.some((item, index) => index > 0 && !(item.resolution < matrices[index - 1].resolution))
  ) {
    throw new Error('矩阵分辨率不递减')
  }
  if (matrices.some((item, index) => item.identifier !== String(index))) {
    throw new Error('矩阵层级标识必须从 0 连续递增')
  }
  const layer = Array.from(doc.getElementsByTagNameNS('*', 'Layer')).find(
    (el) => childText(el, 'Identifier') === props.mapConfig.layer
  )
  if (!layer) throw new Error('capabilities 缺少配置的图层')
  const formats = childElements(layer, 'Format').map((el) => el.textContent?.trim())
  if (!formats.includes(props.mapConfig.format)) throw new Error('图层不提供配置格式')
  const links = childElements(layer, 'TileMatrixSet').map((el) => el.textContent?.trim())
  if (!links.includes(props.mapConfig.matrixSet)) throw new Error('图层未声明目标矩阵集')
  const styles = childElements(layer, 'Style').map((el) => childText(el, 'Identifier'))
  if (!styles.includes(props.mapConfig.style)) throw new Error('图层未声明配置样式')
  const baseOrigin = new URL(capabilitiesUrl).origin
  for (const resource of childElements(doc.documentElement, 'ResourceURL')) {
    const href = resource.getAttribute('template') ?? resource.getAttribute('href') ?? ''
    if (href) {
      const target = new URL(href.replace(/\{[^}]+\}/g, '0'), capabilitiesUrl)
      if (target.origin !== baseOrigin) throw new Error('capabilities 声明的资源目的地越界')
    }
  }
  const matrixIds = matrices.map((item) => item.identifier)
  const resolutions = matrices.map((item) => item.resolution)
  return {
    matrixIds,
    resolutions,
    origin,
    tileGrid: new WMTSTileGrid({ origin, resolutions, matrixIds })
  }
}

function setBaseState(next: typeof baseState.value) {
  if (baseState.value === next) {
    emit('base-status', next === 'ready')
    return
  }
  baseState.value = next
  emit('base-status', next === 'ready')
  if (props.mode === 'CGCS2000' && next === 'ready' && baseMap) {
    nextTick(rebuildMap)
  } else {
    teardownMap(true)
  }
}

async function prepareBaseMap() {
  const ticket = ++prepareTicket
  baseController?.abort()
  teardownMap(true)
  clearTileTimer()
  baseMap = undefined
  tileState.value = 'idle'
  validTileKeys.clear()
  pickRejectedMessage.value = ''
  tileStatusMessage.value = ''
  if (props.mode !== 'CGCS2000' || !props.mapConfig.configured) {
    setBaseState('disabled')
    return
  }
  baseState.value = 'loading'
  emit('base-status', false)
  const controller = new AbortController()
  baseController = controller
  const timer = window.setTimeout(() => controller.abort(), CAPABILITIES_TIMEOUT_MS)
  try {
    const response = await fetch(props.mapConfig.capabilitiesUrl, {
      method: 'GET',
      credentials: 'omit',
      referrerPolicy: 'no-referrer',
      signal: controller.signal
    })
    if (!response.ok) throw new Error(`capabilities HTTP ${response.status}`)
    const parsed = parseCapabilities(await response.text(), props.mapConfig.capabilitiesUrl)
    if (ticket !== prepareTicket) return
    baseMap = parsed
    setBaseState('ready')
  } catch {
    if (ticket !== prepareTicket) return
    baseMap = undefined
    tileStatusMessage.value = '底图能力校验超时或失败，已取消 MAP_PICK 并回退列表/同 CRS 示意。'
    setBaseState('unavailable')
  } finally {
    window.clearTimeout(timer)
    if (baseController === controller) baseController = undefined
  }
}

function clearTileTimer() {
  if (tileTimer !== undefined) {
    window.clearTimeout(tileTimer)
    tileTimer = undefined
  }
}

function tileKey(tile: Tile) {
  const coordinate = tile.getTileCoord()
  return coordinate ? coordinate.join('/') : null
}

function meaningfulTile(tile: Tile) {
  try {
    const image = (tile as unknown as { getImage?: () => CanvasImageSource }).getImage?.()
    if (!image) return false
    const canvas = document.createElement('canvas')
    canvas.width = 16
    canvas.height = 16
    const context = canvas.getContext('2d', { willReadFrequently: true })
    if (!context) return false
    context.drawImage(image, 0, 0, 16, 16)
    const pixels = context.getImageData(0, 0, 16, 16).data
    if (!pixels.some((value, index) => index % 4 === 3 && value > 0)) return false
    const first = [pixels[0], pixels[1], pixels[2], pixels[3]]
    for (let index = 4; index < pixels.length; index += 4) {
      if (
        pixels[index] !== first[0] ||
        pixels[index + 1] !== first[1] ||
        pixels[index + 2] !== first[2] ||
        pixels[index + 3] !== first[3]
      )
        return true
    }
    return false
  } catch {
    return false
  }
}

function coordinateKey(coordinate: number[]) {
  return coordinate.join('/')
}

function hasLoadedTileForCurrentZoom(generation: number) {
  if (generation !== mapGeneration || !map || !baseMap) return false
  const resolution = map.getView().getResolution()
  if (!resolution) return false
  const z = baseMap.tileGrid.getZForResolution(resolution)
  return [...validTileKeys].some((key) => key.startsWith(`${z}/`))
}

function syncTileState(generation: number) {
  if (generation !== mapGeneration) return
  if (tileState.value === 'failed' || tileState.value === 'timeout') return
  if (hasLoadedTileForCurrentZoom(generation)) {
    tileState.value = 'ready'
    tileStatusMessage.value = '合成 WMTS 瓦片已有效加载，可点击当前已加载像素进行 MAP_PICK。'
    clearTileTimer()
  } else {
    tileState.value = 'loading'
    tileStatusMessage.value = '正在等待当前视图的有效瓦片，MAP_PICK 暂不可用。'
    if (tileTimer === undefined) {
      const ticket = generation
      tileTimer = window.setTimeout(() => {
        if (ticket === mapGeneration && !hasLoadedTileForCurrentZoom(ticket)) failTile('timeout')
      }, TILE_TIMEOUT_MS)
    }
  }
}

function failTile(reason: 'failed' | 'timeout') {
  if (baseState.value === 'unavailable') return
  clearTileTimer()
  tileState.value = reason
  baseState.value = 'unavailable'
  tileStatusMessage.value =
    reason === 'timeout'
      ? '目标瓦片超时，已取消 MAP_PICK 并回退列表/同 CRS 示意。'
      : '瓦片加载失败，已取消 MAP_PICK 并回退列表/同 CRS 示意。'
  emit('base-status', false)
  teardownMap(false)
}

function locationStyle(location: SpatialLocation) {
  return new Style({
    image: new CircleStyle({
      radius: keyOf(location) === props.selectedKey ? 9 : 7,
      fill: new Fill({ color: pointColor(location) }),
      stroke: new Stroke({ color: '#ffffff', width: 2 })
    }),
    text: new Text({
      text: shortLabel(location),
      offsetY: -16,
      font: '12px sans-serif',
      fill: new Fill({ color: '#334155' }),
      stroke: new Stroke({ color: '#ffffff', width: 3 })
    })
  })
}

function areaStyle(area: MapAreaPolygon) {
  return new Style({
    stroke: new Stroke({
      color: area.disabled ? '#94a3b8' : area.historical ? '#b05a20' : '#7c3aed',
      width: 2,
      lineDash: area.historical || area.disabled ? [7, 4] : undefined
    }),
    fill: new Fill({ color: area.disabled ? 'rgba(148,163,184,0.10)' : 'rgba(124,58,237,0.08)' })
  })
}

function verificationStyle(point: MapVerificationPoint) {
  return new Style({
    image: new CircleStyle({
      radius: 7,
      fill: new Fill({ color: verificationColor(point.result) }),
      stroke: new Stroke({ color: '#ffffff', width: 2 })
    }),
    text: new Text({
      text: point.label,
      offsetY: -16,
      font: '12px sans-serif',
      fill: new Fill({ color: '#334155' }),
      stroke: new Stroke({ color: '#ffffff', width: 3 })
    })
  })
}

function refreshFeatures() {
  if (!locationSource || !routeSource || !trackSource || !areaSource || !verificationSource) return
  locationSource.clear()
  for (const location of drawableLocations.value) {
    const position = location.latest?.position
    if (!position) continue
    const feature = new Feature(new Point([Number(position.longitude), Number(position.latitude)]))
    feature.set('locationKey', keyOf(location))
    feature.setStyle(locationStyle(location))
    locationSource.addFeature(feature)
  }
  routeSource.clear()
  for (const line of activeRoutes.value) {
    if (line.coordinates.length < 2) continue
    const feature = new Feature(new LineString(line.coordinates))
    feature.setStyle(
      new Style({ stroke: new Stroke({ color: '#b05a20', width: 3, lineDash: [8, 5] }) })
    )
    routeSource.addFeature(feature)
  }
  trackSource.clear()
  for (const line of activeLines.value) {
    if (line.coordinates.length < 2) continue
    const feature = new Feature(new LineString(line.coordinates))
    feature.setStyle(
      new Style({ stroke: new Stroke({ color: '#2563a6', width: 2, lineDash: [4, 4] }) })
    )
    trackSource.addFeature(feature)
  }
  areaSource.clear()
  for (const area of activeAreaPolygons.value) {
    const feature = new Feature(new Polygon([area.coordinates]))
    feature.setStyle(areaStyle(area))
    areaSource.addFeature(feature)
  }
  verificationSource.clear()
  for (const point of activeVerificationPoints.value) {
    const feature = new Feature(new Point([Number(point.longitude), Number(point.latitude)]))
    feature.setStyle(verificationStyle(point))
    verificationSource.addFeature(feature)
  }
}

function fitReviewExtent() {
  if (props.mode !== 'CGCS2000' || !map || !areaSource || !verificationSource) return
  const extent = createEmpty()
  if (!areaSource.isEmpty()) extend(extent, areaSource.getExtent())
  if (!verificationSource.isEmpty()) extend(extent, verificationSource.getExtent())
  if (isEmpty(extent)) return
  map.getView().fit(extent, {
    padding: [64, 64, 64, 64],
    maxZoom: 10,
    duration: 0
  })
}

function rebuildMap() {
  if (showOlMap.value && map) return
  teardownMap(true)
  if (!showOlMap.value || !mapElement.value || !baseMap) return
  const generation = ++mapGeneration
  locationSource = new VectorSource()
  routeSource = new VectorSource()
  trackSource = new VectorSource()
  areaSource = new VectorSource()
  verificationSource = new VectorSource()
  const layers: Array<TileLayer<WMTS> | VectorLayer<VectorSource>> = []
  if (props.mode === 'CGCS2000') {
    const source = new WMTS({
      url: props.mapConfig.wmtsUrl,
      layer: props.mapConfig.layer,
      matrixSet: props.mapConfig.matrixSet,
      format: props.mapConfig.format,
      style: props.mapConfig.style,
      projection: cgcsProjection,
      requestEncoding: 'KVP',
      wrapX: false,
      crossOrigin: 'anonymous',
      attributions: props.mapConfig.attribution ? [props.mapConfig.attribution] : [],
      tileGrid: baseMap.tileGrid
    })
    tileLayer = new TileLayer({ source })
    source.on('tileloadstart', (event) => {
      if (generation !== mapGeneration) return
      const tile = (event as { tile?: Tile }).tile
      const key = tile ? tileKey(tile) : null
      if (key) validTileKeys.delete(key)
      syncTileState(generation)
    })
    source.on('tileloadend', (event) => {
      if (generation !== mapGeneration) return
      const tile = (event as { tile?: Tile }).tile
      const key = tile ? tileKey(tile) : null
      if (key && tile && meaningfulTile(tile)) validTileKeys.add(key)
      syncTileState(generation)
    })
    source.on('tileloaderror', () => {
      if (generation === mapGeneration) failTile('failed')
    })
    layers.push(tileLayer)
  }
  layers.push(new VectorLayer({ source: routeSource, zIndex: 10 }))
  layers.push(new VectorLayer({ source: trackSource, zIndex: 11 }))
  layers.push(new VectorLayer({ source: areaSource, zIndex: 15 }))
  layers.push(new VectorLayer({ source: locationSource, zIndex: 20 }))
  layers.push(new VectorLayer({ source: verificationSource, zIndex: 30 }))
  map = new Map({
    target: mapElement.value,
    layers,
    controls: defaultControls({
      attribution: false,
      rotate: false,
      zoom: true
    }).extend([new Attribution({ collapsible: false, collapsed: false })]),
    view: new View({
      projection: cgcsProjection,
      center: [121.2, 31.2],
      zoom: 5,
      minZoom: 1,
      maxZoom: 12
    })
  })
  tileState.value = props.mode === 'CGCS2000' ? 'loading' : 'idle'
  pickRejectedMessage.value = ''
  tileStatusMessage.value = '正在等待当前视图的有效瓦片，MAP_PICK 暂不可用。'
  syncTileState(generation)
  map.on('singleclick', (event) => {
    const feature = map?.forEachFeatureAtPixel(event.pixel, (item) => item)
    const key = feature?.get('locationKey')
    if (typeof key === 'string') {
      emit('select', key)
      return
    }
    if (!props.picking || !pickAllowed.value || props.mode !== 'CGCS2000' || !baseMap || !map)
      return
    const resolution = map.getView().getResolution()
    if (!resolution) return
    const tileCoordinate = baseMap.tileGrid.getTileCoordForCoordAndResolution(
      event.coordinate,
      resolution
    )
    if (!tileCoordinate || !validTileKeys.has(coordinateKey(tileCoordinate))) {
      pickRejectedMessage.value = '目标像素所在瓦片尚未有效加载，未产生 MAP_PICK。'
      return
    }
    const longitude = Number(event.coordinate[0]).toFixed(7)
    const latitude = Number(event.coordinate[1]).toFixed(7)
    const lon = longitude === '-0.0000000' ? '0.0000000' : longitude
    const lat = latitude === '-0.0000000' ? '0.0000000' : latitude
    if (
      Number(lon) < -180 ||
      Number(lon) > 180 ||
      Number(lat) < -90 ||
      Number(lat) > 90 ||
      (Number(lon) === 0 && Number(lat) === 0)
    )
      return
    pickRejectedMessage.value = ''
    emit('map-pick', { longitude: lon, latitude: lat, coordinateSystem: 'CGCS2000' })
  })
  map.on('moveend', () => syncTileState(generation))
  refreshFeatures()
  nextTick(() => {
    map?.updateSize()
    fitReviewExtent()
  })
}

function teardownMap(resetTile = true) {
  mapGeneration += 1
  clearTileTimer()
  if (map) {
    map.setTarget(undefined)
    map.dispose()
  }
  map = undefined
  tileLayer = undefined
  locationSource = undefined
  routeSource = undefined
  trackSource = undefined
  areaSource = undefined
  verificationSource = undefined
  if (resetTile) {
    tileState.value = 'idle'
    validTileKeys.clear()
    pickRejectedMessage.value = ''
  }
}

watch(
  () => [
    props.mode,
    props.mapConfig.configured,
    props.mapConfig.wmtsUrl,
    props.mapConfig.capabilitiesUrl,
    props.mapConfig.layer,
    props.mapConfig.matrixSet,
    props.mapConfig.style,
    props.mapConfig.format,
    props.mapConfig.attribution
  ],
  prepareBaseMap,
  { immediate: true }
)
watch(
  () => [drawableLocations.value, activeRoutes.value, activeLines.value, props.selectedKey],
  refreshFeatures,
  { deep: true }
)
watch(
  () => [activeAreaPolygons.value, activeVerificationPoints.value],
  () => {
    refreshFeatures()
    fitReviewExtent()
  },
  { deep: true }
)
watch(
  () => props.picking,
  () => nextTick(() => map?.updateSize())
)
onMounted(() =>
  nextTick(() => {
    if (showOlMap.value && !map) rebuildMap()
  })
)
onBeforeUnmount(() => {
  prepareTicket += 1
  baseController?.abort()
  teardownMap(true)
  emit('pick-status', false)
})
</script>

<style scoped>
.spatial-map-shell {
  width: 100%;
}
.spatial-map-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 10px;
}
.spatial-map-heading > div {
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.spatial-map-caption {
  color: #64748b;
  font-size: 12px;
}
.spatial-ol-map {
  width: 100%;
  height: 390px;
  border: 1px solid #d7e1e8;
  border-radius: 6px;
  background: #eef3f5;
}
.spatial-ol-map.picking {
  cursor: crosshair;
}
.spatial-schematic-wrap {
  border: 1px solid #d7e1e8;
  border-radius: 6px;
  background: #f8fbfc;
}
.spatial-schematic {
  display: block;
  width: 100%;
  height: 390px;
}
.schematic-frame {
  fill: #f8fbfc;
  stroke: #c9d8df;
  stroke-width: 1;
}
.schematic-area {
  fill: rgba(124, 58, 237, 0.08);
  stroke: #7c3aed;
  stroke-width: 2;
}
.schematic-area.historical {
  fill: rgba(176, 90, 32, 0.07);
  stroke: #b05a20;
  stroke-dasharray: 7 4;
}
.schematic-area.disabled {
  fill: rgba(148, 163, 184, 0.1);
  stroke: #94a3b8;
  stroke-dasharray: 7 4;
}
.schematic-label {
  font-size: 11px;
  fill: #334155;
}
.schematic-mode {
  font-size: 13px;
  font-weight: 600;
  fill: #137c8b;
}
.schematic-note {
  font-size: 11px;
  fill: #64748b;
}
.pick-hint {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 8px;
  color: #9a5b17;
  font-size: 12px;
}
.mt-8px {
  margin-top: 8px;
}
</style>
