import request from '@/config/axios'

type Kind = 'REGULAR' | 'TEMPORARY' | 'SUPPLEMENTARY'
type PointResult = 'COLLECTED' | 'NO_WASTE' | 'CLOSED' | 'INCOMPLETE'
export interface Paging {
  pageNo: number
  pageSize: number
}
export interface Filters extends Paging {
  projectId?: string
  vehicleId?: string
  status?: number
  wasteType?: string
  workDateFrom: string
  workDateTo: string
}
interface Page<T> {
  list: T[]
  total: number
}
export interface Plan {
  id: string
  number: string
  projectId: string
  name: string
  workDate: string
  type: number
  status: number
  version: number
  remark?: string
  completed: number
  nonCancelled: number
  cancelled: number
}
export interface Task {
  id: string
  number: string
  projectId: string
  planId?: string
  vehicleId: string
  name: string
  workDate: string
  type: number
  status: number
  version: number
  plannedStart: string
  plannedEnd: string
  actualStart?: string
  actualEnd?: string
  plate: string
  wasteType: string
  remark?: string
}
export interface Point {
  id: string
  producerId: string
  servicePointId?: string
  producerName: string
  pointName?: string
  sequenceNo: number
  result: number
  reason?: string
  resultAt?: string
}
export interface Weighing {
  id: string
  occurredAt: string
  review?: string
  effectiveKg?: string
  uniqueCandidate: boolean
}
export interface Log {
  id: string
  actorId: string
  action: string
  actedAt: string
  reason?: string
  before?: string
  after: string
}
export interface Detail {
  task: Task
  points: Page<Point>
  weighings?: Page<Weighing>
  totals?: { records: number; effectiveRecords: number; qualityCount: number; effectiveKg?: string }
}
export interface Command {
  projectId: string
  requestId: string
  id?: string
  expectedVersion?: number
  reason?: string
}
export interface TaskInput {
  planId?: string
  vehicleId: string
  name: string
  type: Kind
  workDate: string
  plannedStart: string
  plannedEnd: string
  remark?: string
  points: Array<{ producerId: string; servicePointId?: string; sequenceNo: number }>
}
type PlanInput = { name: string; workDate: string; type: Kind; remark?: string }

const prefix = '/sanitation/collection'
export const CollectionApi = {
  plans: (params: Filters): Promise<Page<Plan>> =>
    request.get({ url: prefix + '/plan/page', params }),
  tasks: (params: Filters, ledger = false): Promise<Page<Task>> =>
    request.get({ url: prefix + (ledger ? '/ledger/page' : '/task/page'), params }),
  plan: (id: string): Promise<Plan> => request.get({ url: prefix + '/plan/get', params: { id } }),
  task: (id: string, paging: Paging, ledger = false): Promise<Detail> =>
    request.get({
      url: prefix + (ledger ? '/ledger/detail' : '/task/get'),
      params: { ...paging, id }
    }),
  savePlan: (data: Command & PlanInput) =>
    request.post({ url: prefix + (data.id ? '/plan/update' : '/plan/create'), data }),
  planAction: (action: 'copy' | 'publish' | 'cancel', data: Command & { workDate?: string }) =>
    request.post({ url: prefix + '/plan/' + action, data }),
  saveTask: (data: Command & TaskInput) =>
    request.post({ url: prefix + (data.id ? '/task/update' : '/task/create'), data }),
  taskAction: (action: 'start' | 'complete' | 'cancel', data: Command) =>
    request.post({ url: prefix + '/task/' + action, data }),
  recordPoint: (data: Command & { pointId: string; result: PointResult }) =>
    request.post({ url: prefix + '/task/point-result', data }),
  candidates: (id: string, params: Filters): Promise<Page<Weighing>> =>
    request.get({ url: prefix + '/task/candidates', params: { ...params, id } }),
  links: (id: string, params: Paging): Promise<Page<Weighing>> =>
    request.get({ url: prefix + '/task/links', params: { ...params, id } }),
  logs: (id: string, params: Paging, plan = false): Promise<Page<Log>> =>
    request.get({ url: prefix + '/task/logs', params: { ...params, id, plan } }),
  linkAction: (
    action: 'link' | 'unlink' | 'reassign',
    data: Command & { weighingIds: string[]; sourceTaskId?: string; sourceVersion?: number },
    confirm = false
  ) => request.post({ url: prefix + '/task/' + action, params: { confirm }, data })
}
