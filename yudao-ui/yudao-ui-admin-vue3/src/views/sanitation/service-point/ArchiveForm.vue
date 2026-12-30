<template>
  <Dialog v-model="visible" :title="titles[command]" width="640px">
    <el-form label-width="130px" @submit.prevent="save">
      <el-form-item label="项目">
        <RemoteEntitySelect
          v-model="fields.projectId"
          v-model:selected-label="projectLabel"
          :remote-method="ProjectApi.search"
          :label-formatter="projectLabelText"
          :scope-key="projectScopeKey"
          placeholder="输入项目编号或名称搜索"
          @selected="handleProjectSelected"
          @cleared="handleProjectSelected"
        />
      </el-form-item>
      <el-form-item label="责任主体">
        <RemoteEntitySelect
          v-model="fields.producerId"
          v-model:selected-label="producerLabel"
          :remote-method="searchProducers"
          :label-formatter="producerLabelText"
          :scope-key="producerScopeKey"
          placeholder="输入责任主体编码或名称搜索"
          @selected="handleProducerSelected"
        />
      </el-form-item>
      <el-form-item label="单元编码"><el-input v-model="fields.pointCode" /></el-form-item>
      <el-form-item label="单元名称"><el-input v-model="fields.pointName" /></el-form-item>
      <el-form-item label="单元分类"
        ><el-select v-model="fields.pointType" class="w-full">
          <el-option label="租住户／产生单位" value="TENANT_UNIT" />
          <el-option label="收集点" value="COLLECTION_POINT" />
          <el-option label="其他" value="OTHER" /> </el-select
      ></el-form-item>
      <el-form-item label="地址"><el-input v-model="fields.address" /></el-form-item>
      <el-form-item v-if="['create', 'update'].includes(command)" label="状态"
        ><el-select v-model="fields.status" class="w-full">
          <el-option label="启用" :value="0" />
          <el-option label="停用" :value="1" /> </el-select
      ></el-form-item>
      <el-form-item v-if="!['unbind', 'revoke', 'uninstall'].includes(command)" label="备注"
        ><el-input v-model="fields.remark"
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
} from '@/api/sanitation/service-point'
import { ArchiveApi as ProjectApi, type ProjectSearchOption } from '@/api/sanitation/project'
import { ArchiveApi as ProducerApi, type ProducerSearchOption } from '@/api/sanitation/producer'
import RemoteEntitySelect from '@/components/RemoteEntitySelect/index.vue'

const emit = defineEmits<{ saved: [] }>()
const message = useMessage()
const titles: Record<Command, string> = { create: '新增来源单元', update: '修改来源单元' }
const fields = ref<ArchiveFields>({})
const projectLabel = ref('')
const producerLabel = ref('')
const visible = ref(false)
const busy = ref(false)
const command = ref<Command>('create')
const formContext = ref(0)

const projectScopeKey = computed(() => `project:${formContext.value}`)
const producerScopeKey = computed(
  () => `producer:${formContext.value}:${fields.value.projectId || 'none'}`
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
  fields.value = { ...{ status: 0 }, ...sourceFields, expectedVersion: source?.version ?? '0' }
  if (next === ('create' as Command)) delete fields.value.id
  projectLabel.value = String(source?.projectName ?? '')
  producerLabel.value = String(source?.producerName ?? '')
  visible.value = true
}

function projectLabelText(option: ProjectSearchOption) {
  return option.projectName || option.projectCode || '—'
}

function producerLabelText(option: ProducerSearchOption) {
  return option.producerName || option.producerCode || '—'
}

function searchProducers(keyword: string) {
  return ProducerApi.search(
    keyword,
    fields.value.projectId ? String(fields.value.projectId) : undefined
  )
}

function handleProjectSelected() {
  fields.value.producerId = ''
  producerLabel.value = ''
}

function handleProducerSelected(option: ProducerSearchOption) {
  if (!fields.value.projectId && option.projectId) {
    fields.value.projectId = String(option.projectId)
    projectLabel.value = option.projectName || ''
  }
}

async function save() {
  const payload: ArchiveFields = { ...fields.value }
  const numericFields = ['projectId', 'producerId']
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
