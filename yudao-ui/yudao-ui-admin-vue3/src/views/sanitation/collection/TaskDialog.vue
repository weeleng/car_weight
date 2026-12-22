<template>
  <Dialog v-model="visible" :title="row ? '调整车辆任务' : '新建车辆任务'" width="780px">
    <el-form ref="form" :model="data" label-width="110px" :rules="rules">
      <el-form-item label="项目" prop="projectId">
        <el-select
          v-model="data.projectId"
          filterable
          :disabled="!!row || !!plan"
          @change="loadVehicles"
        >
          <el-option
            v-for="p in projects"
            :key="p.id"
            :value="String(p.id)"
            :label="String(p.projectName)"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="任务名称" prop="name"
        ><el-input v-model="data.name" maxlength="128"
      /></el-form-item>
      <el-form-item label="车辆" prop="vehicleId">
        <el-select v-model="data.vehicleId" filterable>
          <el-option
            v-for="v in vehicles"
            :key="v.id"
            :value="String(v.vehicleId ?? v.id)"
            :label="String(v.plateNumber ?? v.vehicleCode)"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="任务类型">
        <el-select v-model="data.type" :disabled="!!row">
          <el-option
            v-for="(label, i) in kindLabels"
            :key="i"
            :value="i"
            :label="label"
            :disabled="!data.planId && i === 0"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="作业日期" prop="workDate">
        <el-date-picker
          v-model="data.workDate"
          type="date"
          value-format="YYYY-MM-DD"
          :disabled="!!row || !!plan"
        />
      </el-form-item>
      <el-form-item label="上海时间窗口" prop="plannedStart">
        <el-date-picker
          v-model="data.plannedStart"
          type="datetime"
          value-format="YYYY-MM-DDTHH:mm:ss"
        />
        <el-date-picker
          v-model="data.plannedEnd"
          type="datetime"
          value-format="YYYY-MM-DDTHH:mm:ss"
        />
      </el-form-item>
      <el-form-item label="备注"><el-input v-model="data.remark" maxlength="512" /></el-form-item>
      <el-form-item v-if="row" label="变更原因" prop="reason"
        ><el-input v-model="data.reason" maxlength="512"
      /></el-form-item>
      <el-form-item label="收运对象">
        <el-table :data="data.points">
          <el-table-column label="责任主体">
            <template #default="{ row: point }">
              <el-select v-model="point.producerId" filterable @change="producerChanged(point)">
                <el-option
                  v-for="item in producers"
                  :key="item.id"
                  :value="String(item.id)"
                  :label="String(item.producerName)"
                />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="来源单元">
            <template #default="{ row: point }">
              <el-select
                v-model="point.servicePointId"
                clearable
                filterable
                placeholder="整个责任主体"
                @focus="loadPoints(point.producerId)"
              >
                <el-option
                  v-for="item in sources[point.producerId] ?? []"
                  :key="item.id"
                  :value="String(item.id)"
                  :label="String(item.pointName)"
                />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="顺序" width="125">
            <template #default="{ row: point }"
              ><el-input-number
                v-model="point.sequenceNo"
                :min="1"
                controls-position="right"
                class="!w-24"
            /></template>
          </el-table-column>
          <el-table-column label="操作" width="74">
            <template #default="{ $index }"
              ><el-button link @click="data.points.splice($index, 1)">移除</el-button></template
            >
          </el-table-column>
        </el-table>
        <el-button :disabled="!data.projectId || data.points.length >= 100" @click="addPoint"
          >添加收运对象</el-button
        >
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
    </template>
  </Dialog>
</template>

<script setup lang="ts">
import type { FormInstance } from 'element-plus'
import { CollectionApi, type Plan, type Task, type TaskInput } from '@/api/sanitation/collection'
import { ArchiveApi as ProjectApi, type ArchiveRow } from '@/api/sanitation/project'
import { ArchiveApi as VehicleApi } from '@/api/sanitation/vehicle'
import { ArchiveApi as ProducerApi } from '@/api/sanitation/producer'
import { ArchiveApi as PointApi } from '@/api/sanitation/service-point'
import { businessDate, command, editableTime, kindLabels, kinds } from './labels'

const visible = ref(false)
const saving = ref(false)
const row = ref<Task>()
const plan = ref<Plan>()
const form = ref<FormInstance>()
const data = reactive({
  projectId: '',
  planId: undefined as string | undefined,
  vehicleId: '',
  name: '',
  workDate: '',
  type: 1,
  plannedStart: '',
  plannedEnd: '',
  remark: '',
  reason: '',
  points: [] as TaskInput['points']
})
const required = { required: true, message: '此项必填' }
const rules = {
  projectId: [required],
  vehicleId: [required],
  name: [required],
  workDate: [required],
  plannedStart: [required],
  reason: [required]
}
const projects = ref<ArchiveRow[]>([])
const vehicles = ref<ArchiveRow[]>([])
const producers = ref<ArchiveRow[]>([])
const sources = reactive<Record<string, ArchiveRow[]>>({})
const emit = defineEmits<{ saved: [] }>()
async function loadVehicles() {
  if (!data.projectId) return
  const params = { pageNo: 1, pageSize: 100, projectId: data.projectId, status: 0 }
  vehicles.value = (await VehicleApi.page(params)).list
  producers.value = (await ProducerApi.page(params)).list
}
async function loadPoints(producerId: string) {
  if (!producerId) return
  sources[producerId] = (
    await PointApi.page({
      pageNo: 1,
      pageSize: 100,
      projectId: data.projectId,
      producerId,
      status: 0
    })
  ).list
}
function producerChanged(point: TaskInput['points'][number]) {
  point.servicePointId = undefined
  void loadPoints(point.producerId)
}
function addPoint() {
  data.points.push({ producerId: '', sequenceNo: data.points.length + 1 })
}
async function open(task?: Task, parent?: Plan) {
  row.value = task
  plan.value = parent
  Object.assign(data, {
    projectId: task?.projectId ?? parent?.projectId ?? '',
    planId: task?.planId ?? parent?.id,
    vehicleId: task?.vehicleId ?? '',
    name: task?.name ?? '',
    workDate: task?.workDate ?? parent?.workDate ?? businessDate(),
    type: task?.type ?? (parent ? 0 : 1),
    plannedStart: editableTime(task?.plannedStart),
    plannedEnd: editableTime(task?.plannedEnd),
    remark: task?.remark ?? '',
    reason: '',
    points: []
  })
  visible.value = true
  projects.value = (await ProjectApi.page({ pageNo: 1, pageSize: 100, status: 0 })).list
  await loadVehicles()
  if (task) {
    const detail = await CollectionApi.task(task.id, { pageNo: 1, pageSize: 100 })
    data.points = detail.points.list.map(({ producerId, servicePointId, sequenceNo }) => ({
      producerId,
      servicePointId: servicePointId ?? undefined,
      sequenceNo
    }))
    for (const point of data.points) await loadPoints(point.producerId)
  }
}
async function submit() {
  await form.value?.validate()
  if (!data.plannedEnd || data.points.some((point) => !point.producerId)) {
    useMessage().warning('请填写结束时间及各对象的责任主体')
    return
  }
  saving.value = true
  try {
    await CollectionApi.saveTask({
      ...command({ projectId: data.projectId, id: row.value?.id, version: row.value?.version }),
      planId: data.planId,
      vehicleId: data.vehicleId,
      name: data.name,
      workDate: data.workDate,
      type: kinds[data.type],
      plannedStart: data.plannedStart + '+08:00',
      plannedEnd: data.plannedEnd + '+08:00',
      remark: data.remark,
      reason: data.reason,
      points: data.points
    })
    visible.value = false
    emit('saved')
  } finally {
    saving.value = false
  }
}
defineExpose({ open })
</script>
