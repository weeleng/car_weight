<template>
  <Dialog v-model="visible" :title="row ? '编辑固定线路' : '新建固定线路'" width="860px">
    <el-form ref="form" :model="data" label-width="105px" :rules="rules">
      <el-form-item label="项目" prop="projectId">
        <el-select v-model="data.projectId" filterable :disabled="!!row" @change="projectChanged">
          <el-option
            v-for="p in projects"
            :key="p.id"
            :value="String(p.id)"
            :label="String(p.projectName)"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="线路名称" prop="name"
        ><el-input v-model="data.name" maxlength="128"
      /></el-form-item>
      <el-form-item label="垃圾类别" prop="wasteType">
        <el-select v-model="data.wasteType">
          <el-option label="其他垃圾" value="OTHER" />
          <el-option label="厨余垃圾" value="KITCHEN" />
          <el-option label="可回收物" value="RECYCLABLE" />
          <el-option label="有害垃圾" value="HAZARDOUS" />
        </el-select>
      </el-form-item>
      <el-form-item label="备注"><el-input v-model="data.remark" maxlength="512" /></el-form-item>
      <el-form-item v-if="row" label="变更原因" prop="reason">
        <el-input v-model="data.reason" maxlength="512" />
      </el-form-item>
      <el-form-item label="收运对象">
        <el-table :data="data.points" border>
          <el-table-column label="责任主体" min-width="220">
            <template #default="{ row: point }">
              <el-select v-model="point.producerId" filterable @change="producerChanged(point)">
                <el-option
                  v-for="p in producers"
                  :key="p.id"
                  :value="String(p.id)"
                  :label="String(p.producerName)"
                />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="来源单元" min-width="220">
            <template #default="{ row: point }">
              <el-select
                v-model="point.servicePointId"
                clearable
                filterable
                placeholder="整个责任主体"
                @focus="loadPoints(point.producerId)"
              >
                <el-option
                  v-for="p in sourceOptions[point.producerId] ?? []"
                  :key="p.id"
                  :value="String(p.id)"
                  :label="String(p.pointName)"
                />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="顺序" width="110">
            <template #default="{ row: point }"
              ><el-input-number
                v-model="point.sequenceNo"
                :min="1"
                :max="100"
                controls-position="right"
            /></template>
          </el-table-column>
          <el-table-column label="操作" width="76">
            <template #default="{ $index }"
              ><el-button link @click="removePoint($index)">移除</el-button></template
            >
          </el-table-column>
        </el-table>
        <el-button class="mt-3" :disabled="data.points.length >= 100" @click="addPoint"
          >添加收运对象</el-button
        >
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="submit">保存线路版本</el-button>
    </template>
  </Dialog>
</template>

<script setup lang="ts">
import type { FormInstance } from 'element-plus'
import {
  CollectionTemplateApi,
  type RouteCommand,
  type RouteSummary
} from '@/api/sanitation/collection/templates'
import { ArchiveApi as ProjectApi, type ArchiveRow } from '@/api/sanitation/project'
import { ArchiveApi as ProducerApi } from '@/api/sanitation/producer'
import { ArchiveApi as PointApi } from '@/api/sanitation/service-point'

const visible = ref(false)
const saving = ref(false)
const row = ref<RouteSummary>()
const form = ref<FormInstance>()
const projects = ref<ArchiveRow[]>([])
const producers = ref<ArchiveRow[]>([])
const sourceOptions = reactive<Record<string, ArchiveRow[]>>({})
const requestId = ref('')
const requestKey = ref('')
const emit = defineEmits<{ saved: [] }>()
const data = reactive({
  projectId: '',
  name: '',
  wasteType: 'OTHER',
  remark: '',
  reason: '',
  points: [] as RouteCommand['points']
})
const rules = {
  projectId: [{ required: true, message: '请选择项目', trigger: 'change' }],
  name: [{ required: true, message: '请输入线路名称', trigger: 'blur' }],
  wasteType: [{ required: true, message: '请选择垃圾类别', trigger: 'change' }],
  reason: [{ required: true, message: '请输入变更原因', trigger: 'blur' }]
}

async function loadProjects() {
  projects.value = (await ProjectApi.page({ pageNo: 1, pageSize: 100, status: 0 })).list
}
async function loadProducers() {
  if (!data.projectId) {
    producers.value = []
    return
  }
  producers.value = (
    await ProducerApi.page({ pageNo: 1, pageSize: 100, projectId: data.projectId, status: 0 })
  ).list
}
async function loadPoints(producerId: string) {
  if (!producerId || !data.projectId) return
  sourceOptions[producerId] = (
    await PointApi.page({
      pageNo: 1,
      pageSize: 100,
      projectId: data.projectId,
      producerId,
      status: 0
    })
  ).list
}
function projectChanged() {
  data.points = []
  sourceOptions && Object.keys(sourceOptions).forEach((key) => delete sourceOptions[key])
  requestId.value = ''
  void loadProducers()
}
function producerChanged(point: RouteCommand['points'][number]) {
  point.servicePointId = undefined
  requestId.value = ''
  void loadPoints(point.producerId)
}
function addPoint() {
  data.points.push({
    producerId: '',
    servicePointId: undefined,
    sequenceNo: data.points.length + 1
  })
  requestId.value = ''
}
function removePoint(index: number) {
  data.points.splice(index, 1)
  data.points.forEach((point, i) => (point.sequenceNo = i + 1))
  requestId.value = ''
}
function buildPayload(): RouteCommand {
  return {
    projectId: data.projectId,
    requestId: requestId.value,
    ...(row.value ? { id: row.value.id, expectedVersion: row.value.currentVersion } : {}),
    name: data.name.trim(),
    wasteType: data.wasteType,
    remark: data.remark.trim() || undefined,
    reason: data.reason.trim() || undefined,
    points: data.points.map((point, index) => ({
      producerId: point.producerId,
      ...(point.servicePointId ? { servicePointId: point.servicePointId } : {}),
      sequenceNo: index + 1
    }))
  }
}
function requestIdentity(payload: RouteCommand) {
  const { requestId: ignored, ...content } = payload
  return JSON.stringify(content)
}
async function open(target?: RouteSummary) {
  row.value = target
  requestId.value = ''
  requestKey.value = ''
  Object.assign(data, {
    projectId: target?.projectId ?? '',
    name: target?.name ?? '',
    wasteType: target?.wasteType ?? 'OTHER',
    remark: target?.remark ?? '',
    reason: '',
    points: []
  })
  Object.keys(sourceOptions).forEach((key) => delete sourceOptions[key])
  await loadProjects()
  if (target) {
    const detail = await CollectionTemplateApi.routeGet({
      projectId: target.projectId,
      id: target.id
    })
    data.name = detail.name
    data.wasteType = detail.wasteType
    data.remark = detail.remark ?? ''
    data.points = detail.points.map((point) => ({
      producerId: point.producerId,
      servicePointId: point.servicePointId ?? undefined,
      sequenceNo: point.sequenceNo
    }))
  }
  await loadProducers()
  for (const point of data.points) await loadPoints(point.producerId)
  visible.value = true
}
async function submit() {
  await form.value?.validate()
  if (
    !data.projectId ||
    data.points.length === 0 ||
    data.points.some((point) => !point.producerId || !point.sequenceNo)
  ) {
    useMessage().warning('请选择项目并完整填写至少一个收运对象')
    return
  }
  const key = requestIdentity({ ...buildPayload(), requestId: '' })
  if (requestKey.value !== key || !requestId.value) {
    requestKey.value = key
    requestId.value = crypto.randomUUID()
  }
  saving.value = true
  try {
    const payload = buildPayload()
    if (row.value) await CollectionTemplateApi.routeUpdate(payload)
    else await CollectionTemplateApi.routeCreate(payload)
    visible.value = false
    requestId.value = ''
    requestKey.value = ''
    emit('saved')
  } finally {
    saving.value = false
  }
}
defineExpose({ open })
</script>
