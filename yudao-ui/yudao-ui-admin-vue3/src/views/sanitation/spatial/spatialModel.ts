import type {
  SpatialCoordinateSystem,
  SpatialLocation,
  SpatialObjectType,
  SpatialSourceKind,
  SpatialSourceProvider,
  SpatialState
} from '@/api/sanitation/spatial'

export const objectTypeLabels: Record<SpatialObjectType, string> = {
  PRODUCER: '责任主体',
  SERVICE_POINT: '服务点'
}

export const stateLabels: Record<SpatialState, string> = {
  UNREGISTERED: '未登记',
  REGISTERED: '已登记',
  WITHDRAWN: '已撤销'
}

export type SpatialLayerKey =
  | 'locations'
  | 'vehicles'
  | 'routes'
  | 'tasks'
  | 'statistics'
  | 'analysis'
  | 'facilities'
  | 'exceptions'

export interface SpatialFilterState {
  from: string
  to: string
  month: string
}

export const crsLabels: Record<SpatialCoordinateSystem, string> = {
  WGS84: 'WGS84',
  CGCS2000: 'CGCS2000（EPSG:4490）',
  GCJ02: 'GCJ02（仅原值列表）',
  BD09: 'BD09（仅原值列表）'
}

export const sourceKindLabels: Record<SpatialSourceKind, string> = {
  MANUAL_COORD: '已知坐标人工录入',
  MAP_PICK: '授权 CGCS2000 底图人工选点'
}

export const sourceProviderLabels: Record<SpatialSourceProvider, string> = {
  FIELD_SURVEY: '现场测量',
  TIANDITU: '天地图候选（未启用真实供应商）',
  AMAP: '高德（仅保留原标注）',
  BAIDU: '百度（仅保留原标注）',
  OTHER: '其他已声明来源'
}

export function isSafeId(value: unknown): value is string | number {
  if (typeof value === 'number') return Number.isSafeInteger(value) && value > 0
  return (
    typeof value === 'string' &&
    /^[1-9][0-9]{0,18}$/.test(value) &&
    BigInt(value) <= 9223372036854775807n
  )
}

export function stringId(value: unknown): string | null {
  if (typeof value === 'number' && Number.isSafeInteger(value) && value > 0) return String(value)
  if (typeof value === 'string' && /^[1-9][0-9]{0,18}$/.test(value)) {
    try {
      return BigInt(value) <= 9223372036854775807n ? value : null
    } catch {
      return null
    }
  }
  return null
}

export function validCoordinateText(value: string, scale: number, min: number, max: number) {
  const pattern = new RegExp(`^-?(?:0|[1-9][0-9]*)(?:\\.[0-9]{1,${scale}})?$`)
  if (!pattern.test(value)) return false
  const normalized = Number(value)
  return Number.isFinite(normalized) && normalized >= min && normalized <= max
}

export function validAccuracyText(value: string) {
  if (!/^(?:0|[1-9][0-9]*)(?:\.[0-9]{1,2})?$/.test(value)) return false
  const numeric = Number(value)
  return Number.isFinite(numeric) && numeric > 0 && numeric <= 99999999.99
}

export function canDrawOnMap(location: SpatialLocation, crs: 'WGS84' | 'CGCS2000') {
  const position = location.latest?.position
  return Boolean(
    location.effective &&
    location.state === 'REGISTERED' &&
    position?.coordinateSystem === crs &&
    validCoordinateText(position.longitude, 7, -180, 180) &&
    validCoordinateText(position.latitude, 7, -90, 90) &&
    !(Number(position.longitude) === 0 && Number(position.latitude) === 0)
  )
}

export function snapshotMismatch(location: SpatialLocation) {
  const latest = location.latest
  if (!latest) return false
  return (
    latest.objectNameSnapshot !== location.name ||
    (latest.addressSnapshot ?? '') !== (location.address ?? '')
  )
}

export function formatUtc(value?: string | null) {
  if (!value) return '—'
  const date = new Date(value)
  if (!Number.isFinite(date.getTime())) return '—'
  return new Intl.DateTimeFormat('sv-SE', {
    timeZone: 'Asia/Shanghai',
    dateStyle: 'short',
    timeStyle: 'medium',
    hour12: false
  }).format(date)
}

export function newSpatialRequestId(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID().toLowerCase()
  }
  const bytes = new Uint8Array(16)
  if (typeof crypto !== 'undefined' && crypto.getRandomValues) crypto.getRandomValues(bytes)
  else for (let i = 0; i < bytes.length; i++) bytes[i] = Math.floor(Math.random() * 256)
  bytes[6] = (bytes[6] & 0x0f) | 0x40
  bytes[8] = (bytes[8] & 0x3f) | 0x80
  const hex = Array.from(bytes, (b) => b.toString(16).padStart(2, '0')).join('')
  return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`
}

export function keyOf(location: SpatialLocation) {
  return `${location.type}|${location.producerId}|${location.servicePointId ?? ''}`
}

export function keyFromParts(
  projectId: string,
  type: SpatialObjectType,
  producerId: string,
  servicePointId: string | null
) {
  return `${projectId}|${type}|${producerId}|${servicePointId ?? ''}`
}
