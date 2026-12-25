import request from '@/config/axios'

export interface Paging {
  pageNo?: number
  pageSize?: number
}
export interface Page<T> {
  list: T[]
  total: number
}
export interface VersionResult {
  id: string
  versionId: string
  version: number
  enabled: number
}
export interface RoutePoint {
  producerId: string
  servicePointId?: string | null
  sequenceNo: number
  producerName?: string
  pointName?: string | null
}
export interface RouteSummary {
  id: string
  projectId: string
  currentVersion: number
  currentVersionId: string
  enabled: number
  name: string
  wasteType: string
  pointCount: number
  remark?: string | null
}
export interface RouteVersionSummary {
  id: string
  versionId: string
  version: number
  enabled: number
  name: string
  wasteType: string
  remark?: string | null
  actorId: string
  actedAt: string
  reason?: string | null
}
export interface RouteDetail extends RouteVersionSummary {
  projectId: string
  currentVersion: number
  currentVersionId: string
  currentEnabled: number
  points: RoutePoint[]
}
export interface RouteCommand {
  projectId: string
  requestId: string
  id?: string
  expectedVersion?: number
  name: string
  wasteType: string
  remark?: string
  reason?: string
  points: Array<{ producerId: string; servicePointId?: string; sequenceNo: number }>
}
export interface EnabledCommand {
  projectId: string
  requestId: string
  id: string
  expectedVersion: number
  enabled: number
  reason: string
}
export interface ScheduleSummary {
  id: string
  projectId: string
  currentVersion: number
  currentVersionId: string
  enabled: number
  name: string
  routeId: string
  routeVersionId: string
  routeName: string
  wasteType: string
  vehicleId: string
  weekMask: number
  validFrom: string
  validTo?: string | null
  startTime: string
  endTime: string
  endDayOffset: number
  remark?: string | null
}
export interface ScheduleVersionSummary {
  id: string
  versionId: string
  version: number
  enabled: number
  name: string
  routeId: string
  routeVersionId: string
  routeName: string
  wasteType: string
  vehicleId: string
  weekMask: number
  validFrom: string
  validTo?: string | null
  startTime: string
  endTime: string
  endDayOffset: number
  remark?: string | null
  actorId: string
  actedAt: string
  reason?: string | null
}
export interface ScheduleDetail extends ScheduleVersionSummary {
  projectId: string
  currentVersion: number
  currentVersionId: string
  currentEnabled: number
}
export interface ScheduleCommand {
  projectId: string
  requestId: string
  id?: string
  expectedVersion?: number
  name: string
  routeId: string
  routeVersionId: string
  vehicleId: string
  weekMask: number
  validFrom: string
  validTo?: string
  startTime: string
  endTime: string
  endDayOffset: number
  remark?: string
  reason?: string
}
export interface PreviewRow {
  scheduleId: string
  scheduleVersionId: string
  scheduleName: string
  routeId: string
  routeVersionId: string
  routeName: string
  vehicleId: string
  plate?: string | null
  wasteType: string
  workDate: string
  plannedStart: string
  plannedEnd: string
  pointCount: number
  status: 'READY' | 'BLOCKED' | 'GENERATED' | 'STALE'
  reasonCode: string
  generationId?: string | null
}
export interface GenerationRow {
  id: string
  projectId: string
  scheduleId: string
  scheduleVersionId: string
  scheduleName: string
  routeId: string
  routeVersionId: string
  routeName: string
  workDate: string
  planId: string
  taskId: string
  requestId: string
  actorId: string
  generatedAt: string
}
export interface GenerationCommand {
  projectId: string
  requestId: string
  workDate: string
  planName: string
  remark?: string
  reason?: string
  selections: Array<{ scheduleId: string; scheduleVersionId: string; routeVersionId: string }>
}

const routePrefix = '/sanitation/collection/route'
const schedulePrefix = '/sanitation/collection/schedule'
const generationPrefix = '/sanitation/collection/generation'

export const CollectionTemplateApi = {
  routePage: (params: Paging & { projectId: string; enabled?: number; name?: string }) =>
    request.get<Page<RouteSummary>>({ url: routePrefix + '/page', params }),
  routeGet: (params: { projectId: string; id: string; versionId?: string }) =>
    request.get<RouteDetail>({ url: routePrefix + '/get', params }),
  routeVersions: (params: Paging & { projectId: string; id: string }) =>
    request.get<Page<RouteVersionSummary>>({ url: routePrefix + '/versions', params }),
  routeCreate: (data: RouteCommand) =>
    request.post<VersionResult>({ url: routePrefix + '/create', data }),
  routeUpdate: (data: RouteCommand) =>
    request.post<VersionResult>({ url: routePrefix + '/update', data }),
  routeSetEnabled: (data: EnabledCommand) =>
    request.post<VersionResult>({ url: routePrefix + '/set-enabled', data }),

  schedulePage: (params: Paging & { projectId: string; enabled?: number; name?: string }) =>
    request.get<Page<ScheduleSummary>>({ url: schedulePrefix + '/page', params }),
  scheduleGet: (params: { projectId: string; id: string; versionId?: string }) =>
    request.get<ScheduleDetail>({ url: schedulePrefix + '/get', params }),
  scheduleVersions: (params: Paging & { projectId: string; id: string }) =>
    request.get<Page<ScheduleVersionSummary>>({ url: schedulePrefix + '/versions', params }),
  scheduleCreate: (data: ScheduleCommand) =>
    request.post<VersionResult>({ url: schedulePrefix + '/create', data }),
  scheduleUpdate: (data: ScheduleCommand) =>
    request.post<VersionResult>({ url: schedulePrefix + '/update', data }),
  scheduleSetEnabled: (data: EnabledCommand) =>
    request.post<VersionResult>({ url: schedulePrefix + '/set-enabled', data }),

  generationPreview: (params: Paging & { projectId: string; workDate: string }) =>
    request.get<Page<PreviewRow>>({ url: generationPrefix + '/preview', params }),
  generationGenerate: (data: GenerationCommand) =>
    request.post<{
      id: string
      version: number
      relatedId?: string | null
      relatedVersion?: number | null
    }>({
      url: generationPrefix + '/generate',
      data
    }),
  generationPage: (
    params: Paging & {
      projectId: string
      workDate?: string
      scheduleId?: string
      planId?: string
      taskId?: string
      requestId?: string
    }
  ) => request.get<Page<GenerationRow>>({ url: generationPrefix + '/page', params }),
  generationGet: (params: { projectId: string; id: string }) =>
    request.get<GenerationRow>({ url: generationPrefix + '/get', params })
}
