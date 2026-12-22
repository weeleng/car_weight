import { formatDate } from '@/utils/formatTime'
import type { Command, Filters } from '@/api/sanitation/collection'

export const kinds = ['REGULAR', 'TEMPORARY', 'SUPPLEMENTARY'] as const
export const kindLabels = ['常规', '临时', '补充']
export const planStates = ['草稿', '已发布', '已取消']
export const taskStates = ['待执行', '执行中', '已完成', '已取消']
export const pointStates = ['待收运', '已收运', '无垃圾', '未营业', '未完成']
export const pointValues = ['COLLECTED', 'NO_WASTE', 'CLOSED', 'INCOMPLETE'] as const

export const businessDate = (value = new Date()) =>
  new Intl.DateTimeFormat('sv-SE', { timeZone: 'Asia/Shanghai' }).format(value)
export const displayTime = (value?: string) =>
  value
    ? new Intl.DateTimeFormat('sv-SE', {
        timeZone: 'Asia/Shanghai',
        dateStyle: 'short',
        timeStyle: 'medium'
      }).format(new Date(value))
    : '—'
export const editableTime = (value?: string) =>
  value ? displayTime(value).replace(' ', 'T') : formatDate(new Date(), 'YYYY-MM-DDTHH:mm:ss')
export const filters = (): Filters => ({
  workDateFrom: businessDate(),
  workDateTo: businessDate(),
  pageNo: 1,
  pageSize: 20
})
export const command = (row: { projectId: string; id?: string; version?: number }): Command => ({
  projectId: row.projectId,
  id: row.id,
  expectedVersion: row.version,
  requestId: crypto.randomUUID()
})
