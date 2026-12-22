<template>
  <ContentWrap>
    <el-form :model="query" inline>
      <el-form-item label="项目编号"><el-input v-model="query.projectId" clearable /></el-form-item>
      <el-form-item label="作业日期">
        <el-date-picker v-model="query.workDateFrom" type="date" value-format="YYYY-MM-DD" />
        <el-date-picker v-model="query.workDateTo" type="date" value-format="YYYY-MM-DD" />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="query.status" clearable class="!w-28">
          <el-option
            v-for="(item, index) in planStates"
            :key="index"
            :value="index"
            :label="item"
          />
        </el-select>
      </el-form-item>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button v-hasPermi="['sanitation:collection:plan']" @click="dialog?.open()"
        >新建计划</el-button
      >
    </el-form>
  </ContentWrap>
  <ContentWrap>
    <el-table v-loading="loading" :data="rows" row-key="id">
      <el-table-column prop="number" label="计划编号" width="120" />
      <el-table-column prop="name" label="计划名称" min-width="160" />
      <el-table-column prop="projectId" label="项目编号" />
      <el-table-column prop="workDate" label="作业日期" width="120" />
      <el-table-column label="类型"
        ><template #default="{ row }">{{ kindLabels[row.type] }}</template></el-table-column
      >
      <el-table-column label="状态"
        ><template #default="{ row }">{{ planStates[row.status] }}</template></el-table-column
      >
      <el-table-column label="完成进度" width="180">
        <template #default="{ row }">
          {{ row.nonCancelled ? row.completed + '/' + row.nonCancelled : '不适用' }} · 已取消
          {{ row.cancelled }}
        </template>
      </el-table-column>
      <el-table-column label="操作" min-width="260">
        <template #default="{ row }">
          <el-button
            v-if="row.status === 0"
            v-hasPermi="['sanitation:collection:plan']"
            link
            @click="dialog?.open(row)"
            >编辑</el-button
          >
          <el-button
            v-hasPermi="['sanitation:collection:plan']"
            link
            @click="dialog?.open(row, true)"
            >复制</el-button
          >
          <el-button
            v-if="row.status === 0"
            v-hasPermi="['sanitation:collection:plan']"
            link
            @click="act(row, 'publish')"
            >发布</el-button
          >
          <el-button
            v-if="row.status !== 2"
            v-hasPermi="['sanitation:collection:plan']"
            link
            @click="act(row, 'cancel')"
            >取消</el-button
          >
          <el-button
            v-if="row.status === 0"
            v-hasPermi="['sanitation:collection:dispatch']"
            link
            @click="taskDialog?.open(undefined, row)"
            >添加任务</el-button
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
  <PlanDialog ref="dialog" @saved="load" />
  <TaskDialog ref="taskDialog" @saved="load" />
</template>

<script setup lang="ts">
import { ElMessageBox } from 'element-plus'
import { CollectionApi, type Plan } from '@/api/sanitation/collection'
import PlanDialog from './PlanDialog.vue'
import TaskDialog from './TaskDialog.vue'
import { command, filters, kindLabels, planStates } from './labels'

defineOptions({ name: 'SanitationCollectionPlan' })
const query = reactive(filters())
const dialog = ref<InstanceType<typeof PlanDialog>>()
const taskDialog = ref<InstanceType<typeof TaskDialog>>()
const rows = ref<Plan[]>([])
const total = ref(0)
const loading = ref(false)
async function load() {
  loading.value = true
  try {
    const page = await CollectionApi.plans(query)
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
async function act(row: Plan, action: 'publish' | 'cancel') {
  const meta = command(row)
  if (action === 'cancel') {
    const answer = await ElMessageBox.prompt('请输入取消原因', '取消计划', {
      inputValidator: (value) => !!value?.trim() && value.length <= 512
    })
    meta.reason = answer.value
  } else {
    await ElMessageBox.confirm('发布后计划将不能修改。', '发布计划')
  }
  await CollectionApi.planAction(action, meta)
  await load()
}
onMounted(load)
</script>
