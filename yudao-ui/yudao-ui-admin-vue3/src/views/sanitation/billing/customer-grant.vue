<template>
  <ContentWrap>
    <el-alert v-if="!canQuery" type="warning" :closable="false" title="当前账号没有客户账单授权查询权限。" />
    <template v-else>
      <el-form inline @submit.prevent="search">
        <el-form-item label="项目编号"><el-input v-model.trim="query.projectId" /></el-form-item>
        <el-form-item label="责任主体编号"><el-input v-model.trim="query.producerId" /></el-form-item>
        <el-form-item label="用户编号（可选）"><el-input v-model.trim="query.userId" clearable /></el-form-item>
        <el-button type="primary" native-type="submit">查询授权历史</el-button>
        <el-button v-if="canManage" type="success" :disabled="!historyQuery" @click="openGrant">新增授权</el-button>
      </el-form>
      <el-alert type="info" :closable="false" class="mb-3"
                title="用户编号须先在现有系统用户管理中确认；本页不创建用户、不分配角色，也不把授权写成项目成员。" />
      <el-table v-loading="loading" :data="rows">
        <el-table-column prop="id" label="授权记录" width="95" />
        <el-table-column prop="producerName" label="责任主体" min-width="160" />
        <el-table-column prop="userId" label="用户编号" width="100" />
        <el-table-column prop="version" label="代次" width="70" />
        <el-table-column prop="validFrom" label="生效时间（UTC）" width="190" />
        <el-table-column label="失效时间（UTC）" width="190"><template #default="{ row }">{{ row.validTo || '当前有效' }}</template></el-table-column>
        <el-table-column prop="grantActorUserId" label="授权人" width="90" />
        <el-table-column prop="grantReason" label="授权说明" min-width="160" />
        <el-table-column label="撤销信息" min-width="210">
          <template #default="{ row }">
            <template v-if="row.validTo">操作人 {{ row.revokeActorUserId }}：{{ row.revokeReason }}</template>
            <template v-else>—</template>
          </template>
        </el-table-column>
        <el-table-column v-if="canManage" label="操作" width="85">
          <template #default="{ row }">
            <el-button v-if="!row.validTo" link type="danger" @click="openRevoke(row)">撤销</el-button>
          </template>
        </el-table-column>
      </el-table>
      <Pagination v-model:page="query.pageNo" v-model:limit="query.pageSize" :total="total" @pagination="load" />
    </template>

    <Dialog v-model="commandVisible" :title="command.revoke ? '撤销责任主体账单授权' : '授予责任主体账单授权'" width="640px">
      <el-form label-width="115px">
        <el-form-item label="项目 / 主体">
          {{ historyQuery?.projectId }} / {{ historyQuery?.producerId }}
        </el-form-item>
        <el-form-item label="系统用户编号"><el-input v-model.trim="command.userId" :disabled="command.revoke" /></el-form-item>
        <el-form-item label="预期版本">
          <el-input v-model.trim="command.expectedVersion" :disabled="command.revoke" />
          <div class="form-tip">首次授权填写 0；重新授权填写最近已关闭代次。</div>
        </el-form-item>
        <el-form-item label="操作说明">
          <el-input v-model="command.reason" type="textarea" :rows="3" maxlength="512" show-word-limit />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="submitting" @click="submitCommand">
            {{ command.revoke ? '确认撤销' : '确认授权' }}
          </el-button>
        </el-form-item>
      </el-form>
    </Dialog>
  </ContentWrap>
</template>

<script setup lang="ts">
import { CustomerGrantApi, type GrantRow } from '@/api/sanitation/billing/settlement'
import { checkPermi } from '@/utils/permission'

interface HistoryQuery { projectId: string; producerId: string; userId?: string; pageNo: number; pageSize: number }

const message = useMessage()
const canQuery = computed(() => checkPermi(['sanitation:billing:grant-query']))
const canManage = computed(() => canQuery.value && checkPermi(['sanitation:billing:grant-manage']))
const query = reactive<HistoryQuery>({ projectId: '', producerId: '', userId: '', pageNo: 1, pageSize: 20 })
const historyQuery = ref<HistoryQuery>()
const rows = ref<GrantRow[]>([])
const total = ref(0)
const loading = ref(false)
const commandVisible = ref(false)
const submitting = ref(false)
const command = reactive({ revoke: false, userId: '', expectedVersion: '', reason: '' })
const requestKey = ref('')
const requestId = ref('')
let sequence = 0

function filters(): HistoryQuery {
  return { projectId: query.projectId, producerId: query.producerId,
    userId: query.userId || undefined, pageNo: query.pageNo, pageSize: query.pageSize }
}

function search() { query.pageNo = 1; return load() }

async function load() {
  if (!canQuery.value) return
  if (!/^[1-9][0-9]{0,18}$/.test(query.projectId) || !/^[1-9][0-9]{0,18}$/.test(query.producerId)) {
    message.warning('请输入有效的项目编号和责任主体编号')
    return
  }
  const current = ++sequence
  const request = filters()
  loading.value = true
  rows.value = []
  total.value = 0
  try {
    const result = await CustomerGrantApi.page(request)
    if (current !== sequence) return
    historyQuery.value = request
    rows.value = result.list
    total.value = result.total
  } catch {
    if (current === sequence) {
      rows.value = []
      total.value = 0
      historyQuery.value = undefined
    }
  } finally {
    if (current === sequence) loading.value = false
  }
}

function openGrant() {
  if (!historyQuery.value) return
  Object.assign(command, { revoke: false, userId: '', expectedVersion: '0', reason: '' })
  requestKey.value = ''
  requestId.value = ''
  commandVisible.value = true
}

function openRevoke(row: GrantRow) {
  if (!historyQuery.value) return
  Object.assign(command, { revoke: true, userId: row.userId, expectedVersion: row.version, reason: '' })
  requestKey.value = ''
  requestId.value = ''
  commandVisible.value = true
}

async function submitCommand() {
  if (!historyQuery.value) return
  if (!/^[1-9][0-9]{0,18}$/.test(command.userId)) {
    message.warning('请输入有效的系统用户编号')
    return
  }
  if (!/^(0|[1-9][0-9]{0,18})$/.test(command.expectedVersion)) {
    message.warning('请输入有效的预期版本')
    return
  }
  if (!command.reason.trim()) {
    message.warning('请输入操作说明')
    return
  }
  const body = { projectId: historyQuery.value.projectId, producerId: historyQuery.value.producerId,
    userId: command.userId, expectedVersion: command.expectedVersion, reason: command.reason }
  const key = JSON.stringify({ revoke: command.revoke, ...body })
  if (requestKey.value !== key || !requestId.value) {
    requestKey.value = key
    requestId.value = crypto.randomUUID()
  }
  submitting.value = true
  try {
    const payload = { ...body, requestId: requestId.value }
    if (command.revoke) await CustomerGrantApi.revoke(payload)
    else await CustomerGrantApi.grant(payload)
    message.success(command.revoke ? '授权已撤销' : '授权已生效')
    requestKey.value = ''
    requestId.value = ''
    commandVisible.value = false
    await load()
  } catch (error: any) {
    if (error === 'error') {
      requestKey.value = ''
      requestId.value = ''
      await load()
    }
  } finally {
    submitting.value = false
  }
}

watch(() => [command.revoke, command.userId, command.expectedVersion, command.reason], () => {
  if (!submitting.value) {
    requestKey.value = ''
    requestId.value = ''
  }
})
</script>
