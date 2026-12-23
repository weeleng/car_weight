import type { ReviewStatus } from '@/api/sanitation/weighing/review'
import request from '@/config/axios'
export interface Candidate {
  id: string
  occurredAt: string
  reviewStatus: ReviewStatus
  measurementStatus: 'UNVERIFIED' | 'CONFIRMED' | 'REJECTED'
  timeQuality: string
}

export interface Page<T> {
  list: T[]
  total: number
}
export interface Filter {
  projectId?: string
  vehicleId?: string
  facilityId?: string
  wasteType?: string
  status?: number
  dateFrom: string
  dateTo: string
  pageNo: number
  pageSize: number
}
export interface Batch {
  id: string
  projectId: string
  vehicleId: string
  plateSnapshot: string
  wasteType: string
  facilityId: string
  facilityNameSnapshot: string
  facilityOperatorSnapshot: string
  facilityAddressSnapshot: string
  facilitySnapshotAt: string
  workDate: string
  windowStart: string
  windowEnd: string
  departedAt: string
  dispatchedAt?: string
  status: number
  version: number
  remark?: string
}
export interface Command {
  id?: string
  projectId: string
  expectedVersion?: number
  reason: string
  requestId: string
}
export interface Window {
  windowStart: string
  windowEnd: string
  departedAt: string
}
export interface Attachment {
  id: string
  fileName: string
  mediaType: string
  byteLength: number
  sha256: string
}
export interface RecordInfo {
  id: string
  batchId: string
  projectId: string
  version: number
  status: number
}
export interface Facts {
  weightMode: number
  sourceType: number
  businessTime?: string
  grossWeight?: string
  tareWeight?: string
  netWeight?: string
  grossAt?: string
  tareAt?: string
  ticketNumber?: string
  ticketDate?: string
  receiverName?: string
  attachmentIds: string[]
}
export interface Revision {
  id: string
  revision: number
  actionType: number
  resultStatus: number
  businessTime?: string
  weightMode: number
  grossWeight?: string
  tareWeight?: string
  receivedNetWeight?: string
  grossAt?: string
  tareAt?: string
  ticketNumber?: string
  ticketDate?: string
  receiverName?: string
  sourceType: number
  attachmentData: string
  basisData: string
  basisSha256: string
  reconciliationStatus: number
  differenceKg?: string
  effectiveKg?: string
  reason: string
}
export interface Preview {
  digest: string
  records: number
  effective: number
  pending: number
  excluded: number
  effectiveKg?: string
  differenceKg?: string
  differenceRate?: string
  basisChanged: boolean
  exceedsReminder: boolean
}
export interface Link {
  id: string
  weighingId: string
  linkedAt: string
  reason: string
}
export interface Detail {
  batch: Batch
  delivery?: RecordInfo
  latest?: Revision
  accepted?: Revision
  reconciled?: Revision
  preview: Preview
  currentBasis: string
  links: Page<Link>
}
export interface LedgerRow {
  batchId: string
  deliveryId?: string
  deliveryStatus?: number
  batchStatus: number
  projectId: string
  plate: string
  facility: string
  wasteType: string
  workDate: string
  businessTime?: string
  receivedKg?: string
  snapshotKg?: string
  currentKg?: string
  reconciliationStatus?: number
  preview: Preview
}
export type RecordAction =
  | 'create'
  | 'save-draft'
  | 'reject'
  | 'accept'
  | 'correct'
  | 'void'
  | 'reconcile'

const prefix = '/sanitation/delivery'
export const DeliveryApi = {
  batches: (params: Filter) => request.get<Page<Batch>>({ url: prefix + '/batch/page', params }),
  vehicles: (params: Window & { projectId: string }) =>
    request.get<Page<{ id: string; plate: string; wasteType: string }>>({
      url: prefix + '/batch/vehicles',
      params: { ...params, page: 1, size: 100 }
    }),
  saveBatch: (
    data: Window & { command: Command; facilityId: string; vehicleId: string; remark?: string }
  ) => request.post({ url: prefix + (data.command.id ? '/batch/update' : '/batch/create'), data }),
  batchAction: (action: 'dispatch' | 'cancel', data: Command) =>
    request.post({ url: prefix + '/batch/' + action, data }),
  candidates: (id: string, params: Filter) =>
    request.get<Page<Candidate>>({
      url: prefix + '/batch/candidates',
      params: { ...params, id }
    }),
  links: (id: string, page: number) =>
    request.get<Page<Link>>({
      url: prefix + '/batch/links',
      params: { id, page, size: 20 }
    }),
  logs: (id: string, page: number) =>
    request.get<Page<{ id: string; actionCode: string; actedAt: string; reason?: string }>>({
      url: prefix + '/batch/logs',
      params: { id, page, size: 20 }
    }),
  associate: (action: 'link' | 'unlink', command: Command, weighingIds: string[], adjust = false) =>
    request.post({
      url: prefix + '/batch/' + action,
      params: { adjust },
      data: { command, weighingIds }
    }),
  ledger: (params: Filter, records = false) =>
    request.get<Page<LedgerRow>>({
      url: prefix + (records ? '/record/page' : '/ledger/page'),
      params
    }),
  detail: (id: string) => request.get<Detail>({ url: prefix + '/ledger/detail', params: { id } }),
  recordAction: (
    action: RecordAction,
    data: {
      command: Command
      batchId: string
      batchVersion: number
      facts?: Facts
      expectedBasisSha256?: string
      reminderPct?: string
    }
  ) => request.post({ url: prefix + '/record/' + action, data }),
  revisions: (id: string, page: number) =>
    request.get<Page<Revision>>({
      url: prefix + '/record/revisions',
      params: { id, page, size: 20 }
    }),
  attachments: (deliveryId: string) =>
    request.get<Page<Attachment>>({
      url: prefix + '/attachment/page',
      params: { deliveryId, size: 20 }
    }),
  upload: (data: FormData, adjust: boolean) =>
    request.upload<{ code: number }>({
      url: prefix + '/attachment/upload',
      data,
      params: { adjust }
    }),
  download: (id: string) =>
    request.download<Blob>({ url: prefix + '/attachment/download', params: { id } }),
  export: (params: Filter) => request.download<Blob>({ url: prefix + '/ledger/export', params })
}
