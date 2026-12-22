<template>
  <Dialog v-model="visible" :title="value?.task.number ?? '任务详情'" width="1000px">
    <el-descriptions v-if="value" :column="3" border>
      <el-descriptions-item label="任务名称">{{ value.task.name }}</el-descriptions-item>
      <el-descriptions-item label="车辆快照">{{ value.task.plate }}</el-descriptions-item>
      <el-descriptions-item label="状态">{{ taskStates[value.task.status] }}</el-descriptions-item>
      <el-descriptions-item label="计划开始">{{
        displayTime(value.task.plannedStart)
      }}</el-descriptions-item>
      <el-descriptions-item label="实际开始">{{
        displayTime(value.task.actualStart)
      }}</el-descriptions-item>
      <el-descriptions-item label="实际结束">{{
        displayTime(value.task.actualEnd)
      }}</el-descriptions-item>
    </el-descriptions>
    <el-tabs v-model="tab" @tab-change="loadTab">
      <el-tab-pane label="收运对象" name="points">
        <el-table :data="value?.points.list ?? []">
          <el-table-column prop="sequenceNo" label="顺序" width="80" />
          <el-table-column prop="producerName" label="责任主体" />
          <el-table-column prop="pointName" label="来源单元" />
          <el-table-column label="执行结果"
            ><template #default="{ row }">{{ pointStates[row.result] }}</template></el-table-column
          >
          <el-table-column prop="reason" label="原因" />
          <el-table-column v-if="!ledger && value?.task.status === 1" label="操作">
            <template #default="{ row }">
              <el-button v-hasPermi="['sanitation:collection:execute']" link @click="editPoint(row)"
                >登记结果</el-button
              >
            </template>
          </el-table-column>
        </el-table>
        <Pagination
          v-model:page="pointPage.pageNo"
          v-model:limit="pointPage.pageSize"
          :total="value?.points.total ?? 0"
          @pagination="load"
        />
      </el-tab-pane>
      <el-tab-pane v-if="weighingAllowed" label="关联称重" name="links">
        <el-descriptions v-if="value?.totals" :column="4" border>
          <el-descriptions-item label="关联记录">{{ value.totals.records }}</el-descriptions-item>
          <el-descriptions-item label="有效计量">{{
            value.totals.effectiveRecords
          }}</el-descriptions-item>
          <el-descriptions-item label="未计量">{{
            value.totals.qualityCount
          }}</el-descriptions-item>
          <el-descriptions-item label="有效重量 (kg)">{{
            value.totals.effectiveKg ?? '—'
          }}</el-descriptions-item>
        </el-descriptions>
        <el-table :data="linked">
          <el-table-column prop="id" label="称重编号" />
          <el-table-column label="发生时间"
            ><template #default="{ row }">{{
              displayTime(row.occurredAt)
            }}</template></el-table-column
          >
          <el-table-column prop="review" label="审核状态" />
          <el-table-column label="有效重量 (kg)"
            ><template #default="{ row }">{{ row.effectiveKg ?? '—' }}</template></el-table-column
          >
          <el-table-column label="操作" width="180">
            <template #default="{ row }">
              <el-button link @click="openWeighing(row.id)">称重审核</el-button>
              <el-button
                v-if="!ledger"
                v-hasPermi="['sanitation:collection:adjust']"
                link
                @click="unlink(row)"
                >解绑</el-button
              >
            </template>
          </el-table-column>
        </el-table>
        <Pagination
          v-model:page="linkPage.pageNo"
          v-model:limit="linkPage.pageSize"
          :total="linkTotal"
          @pagination="loadTab"
        />
      </el-tab-pane>
      <el-tab-pane v-if="weighingAllowed && !ledger" label="待关联候选" name="candidates">
        <el-alert
          type="info"
          :closable="false"
          title="仅展示可信发生时间及历史归属均符合的候选。时间不可用的称重不会关联。"
        />
        <el-table :data="candidates">
          <el-table-column prop="id" label="称重编号" />
          <el-table-column label="发生时间"
            ><template #default="{ row }">{{
              displayTime(row.occurredAt)
            }}</template></el-table-column
          >
          <el-table-column label="匹配"
            ><template #default="{ row }">{{
              row.uniqueCandidate ? '唯一匹配' : '待人工确认'
            }}</template></el-table-column
          >
          <el-table-column label="操作">
            <template #default="{ row }">
              <el-button
                v-if="row.uniqueCandidate"
                v-hasPermi="['sanitation:collection:link']"
                link
                @click="link(row, false)"
                >关联</el-button
              >
              <el-button
                v-else
                v-hasPermi="['sanitation:collection:adjust']"
                link
                @click="link(row, true)"
                >确认关联</el-button
              >
            </template>
          </el-table-column>
        </el-table>
        <Pagination
          v-model:page="candidatePage.pageNo"
          v-model:limit="candidatePage.pageSize"
          :total="candidateTotal"
          @pagination="loadTab"
        />
        <el-form v-if="value" v-hasPermi="['sanitation:collection:adjust']" inline class="mt-4">
          <el-form-item label="称重编号"><el-input v-model="move.id" /></el-form-item>
          <el-form-item label="原任务编号"><el-input v-model="move.source" /></el-form-item>
          <el-form-item label="原版本"
            ><el-input-number v-model="move.version" :min="1"
          /></el-form-item>
          <el-button @click="reassign">重绑到本任务</el-button>
        </el-form>
      </el-tab-pane>
      <el-tab-pane label="操作日志" name="logs">
        <el-table :data="logs">
          <el-table-column prop="action" label="操作" />
          <el-table-column prop="actorId" label="操作人编号" />
          <el-table-column label="操作时间"
            ><template #default="{ row }">{{ displayTime(row.actedAt) }}</template></el-table-column
          >
          <el-table-column prop="reason" label="原因" />
          <el-table-column label="变更">
            <template #default="{ row }"
              ><el-button link @click="inspect(row)">查看</el-button></template
            >
          </el-table-column>
        </el-table>
        <Pagination
          v-model:page="logPage.pageNo"
          v-model:limit="logPage.pageSize"
          :total="logTotal"
          @pagination="loadTab"
        />
      </el-tab-pane>
    </el-tabs>
  </Dialog>
  <WeighingReviewDialog ref="reviewDialog" @updated="refresh" />
  <Dialog v-model="resultVisible" title="登记收运结果" width="450px">
    <el-form label-width="90px">
      <el-form-item label="执行结果">
        <el-select v-model="pointResult">
          <el-option
            v-for="(result, index) in pointValues"
            :key="result"
            :label="pointStates[index + 1]"
            :value="result"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="原因"><el-input v-model="reason" maxlength="512" /></el-form-item>
    </el-form>
    <template #footer><el-button type="primary" @click="savePoint">保存结果</el-button></template>
  </Dialog>
  <Dialog v-model="logVisible" title="操作前后记录">
    <el-descriptions v-if="selectedLog" :column="1" border>
      <el-descriptions-item label="操作前">
        <pre class="whitespace-pre-wrap break-all">{{ selectedLog.before ?? '—' }}</pre>
      </el-descriptions-item>
      <el-descriptions-item label="操作后">
        <pre class="whitespace-pre-wrap break-all">{{ selectedLog.after }}</pre>
      </el-descriptions-item>
    </el-descriptions>
  </Dialog>
</template>

<script setup lang="ts">
import { ElMessageBox } from 'element-plus'
import { checkPermi } from '@/utils/permission'
import {
  CollectionApi,
  type Detail,
  type Log,
  type Point,
  type Task,
  type Weighing
} from '@/api/sanitation/collection'
import { businessDate, command, displayTime, pointStates, pointValues, taskStates } from './labels'

import WeighingReviewDialog from '../weighing/WeighingReviewDialog.vue'

const reviewDialog = ref<InstanceType<typeof WeighingReviewDialog>>()
const emit = defineEmits<{ saved: [] }>()
const visible = ref(false)
const resultVisible = ref(false)
const logVisible = ref(false)
const ledger = ref(false)
const value = ref<Detail>()
const id = ref('')
const tab = ref('points')
const pointPage = reactive({ pageNo: 1, pageSize: 20 })
const linkPage = reactive({ pageNo: 1, pageSize: 20 })
const candidatePage = reactive({ pageNo: 1, pageSize: 20 })
const logPage = reactive({ pageNo: 1, pageSize: 20 })
const linked = ref<Weighing[]>([])
const candidates = ref<Weighing[]>([])
const logs = ref<Log[]>([])
const linkTotal = ref(0)
const candidateTotal = ref(0)
const logTotal = ref(0)
const pointId = ref('')
const pointResult = ref<(typeof pointValues)[number]>('COLLECTED')
const reason = ref('')
const selectedLog = ref<Log>()
const move = reactive({ id: '', source: '', version: 1 })
const weighingAllowed = computed(
  () =>
    checkPermi(['sanitation:weighing:query']) && checkPermi(['sanitation:weighing-review:query'])
)

async function open(task: Task, readOnly = false) {
  ledger.value = readOnly
  id.value = task.id
  tab.value = 'points'
  for (const page of [pointPage, linkPage, candidatePage, logPage]) page.pageNo = 1
  value.value = undefined
  visible.value = true
  await load()
}
async function load() {
  value.value = await CollectionApi.task(id.value, pointPage, ledger.value && weighingAllowed.value)
}
async function loadTab() {
  if (!value.value) return
  if (tab.value === 'links') {
    const page = await CollectionApi.links(id.value, linkPage)
    linked.value = page.list
    linkTotal.value = page.total
  } else if (tab.value === 'candidates') {
    const task = value.value.task
    const page = await CollectionApi.candidates(task.id, {
      ...candidatePage,
      projectId: task.projectId,
      workDateFrom: task.actualStart ? businessDate(new Date(task.actualStart)) : task.workDate,
      workDateTo: task.actualEnd ? businessDate(new Date(task.actualEnd)) : businessDate()
    })
    candidates.value = page.list
    candidateTotal.value = page.total
  } else if (tab.value === 'logs') {
    const page = await CollectionApi.logs(id.value, logPage)
    logs.value = page.list
    logTotal.value = page.total
  }
}
function editPoint(point: Point) {
  pointId.value = point.id
  pointResult.value = pointValues[Math.max(0, point.result - 1)]
  reason.value = point.reason ?? ''
  resultVisible.value = true
}
function inspect(log: Log) {
  selectedLog.value = log
  logVisible.value = true
}
async function savePoint() {
  if (!value.value) return
  if (pointResult.value !== 'COLLECTED' && !reason.value.trim()) {
    useMessage().warning('请输入结果原因')
    return
  }
  await CollectionApi.recordPoint({
    ...command(value.value.task),
    pointId: pointId.value,
    result: pointResult.value,
    reason: reason.value
  })
  resultVisible.value = false
  await refresh()
}
async function askReason() {
  const result = await ElMessageBox.prompt('请输入调整原因', '调整称重关联', {
    inputValidator: (input) => !!input?.trim() && input.length <= 512
  })
  return result.value
}
async function link(row: Weighing, confirm: boolean) {
  if (!value.value) return
  await CollectionApi.linkAction(
    'link',
    {
      ...command(value.value.task),
      weighingIds: [row.id],
      reason: confirm ? await askReason() : undefined
    },
    confirm
  )
  await refresh()
}
async function unlink(row: Weighing) {
  if (!value.value) return
  await CollectionApi.linkAction('unlink', {
    ...command(value.value.task),
    weighingIds: [row.id],
    reason: await askReason()
  })
  await refresh()
}
async function reassign() {
  if (!value.value || !/^[1-9]\d*$/.test(move.source) || !/^[1-9]\d*$/.test(move.id)) {
    useMessage().warning('请输入有效的称重和原任务编号')
    return
  }
  await CollectionApi.linkAction('reassign', {
    ...command(value.value.task),
    sourceTaskId: move.source,
    sourceVersion: move.version,
    weighingIds: [move.id],
    reason: await askReason()
  })
  await refresh()
}
async function refresh() {
  emit('saved')
  await load()
  await loadTab()
}
function openWeighing(weighingId: string) {
  void reviewDialog.value?.open(weighingId)
}
defineExpose({ open })
</script>
