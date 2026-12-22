<template>
  <ContentWrap>
    <el-form :model="query" inline>
      <el-form-item label="项目编号"><el-input v-model="query.projectId" clearable /></el-form-item>
      <el-form-item label="车辆编号"><el-input v-model="query.vehicleId" clearable /></el-form-item>
      <el-form-item label="计划日期">
        <el-date-picker v-model="query.workDateFrom" type="date" value-format="YYYY-MM-DD" />
        <el-date-picker v-model="query.workDateTo" type="date" value-format="YYYY-MM-DD" />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="query.status" clearable class="!w-28">
          <el-option
            v-for="(item, index) in taskStates"
            :key="index"
            :value="index"
            :label="item"
          />
        </el-select>
      </el-form-item>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button v-hasPermi="['sanitation:collection:dispatch']" @click="dialog?.open()"
        >新建独立任务</el-button
      >
    </el-form>
  </ContentWrap>
  <ContentWrap>
    <el-table v-loading="loading" :data="rows" row-key="id">
      <el-table-column prop="number" label="任务编号" width="125" />
      <el-table-column prop="name" label="任务名称" min-width="150" />
      <el-table-column prop="plate" label="车辆快照" />
      <el-table-column prop="workDate" label="计划日期" width="125" />
      <el-table-column label="状态"
        ><template #default="{ row }">{{ taskStates[row.status] }}</template></el-table-column
      >
      <el-table-column label="操作" width="290">
        <template #default="{ row }">
          <el-button link type="primary" @click="detail?.open(row)">详情</el-button>
          <el-button
            v-if="row.status === 0"
            v-hasPermi="['sanitation:collection:dispatch']"
            link
            @click="dialog?.open(row)"
            >调整</el-button
          >
          <el-button
            v-if="row.status === 0"
            v-hasPermi="['sanitation:collection:execute']"
            link
            @click="act(row, 'start')"
            >开始</el-button
          >
          <el-button
            v-if="row.status === 1"
            v-hasPermi="['sanitation:collection:execute']"
            link
            @click="act(row, 'complete')"
            >完成</el-button
          >
          <el-button
            v-if="row.status < 2"
            v-hasPermi="['sanitation:collection:dispatch']"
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
  <TaskDialog ref="dialog" @saved="load" />
  <TaskDetail ref="detail" @saved="load" />
</template>

<script setup lang="ts">
import { ElMessageBox } from 'element-plus'
import { CollectionApi, type Task } from '@/api/sanitation/collection'
import TaskDialog from './TaskDialog.vue'
import TaskDetail from './TaskDetail.vue'
import { command, filters, taskStates } from './labels'

defineOptions({ name: 'SanitationCollectionTask' })
const query = reactive(filters())
const dialog = ref<InstanceType<typeof TaskDialog>>()
const detail = ref<InstanceType<typeof TaskDetail>>()
const rows = ref<Task[]>([])
const total = ref(0)
const loading = ref(false)
async function load() {
  loading.value = true
  try {
    const page = await CollectionApi.tasks(query)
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
async function act(row: Task, action: 'start' | 'complete' | 'cancel') {
  const meta = command(row)
  if (action === 'cancel') {
    const answer = await ElMessageBox.prompt('请输入取消原因', '取消任务', {
      inputValidator: (value) => !!value?.trim() && value.length <= 512
    })
    meta.reason = answer.value
  }
  await CollectionApi.taskAction(action, meta)
  await load()
}
onMounted(load)
</script>
