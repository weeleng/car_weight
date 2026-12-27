<template>
  <el-dialog
    v-model="visible"
    :title="dialogTitle"
    width="760px"
    destroy-on-close
    @closed="picked = null"
  >
    <template v-if="target">
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="登记的是人工确认的实际直接收运位置或独立服务点位置，不自动取主档通讯地址、RFID、称重坐标或车辆轨迹，也不会修改主档。"
      />
      <el-descriptions border :column="2" class="mt-12px">
        <el-descriptions-item label="对象"
          >{{ objectTypeLabels[target.type] }} {{ target.producerId
          }}<span v-if="target.servicePointId">
            / {{ target.servicePointId }}</span
          ></el-descriptions-item
        >
        <el-descriptions-item label="当前主档"
          >{{ target.name }} · {{ target.address || '未填写地址' }}</el-descriptions-item
        >
        <el-descriptions-item label="当前版本"
          >{{ target.version }}（{{ stateLabels[target.state] }}）</el-descriptions-item
        >
        <el-descriptions-item label="有效状态">{{
          target.effective ? '当前有效' : '当前未生效/已停用'
        }}</el-descriptions-item>
      </el-descriptions>
      <el-alert
        v-if="snapshotMismatch(target)"
        class="mt-10px"
        type="warning"
        :closable="false"
        show-icon
        title="主档名称或地址与最近位置快照不同；位置不会自动同步，请人工核对后再决定是否追加新版本。"
      />
      <el-form label-width="112px" class="mt-12px" @submit.prevent="submit">
        <el-form-item v-if="target.type === 'PRODUCER'" label="直接位置确认">
          <el-checkbox v-model="form.confirmDirect"
            >确认该主体存在实际直接收运位置（不表示通讯地址）</el-checkbox
          >
        </el-form-item>
        <el-form-item v-else label="直接位置确认">
          <span class="muted">服务点为独立位置，不适用直接主体确认。</span>
        </el-form-item>
        <el-form-item label="坐标系" required>
          <el-select
            v-model="form.coordinateSystem"
            class="w-260px"
            :disabled="form.sourceKind === 'MAP_PICK'"
          >
            <el-option
              v-for="(label, value) in crsLabels"
              :key="value"
              :label="label"
              :value="value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="来源类型" required>
          <el-select v-model="form.sourceKind" class="w-300px" @change="onSourceKindChange">
            <el-option label="已知坐标人工录入" value="MANUAL_COORD" />
            <el-option
              label="合成 CGCS2000 底图人工选点"
              value="MAP_PICK"
              :disabled="!mapPickReady || !picked"
            />
          </el-select>
          <div class="field-note"
            >MAP_PICK 仅在已成功加载 EPSG:4490 合成 WMTS
            并完成点击预览后可用；示意画布不会产生选点。</div
          >
        </el-form-item>
        <el-form-item label="经度（x）" required>
          <el-input
            v-model.trim="form.longitude"
            :disabled="form.sourceKind === 'MAP_PICK'"
            maxlength="24"
            placeholder="如 121.1234567"
          />
        </el-form-item>
        <el-form-item label="纬度（y）" required>
          <el-input
            v-model.trim="form.latitude"
            :disabled="form.sourceKind === 'MAP_PICK'"
            maxlength="24"
            placeholder="如 31.1234567"
          />
        </el-form-item>
        <el-form-item label="来源提供方" required>
          <el-select
            v-model="form.sourceProvider"
            class="w-300px"
            :disabled="form.sourceKind === 'MAP_PICK'"
          >
            <el-option
              v-for="(label, value) in sourceProviderLabels"
              :key="value"
              :label="label"
              :value="value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="来源依据" required>
          <el-input
            v-model="form.sourceReference"
            maxlength="256"
            show-word-limit
            placeholder="现场调查记录、人工核对依据；不要填写联系电话、凭据或完整 URL"
          />
        </el-form-item>
        <el-form-item label="来源精度（米）">
          <el-input
            v-model.trim="form.accuracyM"
            :disabled="form.sourceKind === 'MAP_PICK'"
            maxlength="16"
            placeholder="未知时留空；最多两位小数"
          />
        </el-form-item>
        <el-form-item label="登记/变更原因" required>
          <el-input
            v-model="form.reason"
            maxlength="256"
            show-word-limit
            type="textarea"
            :rows="2"
            placeholder="说明本次位置登记或变更原因"
          />
        </el-form-item>
      </el-form>
      <el-descriptions
        v-if="previewPosition"
        title="提交前预览（未保存）"
        border
        :column="3"
        class="mt-12px"
      >
        <el-descriptions-item label="坐标系">{{
          crsLabels[previewPosition.coordinateSystem]
        }}</el-descriptions-item>
        <el-descriptions-item label="经度">{{ previewPosition.longitude }}</el-descriptions-item>
        <el-descriptions-item label="纬度">{{ previewPosition.latitude }}</el-descriptions-item>
        <el-descriptions-item label="来源">{{
          sourceKindLabels[previewPosition.sourceKind]
        }}</el-descriptions-item>
        <el-descriptions-item label="提供方">{{
          sourceProviderLabels[previewPosition.sourceProvider]
        }}</el-descriptions-item>
        <el-descriptions-item label="精度">{{
          previewPosition.accuracyM ?? '未知/不适用'
        }}</el-descriptions-item>
      </el-descriptions>
    </template>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" :disabled="!canSubmit" @click="submit"
        >确认并提交</el-button
      >
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import {
  SpatialApi,
  type SpatialCoordinateSystem,
  type SpatialLocation,
  type SpatialSourceKind,
  type SpatialSourceProvider
} from '@/api/sanitation/spatial'
import { useMessage } from '@/hooks/web/useMessage'
import {
  crsLabels,
  newSpatialRequestId,
  objectTypeLabels,
  snapshotMismatch,
  sourceKindLabels,
  sourceProviderLabels,
  stateLabels,
  validAccuracyText,
  validCoordinateText
} from './spatialModel'

interface MapPick {
  longitude: string
  latitude: string
  coordinateSystem: 'CGCS2000'
}

const visible = defineModel<boolean>({ required: true })
const props = defineProps<{
  target: SpatialLocation | null
  mapPickReady: boolean
  picked?: MapPick | null
}>()
const emit = defineEmits<{ saved: [result: Awaited<ReturnType<typeof SpatialApi.save>>] }>()
const message = useMessage()
const saving = ref(false)
const requestId = ref('')
const picked = ref<MapPick | null>(null)
const form = reactive({
  confirmDirect: false,
  longitude: '',
  latitude: '',
  coordinateSystem: 'WGS84' as SpatialCoordinateSystem,
  sourceKind: 'MANUAL_COORD' as SpatialSourceKind,
  sourceProvider: 'FIELD_SURVEY' as SpatialSourceProvider,
  sourceReference: '',
  accuracyM: '',
  reason: ''
})

const dialogTitle = computed(() => (props.target?.version ? '追加空间位置版本' : '登记空间位置'))
const previewPosition = computed(() => {
  if (
    !validCoordinateText(form.longitude, 7, -180, 180) ||
    !validCoordinateText(form.latitude, 7, -90, 90)
  )
    return null
  return {
    longitude: form.longitude,
    latitude: form.latitude,
    coordinateSystem: form.coordinateSystem,
    sourceKind: form.sourceKind,
    sourceProvider: form.sourceProvider,
    sourceReference: form.sourceReference.trim(),
    accuracyM: form.accuracyM.trim() || null
  }
})
const canSubmit = computed(() => {
  if (!props.target || !previewPosition.value) return false
  if (props.target.type === 'PRODUCER' && !form.confirmDirect) return false
  if (props.target.type === 'SERVICE_POINT' && form.confirmDirect) return false
  if (form.sourceKind === 'MAP_PICK' && (!props.mapPickReady || !picked.value)) return false
  const ref = form.sourceReference.trim()
  return Boolean(
    form.reason.trim() &&
    ref &&
    !ref.includes('://') &&
    (form.sourceKind === 'MAP_PICK' || !form.accuracyM || validAccuracyText(form.accuracyM))
  )
})

function reset() {
  const target = props.target
  requestId.value = newSpatialRequestId()
  picked.value = props.picked ?? null
  const latest = target?.latest?.position
  form.confirmDirect = target?.type === 'PRODUCER' ? true : false
  form.longitude = latest?.longitude ?? ''
  form.latitude = latest?.latitude ?? ''
  form.coordinateSystem = latest?.coordinateSystem ?? 'WGS84'
  form.sourceKind = latest?.sourceKind ?? 'MANUAL_COORD'
  form.sourceProvider = latest?.sourceProvider ?? 'FIELD_SURVEY'
  form.sourceReference = latest?.sourceReference ?? ''
  form.accuracyM = latest?.accuracyM ?? ''
  form.reason = ''
  if (props.picked) applyPicked(props.picked)
}

function applyPicked(value: MapPick) {
  picked.value = value
  form.sourceKind = 'MAP_PICK'
  form.coordinateSystem = 'CGCS2000'
  form.sourceProvider = 'TIANDITU'
  form.longitude = value.longitude
  form.latitude = value.latitude
  form.accuracyM = ''
  if (!form.sourceReference.trim()) form.sourceReference = '合成 WMTS 人工选点 fixture'
}

function onSourceKindChange(value: SpatialSourceKind) {
  if (value === 'MAP_PICK' && picked.value) applyPicked(picked.value)
}

watch(
  () => [visible.value, props.target],
  ([open]) => {
    if (open) reset()
  },
  { immediate: true }
)
watch(
  () => props.picked,
  (value) => {
    if (visible.value && value) applyPicked(value)
  }
)

async function submit() {
  const target = props.target
  if (!target || !canSubmit.value) {
    message.warning('请完整填写并核对对象范围、坐标、来源和原因')
    return
  }
  const reference = form.sourceReference.trim()
  if (reference.includes('://') || /\p{Cc}/u.test(reference + form.reason)) {
    message.warning('来源依据不得填写 URL，字段不得包含控制字符')
    return
  }
  if (form.longitude === '0' && form.latitude === '0') {
    message.warning('双零坐标不是有效位置')
    return
  }
  if (
    form.sourceKind === 'MAP_PICK' &&
    (!picked.value || form.coordinateSystem !== 'CGCS2000' || form.sourceProvider !== 'TIANDITU')
  ) {
    message.warning('MAP_PICK 必须来自已加载的合成 CGCS2000 WMTS 点击预览')
    return
  }
  saving.value = true
  try {
    const result = await SpatialApi.save({
      projectId: target.projectId,
      type: target.type,
      producerId: target.producerId,
      servicePointId: target.servicePointId,
      expectedVersion: target.version,
      requestId: requestId.value,
      reason: form.reason.trim(),
      confirmDirect: target.type === 'PRODUCER' ? form.confirmDirect : false,
      position: {
        longitude: form.longitude,
        latitude: form.latitude,
        coordinateSystem: form.coordinateSystem,
        sourceKind: form.sourceKind,
        sourceProvider: form.sourceProvider,
        sourceReference: reference,
        accuracyM: form.sourceKind === 'MAP_PICK' ? null : form.accuracyM.trim() || null
      }
    })
    message.success(`位置版本 ${result.version} 已保存`)
    emit('saved', result)
    visible.value = false
  } catch {
    // The shared request interceptor presents the server/validation error; keep the dialog open for retry.
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.mt-10px {
  margin-top: 10px;
}
.mt-12px {
  margin-top: 12px;
}
.w-260px {
  width: 260px;
}
.w-300px {
  width: 300px;
}
.muted {
  color: #64748b;
}
.field-note {
  width: 100%;
  margin-top: 5px;
  color: #64748b;
  font-size: 12px;
  line-height: 1.5;
}
</style>
