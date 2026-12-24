import request from '@/config/axios'

export type AnalysisSection = 'WEIGHING' | 'TASK' | 'DELIVERY' | 'BILLING'

export interface AnalysisQuery {
  projectId: string
  month: string
  sections: AnalysisSection[]
}

export interface WeighingOverview {
  recordCount: string
  effectiveCount: string
  effectiveKg: string | null
  assignedKg: string
  unassignedKg: string
  unallocatableKg: string
  conservationErrorCount: string
  conservationDifferenceKg: string
  effectiveWeightKnownCount: string
  effectiveWeightUnknownCount: string
}

export interface TrendRow {
  period: string
  recordCount: string
  effectiveKg: string | null
}

export interface WasteRow {
  wasteType: string
  recordCount: string
  effectiveKg: string | null
}

export interface WeighingQuality {
  untrustedTimeCount: string
  unknownWasteCount: string
  pendingCount: string
  confirmedCount: string
  correctedCount: string
  excludedCount: string
  needsEvidenceCount: string
  unallocatableCount: string
}

export interface WeighingSection {
  timeBasis: string
  qualityTimeBasis: string
  overview: WeighingOverview
  trend: TrendRow[]
  waste: WasteRow[]
  quality: WeighingQuality
}

export interface TaskOverview {
  waitingCount: string
  runningCount: string
  completedCount: string
  cancelledCount: string
  totalCount: string
  completionRate: string | null
}

export interface TaskPointResults {
  pendingCount: string
  collectedCount: string
  noWasteCount: string
  closedCount: string
  incompleteCount: string
  eligibleCount: string
  resultRate: string | null
}

export interface TaskSection {
  timeBasis: string
  overview: TaskOverview
  points: TaskPointResults
}

export interface BatchSummary {
  draftCount: string
  transitCount: string
  deliveredCount: string
  cancelledCount: string
  totalCount: string
}

export interface AcceptedSummary {
  acceptedCount: string
  receivedNetKnownCount: string
  receivedNetUnknownCount: string
  receivedNetKnownKg: string | null
  reconciledCount: string
  pendingReconciliationCount: string
  uncomputableCount: string
  reconciledEffectiveKg: string | null
  reconciledReceivedKg: string | null
  reconciledDifferenceKg: string | null
}

export interface FacilityRow {
  facilityId: string
  facilityName: string
  acceptedCount: string
  receivedNetKnownCount: string
  receivedNetUnknownCount: string
  receivedNetKnownKg: string | null
}

export interface DeliverySection {
  batchTimeBasis: string
  deliveryTimeBasis: string
  batches: BatchSummary
  accepted: AcceptedSummary
  facilities: FacilityRow[]
  facilityGroupCount: string
  distinctFacilityIdCount: string
  facilityGroupNote: string
}

export interface BillingType {
  runType: string
  runTypeName: string
  confirmedCount: string
  confirmedAmount: string
  draftCount: string
  voidCount: string
  totalCount: string
}

export interface BillingSection {
  timeBasis: string
  confirmedBaseAmount: string
  confirmedAdjustmentAmount: string
  confirmedReceivableAmount: string
  types: BillingType[]
}

export interface MonthlyAnalysis {
  projectId: string
  month: string
  from: string
  to: string
  cutoff: string
  queriedAt: string
  timezone: string
  sections: AnalysisSection[]
  weighing?: WeighingSection
  task?: TaskSection
  delivery?: DeliverySection
  billing?: BillingSection
}

const prefix = '/sanitation/analysis'

export const AnalysisApi = {
  monthly: (params: AnalysisQuery) =>
    request.get<MonthlyAnalysis>({
      url: prefix + '/monthly',
      params: {
        projectId: params.projectId,
        month: params.month,
        sections: params.sections.join(',')
      }
    }),
  exportExcel: (params: AnalysisQuery) =>
    request.download<Blob>({
      url: prefix + '/export',
      params: {
        projectId: params.projectId,
        month: params.month,
        sections: params.sections.join(',')
      }
    })
}
