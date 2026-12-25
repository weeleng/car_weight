import request from '@/config/axios'

export interface Page<T> { list: T[]; total: number }

export interface CustomerScope {
  projectId: string
  projectName: string
  producerId: string
  producerName: string
}

export interface CustomerBill {
  id: string
  projectId: string
  producerId: string
  producerNameSnapshot: string
  month: string
  runType: number
  amount: string
  paidStatus: number | null
  invoiceStatus: number | null
  receiptDate?: string
  invoiceDate?: string
  applicable: boolean
}

export interface CustomerBillPage extends Page<CustomerBill> {
  confirmedOriginal: string
  confirmedAdjustment: string
  confirmedReceivable: string
}

export interface CustomerLine {
  id: string
  lineType: number
  wasteType: string
  weightKg?: string
  unitPrice?: string
  amount: string
}

export interface SettlementStatus {
  billId: string
  applicable: boolean
  version: string | null
  paidStatus: number | null
  receiptDate?: string
  receiptMethod?: number | null
  receiptRef?: string
  invoiceStatus: number | null
  invoiceDate?: string
  invoiceRef?: string
}

export interface SettlementLog {
  id: string
  billId: string
  action: number
  actorUserId: string
  actedAt: string
  billAmount: string
  fromVersion: string
  toVersion: string
  before: Record<string, unknown>
  after: Record<string, unknown>
  reason: string
}

export interface GrantRow {
  id: string
  projectId: string
  producerId: string
  producerName: string
  userId: string
  version: string
  validFrom: string
  validTo?: string
  grantActorUserId: string
  grantReason: string
  revokeActorUserId?: string
  revokeReason?: string
}

export interface GrantCommand {
  projectId: string
  producerId: string
  userId: string
  expectedVersion: string
  requestId: string
  reason: string
}

export interface TransitionCommand {
  projectId: string
  billId: string
  expectedVersion: string
  requestId: string
  action: number
  reason: string
  receiptDate?: string
  receiptMethod?: number
  receiptRef?: string
  invoiceDate?: string
  invoiceRef?: string
}

const base = '/sanitation/billing'

export const CustomerBillApi = {
  scopes: (params: { pageNo?: number; pageSize?: number } = {}) =>
    request.get<Page<CustomerScope>>({ url: base + '/customer/scopes', params }),
  bills: (params: { projectId: string; producerId: string; month: string; pageNo: number; pageSize: number }) =>
    request.get<CustomerBillPage>({ url: base + '/customer/bills', params }),
  detail: (params: { projectId: string; producerId: string; billId: string; pageNo: number; pageSize: number }) =>
    request.get<{ customerBill: CustomerBill; lines: Page<CustomerLine> }>({ url: base + '/customer/bill-detail', params })
}

export const CustomerGrantApi = {
  page: (params: { projectId: string; producerId: string; userId?: string; pageNo: number; pageSize: number }) =>
    request.get<Page<GrantRow>>({ url: base + '/customer-grant/page', params }),
  grant: (data: GrantCommand) => request.post({ url: base + '/customer-grant/grant', data }),
  revoke: (data: GrantCommand) => request.post({ url: base + '/customer-grant/revoke', data })
}

export const BillingSettlementApi = {
  statusBatch: (data: { projectId: string; billIds: string[] }) =>
    request.post<SettlementStatus[]>({ url: base + '/settlement/status/batch', data }),
  logs: (params: { projectId: string; billId: string; pageNo: number; pageSize: number }) =>
    request.get<Page<SettlementLog>>({ url: base + '/settlement/logs', params }),
  transition: (data: TransitionCommand) =>
    request.post<SettlementStatus>({ url: base + '/settlement/transition', data })
}

export const paymentMethods = ['', '线下收费', '客户自行网银转账']
export const actions = ['', '标记已收款', '纠错：重置收款', '标记已开票', '纠错：重置开票']
export const runTypeLabels = ['普通账单', '迟到补充', '签名调整']
export const lineTypeLabels: Record<number, string> = { 0: '计量费', 1: '固定月费', 2: '签名调整' }
