import request from '@/config/axios'

export type SourceType = 'WEIGHING' | 'TASK' | 'TASK_POINT' | 'DELIVERY' | 'MANUAL'
export type ExceptionType =
  | 'WEIGHING_NEEDS_EVIDENCE'
  | 'WEIGHING_QUALITY'
  | 'WEIGHING_UNRESOLVED'
  | 'TASK_OVERDUE'
  | 'TASK_POINT_INCOMPLETE'
  | 'DELIVERY_UNCOMPUTABLE'
  | 'DELIVERY_DIFFERENCE'
  | 'MANUAL'

export interface Page<T> {
  list: T[]
  total: number
}

export interface CandidateQuery {
  projectId: string
  sourceType: Exclude<SourceType, 'MANUAL'>
  from: string
  to: string
  pageNo: number
  pageSize: number
}

export interface EventQuery extends Omit<CandidateQuery, 'sourceType'> {
  sourceType: SourceType
  status?: number
  exceptionType?: ExceptionType
}

export interface CandidateRow {
  projectId: string
  sourceType: Exclude<SourceType, 'MANUAL'>
  sourceId: string
  exceptionType: ExceptionType
  sourceVersion: string
  sourceBusinessTime: string
  observedBasis: string
  canonicalDigest: string
  sourceSnapshot: Record<string, unknown>
  activeEventId?: string | null
}

export interface EventRow {
  id: string
  projectId: string
  sourceType: SourceType
  sourceId?: string | null
  exceptionType: ExceptionType
  sourceVersion?: string | null
  observedAt: string
  title: string
  description: string
  severity: number
  status: number
  version: number
  createdByUserId: string
}

export interface EventDetail extends EventRow {
  sourceSha256?: string | null
  sourceSnapshot?: Record<string, unknown> | null
}

export interface LogRow {
  id: string
  projectId: string
  exceptionId: string
  requestId: string
  actionType: 'CREATE' | 'START' | 'NOTE' | 'RESOLVE' | 'CLOSE' | 'DISMISS' | 'RESUME'
  fromStatus?: number | null
  toStatus: number
  resultVersion: number
  actorUserId: string
  actedAt: string
  reason: string
}

export interface CreateCommand {
  projectId: string
  sourceType: SourceType
  sourceId?: string
  exceptionType?: ExceptionType
  expectedDigest?: string
  requestId: string
  title: string
  description: string
  severity: number
}

export type TransitionAction = 'START' | 'NOTE' | 'RESOLVE' | 'CLOSE' | 'DISMISS' | 'RESUME'

export interface TransitionCommand {
  projectId: string
  id: string
  expectedVersion: number
  action: TransitionAction
  requestId: string
  reason: string
}

export interface ActionResult {
  id: string
  status: number
  version: number
}

const prefix = '/sanitation/exception'

export const ExceptionCaseApi = {
  candidates: (params: CandidateQuery) =>
    request.get<Page<CandidateRow>>({ url: prefix + '/candidates', params }),
  page: (params: EventQuery) => request.get<Page<EventRow>>({ url: prefix + '/page', params }),
  get: (params: { projectId: string; id: string }) =>
    request.get<EventDetail>({ url: prefix + '/get', params }),
  logs: (params: { projectId: string; id: string; pageNo: number; pageSize: number }) =>
    request.get<Page<LogRow>>({ url: prefix + '/logs', params }),
  create: (data: CreateCommand) => request.post<ActionResult>({ url: prefix + '/create', data }),
  transition: (data: TransitionCommand) =>
    request.post<ActionResult>({ url: prefix + '/transition', data })
}

export const sourceTypeLabels: Record<SourceType, string> = {
  WEIGHING: '称重计量',
  TASK: '收运任务',
  TASK_POINT: '任务对象',
  DELIVERY: '运输交付',
  MANUAL: '人工登记'
}

export const exceptionTypeLabels: Record<ExceptionType, string> = {
  WEIGHING_NEEDS_EVIDENCE: '待补充证据',
  WEIGHING_QUALITY: '原计量质量异常',
  WEIGHING_UNRESOLVED: '已审核归属未解决',
  TASK_OVERDUE: '任务超时',
  TASK_POINT_INCOMPLETE: '任务对象未完成',
  DELIVERY_UNCOMPUTABLE: '交付无法对账',
  DELIVERY_DIFFERENCE: '交付重量差异超阈值',
  MANUAL: '现场运营问题'
}

export const statusLabels = ['待处理', '处理中', '已解决待关闭', '已关闭', '误报或非异常']
export const severityLabels = ['', '普通', '重要', '紧急']
export const actionLabels: Record<string, string> = {
  CREATE: '登记',
  START: '开始处理',
  NOTE: '补充说明',
  RESOLVE: '标记已解决',
  CLOSE: '关闭事件',
  DISMISS: '判定误报/非异常',
  RESUME: '恢复处理'
}

export const newRequestId = (): string => {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID()
  }
  return `${Date.now().toString(36)}-${Math.random().toString(36).slice(2)}-${Math.random()
    .toString(36)
    .slice(2)}`.slice(0, 64)
}
