import request from '@/config/axios'

export interface Page<T> { list: T[]; total: number }
export interface Query { projectId: string; month?: string; producerId?: string; pageNo: number; pageSize: number }
export interface Command { projectId: string; id?: string; expectedVersion?: number; expectedDigest?: string; reason: string; requestId: string }
export interface Contract {
  id: string; contractCode: string; revision: number; title: string; producerId: string
  producerNameSnapshot: string; wasteType: string; validFrom: string; validUntil: string; evidenceRef: string
}
export interface Rule {
  id: string; ruleCode: string; revision: number; sourceType: number; contractId?: string
  producerId?: string; producerNameSnapshot?: string; wasteType: string; pricingMode: number
  unitPrice?: string; monthlyAmount?: string; deliveryRequired: number; validFrom: string; validUntil: string; evidenceRef: string
}
export interface Preview {
  digest: string; amount: string; qualified: number; excluded: number; totalBlocked: number
  blocked: Array<{ weighingId?: string; reason: string }>; producers: number; basisCount: number; previouslyClaimed: number
}
export interface Run { id: string; version: number; basisSha256: string; status: number; runType: number }
export interface BillRow {
  id: string; producerId: string; producer: string; runId: string; runType: number; status: number
  month: string; originalAmount?: string; adjustmentAmount?: string
}
export interface Line { id: string; ruleId: string; wasteType: string; lineType: number; amount: string; weightKg?: string; unitPrice?: string; ruleSnapshot: string }
export interface Basis {
  basis: { sourceKey: string; sourceSnapshot: string; weightKg?: string }
  originalReviewId?: string; originalReviewVersion?: number; currentReviewId?: string; currentReviewVersion?: number; changed: boolean
}
interface AdjustmentPreview { digest: string; balance: string; originalAmount: string; serviceMonth: string; originalUnitPrice?: string; estimatedDifference?: string }
const url = '/sanitation/billing'
export const BillingApi = {
  contracts: (params: Query) => request.get<Page<Contract>>({ url: url + '/contracts', params }),
  rules: (params: Query) => request.get<Page<Rule>>({ url: url + '/rules', params }),
  saveContract: (replace: boolean, data: object) => request.post({ url: url + (replace ? '/contract/replace' : '/contract/save'), data }),
  saveRule: (replace: boolean, data: object) => request.post({ url: url + (replace ? '/rule/replace' : '/rule/save'), data }),
  preview: (params: Query & { runType: number }) => request.get<Preview>({ url: url + '/preview', params }),
  runs: (params: Query) => request.get<Page<Run>>({ url: url + '/runs', params }),
  generate: (data: object) => request.post({ url: url + '/run/generate', data }),
  transition: (confirm: boolean, data: Command) => request.post({ url: url + (confirm ? '/run/confirm' : '/run/void'), data }),
  adjustmentPreview: (params: Query & { originalLineId: string; weightDifference?: string }) => request.get<AdjustmentPreview>({ url: url + '/preview', params: { ...params, runType: 2 } }),
  adjust: (data: object) => request.post({ url: url + '/run/adjust', data }),
  bills: (params: Query) => request.get<Page<BillRow> & { confirmedOriginal: string; confirmedAdjustment: string; confirmedReceivable: string }>({ url: url + '/bills', params }),
  bill: (params: Query & { id: string }) => request.get<{ run: Run; lines: Page<Line> }>({ url: url + '/bill-detail', params }),
  basis: (params: Query & { lineId: string }) => request.get<Page<Basis>>({ url: url + '/basis', params }),
  export: (params: Query) => request.download({ url: url + '/export', params })
}
export const newCommand = (projectId: string, reason: string): Command =>
  ({ projectId, reason, requestId: crypto.randomUUID() })
export const wasteLabels = { OTHER: '其他', KITCHEN: '厨余', RECYCLABLE: '可回收', HAZARDOUS: '有害' }
export const runTypes = ['普通', '补充', '调整']
export const statuses = ['草稿', '已确认', '已作废']
