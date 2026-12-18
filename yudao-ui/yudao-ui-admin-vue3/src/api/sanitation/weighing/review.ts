import request from '@/config/axios'

export type ReviewDecision = 'CONFIRMED' | 'CORRECTED' | 'EXCLUDED' | 'NEEDS_EVIDENCE'
export type ReviewStatus = 'PENDING' | ReviewDecision
export type AttributionAction = 'KEEP' | 'UNRESOLVED' | 'MANUAL'
export type ReviewException = 'MEASUREMENT' | 'TIME_OR_VEHICLE' | 'ATTRIBUTION' | 'UNALLOCATABLE'

export interface ReviewFilters {
  projectId?: string
  vehicleId?: string
  receivedFrom?: string
  receivedTo?: string
  reviewStatus?: ReviewStatus
  exceptionType?: ReviewException
}

export interface ReviewRow {
  weighingId: string
  sourceEventId: string
  projectId: string
  vehicleId: string
  occurredAt: string | null
  sourceRecordAt: string | null
  receivedAt: string
  timeQuality: string
  vehicleHistoryId: string | null
  projectName: string | null
  vehiclePlate: string | null
  wasteType: string | null
  mode: string
  measurementStatus: string
  grossWeight: string | null
  tareWeight: string | null
  netWeight: string | null
  exceptions: ReviewException[]
  revision: number
  reviewStatus: ReviewStatus
  effectiveNetWeight: string | null
}

export interface OriginDetail {
  weighingDetailId: string
  detailNo: number
  binPosition: string | null
  identificationType: string | null
  identificationStatus: string
  attributionStatus: string
  producerId: string | null
  servicePointId: string | null
  producerName: string | null
  servicePointName: string | null
  grossWeight: string | null
  tareWeight: string | null
  netWeight: string | null
  keepAllowed: boolean
  manualAllowed: boolean
}

export interface ReviewDetail {
  weighingDetailId: string
  detailNo: number
  reviewedNetWeight: string | null
  attributionState: string
  attributionOrigin: string
  producerId: string | null
  servicePointId: string | null
  producerName: string | null
  servicePointName: string | null
}

export interface WeighingReview {
  reviewId: string
  weighingId: string
  revision: number
  requestId: string
  decision: ReviewDecision
  reviewedNetWeight: string | null
  reason: string
  evidenceRef: string | null
  reviewerUserId: string
  reviewedAt: string
  details: ReviewDetail[]
}

export interface RecordForReview {
  record: ReviewRow
  details: OriginDetail[]
  latest: WeighingReview | null
}

export interface ReviewSummary {
  recordCount: string
  pendingCount: string
  confirmedCount: string
  correctedCount: string
  excludedCount: string
  needsEvidenceCount: string
  acceptedCount: string
  effectiveNetWeight: string
  unallocatableAcceptedCount: string
  unresolvedAcceptedCount: string
}

export interface ReviewPage<T> {
  total: string
  list: T[]
}

export interface ReviewSubmission {
  weighingId: string
  expectedRevision: number
  requestId: string
  decision: ReviewDecision
  reason: string
  evidenceRef?: string
  reviewedNetWeight?: string
  details?: {
    weighingDetailId: string
    reviewedNetWeight: string | null
    attributionAction: AttributionAction
    producerId?: string
    servicePointId?: string
  }[]
}

export const reviewLabels: Record<ReviewStatus, string> = {
  PENDING: '未审核',
  CONFIRMED: '确认',
  CORRECTED: '修正',
  EXCLUDED: '排除',
  NEEDS_EVIDENCE: '待补充依据'
}

export const exceptionLabels: Record<ReviewException, string> = {
  MEASUREMENT: '原始计量异常',
  TIME_OR_VEHICLE: '时间或车辆待核实',
  ATTRIBUTION: '归属待核实',
  UNALLOCATABLE: '重量不可分摊'
}

const prefix = '/sanitation/weighing/review'

export const WeighingReviewApi = {
  page: (params: ReviewFilters & { pageNo: number; pageSize: number }) =>
    request.get<ReviewPage<ReviewRow>>({ url: prefix + '/page', params }),
  get: (weighingId: string) =>
    request.get<RecordForReview>({ url: prefix + '/get', params: { weighingId } }),
  history: (weighingId: string, pageNo: number, pageSize: number) =>
    request.get<ReviewPage<WeighingReview>>({
      url: prefix + '/history',
      params: { weighingId, pageNo, pageSize }
    }),
  summary: (params: ReviewFilters) =>
    request.get<ReviewSummary>({ url: prefix + '/summary', params }),
  submit: (data: ReviewSubmission) =>
    request.post<WeighingReview>({ url: prefix + '/submit', data })
}
