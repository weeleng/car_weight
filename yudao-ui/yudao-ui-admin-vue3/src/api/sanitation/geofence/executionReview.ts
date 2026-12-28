import request from '@/config/axios'

export type ExecutionReviewMode = 'VEHICLE' | 'TASK'
export type ExecutionReviewTimeBasis = 'EXPLICIT' | 'ACTUAL' | 'PLANNED'
export type ExecutionRelation = 'INSIDE' | 'OUTSIDE' | 'BOUNDARY' | 'UNKNOWN'
export type ExecutionCrs = 'WGS84' | 'CGCS2000'

export interface ExecutionReviewBaseCommand {
  projectId: string
  vehicleId: string
  geofenceId: string
  from: string
  to: string
}

export interface ExecutionVehicleCommand extends ExecutionReviewBaseCommand {
  mode: 'VEHICLE'
  timeBasis: 'EXPLICIT'
}

export interface ExecutionTaskCommand extends ExecutionReviewBaseCommand {
  mode: 'TASK'
  timeBasis: ExecutionReviewTimeBasis
  taskId: string
  taskVersion: number
}

export type ExecutionReviewCommand = ExecutionVehicleCommand | ExecutionTaskCommand

export interface ExecutionReviewLimits {
  maxHours: number
  maxPoints: number
  maxRejected: number
  maxGapSeconds: number
  minSamplesPerSide: number
  maxHistoryWindows: number
  maxAreaVersions: number
}

export interface ExecutionHistory {
  historyId: string
  validFrom: string
  validTo: string | null
  windowFrom: string
  windowTo: string
}

export interface ExecutionAreaVersion {
  versionId: string
  version: number
  areaName: string
  areaStatus: 'ENABLED' | 'DISABLED'
  coordinateSystem: ExecutionCrs
  effectiveFrom: string
  effectiveTo: string | null
  polygon: string[][]
  sourceProvider: 'FIELD_SURVEY' | 'PROJECT_DOCUMENT' | 'OTHER'
  sourceReference: string
}

export interface ExecutionSource {
  eventId: string
  historyId: string
  capturedAt: string
  receivedAt: string
  sourceKind: number
  coordinateSystem: ExecutionCrs | null
  longitude: string | null
  latitude: string | null
  accuracyM: string | null
}

export interface ExecutionObservation {
  observationId: string
  capturedAt: string
  historyId: string | null
  versionId: string | null
  relation: ExecutionRelation
  reasonCode: string | null
  quality: 'REPORTED_ACCURACY' | 'UNQUALIFIED'
  sampleCount: number
  sources: ExecutionSource[]
}

export interface ExecutionDiagnostic {
  capturedAt: string
  count: number
  reasonCode: 'REJECTED_DIAGNOSTIC'
}

export interface ExecutionRun {
  runId: string
  historyId: string | null
  versionId: string | null
  relation: 'INSIDE' | 'OUTSIDE'
  firstAt: string
  lastAt: string
  observationIds: string[]
  sampleTimes: number
}

export interface ExecutionCandidate {
  candidateId: string
  type: 'ENTER_CANDIDATE' | 'EXIT_CANDIDATE'
  from: string
  to: string
  historyId: string | null
  versionId: string | null
  beforeRunId: string
  afterRunId: string
  beforeSupport: string[]
  afterSupport: string[]
  ruleVersion: string
}

export interface ExecutionBreak {
  from: string
  to: string
  reasonCodes: string[]
  fromIncluded: boolean
  toIncluded: boolean
}

export interface ExecutionSummary {
  pointCount: number
  observationCount: number
  insideCount: number
  outsideCount: number
  boundaryCount: number
  unknownCount: number
  diagnosticCount: number
  enterCandidateCount: number
  exitCandidateCount: number
}

export interface ExecutionTaskPoint {
  pointId: string
  producerId: string
  servicePointId: string | null
  producerName: string | null
  pointName: string | null
  sequenceNo: number
  result: number | null
  resultAt: string | null
}

export interface ExecutionGeneration {
  generationId: string
  generatedAt: string
  planId: string
  taskId: string
}

export interface ExecutionRoutePoint {
  producerId: string
  servicePointId: string | null
  producerName: string | null
  pointName: string | null
  sequenceNo: number
}

export interface ExecutionRoute {
  routeId: string
  routeVersionId: string
  version: number
  name: string
  points: ExecutionRoutePoint[]
}

export interface ExecutionSchedule {
  scheduleId: string
  scheduleVersionId: string
  version: number
  name: string
}

export interface ExecutionOrigin {
  state: 'NOT_AUTHORIZED' | 'NO_GENERATION_SOURCE' | 'AVAILABLE'
  generation: ExecutionGeneration | null
  route: ExecutionRoute | null
  schedule: ExecutionSchedule | null
}

export interface ExecutionTaskSnapshot {
  taskId: string
  taskVersion: number
  projectId: string
  vehicleId: string
  planId: string | null
  name: string
  status: number
  workDate: string
  plannedStart: string
  plannedEnd: string
  actualStart: string | null
  actualEnd: string | null
  currentPoints: ExecutionTaskPoint[]
  origin: ExecutionOrigin
}

export interface ExecutionReviewResponse {
  mode: ExecutionReviewMode
  projectId: string
  vehicleId: string
  geofenceId: string
  from: string
  to: string
  timeBasis: ExecutionReviewTimeBasis
  queriedAt: string
  ruleVersion: 'G27-NOMINAL-CONTINUITY-V1'
  interpretation: 'NOMINAL_OBSERVATIONS_ONLY'
  limits: ExecutionReviewLimits
  completeForSnapshot: boolean
  histories: ExecutionHistory[]
  versions: ExecutionAreaVersion[]
  observations: ExecutionObservation[]
  diagnostics: ExecutionDiagnostic[]
  runs: ExecutionRun[]
  candidates: ExecutionCandidate[]
  breaks: ExecutionBreak[]
  summary: ExecutionSummary
  task: ExecutionTaskSnapshot | null
}

const prefix = '/sanitation/geofence'

export const ExecutionReviewApi = {
  review: (data: ExecutionReviewCommand) =>
    request.post<ExecutionReviewResponse>({ url: prefix + '/verify/execution', data })
}
