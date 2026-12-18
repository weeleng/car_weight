<template>
  <Dialog v-model="visible" :title="titles[command]" width="640px">
    <el-form label-width="130px" @submit.prevent="save">
      <el-form-item label="项目 ID"
        ><el-input v-model="fields.projectId" inputmode="numeric"
      /></el-form-item>
      <el-form-item label="UID"><el-input v-model="fields.identificationValue" /></el-form-item>
      <el-form-item v-if="command !== 'unbind'" label="责任主体 ID"
        ><el-input v-model="fields.producerId" inputmode="numeric"
      /></el-form-item>
      <el-form-item v-if="command !== 'unbind'" label="来源单元 ID"
        ><el-input v-model="fields.servicePointId" inputmode="numeric"
      /></el-form-item>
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

const emit = defineEmits<{ saved: [] }>()
const message = useMessage()
const titles: Record<Command, string> = { bind: '绑定／换绑RFID 绑定', unbind: '解绑RFID 绑定' }
const fields = ref<ArchiveFields>({})
const visible = ref(false)
const busy = ref(false)
const command = ref<Command>('bind')
const capacity = computed<number | undefined>({
  get: () =>
    typeof fields.value.capacityLiter === 'number' ? fields.value.capacityLiter : undefined,
  set: (value) => {
    fields.value.capacityLiter = value
  }
})

function open(next: Command, source?: Partial<ArchiveRow>) {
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
  visible.value = true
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
