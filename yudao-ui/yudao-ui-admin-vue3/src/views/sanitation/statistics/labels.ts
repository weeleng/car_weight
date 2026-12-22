export const wasteNames: Record<string, string> = {
  OTHER: '其他垃圾',
  KITCHEN: '厨余垃圾',
  RECYCLABLE: '可回收物',
  HAZARDOUS: '有害垃圾',
  UNKNOWN: '未知'
}

export const reviewNames: Record<string, string> = {
  PENDING: '未审核',
  CONFIRMED: '确认',
  CORRECTED: '修正',
  EXCLUDED: '排除',
  NEEDS_EVIDENCE: '待补充依据'
}

export const shanghaiTime = (value: unknown) =>
  typeof value === 'string' && Number.isFinite(Date.parse(value))
    ? new Intl.DateTimeFormat('zh-CN', { dateStyle: 'short', timeStyle: 'medium', timeZone: 'Asia/Shanghai' })
        .format(new Date(value))
    : '—'
