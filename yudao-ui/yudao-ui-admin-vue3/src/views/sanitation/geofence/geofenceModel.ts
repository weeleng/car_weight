import type {
  GeofenceActionType,
  GeofenceArea,
  GeofenceAreaStatus,
  GeofenceAreaType,
  GeofenceCrs,
  GeofenceResult,
  GeofenceShape,
  GeofenceSourceProvider,
  GeofenceVerificationResponse,
  GeofenceVersion
} from '@/api/sanitation/geofence'
import { checkPermi } from '@/utils/permission'

export function hasAllPermissions(permissions: string[]): boolean {
  return permissions.length > 0 && permissions.every((permission) => checkPermi([permission]))
}

export interface GeofenceMapArea {
  id: string
  crs: GeofenceCrs
  coordinates: Array<[number, number]>
  historical?: boolean
  disabled?: boolean
}

export interface GeofenceMapPoint {
  id: string
  crs: GeofenceCrs
  longitude: string
  latitude: string
  label: string
  result: GeofenceResult
}

export interface GeofenceVertexRow {
  longitude: string
  latitude: string
}

export const areaTypeLabels: Record<GeofenceAreaType, string> = {
  SERVICE_AREA: '服务区域',
  OPERATION_AREA: '作业区域'
}

export const areaStatusLabels: Record<GeofenceAreaStatus, string> = {
  ENABLED: '启用',
  DISABLED: '停用'
}

export const actionTypeLabels: Record<GeofenceActionType, string> = {
  CREATE: '创建',
  REVISE: '修改',
  DISABLE: '停用',
  ENABLE: '启用'
}

export const crsLabels: Record<GeofenceCrs, string> = {
  WGS84: 'WGS84',
  CGCS2000: 'CGCS2000（EPSG:4490）'
}

export const sourceProviderLabels: Record<GeofenceSourceProvider, string> = {
  FIELD_SURVEY: '现场测绘资料',
  PROJECT_DOCUMENT: '项目文档',
  OTHER: '其他声明来源'
}

export const verificationResultLabels: Record<GeofenceResult, string> = {
  INSIDE: '区域内',
  OUTSIDE: '区域外',
  BOUNDARY: '边界',
  UNKNOWN: '未知'
}

export const reasonCodeLabels: Record<string, string> = {
  AREA_VERSION_NOT_EFFECTIVE: '所选区域版本在核查时间不生效',
  AREA_DISABLED: '所选区域版本已停用',
  NO_VALID_POSITION: '无有效定位',
  STALE_POSITION: '定位已过期',
  LOCATION_INACTIVE: '对象或父对象已停用',
  LOCATION_UNREGISTERED: '对象未登记位置',
  LOCATION_WITHDRAWN: '对象位置已撤销',
  INVALID_SOURCE_POINT: '来源点不符合契约',
  UNSUPPORTED_CRS: '来源坐标系不支持核验',
  CRS_MISMATCH: '来源与区域坐标系不一致',
  INSUFFICIENT_ACCURACY: '定位精度不足'
}

export function newRequestId(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function')
    return crypto.randomUUID()
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (char) => {
    const random = Math.floor(Math.random() * 16)
    const value = char === 'x' ? random : (random & 0x3) | 0x8
    return value.toString(16)
  })
}

export function formatUtc(value: string | null | undefined): string {
  if (!value) return '—'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? value : date.toISOString()
}

export function emptyVertices(): GeofenceVertexRow[] {
  return Array.from({ length: 4 }, () => ({ longitude: '', latitude: '' }))
}

export function versionToVertices(version: GeofenceVersion): GeofenceVertexRow[] {
  const polygon = version.polygon || []
  const vertices = polygon.length > 1 ? polygon.slice(0, -1) : polygon
  return vertices.map((pair) => ({ longitude: pair[0] ?? '', latitude: pair[1] ?? '' }))
}

export function buildShape(
  name: string,
  coordinateSystem: GeofenceCrs,
  vertices: GeofenceVertexRow[],
  sourceProvider: GeofenceSourceProvider,
  sourceReference: string
): GeofenceShape {
  return {
    name,
    coordinateSystem,
    vertices: vertices.map((item) => [item.longitude, item.latitude]),
    sourceProvider,
    sourceReference
  }
}

export function areaMapLayer(area: GeofenceArea): GeofenceMapArea | null {
  return versionMapLayer(area.geofenceId, area.latestVersion, false)
}

export function versionMapLayer(
  id: string,
  version: GeofenceVersion,
  historical = true
): GeofenceMapArea | null {
  const coordinates = (version.polygon || []).map(
    (pair) => [Number(pair[0]), Number(pair[1])] as [number, number]
  )
  if (
    coordinates.length < 4 ||
    coordinates.some(([lon, lat]) => !Number.isFinite(lon) || !Number.isFinite(lat))
  )
    return null
  return {
    id,
    crs: version.coordinateSystem,
    coordinates,
    historical,
    disabled: version.areaStatus === 'DISABLED'
  }
}

export function verificationMapPoints(response: GeofenceVerificationResponse): GeofenceMapPoint[] {
  return response.items.flatMap((item, index) => {
    if (item.result === 'UNKNOWN') return []
    const source = item.source
    if (source.kind === 'VEHICLE_POINT') {
      if (source.coordinateSystem !== 'WGS84' || !source.longitude || !source.latitude) return []
      return [
        {
          id: `vehicle-${source.vehicleId}-${source.eventId ?? index}`,
          crs: 'WGS84' as const,
          longitude: source.longitude,
          latitude: source.latitude,
          label: `${source.vehicleId} · ${verificationResultLabels[item.result]}`,
          result: item.result
        }
      ]
    }
    if (
      (source.coordinateSystem !== 'WGS84' && source.coordinateSystem !== 'CGCS2000') ||
      !source.longitude ||
      !source.latitude
    )
      return []
    return [
      {
        id: `${source.type}-${source.producerId}-${source.servicePointId ?? ''}-${index}`,
        crs: source.coordinateSystem,
        longitude: source.longitude,
        latitude: source.latitude,
        label: `${source.type === 'SERVICE_POINT' ? '服务点' : '主体'} ${source.producerId} · ${verificationResultLabels[item.result]}`,
        result: item.result
      }
    ]
  })
}
