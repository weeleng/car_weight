<template>
  <el-dialog v-model="visible" title="空间位置版本历史" width="980px">
    <template v-if="objectKey">
      <el-alert
        type="info"
        :closable="false"
        show-icon
        :title="`${objectTypeLabels[objectKey.type]} ${objectKey.producerId}${objectKey.servicePointId ? ' / ' + objectKey.servicePointId : ''}：版本只追加，撤销不会回退到旧登记。`"
      />
      <el-table v-loading="loading" :data="rows" row-key="versionId" border class="mt-12px">
        <el-table-column prop="version" label="版本" width="70" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.state === 'REGISTERED' ? 'success' : 'info'">{{
              stateLabels[row.state]
            }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="位置（原值）" min-width="240">
          <template #default="{ row }">
            <template v-if="row.position">
              <div>{{ row.position.longitude }}, {{ row.position.latitude }}</div>
              <div class="cell-note"
                >{{ crsLabels[row.position.coordinateSystem] }} ·
                {{ sourceKindLabels[row.position.sourceKind] }}</div
              >
              <div class="cell-note"
                >{{ sourceProviderLabels[row.position.sourceProvider] }} ·
                {{ row.position.sourceReference }}</div
              >
              <div class="cell-note">精度：{{ row.position.accuracyM ?? '未知/不适用' }}</div>
            </template>
            <span v-else class="muted">撤销版本，无位置值</span>
          </template>
        </el-table-column>
        <el-table-column label="登记时主档快照" min-width="190">
          <template #default="{ row }">
            <div>{{ row.objectNameSnapshot }}</div>
            <div class="cell-note">{{ row.addressSnapshot || '未填写地址' }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="actorUserId" label="操作人" width="90" />
        <el-table-column label="操作时间（上海）" width="170">
          <template #default="{ row }">{{ formatUtc(row.actedAt) }}</template>
        </el-table-column>
        <el-table-column prop="reason" label="原因" min-width="180" show-overflow-tooltip />
      </el-table>
      <el-empty
        v-if="!loading && !rows.length"
        description="该对象尚无位置版本，当前为未登记。"
        :image-size="68"
      />
      <div class="history-pagination">
        <el-pagination
          v-model:current-page="pageNo"
          v-model:page-size="pageSize"
          :page-sizes="[20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next"
          @current-change="load"
          @size-change="
            () => {
              pageNo = 1
              load()
            }
          "
        />
      </div>
      <div class="history-note"
        >历史中的名称和地址是登记时快照，不代表当前主档；版本列表按版本倒序。</div
      >
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { SpatialApi, type SpatialKey, type SpatialVersion } from '@/api/sanitation/spatial'
import {
  crsLabels,
  formatUtc,
  objectTypeLabels,
  sourceKindLabels,
  sourceProviderLabels,
  stateLabels
} from './spatialModel'

const visible = defineModel<boolean>({ required: true })
const props = defineProps<{ objectKey: SpatialKey | null }>()
const loading = ref(false)
const rows = ref<SpatialVersion[]>([])
const total = ref(0)
const pageNo = ref(1)
const pageSize = ref(20)

async function load() {
  if (!props.objectKey) return
  loading.value = true
  try {
    const result = await SpatialApi.history({
      ...props.objectKey,
      pageNo: pageNo.value,
      pageSize: pageSize.value
    })
    rows.value = result.list
    total.value = result.total
  } finally {
    loading.value = false
  }
}

watch(
  () => [visible.value, props.objectKey],
  ([open]) => {
    if (!open) return
    pageNo.value = 1
    pageSize.value = 20
    rows.value = []
    total.value = 0
    load()
  },
  { immediate: true }
)
</script>

<style scoped>
.mt-12px {
  margin-top: 12px;
}
.cell-note {
  color: #64748b;
  font-size: 12px;
  line-height: 1.5;
}
.muted {
  color: #94a3b8;
}
.history-pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}
.history-note {
  margin-top: 10px;
  color: #64748b;
  font-size: 12px;
}
</style>
