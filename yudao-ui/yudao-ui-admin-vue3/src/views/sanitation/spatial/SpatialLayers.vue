<template>
  <div class="spatial-layer-controls">
    <div class="control-row">
      <span class="control-label">展示坐标系</span>
      <el-radio-group v-model="mode">
        <el-radio-button value="WGS84">WGS84 无底图</el-radio-button>
        <el-radio-button value="CGCS2000">CGCS2000 独立层</el-radio-button>
      </el-radio-group>
      <el-button :disabled="!canRefresh" :loading="loading" @click="emit('refresh')"
        >刷新当前项目</el-button
      >
    </div>
    <div class="control-row operand">
      <span class="control-label">业务日期</span>
      <el-date-picker
        v-model="filters.from"
        type="date"
        value-format="YYYY-MM-DD"
        format="YYYY-MM-DD"
        :clearable="false"
        class="w-150px"
      />
      <span>至（不含）</span>
      <el-date-picker
        v-model="filters.to"
        type="date"
        value-format="YYYY-MM-DD"
        format="YYYY-MM-DD"
        :clearable="false"
        class="w-150px"
      />
      <span class="control-label ml-16px">分析月份</span>
      <el-date-picker
        v-model="filters.month"
        type="month"
        value-format="YYYY-MM"
        format="YYYY-MM"
        :clearable="false"
        class="w-130px"
      />
    </div>
    <div class="control-row">
      <span class="control-label">空间栏位</span>
      <el-checkbox-group v-model="layers" class="layer-group">
        <el-checkbox
          v-for="item in options"
          :key="item.key"
          :value="item.key"
          :disabled="!item.allowed"
        >
          <span>{{ item.label }}</span>
          <el-tag v-if="!item.allowed" size="small" type="info" class="ml-4px">缺少权限</el-tag>
        </el-checkbox>
      </el-checkbox-group>
    </div>
    <div class="control-row">
      <span class="control-label">地图操作</span>
      <el-switch
        v-model="mapPickMode"
        :disabled="!mapPickReady || mode !== 'CGCS2000' || !pickTargetReady"
        active-text="准备 MAP_PICK"
        inactive-text="常规浏览"
      />
      <span class="hint">{{ mapPickHint }}</span>
    </div>
    <div class="layer-notes">
      <span
        >路线连线仅为人工顺序示意；车辆历史轨迹保持 G20
        原语义；设施坐标体系未确认，不上图；异常没有可信来源坐标时只显示项目列表。</span
      >
      <span>所有图层均按当前项目与当前账号实际权限按需读取，不自动遍历后续页。</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, watch } from 'vue'
import { checkPermi } from '@/utils/permission'
import type { SpatialFilterState, SpatialLayerKey } from './spatialModel'

const hasAll = (permissions: string[]) =>
  permissions.every((permission) => checkPermi([permission]))

interface LayerOption {
  key: SpatialLayerKey
  label: string
  permissions: string[]
}

const layers = defineModel<SpatialLayerKey[]>({ required: true })
const mode = defineModel<'WGS84' | 'CGCS2000'>('mode', { required: true })
const mapPickMode = defineModel<boolean>('mapPickMode', { required: true })
const filters = defineModel<SpatialFilterState>('filters', { required: true })
const props = withDefaults(
  defineProps<{
    mapPickReady: boolean
    pickTargetReady?: boolean
    loading?: boolean
    projectId?: string
    mapPickReason?: string
  }>(),
  { loading: false, projectId: '', mapPickReason: '', pickTargetReady: false }
)
const emit = defineEmits<{ refresh: [] }>()

const optionDefinitions: LayerOption[] = [
  {
    key: 'locations',
    label: '空间档案',
    permissions: ['sanitation:spatial:query', 'sanitation:producer:query']
  },
  {
    key: 'vehicles',
    label: '厨余车辆',
    permissions: ['sanitation:spatial:query', 'sanitation:track:query']
  },
  {
    key: 'routes',
    label: '厨余固定线路',
    permissions: ['sanitation:spatial:query', 'sanitation:collection:route-query']
  },
  {
    key: 'tasks',
    label: '收运任务',
    permissions: ['sanitation:spatial:query', 'sanitation:collection:query']
  },
  {
    key: 'statistics',
    label: '厨余计量统计',
    permissions: [
      'sanitation:spatial:query',
      'sanitation:weighing:query',
      'sanitation:weighing-review:query',
      'sanitation:statistics:query'
    ]
  },
  {
    key: 'analysis',
    label: '项目月度分析',
    permissions: ['sanitation:spatial:query', 'sanitation:analysis:query']
  },
  {
    key: 'facilities',
    label: '末端设施',
    permissions: ['sanitation:spatial:query', 'sanitation:facility:query']
  },
  {
    key: 'exceptions',
    label: '异常事件',
    permissions: ['sanitation:spatial:query', 'sanitation:exception:query']
  }
]

const options = computed(() =>
  optionDefinitions.map((item) => ({
    ...item,
    allowed: hasAll(item.permissions)
  }))
)
const allowedKeys = computed(() =>
  options.value.filter((item) => item.allowed).map((item) => item.key)
)
const canRefresh = computed(() => Boolean(props.projectId) && !props.loading)
const mapPickHint = computed(() => {
  if (props.mapPickReason) return props.mapPickReason
  if (!props.pickTargetReady) return '请先在空间档案表选中一个可管理对象，再从行内开启 MAP_PICK。'
  if (!props.mapPickReady)
    return '当前没有已校验的合成 CGCS2000 WMTS，MAP_PICK 不可用；可人工录入已知坐标。'
  return '开启后仅在合成 CGCS2000 底图点击坐标，打开预览表单；示意图不会触发选点。'
})

watch(
  allowedKeys,
  (keys) => {
    const allowed = new Set(keys)
    const retained = layers.value.filter((item) => allowed.has(item))
    if (retained.length !== layers.value.length) layers.value = retained
  },
  { immediate: true }
)

watch([mode, () => props.mapPickReady], () => {
  if (mode.value !== 'CGCS2000' || !props.mapPickReady) mapPickMode.value = false
})
</script>

<style scoped>
.spatial-layer-controls {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.control-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}
.control-label {
  color: #334155;
  font-weight: 600;
}
.layer-group {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 16px;
}
.hint {
  color: #64748b;
  font-size: 12px;
}
.layer-notes {
  display: flex;
  flex-direction: column;
  gap: 3px;
  color: #64748b;
  font-size: 12px;
  line-height: 1.5;
}
.w-150px {
  width: 150px;
}
.w-130px {
  width: 130px;
}
.ml-16px {
  margin-left: 16px;
}
.ml-4px {
  margin-left: 4px;
}
</style>
