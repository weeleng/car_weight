import request from '@/config/axios'

export type GeofenceAreaType = 'SERVICE_AREA' | 'OPERATION_AREA'
export type GeofenceAreaStatus = 'ENABLED' | 'DISABLED'
export type GeofenceCrs = 'WGS84' | 'CGCS2000'
export type GeofenceSourceProvider = 'FIELD_SURVEY' | 'PROJECT_DOCUMENT' | 'OTHER'
export type GeofenceActionType = 'CREATE' | 'REVISE' | 'DISABLE' | 'ENABLE'
export type GeofenceMode = 'LATEST' | 'HISTORY' | 'LOCATION'
export type GeofenceResult = 'INSIDE' | 'OUTSIDE' | 'BOUNDARY' | 'UNKNOWN'

export interface GeofencePage<T> {
  list: T[]
  total: number
}

export interface GeofenceVersion {
  versionId: string
  version: number
  areaName: string
  areaStatus: GeofenceAreaStatus
  actionType: GeofenceActionType
  coordinateSystem: GeofenceCrs
  polygon: string[][]
  vertexCount: number
  sourceProvider: GeofenceSourceProvider
  sourceReference: string
  reason: string
  actorUserId: string
  effectiveFrom: string
  effectiveTo: string | null
}

export interface GeofenceArea {
  projectId: string
  geofenceId: string
  code: string
  areaType: GeofenceAreaType
  latestVersion: GeofenceVersion
}

export interface GeofenceVersionResult {
  projectId: string
  geofenceId: string
  versionId: string
  version: number
  areaStatus: GeofenceAreaStatus
  effectiveFrom: string
}

export interface GeofenceShape {
  name: string
  coordinateSystem: GeofenceCrs
  vertices: string[][]
  sourceProvider: GeofenceSourceProvider
  sourceReference: string
}

export interface GeofenceCreateCommand {
  projectId: string
  code: string
  areaType: GeofenceAreaType
  expectedVersion: 0
  requestId: string
  reason: string
  shape: GeofenceShape
}

export interface GeofenceReviseCommand {
  projectId: string
  geofenceId: string
  expectedVersion: number
  requestId: string
  reason: string
  shape: GeofenceShape
}

export interface GeofenceStatusCommand {
  projectId: string
  geofenceId: string
  expectedVersion: number
  requestId: string
  reason: string
}

export interface GeofencePageQuery {
  projectId: string
  pageNo: number
  pageSize: number
  areaType?: GeofenceAreaType | 'ALL'
  areaStatus?: GeofenceAreaStatus | 'ALL'
  name?: string
}

export interface GeofenceHistoryQuery {
  projectId: string
  geofenceId: string
  pageNo: number
  pageSize: number
}

export interface GeofenceVehiclePoint {
  kind: 'VEHICLE_POINT'
  vehicleId: string
  historyId: string
  eventId: string | null
  capturedAt: string | null
  receivedAt: string | null
  sourceKind: number | null
  positionState: 'FRESH' | 'STALE' | 'NO_VALID_POSITION' | 'HISTORICAL'
  coordinateSystem: 'WGS84' | null
  longitude: string | null
  latitude: string | null
  accuracyM: string | null
}

export interface GeofenceObjectPoint {
  kind: 'OBJECT_POINT'
  type: 'PRODUCER' | 'SERVICE_POINT'
  producerId: string
  servicePointId: string | null
  locationVersion: number
  locationVersionId: string | null
  locationState: 'UNREGISTERED' | 'REGISTERED' | 'WITHDRAWN'
  effective: boolean
  actedAt: string | null
  coordinateSystem: GeofenceCrs | 'GCJ02' | 'BD09' | null
  longitude: string | null
  latitude: string | null
  accuracyM: string | null
}

export interface GeofenceVerificationItem {
  result: GeofenceResult
  reasonCode: string | null
  quality: 'REPORTED_ACCURACY' | 'DECLARED_ACCURACY' | 'DECLARED_ACCURACY_UNKNOWN' | 'UNQUALIFIED'
  source: GeofenceVehiclePoint | GeofenceObjectPoint
}

export interface GeofenceVerificationResponse {
  queriedAt: string
  projectId: string
  geofenceId: string
  areaVersion: GeofenceVersion
  mode: GeofenceMode
  interpretation: 'NOMINAL_POINT_RELATION'
  items: GeofenceVerificationItem[]
  summary: { inside: number; outside: number; boundary: number; unknown: number; total: number }
  nextCursor: string | null
}

const prefix = '/sanitation/geofence'

function keyQuery(key: { projectId: string; geofenceId: string }) {
  return { projectId: key.projectId, geofenceId: key.geofenceId }
}

export const GeofenceApi = {
  page: (params: GeofencePageQuery) =>
    request.get<GeofencePage<GeofenceArea>>({ url: prefix + '/page', params }),
  get: (params: { projectId: string; geofenceId: string }) =>
    request.get<GeofenceArea>({ url: prefix + '/get', params: keyQuery(params) }),
  history: (params: GeofenceHistoryQuery) =>
    request.get<GeofencePage<GeofenceVersion>>({ url: prefix + '/history', params }),
  version: (params: { projectId: string; geofenceId: string; version: number }) =>
    request.get<GeofenceVersion>({ url: prefix + '/version', params }),
  create: (data: GeofenceCreateCommand) =>
    request.post<GeofenceVersionResult>({ url: prefix + '/create', data }),
  revise: (data: GeofenceReviseCommand) =>
    request.post<GeofenceVersionResult>({ url: prefix + '/revise', data }),
  disable: (data: GeofenceStatusCommand) =>
    request.post<GeofenceVersionResult>({ url: prefix + '/disable', data }),
  enable: (data: GeofenceStatusCommand) =>
    request.post<GeofenceVersionResult>({ url: prefix + '/enable', data }),
  verifyLatest: (data: {
    projectId: string
    geofenceId: string
    version: number
    vehicleId: string
  }) => request.post<GeofenceVerificationResponse>({ url: prefix + '/verify/latest', data }),
  verifyHistory: (data: {
    projectId: string
    geofenceId: string
    version: number
    vehicleId: string
    from: string
    to: string
    cursor?: string
    limit?: number
  }) => request.post<GeofenceVerificationResponse>({ url: prefix + '/verify/history', data }),
  verifyLocation: (data: {
    projectId: string
    geofenceId: string
    version: number
    type: 'PRODUCER' | 'SERVICE_POINT'
    producerId: string
    servicePointId: string | null
  }) => request.post<GeofenceVerificationResponse>({ url: prefix + '/verify/location', data })
}
