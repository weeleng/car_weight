export interface SpatialMapRuntimeConfig {
  enabled: boolean
  configured: boolean
  usable: boolean
  reason: string
  synthetic: boolean
  wmtsUrl: string
  layer: string
  matrixSet: string
  style: string
  format: string
  capabilitiesUrl: string
  attribution: string
  publicKey: string
}

function httpUrl(value: string) {
  try {
    const url = new URL(value)
    return url.protocol === 'http:' || url.protocol === 'https:' ? url : null
  } catch {
    return null
  }
}

export function readSpatialMapConfig(): SpatialMapRuntimeConfig {
  const env = import.meta.env
  const enabled = String(env.VITE_SANITATION_MAP_ENABLED ?? 'false').toLowerCase() === 'true'
  const rawUrl = String(env.VITE_SANITATION_WMTS_URL ?? '').trim()
  const rawCapabilities = String(env.VITE_SANITATION_WMTS_CAPABILITIES_URL ?? '').trim()
  const url = httpUrl(rawUrl)
  const capabilities = httpUrl(rawCapabilities)
  const loopback = (host: string) =>
    host === '127.0.0.1' || host === 'localhost' || host === '[::1]'
  const synthetic = Boolean(
    url && capabilities && loopback(url.hostname) && loopback(capabilities.hostname)
  )
  const layer = String(env.VITE_SANITATION_WMTS_LAYER ?? '').trim()
  const matrixSet = String(env.VITE_SANITATION_WMTS_MATRIX_SET ?? '').trim()
  const style = String(env.VITE_SANITATION_WMTS_STYLE ?? '').trim() || 'default'
  const format = String(env.VITE_SANITATION_WMTS_FORMAT ?? '').trim() || 'image/png'
  const attribution = String(env.VITE_SANITATION_WMTS_ATTRIBUTION ?? '').trim()
  const publicKey = String(env.VITE_SANITATION_WMTS_PUBLIC_KEY ?? '').trim()

  let reason = ''
  if (!enabled) reason = '底图默认关闭；可使用同坐标系列表或无底图示意。'
  else if (!url || !capabilities) reason = '底图配置不完整，已禁用 MAP_PICK。'
  else if (!synthetic) reason = '本轮仅允许回环合成 WMTS；真实商业底图未获启用授权。'
  else if (!layer || !matrixSet) reason = '未配置 WMTS 图层或矩阵集。'
  else if (!attribution) reason = '缺少版权/审图号标注，底图配置不可用。'
  else if (url.origin !== capabilities.origin)
    reason = 'WMTS 与 capabilities 必须同源，已禁用底图。'
  else if (matrixSet !== 'EPSG:4490') reason = '只接受 CGCS2000 地理矩阵 EPSG:4490。'

  const configured =
    enabled &&
    Boolean(url && capabilities) &&
    synthetic &&
    Boolean(layer && matrixSet && attribution) &&
    !reason

  return {
    enabled,
    configured,
    usable: configured,
    reason: reason || '回环合成 WMTS 已配置；不得用于真实供应商或生产声明。',
    synthetic,
    wmtsUrl: url?.toString() ?? '',
    layer,
    matrixSet,
    style,
    format,
    capabilitiesUrl: capabilities?.toString() ?? '',
    attribution,
    publicKey
  }
}
