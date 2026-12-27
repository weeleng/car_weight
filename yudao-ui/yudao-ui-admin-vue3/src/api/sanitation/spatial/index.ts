import request from '@/config/axios'

export type SpatialObjectType = 'PRODUCER' | 'SERVICE_POINT'
export type SpatialState = 'UNREGISTERED' | 'REGISTERED' | 'WITHDRAWN'
export type SpatialCoordinateSystem = 'WGS84' | 'CGCS2000' | 'GCJ02' | 'BD09'
export type SpatialSourceKind = 'MANUAL_COORD' | 'MAP_PICK'
export type SpatialSourceProvider = 'FIELD_SURVEY' | 'TIANDITU' | 'AMAP' | 'BAIDU' | 'OTHER'

export interface SpatialPage<T> {
  list: T[]
  total: number
}

export interface SpatialPosition {
  longitude: string
  latitude: string
  coordinateSystem: SpatialCoordinateSystem
  sourceKind: SpatialSourceKind
  sourceProvider: SpatialSourceProvider
  sourceReference: string
  accuracyM: string | null
}

export interface SpatialVersion {
  versionId: string
  version: number
  state: Exclude<SpatialState, 'UNREGISTERED'>
  position: SpatialPosition | null
  objectNameSnapshot: string
  addressSnapshot: string | null
  actorUserId: string
  actedAt: string
  reason: string
}

export interface SpatialLocation {
  projectId: string
  type: SpatialObjectType
  producerId: string
  servicePointId: string | null
  name: string
  address: string | null
  archiveStatus: number
  parentStatus: number | null
  effective: boolean
  state: SpatialState
  version: number
  latest: SpatialVersion | null
}

export interface SpatialVersionResult {
  projectId: string
  type: SpatialObjectType
  producerId: string
  servicePointId: string | null
  versionId: string
  version: number
  state: Exclude<SpatialState, 'UNREGISTERED'>
}

export interface SpatialPageQuery {
  projectId: string
  type: SpatialObjectType
  pageNo: number
  pageSize: number
  archiveStatus?: number | 'ALL'
  name?: string
}

export interface SpatialKey {
  projectId: string
  type: SpatialObjectType
  producerId: string
  servicePointId: string | null
}

export interface SpatialResolveObject {
  type: SpatialObjectType
  producerId: string
  servicePointId: string | null
}

export interface SpatialSaveCommand {
  projectId: string
  type: SpatialObjectType
  producerId: string
  servicePointId: string | null
  expectedVersion: number
  requestId: string
  reason: string
  confirmDirect: boolean
  position: SpatialPosition
}

export interface SpatialWithdrawCommand {
  projectId: string
  type: SpatialObjectType
  producerId: string
  servicePointId: string | null
  expectedVersion: number
  requestId: string
  reason: string
}

export interface SpatialVehicle {
  vehicleId: string
  historyId: string
  plate: string
  positionState: 'FRESH' | 'STALE' | 'NO_VALID_POSITION'
  position: {
    eventId: string
    historyId: string
    capturedAt: string
    receivedAt: string
    sourceKind: number
    longitude: string
    latitude: string
    speedKmh: string | null
    headingDeg: string | null
    accuracyM: string | null
  } | null
  diagnostic: {
    sourceKind: number
    capturedAt: string | null
    receivedAt: string
    reason: string
  } | null
}

export interface SpatialVehicleLatest {
  now: string
  list: SpatialVehicle[]
  total: number
}

const prefix = '/sanitation/spatial/location'

function keyQuery(key: SpatialKey) {
  const query: Record<string, string> = {
    projectId: key.projectId,
    type: key.type,
    producerId: key.producerId
  }
  if (key.servicePointId !== null) query.servicePointId = key.servicePointId
  return query
}

export const SpatialApi = {
  page: (params: SpatialPageQuery) =>
    request.get<SpatialPage<SpatialLocation>>({ url: prefix + '/page', params }),
  get: (params: SpatialKey) =>
    request.get<SpatialLocation>({ url: prefix + '/get', params: keyQuery(params) }),
  history: (params: SpatialKey & { pageNo: number; pageSize: number }) =>
    request.get<SpatialPage<SpatialVersion>>({
      url: prefix + '/history',
      params: { ...keyQuery(params), pageNo: params.pageNo, pageSize: params.pageSize }
    }),
  resolve: (data: { projectId: string; objects: SpatialResolveObject[] }) =>
    request.post<SpatialLocation[]>({ url: prefix + '/resolve', data }),
  save: (data: SpatialSaveCommand) =>
    request.post<SpatialVersionResult>({ url: prefix + '/save', data }),
  withdraw: (data: SpatialWithdrawCommand) =>
    request.post<SpatialVersionResult>({ url: prefix + '/withdraw', data }),
  vehicles: (params: { projectId: string; pageNo: number; pageSize: number }) =>
    request.get<SpatialVehicleLatest>({ url: '/sanitation/spatial/vehicles', params })
}
