<template>
  <Dialog v-model="visible" :title="titles[command]" width="640px">
    <el-form label-width="130px" @submit.prevent="save">
      <el-form-item label="项目">
        <RemoteEntitySelect
          v-model="fields.projectId"
          v-model:selected-label="projectLabel"
          :remote-method="ProjectApi.search"
          :label-formatter="projectLabelText"
          :disabled="command === 'revoke'"
          :scope-key="projectScopeKey"
          placeholder="输入项目编号或名称搜索"
          @selected="handleProjectSelected"
          @cleared="handleProjectSelected"
        />
      </el-form-item>
      <el-form-item label="用户">
        <RemoteEntitySelect
          v-model="fields.userId"
          v-model:selected-label="userLabel"
          :remote-method="searchUsers"
          :label-formatter="userLabelText"
          :disabled="command === 'revoke' || !fields.projectId"
          :scope-key="userScopeKey"
          :placeholder="userPlaceholder"
        />
      </el-form-item>
      <el-form-item v-if="command !== 'revoke'" label="成员角色"
        ><el-select v-model="fields.accessRole" class="w-full">
          <el-option label="成员" :value="0" />
          <el-option label="管理员" :value="1" /> </el-select
      ></el-form-item>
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
} from '@/api/sanitation/project-user'
import { ArchiveApi as ProjectApi, type ProjectSearchOption } from '@/api/sanitation/project'
import type { ProjectUserSearchOption } from '@/api/sanitation/project-user'
import RemoteEntitySelect from '@/components/RemoteEntitySelect/index.vue'

const emit = defineEmits<{ saved: [] }>()
const message = useMessage()
const titles: Record<Command, string> = { grant: '授权项目成员', revoke: '撤权项目成员' }
const fields = ref<ArchiveFields>({})
const projectLabel = ref('')
const userLabel = ref('')
const visible = ref(false)
const busy = ref(false)
const command = ref<Command>('grant')
const formContext = ref(0)

const projectScopeKey = computed(() => `project:${formContext.value}`)
const userScopeKey = computed(() => `user:${formContext.value}:${fields.value.projectId || 'none'}`)
const userPlaceholder = computed(() =>
  fields.value.projectId ? '输入用户姓名或账号搜索' : '请先选择项目'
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
  fields.value = { ...{ accessRole: 0 }, ...sourceFields, expectedVersion: source?.version ?? '0' }
  if (next === ('create' as Command)) delete fields.value.id
  projectLabel.value = String(source?.projectName ?? '')
  userLabel.value = String(source?.nickname || source?.username || '')
  visible.value = true
}

function projectLabelText(option: ProjectSearchOption) {
  return option.projectName || option.projectCode || '—'
}

function userLabelText(option: ProjectUserSearchOption) {
  return option.nickname || option.username || '—'
}

function searchUsers(keyword: string) {
  if (!fields.value.projectId) return Promise.resolve([])
  return ArchiveApi.userSearch(String(fields.value.projectId), keyword)
}

function handleProjectSelected() {
  fields.value.userId = ''
  userLabel.value = ''
}

async function save() {
  const payload: ArchiveFields = { ...fields.value }
  const numericFields = ['projectId', 'userId', 'expectedVersion']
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
