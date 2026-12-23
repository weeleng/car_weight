<template>
  <ContentWrap>
    <el-form inline>
      <el-form-item label="项目编号"><el-input v-model="query.projectId" clearable /></el-form-item>
      <el-form-item label="装载开始业务日">
        <el-date-picker v-model="query.dateFrom" type="date" value-format="YYYY-MM-DD" />
        <el-date-picker v-model="query.dateTo" type="date" value-format="YYYY-MM-DD" />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="query.status" clearable class="!w-28">
          <el-option v-for="(status, i) in batchStatus" :key="i" :value="i" :label="status" />
        </el-select>
      </el-form-item>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button v-hasPermi="['sanitation:delivery:manage']" @click="editor?.open()"
        >新建批次</el-button
      >
    </el-form>
  </ContentWrap>
  <ContentWrap>
    <el-table v-loading="loading" :data="rows" row-key="id">
      <el-table-column label="批次编号" width="110"
        ><template #default="{ row }">B-{{ row.id }}</template></el-table-column
      >
      <el-table-column prop="plateSnapshot" label="车辆快照" min-width="130" />
      <el-table-column prop="facilityNameSnapshot" label="目标设施" min-width="150" />
      <el-table-column prop="workDate" label="装载开始业务日" min-width="135" />
      <el-table-column label="人工登记出发" min-width="170"
        ><template #default="{ row }">{{ timeText(row.departedAt) }}</template></el-table-column
      >
      <el-table-column label="状态" width="100"
        ><template #default="{ row }">{{ batchStatus[row.status] }}</template></el-table-column
      >
      <el-table-column label="操作" width="220">
        <template #default="{ row }">
          <el-button link @click="detail?.open(row.id, true)">详情</el-button>
          <el-button
            v-if="row.status === 0"
            v-hasPermi="['sanitation:delivery:manage']"
            link
            @click="editor?.open(row)"
            >编辑</el-button
          >
          <el-button
            v-if="row.status === 0"
            v-hasPermi="['sanitation:delivery:manage']"
            link
            @click="act(row, 'dispatch')"
            >登记出发</el-button
          >
          <el-button
            v-if="row.status < 2"
            v-hasPermi="['sanitation:delivery:manage']"
            link
            @click="act(row, 'cancel')"
            >取消</el-button
          >
        </template>
      </el-table-column>
    </el-table>
    <Pagination
      v-model:page="query.pageNo"
      v-model:limit="query.pageSize"
      :total="total"
      @pagination="load"
    />
  </ContentWrap>
  <BatchDialog ref="editor" @saved="load" />
  <DeliveryDetail ref="detail" @saved="load" />
</template>

<script setup lang="ts">
import { ElMessageBox } from 'element-plus'
import { DeliveryApi, type Batch } from '@/api/sanitation/delivery'
import BatchDialog from './BatchDialog.vue'
import DeliveryDetail from './DeliveryDetail.vue'
import { batchStatus, command, filters, timeText } from './labels'
defineOptions({ name: 'SanitationTransportBatch' })
const query = reactive(filters())
const rows = ref<Batch[]>([])
const total = ref(0)
const loading = ref(false)
const editor = ref<InstanceType<typeof BatchDialog>>()
const detail = ref<InstanceType<typeof DeliveryDetail>>()
async function load() {
  loading.value = true
  try {
    const page = await DeliveryApi.batches({ ...query, projectId: query.projectId || undefined })
    rows.value = page.list
    total.value = page.total
  } finally {
    loading.value = false
  }
}
function search() {
  query.pageNo = 1
  void load()
}
async function act(row: Batch, action: 'dispatch' | 'cancel') {
  const text = action === 'dispatch' ? '确认登记出发。补录或无称重时须填写原因。' : '请输入取消原因'
  const answer = await ElMessageBox.prompt(text, '操作说明', {
    inputValidator: (value) =>
      (!value || value.length <= 512) && (action !== 'cancel' || !!value?.trim())
  })
  await DeliveryApi.batchAction(
    action,
    command(row.projectId, answer.value ?? '', row.id, row.version)
  )
  await load()
}
onMounted(load)
</script>
