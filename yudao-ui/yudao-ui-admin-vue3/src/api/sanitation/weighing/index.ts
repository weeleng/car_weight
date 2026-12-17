import request from '@/config/axios'

export type WeighingId = string | number
export type Weight = string | number | null
export type WeighingTime = string | number | null

export interface WeighingQuery {
  pageNo: number
  pageSize: number
  projectId?: string
  vehicleId?: string
  producerId?: string
  servicePointId?: string
}

export interface WeighingRecord {
  id: WeighingId
  sourceEventId: WeighingId
  projectId: WeighingId
  vehicleId: WeighingId
  occurredAt: WeighingTime
  receivedAt: WeighingTime
  timeQuality: string
  grossWeight: Weight
  tareWeight: Weight
  netWeight: Weight
  weighingMode: string
  measurementStatus: string
  projectionVersion: string
  vehicleHistoryId: WeighingId | null
  wasteType: string | null
  vehiclePlateSnapshot: string | null
  projectNameSnapshot: string | null
}

export interface WeighingBin {
  detailNo: number
  binPosition: string | null
  identificationType: string | null
  identificationValueBase64: string | null
  identificationStatus: string | null
  producerId: WeighingId | null
  servicePointId: WeighingId | null
  attributionStatus: string | null
  identificationNamespace: string | null
  normalizedIdentificationValue: string | null
  rfidBindingId: WeighingId | null
  capacityLiter: number | null
  producerNameSnapshot: string | null
  servicePointNameSnapshot: string | null
  grossWeight: Weight
  tareWeight: Weight
  netWeight: Weight
}

export interface WeighingDetail {
  record: WeighingRecord
  bins: WeighingBin[]
}

export interface WeighingOriginal {
  weighingId: WeighingId
  sourceEventId: WeighingId
  originalBase64: string
  sha256: string
}

export interface WeighingSummary {
  recordCount: string | number
  reportedNetWeight: Weight
  confirmedCount: string | number
}

const prefix = '/sanitation/weighing'

export const WeighingApi = {
  page: (params: WeighingQuery) =>
    request.get<{ list: WeighingRecord[]; total: number }>({ url: prefix + '/page', params }),
  get: (id: WeighingId) => request.get<WeighingDetail>({ url: prefix + '/get', params: { id } }),
  summary: (
    params: Pick<WeighingQuery, 'projectId' | 'vehicleId' | 'producerId' | 'servicePointId'>
  ) => request.get<WeighingSummary>({ url: prefix + '/summary', params }),
  original: (id: WeighingId) =>
    request.get<WeighingOriginal>({ url: prefix + '/original', params: { id } })
}
