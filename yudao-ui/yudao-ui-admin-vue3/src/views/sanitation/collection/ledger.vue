<template>
  <ContentWrap>
    <el-form :model="query" inline>
      <el-form-item label="项目编号"><el-input v-model="query.projectId" clearable /></el-form-item>
      <el-form-item label="车辆编号"><el-input v-model="query.vehicleId" clearable /></el-form-item>
      <el-form-item label="计划日期">
        <el-date-picker v-model="query.workDateFrom" type="date" value-format="YYYY-MM-DD" />
        <el-date-picker v-model="query.workDateTo" type="date" value-format="YYYY-MM-DD" />
      </el-form-item>
      <el-form-item label="垃圾类别"><el-input v-model="query.wasteType" clearable /></el-form-item>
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
    </el-form>
  </ContentWrap>
  <ContentWrap>
    <el-table v-loading="loading" :data="rows" row-key="id">
      <el-table-column prop="number" label="任务编号" width="120" />
      <el-table-column prop="name" label="任务名称" min-width="145" />
      <el-table-column prop="plate" label="车辆快照" min-width="110" />
      <el-table-column prop="wasteType" label="垃圾类别" min-width="110" />
      <el-table-column prop="workDate" label="计划日期" min-width="110" />
      <el-table-column label="实际起止" min-width="180">
        <template #default="{ row }"
          >{{ displayTime(row.actualStart) }}<br />{{ displayTime(row.actualEnd) }}</template
        >
      </el-table-column>
      <el-table-column label="任务状态"
        ><template #default="{ row }">{{ taskStates[row.status] }}</template></el-table-column
      >
      <el-table-column label="操作"
        ><template #default="{ row }"
          ><el-button link @click="detail?.open(row, true)">执行详情</el-button></template
        ></el-table-column
      >
    </el-table>
    <Pagination
      v-model:page="query.pageNo"
      v-model:limit="query.pageSize"
      :total="total"
      @pagination="load"
    />
  </ContentWrap>
  <TaskDetail ref="detail" />
</template>

<script setup lang="ts">
import { CollectionApi, type Task } from '@/api/sanitation/collection'
import TaskDetail from './TaskDetail.vue'
import { displayTime, filters, taskStates } from './labels'

defineOptions({ name: 'SanitationCollectionLedger' })
const query = reactive(filters())
const detail = ref<InstanceType<typeof TaskDetail>>()
const rows = ref<Task[]>([])
const total = ref(0)
const loading = ref(false)
async function load() {
  loading.value = true
  try {
    const page = await CollectionApi.tasks(query, true)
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
onMounted(load)
</script>
