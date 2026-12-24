import request from '@/config/axios'

export interface TrackPoint {
  eventId: string
  historyId: string
  capturedAt: string
  receivedAt: string
  sourceKind: number
  longitude: string
  latitude: string
  speedKmh?: string | null
  headingDeg?: string | null
  accuracyM?: string | null
}

export interface TrackVehicle {
  vehicleId: string
  historyId: string
  plate: string
  positionState: 'FRESH' | 'STALE' | 'NO_VALID_POSITION'
  position?: TrackPoint | null
  diagnostic?: { sourceKind: number; capturedAt?: string; receivedAt: string; reason: string } | null
}
export interface WeighingLocation {
  status: 'ORIGINAL_REPORTED' | 'AUXILIARY_NEARBY' | 'UNAVAILABLE' | 'UNKNOWN_CRS'
  reason?: string | null
  queriedAt: string
  occurredAt?: string | null
  originalLongitude?: string | null
  originalLatitude?: string | null
  originalCoordinateSystem?: string | null
  auxiliary?: TrackPoint | null
  deltaMillis?: number | null
}

const path = '/sanitation/track'
export const TrackApi = {
  latest: (params: { projectId: string; pageNo: number; pageSize: number }) =>
    request.get<{ list: TrackVehicle[]; total: number; now: string }>({ url: path + '/latest', params }),
  history: (params: {
    projectId: string
    vehicleId: string
    from: string
    to: string
    cursor?: string
    limit: number
  }) => request.get<{ list: TrackPoint[]; nextCursor?: string | null }>({ url: path + '/history', params }),
  weighing: (params: { projectId: string; weighingId: string }) =>
    request.get<WeighingLocation>({ url: path + '/weighing-location', params })
}
export const trackSources = ['板载 GNSS', 'Android', 'PDA']
export function shanghaiTime(value?: string | null) {
  return value
    ? new Intl.DateTimeFormat('sv-SE', { timeZone: 'Asia/Shanghai', dateStyle: 'short', timeStyle: 'medium' })
        .format(new Date(value)) + '.' + new Date(value).getUTCMilliseconds().toString().padStart(3, '0')
    : '—'
}
