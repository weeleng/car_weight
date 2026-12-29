<template>
  <Dialog v-model="visible" :title="titles[command]" width="640px">
    <el-form label-width="130px" @submit.prevent="save">
      <el-form-item label="项目">
        <RemoteEntitySelect
          v-model="fields.projectId"
          v-model:selected-label="projectLabel"
          :remote-method="ProjectApi.search"
          :label-formatter="projectLabelText"
          placeholder="输入项目编号或名称搜索"
        />
      </el-form-item>
      <el-form-item v-if="command === 'create'" label="设备编码"
        ><el-input v-model="fields.deviceCode"
      /></el-form-item>
      <el-form-item v-if="['create', 'update'].includes(command)" label="设备名称"
        ><el-input v-model="fields.deviceName"
      /></el-form-item>
      <el-form-item v-if="command === 'create'" label="签发方"
        ><el-input v-model="fields.issuer"
      /></el-form-item>
      <el-form-item v-if="command === 'create'" label="设备 UID"
        ><el-input v-model="fields.deviceUid"
      /></el-form-item>
      <el-form-item v-if="['create', 'update'].includes(command)" label="厂家"
        ><el-input v-model="fields.manufacturer"
      /></el-form-item>
      <el-form-item v-if="['create', 'update'].includes(command)" label="型号"
        ><el-input v-model="fields.model"
      /></el-form-item>
      <el-form-item v-if="command === 'install'" label="车辆 ID"
        ><el-input v-model="fields.vehicleId" inputmode="numeric"
      /></el-form-item>
      <el-form-item v-if="command === 'install'" label="被换设备 ID">
        <el-input v-model="fields.replaceDeviceId" inputmode="numeric" placeholder="首次安装留空" />
      </el-form-item>
      <el-form-item v-if="command === 'install'" label="被换设备版本">
        <el-input v-model="fields.replaceExpectedVersion" inputmode="numeric" />
      </el-form-item>
      <el-form-item v-if="command === 'install'" label="终端 ID"
        ><el-input v-model="fields.terminalId" inputmode="numeric"
      /></el-form-item>
      <el-form-item v-if="['create', 'update'].includes(command)" label="状态"
        ><el-select v-model="fields.status" class="w-full">
          <el-option label="启用" :value="0" />
          <el-option label="停用" :value="1" /> </el-select
      ></el-form-item>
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
} from '@/api/sanitation/device'
import { ArchiveApi as ProjectApi, type ProjectSearchOption } from '@/api/sanitation/project'
import RemoteEntitySelect from '@/components/RemoteEntitySelect/index.vue'

const emit = defineEmits<{ saved: [] }>()
const message = useMessage()
const titles: Record<Command, string> = {
  create: '新增设备档案',
  update: '修改设备档案',
  install: '安装／换装设备档案',
  uninstall: '卸载设备档案'
}
const fields = ref<ArchiveFields>({})
const projectLabel = ref('')
const visible = ref(false)
const busy = ref(false)
const command = ref<Command>('create')

function open(next: Command, source?: Partial<ArchiveRow>) {
  command.value = next
  const sourceFields: ArchiveFields = {}
  for (const [name, value] of Object.entries(source || {})) {
    if (value !== null) sourceFields[name] = value
  }
  fields.value = { ...{ status: 0 }, ...sourceFields, expectedVersion: source?.version ?? '0' }
  if (next === ('create' as Command)) delete fields.value.id
  projectLabel.value = String(source?.projectName ?? '')
  visible.value = true
}

function projectLabelText(option: ProjectSearchOption) {
  return option.projectName || option.projectCode || '—'
}

async function save() {
  const payload: ArchiveFields = { ...fields.value }
  const numericFields = [
    'projectId',
    'vehicleId',
    'terminalId',
    'expectedVersion',
    'replaceDeviceId',
    'replaceExpectedVersion'
  ]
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
      (!key.endsWith('Version') && BigInt(text) === 0n)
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
