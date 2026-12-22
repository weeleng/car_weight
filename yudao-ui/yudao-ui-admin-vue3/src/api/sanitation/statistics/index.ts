import request from '@/config/axios'

export type Granularity = 'DAY' | 'WEEK' | 'MONTH'
export type Ledger = 'producer' | 'vehicle'
export type LedgerGrain = 'summary' | 'detail'
export interface StatisticsQuery {
  projectId?: string
  vehicleId?: string
  producerId?: string
  servicePointId?: string
  from: string
  to: string
  wasteType?: string
  granularity?: Granularity
  pageNo?: number
  pageSize?: number
  byServicePoint?: boolean
}
export type Cell = string | boolean | null | undefined
export interface StatisticsRow {
  [key: string]: Cell
  weighingId?: string
  period?: string
  effectiveKg?: string | null
}
export interface StatisticsResult {
  window: { from: string; to: string; queriedAt: string }
  timeBasis: string
  zone: string
  summary: StatisticsRow
  list: StatisticsRow[]
  total?: number | string
}

const endpoint = '/sanitation/statistics'
const query = (path: string, params: StatisticsQuery) =>
  request.get<StatisticsResult>({ url: endpoint + path, params })

export const CollectionStatisticsApi = {
  overview: (params: StatisticsQuery) => query('/overview', params),
  trend: (params: StatisticsQuery) => query('/trend', params),
  quality: (params: StatisticsQuery) => query('/quality', params),
  summary: (kind: Ledger, params: StatisticsQuery) => query('/' + kind + '/page', params),
  detail: (kind: Ledger, params: StatisticsQuery) => query('/' + kind + '/detail-page', params),
  exportLedger: (kind: Ledger, grain: LedgerGrain, params: StatisticsQuery) =>
    request.download<Blob>({ url: endpoint + '/' + kind + '/export', params: { ...params, grain } })
}
