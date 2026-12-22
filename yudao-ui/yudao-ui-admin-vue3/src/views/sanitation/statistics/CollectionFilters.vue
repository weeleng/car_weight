<template>
  <el-form inline @submit.prevent="apply">
    <el-form-item v-if="projects.length" label="项目">
      <el-select v-model="projectId" clearable filterable class="w-180px">
        <el-option v-for="project in projects" :key="project.id" :label="project.label" :value="project.id" />
      </el-select>
    </el-form-item>
    <el-form-item v-else label="项目 ID">
      <el-input v-model.trim="projectId" clearable maxlength="19" inputmode="numeric" />
    </el-form-item>
    <el-form-item label="车辆 ID">
      <el-input v-model.trim="vehicleId" clearable maxlength="19" inputmode="numeric" />
    </el-form-item>
    <template v-if="kind === 'producer'">
      <el-form-item label="责任主体 ID">
        <el-input v-model.trim="producerId" clearable maxlength="19" inputmode="numeric" />
      </el-form-item>
      <el-form-item label="来源单元 ID">
        <el-input v-model.trim="servicePointId" clearable maxlength="19" inputmode="numeric" />
      </el-form-item>
      <el-form-item label="按来源单元分组"><el-switch v-model="byServicePoint" /></el-form-item>
    </template>
    <el-form-item label="起始日">
      <el-input v-model="from" type="date" aria-label="起始日" />
    </el-form-item>
    <el-form-item label="结束日（不含）">
      <el-input v-model="to" type="date" aria-label="结束日（不含）" />
    </el-form-item>
    <el-form-item label="垃圾类别">
      <el-select v-model="wasteType" clearable class="w-140px">
        <el-option v-for="(name, key) in wasteNames" :key="key" :label="name" :value="key" />
      </el-select>
    </el-form-item>
    <el-form-item v-if="kind !== 'vehicle'" label="趋势粒度">
      <el-select v-model="granularity" class="w-100px">
        <el-option label="日" value="DAY" />
        <el-option label="周" value="WEEK" />
        <el-option label="月" value="MONTH" />
      </el-select>
    </el-form-item>
    <el-form-item><el-button type="primary" native-type="submit">查询</el-button></el-form-item>
  </el-form>
</template>

<script setup lang="ts">
import type { Granularity, Ledger, StatisticsQuery } from '@/api/sanitation/statistics'
import { ArchiveApi } from '@/api/sanitation/project'
import { checkPermi } from '@/utils/permission'
import { wasteNames } from './labels'

defineProps<{ kind?: Ledger }>()
const emit = defineEmits<{ search: [query: StatisticsQuery] }>()
const message = useMessage()
const projectId = ref('')
const projects = ref<{ id: string; label: string }[]>([])
const vehicleId = ref('')
const producerId = ref('')
const servicePointId = ref('')
const wasteType = ref('')
const byServicePoint = ref(false)
const granularity = ref<Granularity>('DAY')
const now = new Date()
const businessDate = (time: number) => new Date(time + 8 * 60 * 60 * 1000).toISOString().slice(0, 10)
const from = ref(businessDate(now.getTime() - 29 * 86_400_000))
const to = ref(businessDate(now.getTime() + 86_400_000))

function apply() {
  const ids = [projectId.value, vehicleId.value, producerId.value, servicePointId.value]
  if (ids.some((id) => id && (!/^[1-9]\d{0,18}$/.test(id) || BigInt(id) > 9223372036854775807n))) {
    message.warning('请输入有效的正整数 ID')
    return
  }
  const first = Date.parse(from.value + 'T00:00:00+08:00')
  const last = Date.parse(to.value + 'T00:00:00+08:00')
  if (!Number.isFinite(first) || !Number.isFinite(last) || last <= first || last - first > 366 * 86_400_000) {
    message.warning('请选择有效的起止日期，窗口最多 366 天')
    return
  }
  emit('search', {
    projectId: projectId.value || undefined, vehicleId: vehicleId.value || undefined,
    producerId: producerId.value || undefined, servicePointId: servicePointId.value || undefined,
    wasteType: wasteType.value || undefined, byServicePoint: byServicePoint.value,
    from: new Date(first).toISOString(), to: new Date(last).toISOString(), granularity: granularity.value
  })
}

onMounted(async () => {
  apply()
  if (!checkPermi(['sanitation:project:query'])) return
  const result = await ArchiveApi.page({ pageNo: 1, pageSize: 100 })
  if (Number(result.total) > result.list.length) return
  projects.value = result.list.flatMap((row) => {
    if (typeof row.id === 'number' && !Number.isSafeInteger(row.id)) return []
    const id = String(row.id)
    return [{ id, label: String(row.projectName ?? id) }]
  })
})
</script>
