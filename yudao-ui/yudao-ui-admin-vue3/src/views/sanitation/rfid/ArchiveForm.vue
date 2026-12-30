<template>
  <Dialog v-model="visible" :title="titles[command]" width="640px">
    <el-form label-width="130px" @submit.prevent="save">
      <el-form-item label="项目">
        <RemoteEntitySelect
          v-model="fields.projectId"
          v-model:selected-label="projectLabel"
          :remote-method="ProjectApi.search"
          :label-formatter="projectLabelText"
          :disabled="command === 'unbind'"
          :scope-key="projectScopeKey"
          placeholder="输入项目编号或名称搜索"
          @selected="handleProjectSelected"
          @cleared="handleProjectSelected"
        />
      </el-form-item>
      <el-form-item label="UID"><el-input v-model="fields.identificationValue" /></el-form-item>
      <el-form-item v-if="command !== 'unbind'" label="责任主体">
        <RemoteEntitySelect
          v-model="fields.producerId"
          v-model:selected-label="producerLabel"
          :remote-method="searchProducers"
          :label-formatter="producerLabelText"
          :scope-key="producerScopeKey"
          placeholder="输入责任主体编码或名称搜索"
          @selected="handleProducerSelected"
          @cleared="clearProducerDownstream"
        />
      </el-form-item>
      <el-form-item v-if="command !== 'unbind'" label="来源单元">
        <RemoteEntitySelect
          v-model="fields.servicePointId"
          v-model:selected-label="servicePointLabel"
          :remote-method="searchServicePoints"
          :label-formatter="servicePointLabelText"
          :scope-key="servicePointScopeKey"
          placeholder="输入来源单元编码或名称搜索"
          @selected="handleServicePointSelected"
        />
      </el-form-item>
      <el-form-item v-if="command !== 'unbind'" label="容量 (L)"
        ><el-input-number v-model="capacity" :min="1" :max="2147483647"
      /></el-form-item>
      <el-form-item v-if="!['unbind', 'revoke', 'uninstall'].includes(command)" label="备注"
        ><el-input v-model="fields.remark"
      /></el-form-item>
      <el-form-item v-if="!['create', 'update'].includes(command)" label="预期版本"
        ><el-input v-model="fields.expectedVersion" inputmode="numeric"
      /></el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="busy" @click="save">保存</el-button>
    </template>
  </Dialog>
</template>

<script setup lang="ts">
import {
  ArchiveApi,
  type ArchiveFields,
  type ArchiveRow,
  type Command
} from '@/api/sanitation/rfid'
import { ArchiveApi as ProjectApi, type ProjectSearchOption } from '@/api/sanitation/project'
import { ArchiveApi as ProducerApi, type ProducerSearchOption } from '@/api/sanitation/producer'
import {
  ArchiveApi as ServicePointApi,
  type ServicePointSearchOption
} from '@/api/sanitation/service-point'
import RemoteEntitySelect from '@/components/RemoteEntitySelect/index.vue'

const emit = defineEmits<{ saved: [] }>()
const message = useMessage()
const titles: Record<Command, string> = { bind: '绑定／换绑RFID 绑定', unbind: '解绑RFID 绑定' }
const fields = ref<ArchiveFields>({})
const projectLabel = ref('')
const producerLabel = ref('')
const servicePointLabel = ref('')
const visible = ref(false)
const busy = ref(false)
const command = ref<Command>('bind')
const formContext = ref(0)
const capacity = computed<number | undefined>({
  get: () =>
    typeof fields.value.capacityLiter === 'number' ? fields.value.capacityLiter : undefined,
  set: (value) => {
    fields.value.capacityLiter = value
  }
})

const projectScopeKey = computed(() => `project:${formContext.value}`)
const producerScopeKey = computed(
  () => `producer:${formContext.value}:${fields.value.projectId || 'none'}`
)
const servicePointScopeKey = computed(
  () =>
    `service-point:${formContext.value}:${fields.value.projectId || 'none'}:${
      fields.value.producerId || 'none'
    }`
)

watch(
  visible,
  (open) => {
    if (!open) formContext.value++
  },
  { flush: 'sync' }
)

function open(next: Command, source?: Partial<ArchiveRow>) {
  formContext.value++
  command.value = next
  const sourceFields: ArchiveFields = {}
  for (const [name, value] of Object.entries(source || {})) {
    if (value !== null) sourceFields[name] = value
  }
  fields.value = {
    ...{
      capacityLiter: 120,
      identificationType: 'ISO15693_UID',
      identificationNamespace: 'GLOBAL'
    },
    ...sourceFields,
    expectedVersion: source?.version ?? '0'
  }
  if (next === ('create' as Command)) delete fields.value.id
  projectLabel.value = String(source?.projectName ?? '')
  producerLabel.value = String(source?.producerName ?? '')
  servicePointLabel.value = String(source?.servicePointName ?? '')
  visible.value = true
}

function projectLabelText(option: ProjectSearchOption) {
  return option.projectName || option.projectCode || '—'
}

function producerLabelText(option: ProducerSearchOption) {
  return option.producerName || option.producerCode || '—'
}

function servicePointLabelText(option: ServicePointSearchOption) {
  return option.pointName || option.pointCode || '—'
}

function searchProducers(keyword: string) {
  return ProducerApi.search(
    keyword,
    fields.value.projectId ? String(fields.value.projectId) : undefined
  )
}

function searchServicePoints(keyword: string) {
  return ServicePointApi.search(
    keyword,
    fields.value.projectId ? String(fields.value.projectId) : undefined,
    fields.value.producerId ? String(fields.value.producerId) : undefined
  )
}

function handleProjectSelected() {
  fields.value.producerId = ''
  fields.value.servicePointId = ''
  producerLabel.value = ''
  servicePointLabel.value = ''
}

function handleProducerSelected(option: ProducerSearchOption) {
  if (!fields.value.projectId && option.projectId) {
    fields.value.projectId = String(option.projectId)
    projectLabel.value = option.projectName || ''
  }
  fields.value.servicePointId = ''
  servicePointLabel.value = ''
}

function clearProducerDownstream() {
  fields.value.servicePointId = ''
  servicePointLabel.value = ''
}

function handleServicePointSelected(option: ServicePointSearchOption) {
  if (!fields.value.projectId && option.projectId) {
    fields.value.projectId = String(option.projectId)
    projectLabel.value = option.projectName || ''
  }
  if (!fields.value.producerId && option.producerId) {
    fields.value.producerId = String(option.producerId)
    producerLabel.value = option.producerName || ''
  }
}

async function save() {
  const payload: ArchiveFields = { ...fields.value }
  const numericFields = ['projectId', 'producerId', 'servicePointId', 'expectedVersion']
  for (const key of numericFields) {
    const value = payload[key]
    if (value === '' || value === undefined) {
      delete payload[key]
      continue
    }
    const text = String(value)
    if (
      !/^[0-9]{1,19}$/.test(text) ||
      BigInt(text) > 9223372036854775807n ||
      (key !== 'expectedVersion' && BigInt(text) === 0n)
    ) {
      message.warning('请输入有效的整数编号和版本')
      return
    }
    payload[key] = text
  }
  busy.value = true
  try {
    await ArchiveApi.save(command.value, payload)
    message.success('已保存')
    visible.value = false
    emit('saved')
  } finally {
    busy.value = false
  }
}
defineExpose({ open })
</script>
