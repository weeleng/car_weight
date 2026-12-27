<template>
  <el-dialog
    v-model="visible"
    :title="editing ? '追加区域版本' : '登记项目服务区域'"
    width="980px"
    destroy-on-close
  >
    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="区域边界只能登记人工声明的已知坐标；本页不提供地图选点、坐标转换或中心点构造，服务端将逐项校验几何与版本。"
    />
    <el-form label-width="118px" class="mt-12px" @submit.prevent="submit">
      <el-form-item label="区域编码" required>
        <el-input
          v-model="code"
          maxlength="64"
          :disabled="editing"
          placeholder="大写字母、数字、下划线或连字符"
        />
      </el-form-item>
      <el-form-item label="区域类型" required>
        <el-radio-group v-model="areaType" :disabled="editing">
          <el-radio-button value="SERVICE_AREA">服务区域</el-radio-button>
          <el-radio-button value="OPERATION_AREA">作业区域</el-radio-button>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="版本名称" required>
        <el-input v-model="name" maxlength="128" show-word-limit placeholder="本次版本名称" />
      </el-form-item>
      <el-form-item label="坐标系" required>
        <el-radio-group v-model="coordinateSystem">
          <el-radio-button v-for="item in crsOptions" :key="item" :value="item">
            {{ crsLabels[item] }}
          </el-radio-button>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="边界顶点" required>
        <div class="vertex-editor">
          <el-alert
            type="warning"
            :closable="false"
            show-icon
            title="输入开环顶点（不要重复首点）；经纬度顺序为经度、纬度，最多 7 位小数。"
          />
          <div v-for="(vertex, index) in vertices" :key="index" class="vertex-row">
            <span class="vertex-index">#{{ index + 1 }}</span>
            <el-input v-model="vertex.longitude" placeholder="经度，如 121.1234567" />
            <el-input v-model="vertex.latitude" placeholder="纬度，如 31.1234567" />
            <el-button
              link
              type="danger"
              :disabled="vertices.length <= 3"
              @click="removeVertex(index)"
              >删除</el-button
            >
          </div>
          <el-button :disabled="vertices.length >= 200" @click="addVertex">增加顶点</el-button>
        </div>
      </el-form-item>
      <el-form-item label="来源依据" required>
        <el-select v-model="sourceProvider" class="w-220px">
          <el-option
            v-for="item in sourceOptions"
            :key="item"
            :label="sourceProviderLabels[item]"
            :value="item"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="来源说明" required>
        <el-input
          v-model="sourceReference"
          maxlength="256"
          show-word-limit
          placeholder="项目资料或现场核对依据；不要填写凭据、电话或完整 URL"
        />
      </el-form-item>
      <el-form-item label="操作原因" required>
        <el-input
          v-model="reason"
          maxlength="256"
          show-word-limit
          placeholder="说明本次创建或修改原因"
        />
      </el-form-item>
      <el-alert v-if="formError" type="error" :closable="false" :title="formError" show-icon />
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="loading" @click="submit">提交区域版本</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  GeofenceApi,
  type GeofenceArea,
  type GeofenceAreaType,
  type GeofenceCrs,
  type GeofenceSourceProvider
} from '@/api/sanitation/geofence'
import {
  buildShape,
  crsLabels,
  emptyVertices,
  newRequestId,
  sourceProviderLabels,
  versionToVertices,
  type GeofenceVertexRow
} from './geofenceModel'

defineOptions({ name: 'SanitationGeofenceEditor' })

const props = defineProps<{ projectId: string }>()
const emit = defineEmits<{ saved: [result: { geofenceId: string; version: number }] }>()

const visible = ref(false)
const loading = ref(false)
const editing = ref(false)
const geofenceId = ref('')
const expectedVersion = ref(0)
const code = ref('')
const areaType = ref<GeofenceAreaType>('SERVICE_AREA')
const name = ref('')
const coordinateSystem = ref<GeofenceCrs>('WGS84')
const vertices = ref<GeofenceVertexRow[]>(emptyVertices())
const sourceProvider = ref<GeofenceSourceProvider>('FIELD_SURVEY')
const sourceReference = ref('')
const reason = ref('')
const formError = ref('')
const crsOptions: GeofenceCrs[] = ['WGS84', 'CGCS2000']
const sourceOptions: GeofenceSourceProvider[] = ['FIELD_SURVEY', 'PROJECT_DOCUMENT', 'OTHER']

function open(area?: GeofenceArea | null) {
  formError.value = ''
  editing.value = Boolean(area)
  if (area) {
    geofenceId.value = area.geofenceId
    expectedVersion.value = area.latestVersion.version
    code.value = area.code
    areaType.value = area.areaType
    name.value = area.latestVersion.areaName
    coordinateSystem.value = area.latestVersion.coordinateSystem
    vertices.value = versionToVertices(area.latestVersion)
    sourceProvider.value = area.latestVersion.sourceProvider
    sourceReference.value = area.latestVersion.sourceReference
    reason.value = ''
  } else {
    geofenceId.value = ''
    expectedVersion.value = 0
    code.value = ''
    areaType.value = 'SERVICE_AREA'
    name.value = ''
    coordinateSystem.value = 'WGS84'
    vertices.value = emptyVertices()
    sourceProvider.value = 'FIELD_SURVEY'
    sourceReference.value = ''
    reason.value = ''
  }
  visible.value = true
}

function addVertex() {
  if (vertices.value.length < 200) vertices.value.push({ longitude: '', latitude: '' })
}

function removeVertex(index: number) {
  if (vertices.value.length > 3) vertices.value.splice(index, 1)
}

async function submit() {
  formError.value = ''
  if (!props.projectId || !code.value || !name.value || vertices.value.length < 3) {
    formError.value = '请填写项目、区域编码、版本名称及至少 3 个顶点。'
    return
  }
  if (vertices.value.some((item) => !item.longitude.trim() || !item.latitude.trim())) {
    formError.value = '每个顶点都必须同时填写经度和纬度。'
    return
  }
  if (!sourceReference.value.trim() || !reason.value.trim()) {
    formError.value = '来源说明和操作原因不能为空。'
    return
  }
  loading.value = true
  try {
    const shape = buildShape(
      name.value,
      coordinateSystem.value,
      vertices.value,
      sourceProvider.value,
      sourceReference.value
    )
    const result = editing.value
      ? await GeofenceApi.revise({
          projectId: props.projectId,
          geofenceId: geofenceId.value,
          expectedVersion: expectedVersion.value,
          requestId: newRequestId(),
          reason: reason.value,
          shape
        })
      : await GeofenceApi.create({
          projectId: props.projectId,
          code: code.value,
          areaType: areaType.value,
          expectedVersion: 0,
          requestId: newRequestId(),
          reason: reason.value,
          shape
        })
    ElMessage.success(editing.value ? '已追加区域版本' : '已登记项目服务区域')
    visible.value = false
    emit('saved', { geofenceId: result.geofenceId, version: result.version })
  } catch (error) {
    const reply = error as { response?: { data?: { msg?: string } }; message?: string }
    formError.value =
      reply?.response?.data?.msg || reply?.message || '区域版本提交失败，请核对输入或权限。'
  } finally {
    loading.value = false
  }
}

defineExpose({ open })
</script>

<style scoped>
.vertex-editor {
  width: 100%;
}
.vertex-row {
  display: grid;
  grid-template-columns: 42px 1fr 1fr 54px;
  gap: 8px;
  margin-top: 8px;
}
.vertex-index {
  color: #64748b;
  line-height: 32px;
}
</style>
