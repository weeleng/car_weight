<template>
  <div class="execution-review">
    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="本页是人工触发的同步只读复核。候选区间不代表精确进出、在场或违规；区内观测不等于实际停留，迟到点会改变再次查询结果。"
    />
    <el-alert
      v-if="!canTrack"
      class="mt-8px"
      type="warning"
      :closable="false"
      show-icon
      title="当前账号缺少电子围栏查询、核验或轨迹查询权限，不能发起执行复核。"
    />

    <el-form class="mt-12px" label-width="112px" @submit.prevent="submitReview">
      <el-form-item label="复核对象" required>
        <el-radio-group v-model="mode">
          <el-radio-button value="VEHICLE">历史车辆</el-radio-button>
          <el-radio-button value="TASK" :disabled="!canTask">收运任务</el-radio-button>
        </el-radio-group>
        <span class="field-note">任务模式还需要收运查询权限。</span>
      </el-form-item>

      <template v-if="mode === 'TASK'">
        <el-alert
          v-if="!canTask"
          type="warning"
          :closable="false"
          show-icon
          title="缺少收运查询权限，只能使用历史车辆模式。"
        />
        <el-form-item label="任务日期" required>
          <el-date-picker
            v-model="taskDateRange"
            type="daterange"
            value-format="YYYY-MM-DD"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            :disabled="!canTask"
          />
          <el-button
            class="ml-8px"
            :loading="taskLoading"
            :disabled="!canTask || !taskDateRange || taskDateRange.length !== 2"
            @click="loadTasks(1)"
            >读取任务</el-button
          >
          <span class="field-note">仅按当前项目和明确日期范围读取，每页 20 条。</span>
        </el-form-item>
        <el-alert
          v-if="taskError"
          class="mb-8px"
          type="warning"
          :title="taskError"
          :closable="false"
          show-icon
        />
        <el-form-item label="选择任务" required>
          <el-select
            v-model="taskSelectKey"
            class="w-620px"
            :disabled="!tasks.length"
            placeholder="读取后选择本页任务"
            @change="onTaskSelected"
          >
            <el-option
              v-for="task in tasks"
              :key="taskKey(task)"
              :value="taskKey(task)"
              :label="taskLabel(task)"
            />
          </el-select>
          <div v-if="tasks.length" class="task-pager">
            <el-button :disabled="taskPageNo <= 1 || taskLoading" @click="loadTasks(taskPageNo - 1)"
              >上一页</el-button
            >
            <span>第 {{ taskPageNo }} / {{ taskPageCount }} 页 · 共 {{ taskTotal }} 条</span>
            <el-button
              :disabled="taskPageNo >= taskPageCount || taskLoading"
              @click="loadTasks(taskPageNo + 1)"
              >下一页</el-button
            >
          </div>
        </el-form-item>
        <el-descriptions v-if="selectedTask" class="mt-8px" border :column="3" title="已选任务">
          <el-descriptions-item label="任务">{{
            selectedTask.number || selectedTask.id
          }}</el-descriptions-item>
          <el-descriptions-item label="车辆 / 版本"
            >{{ selectedTask.vehicleId }} / v{{ selectedTask.version }}</el-descriptions-item
          >
          <el-descriptions-item label="计划窗口（UTC）"
            >{{ formatUtc(selectedTask.plannedStartUtc) }} 至
            {{ formatUtc(selectedTask.plannedEndUtc) }}</el-descriptions-item
          >
          <el-descriptions-item label="实际开始（UTC）">{{
            formatUtc(selectedTask.actualStartUtc)
          }}</el-descriptions-item>
          <el-descriptions-item label="实际结束（UTC）">{{
            formatUtc(selectedTask.actualEndUtc)
          }}</el-descriptions-item>
          <el-descriptions-item label="时间口径"
            >请明确选择计划、实际或自定义；实际时间不完整时不可选择 ACTUAL。</el-descriptions-item
          >
        </el-descriptions>
      </template>

      <el-form-item v-if="mode === 'VEHICLE'" label="车辆 ID" required>
        <el-input v-model="vehicleId" class="w-260px" placeholder="输入精确字符串车辆 ID" />
        <template v-if="canVehicleList">
          <el-button class="ml-8px" :loading="vehicleLoading" @click="loadVehicles"
            >读取当前车辆</el-button
          >
          <el-select
            v-if="vehicles.length"
            v-model="vehicleId"
            class="w-300px ml-8px"
            placeholder="选择已读取的当前车辆"
          >
            <el-option
              v-for="vehicle in vehicles"
              :key="vehicle.vehicleId"
              :value="vehicle.vehicleId"
              :label="`${vehicle.plate} · ${vehicle.vehicleId} · ${vehicle.positionState}`"
            />
          </el-select>
          <span v-if="vehicleTotal > vehicles.length" class="field-note"
            >当前仅列出前 {{ vehicles.length }} / {{ vehicleTotal }} 条，仍可手输历史车 ID。</span
          >
        </template>
        <span v-else class="field-note">无当前车辆列表权限时仍可手输已获授权的历史车辆 ID。</span>
        <el-alert
          v-if="vehicleError"
          class="mt-8px"
          type="warning"
          :title="vehicleError"
          :closable="false"
          show-icon
        />
      </el-form-item>

      <el-form-item v-if="mode === 'TASK'" label="选中车辆">
        <strong>{{ vehicleId || '尚未选择任务' }}</strong>
        <span class="field-note">车辆与任务版本由选中行固定传给服务端校验。</span>
      </el-form-item>

      <el-form-item label="时间口径" required>
        <template v-if="mode === 'TASK'">
          <el-radio-group :model-value="timeBasis" @update:model-value="onTimeBasisChange">
            <el-radio-button value="EXPLICIT">自定义</el-radio-button>
            <el-radio-button value="PLANNED">计划窗口</el-radio-button>
            <el-radio-button value="ACTUAL" :disabled="!taskActualWindow">实际窗口</el-radio-button>
          </el-radio-group>
          <span class="field-note"
            >实际窗口必须同时具备可信开始和结束时间；不会用当前时间补齐。</span
          >
        </template>
        <span v-else>EXPLICIT（人工确认的历史窗口）</span>
      </el-form-item>

      <el-form-item label="UTC 开始" required>
        <el-input
          v-model="from"
          class="w-340px"
          :disabled="mode === 'TASK' && timeBasis !== 'EXPLICIT'"
          placeholder="2026-01-01T00:00:00.000Z"
        />
      </el-form-item>
      <el-form-item label="UTC 结束" required>
        <el-input
          v-model="to"
          class="w-340px"
          :disabled="mode === 'TASK' && timeBasis !== 'EXPLICIT'"
          placeholder="2026-01-01T00:10:00.000Z"
        />
        <span class="field-note">半开区间 [from, to)，跨度最多 24 小时；输入使用 UTC Z 时间。</span>
      </el-form-item>

      <el-form-item>
        <el-button type="primary" native-type="submit" :loading="loading" :disabled="!canRun"
          >执行只读复核</el-button
        >
        <el-button @click="clearResult">清空结果</el-button>
        <span class="field-note">本页不会自动轮询、保存结果或修改任务、轨迹及计费事实。</span>
      </el-form-item>
    </el-form>

    <el-alert v-if="error" class="mt-8px" type="error" :title="error" :closable="false" show-icon />
    <el-skeleton v-if="loading" class="mt-12px" :rows="4" animated />

    <template v-if="response">
      <el-alert
        class="mt-12px"
        type="success"
        :closable="false"
        show-icon
        :title="`只读复核完成 · ${response.ruleVersion} · ${response.interpretation}`"
      />
      <el-alert
        v-if="!response.completeForSnapshot"
        class="mt-8px"
        type="warning"
        :closable="false"
        show-icon
        title="服务端标记本次输入并非完整快照，不应据此形成结论。"
      />
      <el-descriptions
        class="execution-summary mt-12px"
        border
        :column="4"
        title="服务端汇总（不在前端重算）"
      >
        <el-descriptions-item label="正式点行数">{{
          response.summary.pointCount
        }}</el-descriptions-item>
        <el-descriptions-item label="唯一采样时刻">{{
          response.summary.observationCount
        }}</el-descriptions-item>
        <el-descriptions-item label="区内 / 区外"
          >{{ response.summary.insideCount }} /
          {{ response.summary.outsideCount }}</el-descriptions-item
        >
        <el-descriptions-item label="边界 / 未知"
          >{{ response.summary.boundaryCount }} /
          {{ response.summary.unknownCount }}</el-descriptions-item
        >
        <el-descriptions-item label="拒绝诊断">{{
          response.summary.diagnosticCount
        }}</el-descriptions-item>
        <el-descriptions-item label="进入 / 离开候选"
          >{{ response.summary.enterCandidateCount }} /
          {{ response.summary.exitCandidateCount }}</el-descriptions-item
        >
        <el-descriptions-item label="查询时刻（UTC）">{{
          response.queriedAt
        }}</el-descriptions-item>
        <el-descriptions-item label="快照标记">
          <el-tag :type="response.completeForSnapshot ? 'success' : 'warning'">
            {{ response.completeForSnapshot ? 'completeForSnapshot=true' : 'INCOMPLETE' }}
          </el-tag>
        </el-descriptions-item>
      </el-descriptions>

      <el-collapse v-model="openSections" class="mt-12px">
        <el-collapse-item title="历史归属、围栏版本与任务来源" name="context">
          <h4>本项目历史归属</h4>
          <el-table :data="response.histories" border size="small">
            <el-table-column prop="historyId" label="历史 ID" width="120" />
            <el-table-column prop="validFrom" label="有效开始（UTC）" min-width="210" />
            <el-table-column prop="validTo" label="有效结束（UTC）" min-width="210" />
            <el-table-column prop="windowFrom" label="窗口交集开始（UTC）" min-width="210" />
            <el-table-column prop="windowTo" label="窗口交集结束（UTC）" min-width="210" />
          </el-table>

          <h4 class="mt-12px">请求窗口相交的围栏版本</h4>
          <el-alert
            v-if="!response.versions.length"
            type="warning"
            :closable="false"
            title="窗口内没有有效围栏版本；采样只能显示 UNKNOWN，不能回退到当前版本。"
            show-icon
          />
          <template v-else>
            <el-checkbox-group v-model="selectedVersionIds" class="version-picker">
              <el-checkbox
                v-for="version in response.versions"
                :key="version.versionId"
                :value="version.versionId"
              >
                v{{ version.version }} · {{ version.areaName }} ·
                {{ crsLabels[version.coordinateSystem] }} ·
                {{ areaStatusLabels[version.areaStatus] }}
              </el-checkbox>
            </el-checkbox-group>
            <el-table :data="response.versions" border size="small" class="mt-8px">
              <el-table-column prop="versionId" label="版本 ID" width="120" />
              <el-table-column label="版本" width="90">
                <template #default="{ row }">v{{ row.version }}</template>
              </el-table-column>
              <el-table-column prop="areaName" label="名称" min-width="160" />
              <el-table-column label="状态 / CRS" min-width="170">
                <template #default="{ row }">
                  {{ areaStatusLabels[row.areaStatus] }} · {{ crsLabels[row.coordinateSystem] }}
                </template>
              </el-table-column>
              <el-table-column prop="effectiveFrom" label="生效开始（UTC）" min-width="210" />
              <el-table-column prop="effectiveTo" label="生效结束（UTC）" min-width="210" />
              <el-table-column prop="sourceReference" label="查询可见来源" min-width="200" />
            </el-table>
          </template>

          <template v-if="response.task">
            <h4 class="mt-12px">任务上下文快照</h4>
            <el-descriptions border :column="3">
              <el-descriptions-item label="任务 / 版本"
                >{{ response.task.taskId }} / v{{ response.task.taskVersion }}</el-descriptions-item
              >
              <el-descriptions-item label="车辆">{{
                response.task.vehicleId
              }}</el-descriptions-item>
              <el-descriptions-item label="状态">{{
                taskStatusLabels[response.task.status] || response.task.status
              }}</el-descriptions-item>
              <el-descriptions-item label="计划开始（UTC）">{{
                response.task.plannedStart
              }}</el-descriptions-item>
              <el-descriptions-item label="计划结束（UTC）">{{
                response.task.plannedEnd
              }}</el-descriptions-item>
              <el-descriptions-item label="实际时间（UTC）"
                >{{ response.task.actualStart || '—' }} 至
                {{ response.task.actualEnd || '—' }}</el-descriptions-item
              >
            </el-descriptions>
            <el-alert
              class="mt-8px"
              :type="response.task.origin.state === 'AVAILABLE' ? 'success' : 'info'"
              :closable="false"
              show-icon
              :title="originStateLabels[response.task.origin.state]"
            />
            <el-table :data="response.task.currentPoints" border size="small" class="mt-8px">
              <el-table-column type="index" label="#" width="55" />
              <el-table-column prop="pointId" label="当前任务点 ID" width="130" />
              <el-table-column prop="sequenceNo" label="顺序" width="80" />
              <el-table-column prop="producerName" label="主体快照" min-width="150" />
              <el-table-column prop="pointName" label="服务点快照" min-width="150" />
              <el-table-column prop="result" label="结果码" width="90" />
              <el-table-column prop="resultAt" label="结果时刻（UTC）" min-width="210" />
            </el-table>
            <template v-if="response.task.origin.route">
              <h4 class="mt-12px">
                固定生成线路 v{{ response.task.origin.route.version }} ·
                {{ response.task.origin.route.name }}
              </h4>
              <el-table :data="response.task.origin.route.points" border size="small">
                <el-table-column prop="sequenceNo" label="顺序" width="80" />
                <el-table-column prop="producerName" label="原线路主体快照" min-width="170" />
                <el-table-column prop="pointName" label="原线路服务点快照" min-width="170" />
              </el-table>
            </template>
          </template>
        </el-collapse-item>
      </el-collapse>

      <div class="interpretation-note mt-12px">
        候选只说明前侧与后侧各有至少两个不同采样时刻的连续证据；不推断精确穿越时刻、在场、持续停留或违规。
      </div>

      <h3 class="section-title">服务端时间轴</h3>
      <el-empty
        v-if="!timelineItems.length"
        description="服务端没有可展示的时间轴事件；这不等于没有风险或违规。"
        :image-size="64"
      />
      <el-timeline v-else class="server-timeline">
        <el-timeline-item
          v-for="item in timelineItems"
          :key="item.key"
          :timestamp="`${formatShanghai(item.at)}（上海） / ${formatUtc(item.at)}`"
          :type="item.tone"
          placement="top"
        >
          <strong>{{ item.title }}</strong>
          <div>{{ item.detail }}</div>
        </el-timeline-item>
      </el-timeline>

      <h3 class="section-title">同坐标系独立地图</h3>
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="只绘制已勾选版本、服务端给出名义关系且同 CRS 的代表点；UNKNOWN 与未知 CRS 不入图。连线只沿同一 run，不跨断点、版本或来源。"
      />
      <div class="dual-maps mt-8px">
        <SpatialMap
          mode="WGS84"
          title="G27 WGS84 独立示意"
          :locations="[]"
          :area-polygons="wgsMapAreas"
          :verification-points="wgsMapPoints"
          :track-lines="wgsTrackLines"
          :map-config="mapConfig"
          :picking="false"
        />
        <SpatialMap
          mode="CGCS2000"
          title="G27 CGCS2000 独立视图"
          :locations="[]"
          :area-polygons="cgcsMapAreas"
          :verification-points="cgcsMapPoints"
          :track-lines="cgcsTrackLines"
          :map-config="mapConfig"
          :picking="false"
        />
      </div>

      <h3 class="section-title">唯一时刻观测</h3>
      <el-table :data="pagedObservations" border row-key="observationId" max-height="460">
        <el-table-column type="expand">
          <template #default="{ row }">
            <el-table :data="row.sources" border size="small">
              <el-table-column prop="eventId" label="事件 ID" width="170" />
              <el-table-column prop="historyId" label="历史 ID" width="120" />
              <el-table-column prop="capturedAt" label="采集（UTC）" min-width="210" />
              <el-table-column prop="receivedAt" label="接收（UTC）" min-width="210" />
              <el-table-column prop="sourceKind" label="来源类型" width="90" />
              <el-table-column prop="coordinateSystem" label="CRS" width="100" />
              <el-table-column prop="longitude" label="经度" width="130" />
              <el-table-column prop="latitude" label="纬度" width="130" />
              <el-table-column prop="accuracyM" label="报告精度（m）" width="120" />
            </el-table>
          </template>
        </el-table-column>
        <el-table-column prop="observationId" label="观测" width="75" />
        <el-table-column prop="capturedAt" label="采集（UTC）" min-width="210" />
        <el-table-column label="名义关系" width="100">
          <template #default="{ row }">
            <el-tag :type="relationTag(row.relation)">{{ relationLabels[row.relation] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="原因" min-width="190">
          <template #default="{ row }">{{
            reasonLabels[row.reasonCode] || row.reasonCode || '—'
          }}</template>
        </el-table-column>
        <el-table-column prop="quality" label="质量" width="160" />
        <el-table-column label="history / version" width="180">
          <template #default="{ row }"
            >{{ row.historyId || '—' }} / {{ versionShort(row.versionId) }}</template
          >
        </el-table-column>
        <el-table-column prop="sampleCount" label="同时刻源数" width="110" />
      </el-table>
      <div v-if="response.observations.length > observationPageSize" class="local-pager">
        <el-pagination
          v-model:current-page="observationPage"
          :page-size="observationPageSize"
          :total="response.observations.length"
          layout="total, prev, pager, next"
          small
        />
      </div>

      <h3 class="section-title">候选区间与断点</h3>
      <el-table :data="response.candidates" border row-key="candidateId">
        <el-table-column prop="candidateId" label="候选" width="80" />
        <el-table-column label="类型" width="130">
          <template #default="{ row }">{{ candidateLabels[row.type] }}</template>
        </el-table-column>
        <el-table-column prop="from" label="前侧最后时刻（UTC）" min-width="210" />
        <el-table-column prop="to" label="后侧最早时刻（UTC）" min-width="210" />
        <el-table-column label="前侧支持" width="130">
          <template #default="{ row }">{{ row.beforeSupport.join(', ') }}</template>
        </el-table-column>
        <el-table-column label="后侧支持" width="130">
          <template #default="{ row }">{{ row.afterSupport.join(', ') }}</template>
        </el-table-column>
        <el-table-column prop="ruleVersion" label="规则" min-width="190" />
      </el-table>
      <el-table :data="pagedBreaks" border class="mt-8px" row-key="breakKey">
        <el-table-column prop="from" label="断点开始（UTC）" min-width="210" />
        <el-table-column prop="to" label="断点结束（UTC）" min-width="210" />
        <el-table-column label="端点" width="150">
          <template #default="{ row }">
            {{ row.fromIncluded ? '[' : '(' }} , {{ row.toIncluded ? ']' : ')' }}
          </template>
        </el-table-column>
        <el-table-column label="原因（服务端顺序）" min-width="440">
          <template #default="{ row }">
            {{ row.reasonCodes.map((code: string) => reasonLabels[code] || code).join('；') }}
          </template>
        </el-table-column>
      </el-table>
      <div v-if="response.breaks.length > breakPageSize" class="local-pager">
        <el-pagination
          v-model:current-page="breakPage"
          :page-size="breakPageSize"
          :total="response.breaks.length"
          layout="total, prev, pager, next"
          small
        />
      </div>

      <h3 class="section-title">连续段、拒绝诊断与全部证据</h3>
      <el-table :data="response.runs" border>
        <el-table-column prop="runId" label="段" width="75" />
        <el-table-column prop="relation" label="关系" width="100" />
        <el-table-column prop="historyId" label="历史" width="110" />
        <el-table-column label="版本" width="100">
          <template #default="{ row }">{{ versionShort(row.versionId) }}</template>
        </el-table-column>
        <el-table-column prop="firstAt" label="首样本（UTC）" min-width="210" />
        <el-table-column prop="lastAt" label="末样本（UTC）" min-width="210" />
        <el-table-column prop="sampleTimes" label="不同时刻" width="100" />
        <el-table-column label="观测编号" min-width="220">
          <template #default="{ row }">{{ row.observationIds.join(', ') }}</template>
        </el-table-column>
      </el-table>
      <el-alert
        v-if="response.diagnostics.length"
        class="mt-8px"
        type="warning"
        :closable="false"
        show-icon
        title="以下为已授权历史内具有可信采集时刻的拒绝诊断；不返回原件、坐标或事件身份。"
      />
      <el-table
        v-if="response.diagnostics.length"
        :data="response.diagnostics"
        border
        class="mt-8px"
      >
        <el-table-column prop="capturedAt" label="可信采集时刻（UTC）" min-width="210" />
        <el-table-column prop="count" label="拒绝数" width="100" />
        <el-table-column prop="reasonCode" label="通用诊断" min-width="200" />
      </el-table>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { CollectionApi, type Task } from '@/api/sanitation/collection'
import { SpatialApi, type SpatialVehicle } from '@/api/sanitation/spatial'
import {
  ExecutionReviewApi,
  type ExecutionCrs,
  type ExecutionObservation,
  type ExecutionReviewCommand,
  type ExecutionReviewMode,
  type ExecutionReviewResponse,
  type ExecutionReviewTimeBasis,
  type ExecutionRun
} from '@/api/sanitation/geofence/executionReview'
import SpatialMap from '@/views/sanitation/spatial/SpatialMap.vue'
import { readSpatialMapConfig } from '@/views/sanitation/spatial/mapConfig'
import type { GeofenceArea } from '@/api/sanitation/geofence'
import {
  areaStatusLabels,
  crsLabels,
  formatUtc,
  hasAllPermissions,
  verificationResultLabels
} from './geofenceModel'

defineOptions({ name: 'SanitationGeofenceExecutionReview' })

interface SelectedTask {
  key: string
  id: string
  number: string
  version: number
  vehicleId: string
  plannedStartUtc: string
  plannedEndUtc: string
  actualStartUtc: string
  actualEndUtc: string
}

interface TimelineItem {
  key: string
  at: string
  tone: 'primary' | 'success' | 'warning' | 'danger' | 'info'
  title: string
  detail: string
}

interface ReviewScope {
  mode: ExecutionReviewMode
  projectId: string
  vehicleId: string
  geofenceId: string
  from: string
  to: string
  timeBasis: ExecutionReviewTimeBasis
  taskId: string | null
  taskVersion: number | null
}

const props = defineProps<{ projectId: string; area: GeofenceArea | null }>()
const mapConfig = readSpatialMapConfig()
const mode = ref<ExecutionReviewMode>('VEHICLE')
const vehicleId = ref('')
const from = ref('')
const to = ref('')
const timeBasis = ref<ExecutionReviewTimeBasis>('EXPLICIT')
const taskDateRange = ref<[string, string] | null>(null)
const tasks = ref<Task[]>([])
const taskTotal = ref(0)
const taskPageNo = ref(1)
const taskPageSize = 20
const taskLoading = ref(false)
const taskError = ref('')
const taskSelectKey = ref('')
const selectedTask = ref<SelectedTask | null>(null)
const vehicles = ref<SpatialVehicle[]>([])
const vehicleTotal = ref(0)
const vehicleLoading = ref(false)
const vehicleError = ref('')
const loading = ref(false)
const error = ref('')
const response = ref<ExecutionReviewResponse | null>(null)
const openSections = ref<string[]>(['context'])
const selectedVersionIds = ref<string[]>([])
const observationPage = ref(1)
const observationPageSize = 100
const breakPage = ref(1)
const breakPageSize = 50
let reviewGeneration = 0
let taskGeneration = 0
let vehicleGeneration = 0
let disposed = false

const canTrack = computed(() =>
  hasAllPermissions([
    'sanitation:geofence:query',
    'sanitation:geofence:verify',
    'sanitation:track:query'
  ])
)
const canTask = computed(() => canTrack.value && hasAllPermissions(['sanitation:collection:query']))
const canVehicleList = computed(() =>
  hasAllPermissions(['sanitation:spatial:query', 'sanitation:track:query'])
)
const canRouteSource = computed(() => hasAllPermissions(['sanitation:collection:route-query']))
const canScheduleSource = computed(() =>
  hasAllPermissions(['sanitation:collection:schedule-query'])
)
const canGenerationSource = computed(() =>
  hasAllPermissions(['sanitation:collection:generation-query'])
)
const sourcePermissionKey = computed(
  () => `${canRouteSource.value}:${canScheduleSource.value}:${canGenerationSource.value}`
)

const relationLabels: Record<string, string> = {
  INSIDE: '区域内',
  OUTSIDE: '区域外',
  BOUNDARY: '边界',
  UNKNOWN: '未知'
}
const reasonLabels: Record<string, string> = {
  INVALID_SOURCE_POINT: '来源点不符合契约',
  UNSUPPORTED_CRS: '来源坐标系不支持',
  CRS_MISMATCH: '来源与区域坐标系不一致',
  INSUFFICIENT_ACCURACY: '报告精度不足或无效',
  HISTORY_UNRESOLVED: '采集时刻历史归属无法解析',
  AREA_VERSION_NOT_EFFECTIVE: '采集时刻没有有效围栏版本',
  AREA_DISABLED: '采集时刻围栏版本已停用',
  SIMULTANEOUS_CONFLICT: '同一采集时刻来源冲突',
  REJECTED_DIAGNOSTIC: '可信拒绝诊断形成屏障',
  NO_AUTHORIZED_HISTORY: '本项目未授权历史覆盖',
  NO_SAMPLE: '已授权历史内无正式采样',
  LEADING_UNOBSERVED: '窗口前段未观测',
  TRAILING_UNOBSERVED: '窗口后段未观测',
  HISTORY_CHANGED: '历史归属切换',
  AREA_VERSION_CHANGED: '围栏版本切换',
  BOUNDARY_OBSERVATION: '边界观测不连续',
  SOURCE_CHANGED: '来源连续性键变化',
  SAMPLE_GAP: '相邻采样超过 180 秒'
}
const taskStatusLabels: Record<number, string> = {
  0: '待开始',
  1: '进行中',
  2: '已完成',
  3: '已取消'
}
const originStateLabels = {
  NOT_AUTHORIZED: '缺少线路、班次或生成来源查询权限；服务端未读取来源，仅显示任务当前快照。',
  NO_GENERATION_SOURCE: '该任务没有 G24 固定生成来源；当前任务点不等同于历史线路。',
  AVAILABLE: '已读取原生成关系与固定线路/班次版本；当前任务点单独列示，不解释为实际到访。'
} as const
const candidateLabels: Record<string, string> = {
  ENTER_CANDIDATE: '进入候选区间',
  EXIT_CANDIDATE: '离开候选区间'
}

const taskPageCount = computed(() => Math.max(1, Math.ceil(taskTotal.value / taskPageSize)))
const taskPlannedWindow = computed(() => {
  const task = selectedTask.value
  return task && validWindow(task.plannedStartUtc, task.plannedEndUtc)
    ? { from: task.plannedStartUtc, to: task.plannedEndUtc }
    : null
})
const taskActualWindow = computed(() => {
  const task = selectedTask.value
  return task && validWindow(task.actualStartUtc, task.actualEndUtc)
    ? { from: task.actualStartUtc, to: task.actualEndUtc }
    : null
})
const canRun = computed(() => {
  if (!canTrack.value || !props.projectId || !props.area || loading.value) return false
  if (!vehicleId.value || !from.value || !to.value) return false
  if (mode.value === 'VEHICLE') return timeBasis.value === 'EXPLICIT'
  const task = selectedTask.value
  if (!canTask.value || !task || task.vehicleId !== vehicleId.value) return false
  if (timeBasis.value === 'PLANNED') {
    return (
      Boolean(taskPlannedWindow.value) &&
      from.value === taskPlannedWindow.value?.from &&
      to.value === taskPlannedWindow.value?.to
    )
  }
  if (timeBasis.value === 'ACTUAL') {
    return (
      Boolean(taskActualWindow.value) &&
      from.value === taskActualWindow.value?.from &&
      to.value === taskActualWindow.value?.to
    )
  }
  return timeBasis.value === 'EXPLICIT'
})

const selectedVersionSet = computed(() => new Set(selectedVersionIds.value))
const wgsMapAreas = computed(() => mapAreasFor('WGS84'))
const cgcsMapAreas = computed(() => mapAreasFor('CGCS2000'))
const wgsMapPoints = computed(() => mapPointsFor('WGS84'))
const cgcsMapPoints = computed(() => mapPointsFor('CGCS2000'))
const wgsTrackLines = computed(() => trackLinesFor('WGS84'))
const cgcsTrackLines = computed(() => trackLinesFor('CGCS2000'))
const pagedObservations = computed(() => {
  const start = (observationPage.value - 1) * observationPageSize
  return response.value?.observations.slice(start, start + observationPageSize) || []
})
const pagedBreaks = computed(() => {
  const start = (breakPage.value - 1) * breakPageSize
  return (response.value?.breaks || []).slice(start, start + breakPageSize).map((item, index) => ({
    ...item,
    breakKey: `${item.from}:${item.to}:${start + index}`
  }))
})
const timelineItems = computed<TimelineItem[]>(() => {
  const result = response.value
  if (!result) return []
  const items: TimelineItem[] = []
  for (const item of result.observations) {
    items.push({
      key: `observation:${item.observationId}`,
      at: item.capturedAt,
      tone:
        item.relation === 'INSIDE' ? 'success' : item.relation === 'OUTSIDE' ? 'warning' : 'info',
      title: `观测 ${item.observationId} · ${relationLabels[item.relation]}`,
      detail: `${item.quality} · ${item.sampleCount} 个源${item.reasonCode ? ` · ${reasonLabels[item.reasonCode] || item.reasonCode}` : ''}${item.sources.length ? ` · 事件 ${item.sources.map((source) => source.eventId).join(', ')}` : ''}`
    })
  }
  for (const item of result.diagnostics) {
    items.push({
      key: `diagnostic:${item.capturedAt}`,
      at: item.capturedAt,
      tone: 'warning',
      title: `拒绝诊断 · ${item.count} 条`,
      detail: item.reasonCode
    })
  }
  for (const item of result.runs) {
    items.push({
      key: `run:${item.runId}`,
      at: item.firstAt,
      tone: item.relation === 'INSIDE' ? 'success' : 'warning',
      title: `连续段 ${item.runId} · ${relationLabels[item.relation]}`,
      detail: `${item.firstAt} 至 ${item.lastAt} · ${item.sampleTimes} 个不同时刻 · ${item.observationIds.join(', ')}`
    })
  }
  for (const item of result.candidates) {
    items.push({
      key: `candidate:${item.candidateId}`,
      at: item.from,
      tone: 'primary',
      title: `${item.candidateId} · ${candidateLabels[item.type]}`,
      detail: `${item.from} 至 ${item.to} · 前侧 ${item.beforeSupport.join(', ')} · 后侧 ${item.afterSupport.join(', ')}`
    })
  }
  for (const item of result.breaks) {
    items.push({
      key: `break:${item.from}:${item.to}:${item.fromIncluded}:${item.toIncluded}`,
      at: item.from,
      tone: 'info',
      title: '连续性缺口',
      detail: `${item.fromIncluded ? '[' : '('}${item.from}, ${item.to}${item.toIncluded ? ']' : ')'} · ${item.reasonCodes.map((code) => reasonLabels[code] || code).join('；')}`
    })
  }
  return items.sort((left, right) => {
    const byTime = Date.parse(left.at) - Date.parse(right.at)
    return byTime || left.key.localeCompare(right.key)
  })
})

watch(mode, () => {
  taskGeneration += 1
  vehicleGeneration += 1
  taskLoading.value = false
  vehicleLoading.value = false
  selectedTask.value = null
  taskSelectKey.value = ''
  tasks.value = []
  taskTotal.value = 0
  taskError.value = ''
  vehicleId.value = ''
  from.value = ''
  to.value = ''
  timeBasis.value = 'EXPLICIT'
  vehicles.value = []
  vehicleTotal.value = 0
  vehicleError.value = ''
  clearResult()
})
watch([vehicleId, from, to, timeBasis], () => clearResult())
watch(
  taskDateRange,
  () => {
    taskGeneration += 1
    tasks.value = []
    taskTotal.value = 0
    taskPageNo.value = 1
    taskLoading.value = false
    taskError.value = ''
    taskSelectKey.value = ''
    selectedTask.value = null
    clearResult()
  },
  { deep: true }
)
watch(
  () => [props.projectId, props.area?.geofenceId, props.area?.latestVersion.version],
  () => resetContext()
)
watch(canTask, (allowed) => {
  const wasTaskMode = mode.value === 'TASK'
  taskGeneration += 1
  tasks.value = []
  taskTotal.value = 0
  taskPageNo.value = 1
  taskLoading.value = false
  taskError.value = allowed ? '' : '当前账号已失去收运查询权限。'
  taskSelectKey.value = ''
  selectedTask.value = null
  if (!allowed && wasTaskMode) {
    mode.value = 'VEHICLE'
    clearResult()
  }
})
watch(canVehicleList, (allowed) => {
  vehicleGeneration += 1
  vehicles.value = []
  vehicleTotal.value = 0
  vehicleLoading.value = false
  vehicleError.value = allowed ? '' : '当前账号已失去当前车辆列表权限。'
})
watch(canTrack, (allowed) => {
  if (!allowed) resetContext()
})
watch(sourcePermissionKey, () => clearResult())

function resetContext() {
  reviewGeneration += 1
  taskGeneration += 1
  vehicleGeneration += 1
  mode.value = 'VEHICLE'
  vehicleId.value = ''
  from.value = ''
  to.value = ''
  timeBasis.value = 'EXPLICIT'
  taskDateRange.value = null
  tasks.value = []
  taskTotal.value = 0
  taskPageNo.value = 1
  taskLoading.value = false
  taskError.value = ''
  taskSelectKey.value = ''
  selectedTask.value = null
  vehicles.value = []
  vehicleTotal.value = 0
  vehicleLoading.value = false
  vehicleError.value = ''
  clearResult()
}

function clearResult() {
  reviewGeneration += 1
  response.value = null
  selectedVersionIds.value = []
  observationPage.value = 1
  breakPage.value = 1
  error.value = ''
  loading.value = false
}

function taskKey(task: Task) {
  return `${String(task.id)}:${Number(task.version)}`
}

function taskLabel(task: Task) {
  const planned = `${formatUtc(canonicalUtc(task.plannedStart))} → ${formatUtc(canonicalUtc(task.plannedEnd))}`
  return `${task.number || String(task.id)} · ${task.name} · 车辆 ${String(task.vehicleId)} · v${Number(task.version)} · ${planned}`
}

function snapshotTask(task: Task): SelectedTask {
  return {
    key: taskKey(task),
    id: String(task.id),
    number: String(task.number || task.id),
    version: Number(task.version),
    vehicleId: String(task.vehicleId),
    plannedStartUtc: canonicalUtc(task.plannedStart),
    plannedEndUtc: canonicalUtc(task.plannedEnd),
    actualStartUtc: canonicalUtc(task.actualStart),
    actualEndUtc: canonicalUtc(task.actualEnd)
  }
}

function onTaskSelected(key: string) {
  const task = tasks.value.find((item) => taskKey(item) === key)
  if (!task) {
    selectedTask.value = null
    vehicleId.value = ''
    clearResult()
    return
  }
  selectedTask.value = snapshotTask(task)
  vehicleId.value = selectedTask.value.vehicleId
  timeBasis.value = 'EXPLICIT'
  from.value = ''
  to.value = ''
  clearResult()
}

function onTimeBasisChange(value: string | number | boolean) {
  const next = String(value) as ExecutionReviewTimeBasis
  if (next === 'ACTUAL' && !taskActualWindow.value) return
  timeBasis.value = next
  if (next === 'PLANNED' && taskPlannedWindow.value) {
    from.value = taskPlannedWindow.value.from
    to.value = taskPlannedWindow.value.to
  } else if (next === 'ACTUAL' && taskActualWindow.value) {
    from.value = taskActualWindow.value.from
    to.value = taskActualWindow.value.to
  } else if (next === 'EXPLICIT') {
    from.value = ''
    to.value = ''
  }
  clearResult()
}

async function loadTasks(pageNo: number) {
  if (
    !canTask.value ||
    !props.projectId ||
    !taskDateRange.value ||
    taskDateRange.value.length !== 2
  )
    return
  taskGeneration += 1
  const ticket = taskGeneration
  const requestScope = currentTaskListScope(pageNo)
  taskPageNo.value = pageNo
  tasks.value = []
  taskTotal.value = 0
  taskError.value = ''
  taskSelectKey.value = ''
  selectedTask.value = null
  clearResult()
  taskLoading.value = true
  try {
    const result = await CollectionApi.tasks({
      projectId: props.projectId,
      workDateFrom: taskDateRange.value[0],
      workDateTo: taskDateRange.value[1],
      pageNo,
      pageSize: taskPageSize
    })
    if (!taskRequestCurrent(ticket, requestScope)) return
    tasks.value = result.list
    taskTotal.value = result.total
  } catch (cause) {
    if (!taskRequestCurrent(ticket, requestScope)) return
    tasks.value = []
    taskTotal.value = 0
    taskError.value = errorMessage(cause, '任务读取失败或无权访问。')
  } finally {
    if (!disposed && taskRequestCurrent(ticket, requestScope)) taskLoading.value = false
  }
}

async function loadVehicles() {
  if (!canVehicleList.value || !props.projectId) return
  const ticket = ++vehicleGeneration
  const requestScope = currentVehicleListScope()
  vehicles.value = []
  vehicleTotal.value = 0
  vehicleError.value = ''
  vehicleLoading.value = true
  clearResult()
  try {
    const result = await SpatialApi.vehicles({
      projectId: props.projectId,
      pageNo: 1,
      pageSize: 100
    })
    if (!vehicleRequestCurrent(ticket, requestScope)) return
    vehicles.value = result.list
    vehicleTotal.value = result.total
  } catch (cause) {
    if (!vehicleRequestCurrent(ticket, requestScope)) return
    vehicleError.value = errorMessage(cause, '当前车辆读取失败或无权访问。')
  } finally {
    if (!disposed && vehicleRequestCurrent(ticket, requestScope)) vehicleLoading.value = false
  }
}

function buildCommand(): ExecutionReviewCommand | null {
  if (!props.projectId || !props.area || !vehicleId.value) return null
  const base = {
    projectId: props.projectId,
    vehicleId: vehicleId.value,
    geofenceId: props.area.geofenceId,
    from: from.value,
    to: to.value
  }
  if (mode.value === 'VEHICLE') return { ...base, mode: 'VEHICLE', timeBasis: 'EXPLICIT' }
  if (!selectedTask.value) return null
  return {
    ...base,
    mode: 'TASK',
    timeBasis: timeBasis.value,
    taskId: selectedTask.value.id,
    taskVersion: selectedTask.value.version
  }
}

async function submitReview() {
  if (!canRun.value) {
    error.value = '请确认权限、对象、UTC 时间口径与完整窗口；实际时间不完整时不能选择 ACTUAL。'
    clearResponseOnly()
    return
  }
  const command = buildCommand()
  if (!command) return
  const requestScope = reviewScopeFromCommand(command)
  const ticket = ++reviewGeneration
  response.value = null
  selectedVersionIds.value = []
  observationPage.value = 1
  breakPage.value = 1
  error.value = ''
  loading.value = true
  try {
    const result = await ExecutionReviewApi.review(command)
    if (!reviewRequestCurrent(ticket, requestScope)) return
    if (!responseMatchesReviewScope(result, requestScope)) {
      response.value = null
      selectedVersionIds.value = []
      error.value = '复核响应与当前请求范围不匹配，已丢弃结果。'
      return
    }
    response.value = result
    selectedVersionIds.value = defaultVersions(result)
  } catch (cause) {
    if (!reviewRequestCurrent(ticket, requestScope)) return
    response.value = null
    selectedVersionIds.value = []
    error.value = errorMessage(cause, '执行复核失败，未返回部分结果。')
  } finally {
    if (reviewRequestCurrent(ticket, requestScope)) loading.value = false
  }
}

function clearResponseOnly() {
  response.value = null
  selectedVersionIds.value = []
  observationPage.value = 1
  breakPage.value = 1
}

function currentReviewScope(): ReviewScope {
  return {
    mode: mode.value,
    projectId: props.projectId,
    vehicleId: vehicleId.value,
    geofenceId: props.area?.geofenceId || '',
    from: from.value,
    to: to.value,
    timeBasis: mode.value === 'VEHICLE' ? 'EXPLICIT' : timeBasis.value,
    taskId: mode.value === 'TASK' ? selectedTask.value?.id || null : null,
    taskVersion: mode.value === 'TASK' ? selectedTask.value?.version || null : null
  }
}

function reviewScopeFromCommand(command: ExecutionReviewCommand): ReviewScope {
  return {
    mode: command.mode,
    projectId: command.projectId,
    vehicleId: command.vehicleId,
    geofenceId: command.geofenceId,
    from: command.from,
    to: command.to,
    timeBasis: command.timeBasis,
    taskId: command.mode === 'TASK' ? command.taskId : null,
    taskVersion: command.mode === 'TASK' ? command.taskVersion : null
  }
}

function sameReviewScope(left: ReviewScope, right: ReviewScope) {
  return (
    left.mode === right.mode &&
    left.projectId === right.projectId &&
    left.vehicleId === right.vehicleId &&
    left.geofenceId === right.geofenceId &&
    left.from === right.from &&
    left.to === right.to &&
    left.timeBasis === right.timeBasis &&
    left.taskId === right.taskId &&
    left.taskVersion === right.taskVersion
  )
}

function reviewRequestCurrent(ticket: number, requestScope: ReviewScope) {
  return (
    !disposed && ticket === reviewGeneration && sameReviewScope(requestScope, currentReviewScope())
  )
}

function responseMatchesReviewScope(result: ExecutionReviewResponse, scope: ReviewScope) {
  if (
    result.mode !== scope.mode ||
    result.projectId !== scope.projectId ||
    result.vehicleId !== scope.vehicleId ||
    result.geofenceId !== scope.geofenceId ||
    result.from !== scope.from ||
    result.to !== scope.to ||
    result.timeBasis !== scope.timeBasis
  )
    return false
  if (scope.mode === 'VEHICLE') return result.task === null
  if (!result.task) return false
  return (
    result.task.taskId === scope.taskId &&
    result.task.taskVersion === scope.taskVersion &&
    result.task.projectId === scope.projectId &&
    result.task.vehicleId === scope.vehicleId
  )
}

function currentTaskListScope(pageNo: number) {
  return JSON.stringify({
    mode: mode.value,
    projectId: props.projectId,
    geofenceId: props.area?.geofenceId || '',
    workDateFrom: taskDateRange.value?.[0] || '',
    workDateTo: taskDateRange.value?.[1] || '',
    pageNo
  })
}

function taskRequestCurrent(ticket: number, requestScope: string, pageNo = taskPageNo.value) {
  return (
    !disposed &&
    canTask.value &&
    ticket === taskGeneration &&
    requestScope === currentTaskListScope(pageNo)
  )
}

function currentVehicleListScope() {
  return JSON.stringify({
    mode: mode.value,
    projectId: props.projectId,
    geofenceId: props.area?.geofenceId || ''
  })
}

function vehicleRequestCurrent(ticket: number, requestScope: string) {
  return (
    !disposed &&
    canVehicleList.value &&
    ticket === vehicleGeneration &&
    requestScope === currentVehicleListScope()
  )
}

function defaultVersions(result: ExecutionReviewResponse) {
  const observed = result.observations.find((item) => item.versionId)
  if (observed?.versionId) return [observed.versionId]
  return []
}

function validWindow(start: string, end: string) {
  const left = Date.parse(start)
  const right = Date.parse(end)
  return Number.isFinite(left) && Number.isFinite(right) && left < right
}

function canonicalUtc(value: unknown) {
  if (value === null || value === undefined || value === '') return ''
  let parsed: Date
  if (typeof value === 'number') parsed = new Date(value)
  else if (typeof value === 'string' && /^-?\d+$/.test(value)) parsed = new Date(Number(value))
  else parsed = new Date(String(value))
  return Number.isNaN(parsed.getTime()) ? '' : parsed.toISOString()
}

function formatShanghai(value: string | null | undefined) {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return new Intl.DateTimeFormat('zh-CN', {
    timeZone: 'Asia/Shanghai',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hourCycle: 'h23'
  }).format(date)
}

function errorMessage(cause: unknown, fallback: string) {
  const reply = cause as { response?: { data?: { msg?: string } }; message?: string }
  return reply?.response?.data?.msg || reply?.message || fallback
}

function relationTag(relation: string): 'success' | 'warning' | 'info' | 'danger' {
  if (relation === 'INSIDE') return 'success'
  if (relation === 'OUTSIDE') return 'warning'
  if (relation === 'BOUNDARY') return 'info'
  return 'danger'
}

function versionShort(versionId: string | null) {
  if (!versionId) return '—'
  const version = response.value?.versions.find((item) => item.versionId === versionId)
  return version ? `v${version.version}` : versionId
}

function mapAreasFor(crs: ExecutionCrs) {
  return (response.value?.versions || [])
    .filter(
      (version) =>
        selectedVersionSet.value.has(version.versionId) && version.coordinateSystem === crs
    )
    .flatMap((version) => {
      const coordinates = version.polygon.map(
        (pair) => [Number(pair[0]), Number(pair[1])] as [number, number]
      )
      if (
        coordinates.length < 4 ||
        coordinates.some(([lon, lat]) => !Number.isFinite(lon) || !Number.isFinite(lat))
      )
        return []
      return [
        {
          id: `version:${version.versionId}`,
          crs,
          coordinates,
          historical: true,
          disabled: version.areaStatus === 'DISABLED'
        }
      ]
    })
}

function mapPointsFor(crs: ExecutionCrs) {
  const versions = new Map(
    (response.value?.versions || []).map((version) => [version.versionId, version])
  )
  return (response.value?.observations || []).flatMap((observation) => {
    if (observation.relation === 'UNKNOWN' || !observation.versionId) return []
    const version = versions.get(observation.versionId)
    if (
      !version ||
      !selectedVersionSet.value.has(version.versionId) ||
      version.coordinateSystem !== crs
    )
      return []
    const source = observation.sources.find(
      (item) => item.coordinateSystem === crs && finiteCoordinate(item.longitude, item.latitude)
    )
    if (!source) return []
    return [
      {
        id: observation.observationId,
        crs,
        longitude: source.longitude as string,
        latitude: source.latitude as string,
        label: `${observation.observationId} · ${verificationResultLabels[observation.relation]}`,
        result: observation.relation,
        versionId: version.versionId
      }
    ]
  })
}

function trackLinesFor(crs: ExecutionCrs) {
  const observations = new Map(
    (response.value?.observations || []).map((item) => [item.observationId, item])
  )
  return (response.value?.runs || []).flatMap((run) => runLineFor(run, observations, crs))
}

function runLineFor(
  run: ExecutionRun,
  observations: Map<string, ExecutionObservation>,
  crs: ExecutionCrs
) {
  if (!run.versionId) return []
  if (!selectedVersionSet.value.has(run.versionId)) return []
  const points: Array<[number, number]> = []
  for (const observationId of run.observationIds) {
    const observation = observations.get(observationId)
    if (
      !observation ||
      observation.relation !== run.relation ||
      observation.historyId !== run.historyId ||
      observation.versionId !== run.versionId
    )
      return []
    const source = observation.sources.find(
      (item) => item.coordinateSystem === crs && finiteCoordinate(item.longitude, item.latitude)
    )
    if (!source) return []
    points.push([Number(source.longitude), Number(source.latitude)])
  }
  return points.length >= 2 ? [{ id: run.runId, crs, coordinates: points }] : []
}

function finiteCoordinate(longitude: string | null, latitude: string | null) {
  if (!longitude || !latitude) return false
  const lon = Number(longitude)
  const lat = Number(latitude)
  return Number.isFinite(lon) && Number.isFinite(lat) && !(lon === 0 && lat === 0)
}

onBeforeUnmount(() => {
  disposed = true
  reviewGeneration += 1
  taskGeneration += 1
  vehicleGeneration += 1
  clearResponseOnly()
  tasks.value = []
  vehicles.value = []
})
</script>

<style scoped>
.execution-review {
  min-width: 0;
}

.mt-8px {
  margin-top: 8px;
}

.mt-12px {
  margin-top: 12px;
}

.mb-8px {
  margin-bottom: 8px;
}

.ml-8px {
  margin-left: 8px;
}

.w-260px {
  width: 260px;
}

.w-300px {
  width: 300px;
}

.w-340px {
  width: 340px;
}

.w-620px {
  width: 620px;
  max-width: 100%;
}

.field-note {
  margin-left: 10px;
  font-size: 12px;
  color: #64748b;
}

.task-pager {
  display: flex;
  margin-top: 8px;
  font-size: 12px;
  color: #64748b;
  gap: 10px;
  align-items: center;
}

.version-picker {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 18px;
  padding: 10px;
  border: 1px solid #e5e7eb;
  border-radius: 4px;
}

.section-title {
  margin: 20px 0 10px;
  font-size: 16px;
}

.interpretation-note {
  padding: 8px 12px;
  color: #7c2d12;
  background: #fff7ed;
  border: 1px solid #fed7aa;
  border-radius: 4px;
}

.server-timeline {
  padding: 16px 16px 4px;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 4px;
}

.dual-maps {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.local-pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 8px;
}

@media (width <= 1200px) {
  .dual-maps {
    grid-template-columns: 1fr;
  }
}
</style>
