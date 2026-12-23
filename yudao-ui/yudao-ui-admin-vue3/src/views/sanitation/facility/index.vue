<template>
  <ContentWrap>
    <el-form inline>
      <el-form-item label="项目编号"><el-input v-model="query.projectId" clearable /></el-form-item>
      <el-form-item label="设施名称"><el-input v-model="query.name" clearable /></el-form-item>
      <el-form-item label="状态">
        <el-select v-model="query.status" clearable class="!w-28">
          <el-option :value="0" label="启用" /><el-option :value="1" label="停用" />
        </el-select>
      </el-form-item>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button v-hasPermi="['sanitation:facility:create']" @click="dialog?.open()"
        >新增设施</el-button
      >
    </el-form>
  </ContentWrap>
  <ContentWrap>
    <el-table v-loading="loading" :data="rows" row-key="id">
      <el-table-column prop="facilityCode" label="编码" width="135" />
      <el-table-column prop="facilityName" label="设施名称" min-width="150" />
      <el-table-column prop="operatorName" label="运营单位" min-width="140" />
      <el-table-column prop="address" label="地址" min-width="180" />
      <el-table-column prop="receivingHours" label="接收时间" min-width="130" />
      <el-table-column label="状态" width="90"
        ><template #default="{ row }">{{ row.status ? '停用' : '启用' }}</template></el-table-column
      >
      <el-table-column label="操作" width="90">
        <template #default="{ row }"
          ><el-button v-hasPermi="['sanitation:facility:update']" link @click="dialog?.open(row)"
            >编辑</el-button
          ></template
        >
      </el-table-column>
    </el-table>
    <Pagination
      v-model:page="query.pageNo"
      v-model:limit="query.pageSize"
      :total="total"
      @pagination="load"
    />
  </ContentWrap>
  <FacilityDialog ref="dialog" @saved="load" />
</template>

<script setup lang="ts">
import FacilityDialog from './FacilityDialog.vue'
import { FacilityApi, type Facility } from '@/api/sanitation/facility'
defineOptions({ name: 'SanitationDisposalFacility' })
const rows = ref<Facility[]>([])
const total = ref(0)
const loading = ref(false)
const dialog = ref<InstanceType<typeof FacilityDialog>>()
const query = reactive({
  pageNo: 1,
  pageSize: 20,
  projectId: '',
  name: '',
  status: undefined as number | undefined
})
async function load() {
  loading.value = true
  try {
    const data = await FacilityApi.page({ ...query, projectId: query.projectId || undefined })
    rows.value = data.list
    total.value = data.total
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
