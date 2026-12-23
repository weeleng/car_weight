import type { Command, Filter } from '@/api/sanitation/delivery'
export const waste = { OTHER: '其他', KITCHEN: '厨余', RECYCLABLE: '可回收', HAZARDOUS: '有害' }
export const batchStatus = ['草稿', '运输中', '已交付', '已取消']
export const deliveryStatus = ['草稿', '拒收', '已接收', '作废']
export const weightModes = ['无地磅', '完整毛皮重', '净重单']
export const actions = ['保存草稿', '拒收', '接收', '更正', '核对', '作废']
export const quality = ['数据不足', '待核对', '已核对']
const date = (at: Date) =>
  new Intl.DateTimeFormat('sv-SE', { timeZone: 'Asia/Shanghai' }).format(at)
export const filters = (): Filter => ({
  dateFrom: date(new Date(Date.now() - 6 * 86400000)),
  dateTo: date(new Date()),
  pageNo: 1,
  pageSize: 20
})
export const asDay = (time: string) => date(new Date(time))
export const timeText = (value?: string) =>
  value
    ? new Intl.DateTimeFormat('sv-SE', {
        timeZone: 'Asia/Shanghai',
        dateStyle: 'short',
        timeStyle: 'medium'
      }).format(new Date(value))
    : '—'
export const localTime = (value?: string) => {
  if (!value) return ''
  const millis = new Date(value).getUTCMilliseconds().toString().padStart(3, '0')
  return timeText(value).replace(' ', 'T') + '.' + millis
}
export const iso = (value?: string) => (value ? value + '+08:00' : undefined)
export const command = (
  projectId: string,
  reason: string,
  id?: string,
  expectedVersion?: number
): Command => ({ projectId, id, expectedVersion, reason, requestId: crypto.randomUUID() })
export const percent = (value?: string) => {
  if (value == null) return '—'
  const [whole, fraction = ''] = value.split('.')
  const scale = BigInt(whole.replace('-', '')) * 100n + BigInt(fraction.padEnd(2, '0').slice(0, 2))
  const rounded = scale + (fraction[2] && fraction[2] >= '5' ? 1n : 0n)
  return (
    (whole.startsWith('-') && rounded ? '-' : '') +
    rounded / 100n +
    '.' +
    (rounded % 100n).toString().padStart(2, '0') +
    '%'
  )
}
