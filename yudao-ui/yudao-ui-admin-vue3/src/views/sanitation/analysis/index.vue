<template>
  <ContentWrap title="项目运营看板及综合月报">
    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="查询时点动态聚合，不是关账快照；迟到数据会改变后续结果。未知重量为 null（页面显示未知），无记录或真实零值为 0；各板块口径见下方说明。"
    />
    <el-alert
      v-if="!analysisQuery"
      class="mt-12px"
      type="warning"
      :closable="false"
      title="当前账号无项目运营分析查询权限，不发起任何分析请求。"
    />
    <el-alert
      v-else-if="!allowedSections.length"
      class="mt-12px"
      type="warning"
      :closable="false"
      title="当前账号没有任一个来源业务板块的查询权限，无法查询或导出运营分析。"
    />
    <el-form v-if="analysisQuery && allowedSections.length" inline class="mt-16px" @submit.prevent="runQuery">
      <el-form-item label="项目">
        <el-select
          v-if="projectSelectable && projects.length"
          v-model="projectId"
          filterable
          clearable
          class="w-260px"
          placeholder="选择授权项目"
        >
          <el-option v-for="project in projects" :key="project.id" :label="project.label" :value="project.id" />
        </el-select>
        <el-input
          v-else
          v-model.trim="projectId"
          clearable
          maxlength="19"
          inputmode="numeric"
          placeholder="项目编号（正整数）"
          class="w-220px"
        />
      </el-form-item>
      <el-form-item label="年月">
        <el-date-picker
          v-model="month"
          type="month"
          value-format="YYYY-MM"
          format="YYYY-MM"
          placeholder="选择年月"
          :disabled-date="disabledMonth"
          class="w-160px"
        />
      </el-form-item>
      <el-form-item label="板块">
        <el-checkbox-group v-model="selectedSections">
          <el-checkbox v-for="section in allowedSections" :key="section" :value="section">
            {{ sectionLabels[section] }}
          </el-checkbox>
        </el-checkbox-group>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" native-type="submit" :disabled="!canQuery" :loading="loading">
          查询
        </el-button>
        <el-button
          type="success"
          native-type="button"
          :disabled="!canExportSelected || !canQuery"
          :loading="exporting"
          @click="exportReport"
        >
          导出综合月报
        </el-button>
      </el-form-item>
    </el-form>
    <div v-if="projectNotice" class="mt-8px text-13px text-orange-600">{{ projectNotice }}</div>
    <div v-if="selectionExportNotice" class="mt-8px text-13px text-orange-600">{{ selectionExportNotice }}</div>
  </ContentWrap>

  <div v-loading="loading">
    <ContentWrap v-if="result" title="查询元数据">
      <el-descriptions border :column="3">
        <el-descriptions-item label="项目编号">{{ result.projectId }}</el-descriptions-item>
        <el-descriptions-item label="年月">{{ result.month }}</el-descriptions-item>
        <el-descriptions-item label="时区">{{ result.timezone }}</el-descriptions-item>
        <el-descriptions-item label="月度窗口（UTC，左闭右开）">[{{ result.from }}, {{ result.to }})</el-descriptions-item>
        <el-descriptions-item label="发生事实截止（UTC）">{{ result.cutoff }}</el-descriptions-item>
        <el-descriptions-item label="查询时刻（UTC）">{{ result.queriedAt }}</el-descriptions-item>
        <el-descriptions-item label="查询时刻（上海）">{{ shanghaiText(result.queriedAt) }}</el-descriptions-item>
        <el-descriptions-item label="返回板块">{{ result.sections.join('、') }}</el-descriptions-item>
        <el-descriptions-item label="快照性质">查询时点动态聚合，非关账快照</el-descriptions-item>
      </el-descriptions>
    </ContentWrap>

    <template v-if="result">
      <AnalysisPanel
        v-for="section in result.sections"
        :key="section"
        :section="section"
        :result="result"
      />
    </template>
    <ContentWrap v-else-if="!loading">
      <el-empty description="请选择项目、年月与授权板块后查询；变更项目会清空旧结果。" />
    </ContentWrap>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import type { AnalysisQuery, AnalysisSection } from '@/api/sanitation/analysis'
import { AnalysisApi } from '@/api/sanitation/analysis'
import { ArchiveApi } from '@/api/sanitation/project'
import { checkPermi } from '@/utils/permission'
import download from '@/utils/download'
import { useMessage } from '@/hooks/web/useMessage'
import AnalysisPanel from './AnalysisPanel.vue'

defineOptions({ name: 'SanitationAnalysisIndex' })

const projectId = ref('')
const month = ref(monthOfShanghai())
const selectedSections = ref<AnalysisSection[]>([])
const allowedSectionsInitialized = ref(false)
const projects = ref<{ id: string; label: string }[]>([])
const projectSelectable = ref(false)
const projectNotice = ref('')
const result = ref<Awaited<ReturnType<typeof AnalysisApi.monthly>>>()
const loading = ref(false)
const exporting = ref(false)
const message = useMessage()
let generation = 0
let disposed = false

const sectionOrder: AnalysisSection[] = ['WEIGHING', 'TASK', 'DELIVERY', 'BILLING']
const sectionLabels: Record<AnalysisSection, string> = {
  WEIGHING: '称重计量',
  TASK: '收运任务',
  DELIVERY: '运输交付',
  BILLING: '应收账单'
}
const sectionQueryPermissions: Record<AnalysisSection, string[]> = {
  WEIGHING: ['sanitation:weighing:query'],
  TASK: ['sanitation:collection:query'],
  DELIVERY: [
    'sanitation:delivery:query',
    'sanitation:weighing:query',
    'sanitation:weighing-review:query'
  ],
  BILLING: ['sanitation:billing:query']
}
const sectionExportPermissions: Record<AnalysisSection, string[]> = {
  WEIGHING: ['sanitation:statistics:export'],
  TASK: [],
  DELIVERY: ['sanitation:delivery:export'],
  BILLING: ['sanitation:billing:export']
}

const analysisQuery = computed(() => checkPermi(['sanitation:analysis:query']))
const allowedSections = computed<AnalysisSection[]>(() => {
  if (!analysisQuery.value) return []
  return sectionOrder.filter((section) =>
    sectionQueryPermissions[section].every((permission) => checkPermi([permission]))
  )
})
const validProject = computed(() => {
  const value = projectId.value.trim()
  if (!/^[1-9][0-9]{0,18}$/.test(value)) return false
  try {
    return BigInt(value) <= 9223372036854775807n
  } catch {
    return false
  }
})
const validMonth = computed(() => /^\d{4}-(?:0[1-9]|1[0-2])$/.test(month.value) && month.value <= monthOfShanghai())
const selectedAuthorized = computed(() => {
  const allowed = new Set(allowedSections.value)
  return selectedSections.value.filter((section) => allowed.has(section))
})
const canQuery = computed(
  () => analysisQuery.value && validProject.value && validMonth.value && selectedAuthorized.value.length > 0
)
const canExportSelected = computed(() => {
  if (!checkPermi(['sanitation:analysis:export']) || !selectedAuthorized.value.length) return false
  return selectedAuthorized.value.every((section) =>
    sectionExportPermissions[section].every((permission) => checkPermi([permission]))
  )
})
const selectionExportNotice = computed(() => {
  if (!selectedAuthorized.value.length || !checkPermi(['sanitation:analysis:export'])) return ''
  const blocked = selectedAuthorized.value.filter((section) =>
    sectionExportPermissions[section].some((permission) => !checkPermi([permission]))
  )
  return blocked.length
    ? `所选板块中 ${blocked.map((s) => sectionLabels[s]).join('、')} 缺少对应来源导出权限，导出将被后端拒绝。`
    : ''
})

watch(
  allowedSections,
  (allowed) => {
    const allowedSet = new Set(allowed)
    const retained = selectedSections.value.filter((section) => allowedSet.has(section))
    if (!allowedSectionsInitialized.value && allowed.length) {
      selectedSections.value = [...allowed]
      allowedSectionsInitialized.value = true
    } else {
      selectedSections.value = retained
    }
  },
  { immediate: true }
)

watch([projectId, month, () => selectedSections.value.join(',')], () => {
  generation += 1
  result.value = undefined
  loading.value = false
  exporting.value = false
})

function monthOfShanghai(date = new Date()) {
  const parts = new Intl.DateTimeFormat('en-US', {
    timeZone: 'Asia/Shanghai',
    year: 'numeric',
    month: '2-digit'
  }).formatToParts(date)
  const year = parts.find((part) => part.type === 'year')?.value
  const value = parts.find((part) => part.type === 'month')?.value
  return `${year}-${value}`
}

function disabledMonth(date: Date) {
  return monthOfShanghai(date) > monthOfShanghai()
}

function shanghaiText(value: string) {
  return new Intl.DateTimeFormat('zh-CN', {
    dateStyle: 'short',
    timeStyle: 'medium',
    timeZone: 'Asia/Shanghai'
  }).format(new Date(value))
}

function currentQuery(): AnalysisQuery {
  return {
    projectId: projectId.value.trim(),
    month: month.value,
    sections: [...selectedAuthorized.value]
  }
}

function snapshotKey(query: AnalysisQuery) {
  return `${query.projectId}|${query.month}|${query.sections.join(',')}`
}

async function loadProjects() {
  if (!checkPermi(['sanitation:project:query'])) return
  try {
    const page = await ArchiveApi.page({ pageNo: 1, pageSize: 100 })
    if (disposed) return
    const rows = page.list.flatMap((row) => {
      if (typeof row.id === 'number' && !Number.isSafeInteger(row.id)) return []
      const id = String(row.id)
      if (!/^[1-9][0-9]{0,18}$/.test(id)) return []
      return [{ id, label: `${String(row.projectName ?? id)}（${id}）` }]
    })
    if (Number(page.total) <= page.list.length && rows.length) {
      projects.value = rows
      projectSelectable.value = true
    } else {
      projectNotice.value = '项目数量超过 100 或无法完整列出，请手工输入项目编号以避免漏选。'
    }
  } catch {
    projectSelectable.value = false
  }
}

async function runQuery() {
  if (!canQuery.value) {
    if (!validProject.value) message.warning('请输入有效的正整数项目编号')
    else if (!validMonth.value) message.warning('请选择不晚于当前上海年月的月份')
    else if (!selectedAuthorized.value.length) message.warning('请至少选择一个已授权板块')
    return
  }
  const request = currentQuery()
  const key = snapshotKey(request)
  const ticket = ++generation
  result.value = undefined
  loading.value = true
  try {
    const data = await AnalysisApi.monthly(request)
    if (ticket !== generation || snapshotKey(currentQuery()) !== key) return
    result.value = data
  } catch (error) {
    if (ticket === generation) result.value = undefined
    if (!(error as { isAxiosError?: boolean })?.isAxiosError) message.error('运营分析查询失败')
  } finally {
    if (ticket === generation) loading.value = false
  }
}

async function exportReport() {
  if (!canQuery.value || !canExportSelected.value) {
    message.warning('所选板块缺少分析导出或来源导出权限')
    return
  }
  const request = currentQuery()
  const key = snapshotKey(request)
  const ticket = generation
  exporting.value = true
  try {
    const workbook = await AnalysisApi.exportExcel(request)
    if (ticket !== generation || snapshotKey(currentQuery()) !== key) return
    download.excel(workbook, `项目运营综合月报-${request.projectId}-${request.month}.xlsx`)
  } catch (error) {
    if (!(error as { isAxiosError?: boolean })?.isAxiosError) message.error('综合月报导出失败')
  } finally {
    if (ticket === generation) exporting.value = false
  }
}

onMounted(loadProjects)
onBeforeUnmount(() => {
  disposed = true
  generation += 1
})
</script>
