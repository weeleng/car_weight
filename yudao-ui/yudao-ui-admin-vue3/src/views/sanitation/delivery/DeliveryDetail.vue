<template>
  <Dialog v-model="visible" title="运输与交付详情" width="1050px">
    <template v-if="model">
      <el-descriptions border :column="3">
        <el-descriptions-item label="批次">B-{{ model.batch.id }}</el-descriptions-item>
        <el-descriptions-item label="车辆快照">{{
          model.batch.plateSnapshot
        }}</el-descriptions-item>
        <el-descriptions-item label="设施记录时快照">{{
          model.batch.facilityNameSnapshot
        }}</el-descriptions-item>
        <el-descriptions-item label="装载窗口"
          >{{ timeText(model.batch.windowStart) }} ～
          {{ timeText(model.batch.windowEnd) }}</el-descriptions-item
        >
        <el-descriptions-item label="人工登记出发">{{
          timeText(model.batch.departedAt)
        }}</el-descriptions-item>
        <el-descriptions-item label="运输状态">{{
          batchStatus[model.batch.status]
        }}</el-descriptions-item>
        <el-descriptions-item label="交付状态">{{
          model.delivery ? deliveryStatus[model.delivery.status] : '未登记'
        }}</el-descriptions-item>
        <el-descriptions-item label="实收净重 (kg)">{{
          model.delivery?.status === 2 ? (model.latest?.receivedNetWeight ?? '缺失') : '—'
        }}</el-descriptions-item>
        <el-descriptions-item label="人工登记接收时间">{{
          timeText(model.latest?.businessTime)
        }}</el-descriptions-item>
        <el-descriptions-item label="原确认有效收运 (kg)">{{
          model.accepted?.effectiveKg ?? '缺失'
        }}</el-descriptions-item>
        <el-descriptions-item label="当前有效收运 (kg)">{{
          model.preview.effectiveKg ?? '缺失'
        }}</el-descriptions-item>
        <el-descriptions-item label="正式差异 (kg)"
          >{{ model.preview.differenceKg ?? '—' }} ·
          {{ percent(model.preview.differenceRate) }}</el-descriptions-item
        >
        <el-descriptions-item label="数据质量"
          >有效 {{ model.preview.effective }} / 待审核 {{ model.preview.pending }} / 排除
          {{ model.preview.excluded }}</el-descriptions-item
        >
        <el-descriptions-item label="核对状态">{{
          model.preview.basisChanged
            ? '依据变化待核对'
            : quality[model.latest?.reconciliationStatus ?? 0]
        }}</el-descriptions-item>
        <el-descriptions-item v-if="model.preview.exceedsReminder" label="提示"
          >超过本次设置的提醒阈值</el-descriptions-item
        >
      </el-descriptions>
      <div v-if="writable" class="my-3 flex flex-wrap gap-2">
        <el-button
          v-if="!model.delivery && model.batch.status === 1"
          v-hasPermi="['sanitation:delivery:manage']"
          @click="act('create')"
          >创建交付草稿</el-button
        >
        <template v-if="model.delivery && model.batch.status === 1">
          <el-button v-hasPermi="['sanitation:delivery:manage']" @click="act('save-draft')"
            >保存草稿</el-button
          >
          <el-button v-hasPermi="['sanitation:delivery:confirm']" @click="act('reject')"
            >登记拒收</el-button
          >
          <el-button
            v-hasPermi="['sanitation:delivery:confirm']"
            type="primary"
            @click="act('accept')"
            >确认接收</el-button
          >
        </template>
        <template v-if="model.delivery?.status === 2">
          <el-button v-hasPermi="['sanitation:delivery:adjust']" @click="act('correct')"
            >更正接收</el-button
          >
          <el-button v-hasPermi="['sanitation:delivery:adjust']" @click="act('void')"
            >作废接收</el-button
          >
          <el-button v-hasPermi="['sanitation:delivery:reconcile']" @click="act('reconcile')"
            >核对计量</el-button
          >
        </template>
      </div>
      <el-tabs v-model="tab" @tab-change="loadTab">
        <el-tab-pane label="关联称重" name="links">
          <el-table :data="links">
            <el-table-column prop="weighingId" label="称重编号" />
            <el-table-column label="关联时间"
              ><template #default="{ row }">{{ timeText(row.linkedAt) }}</template></el-table-column
            >
            <el-table-column prop="reason" label="说明" />
            <el-table-column v-if="writable && model.batch.status !== 3" label="操作">
              <template #default="{ row }"
                ><el-button
                  v-hasPermi="['sanitation:delivery:adjust']"
                  link
                  @click="associate('unlink', [row.weighingId])"
                  >解绑</el-button
                ></template
              >
            </el-table-column>
          </el-table>
          <Pagination
            v-model:page="linkPage"
            :limit="20"
            :total="linkTotal"
            @pagination="loadTab"
          />
        </el-tab-pane>
        <el-tab-pane
          v-if="writable && model.batch.status !== 3"
          label="待关联候选"
          name="candidates"
        >
          <el-table
            :data="candidates"
            @selection-change="(rows) => (selection = rows.map((row: { id: string }) => row.id))"
          >
            <el-table-column type="selection" />
            <el-table-column prop="id" label="称重编号" />
            <el-table-column label="可信发生时间"
              ><template #default="{ row }">{{
                timeText(row.occurredAt)
              }}</template></el-table-column
            >
            <el-table-column label="计量审核">
              <template #default="{ row }: { row: Candidate }">
                {{ reviewLabels[row.reviewStatus] ?? row.reviewStatus ?? '未知' }}
              </template>
            </el-table-column>
            <el-table-column label="计量质量">
              <template #default="{ row }: { row: Candidate }">
                {{ measurementLabels[row.measurementStatus] ?? row.measurementStatus ?? '未知' }}
              </template>
            </el-table-column>
          </el-table>
          <el-button
            v-if="model.batch.status !== 2"
            v-hasPermi="['sanitation:delivery:link']"
            :disabled="!selection.length"
            @click="associate('link', selection)"
            >关联选中</el-button
          >
          <el-button
            v-else
            v-hasPermi="['sanitation:delivery:adjust']"
            :disabled="!selection.length"
            @click="associate('link', selection)"
            >补关联选中</el-button
          >
          <Pagination
            v-model:page="candidatePage"
            :limit="20"
            :total="candidateTotal"
            @pagination="loadTab"
          />
        </el-tab-pane>
        <el-tab-pane v-if="model.delivery" label="交付版本" name="versions">
          <el-table :data="versions">
            <el-table-column prop="revision" label="版本" width="75" />
            <el-table-column label="操作"
              ><template #default="{ row }">{{
                actions[row.actionType]
              }}</template></el-table-column
            >
            <el-table-column prop="reason" label="说明" />
            <el-table-column prop="receivedNetWeight" label="实收 kg" />
            <el-table-column prop="effectiveKg" label="快照收运 kg" />
            <el-table-column label="证据">
              <template #default="{ row }"
                ><el-button link @click="version = row">查看快照</el-button></template
              >
            </el-table-column>
          </el-table>
          <Pagination
            v-model:page="revisionPage"
            :limit="20"
            :total="revisionTotal"
            @pagination="loadTab"
          />
          <el-collapse>
            <el-collapse-item title="当前对账依据">
              <p class="break-all">{{ model.preview.digest }}</p>
              <pre class="whitespace-pre-wrap break-all max-h-48 overflow-auto">{{
                model.currentBasis
              }}</pre>
            </el-collapse-item>
          </el-collapse>
          <template v-if="version">
            <p>版本 {{ version.revision }} · 依据摘要 {{ version.basisSha256 }}</p>
            <pre class="whitespace-pre-wrap break-all max-h-48 overflow-auto">{{
              version.basisData
            }}</pre>
            <div v-for="file in versionFiles" :key="file.id">
              <el-button
                v-hasPermi="['sanitation:delivery:attachment']"
                link
                @click="downloadFile(file)"
                >{{ file.name }}</el-button
              >
              <span>{{ file.sha256 }}</span>
            </div>
          </template>
        </el-tab-pane>
        <el-tab-pane v-if="model.delivery && mayAttach" label="交付凭证" name="attachments">
          <el-upload
            v-if="canUpload"
            accept=".pdf,.jpg,.jpeg,.png"
            :http-request="upload"
            :show-file-list="false"
          >
            <el-button>上传凭证</el-button>
          </el-upload>
          <el-table :data="attachments">
            <el-table-column prop="fileName" label="文件名" />
            <el-table-column prop="byteLength" label="字节数" width="90" />
            <el-table-column prop="sha256" label="SHA-256" />
            <el-table-column label="操作" width="85">
              <template #default="{ row }"
                ><el-button link @click="downloadFile({ id: row.id, name: row.fileName })"
                  >下载</el-button
                ></template
              >
            </el-table-column>
          </el-table>
        </el-tab-pane>
        <el-tab-pane label="批次操作日志" name="logs">
          <el-table :data="logs">
            <el-table-column prop="actionCode" label="动作" />
            <el-table-column prop="reason" label="说明" />
            <el-table-column label="时间"
              ><template #default="{ row }">{{ timeText(row.actedAt) }}</template></el-table-column
            >
          </el-table>
          <Pagination v-model:page="logPage" :limit="20" :total="logTotal" @pagination="loadTab" />
        </el-tab-pane>
      </el-tabs>
    </template>
  </Dialog>
  <DeliveryDialog ref="dialog" @saved="refresh" />
</template>

<script setup lang="ts">
import { ElMessageBox, type UploadRequestOptions } from 'element-plus'
import { checkPermi } from '@/utils/permission'
import {
  DeliveryApi,
  type Attachment,
  type Candidate,
  type Detail,
  type Link,
  type RecordAction,
  type Revision
} from '@/api/sanitation/delivery'
import { reviewLabels } from '@/api/sanitation/weighing/review'
import DeliveryDialog from './DeliveryDialog.vue'
import {
  actions,
  asDay,
  batchStatus,
  command,
  deliveryStatus,
  percent,
  quality,
  timeText
} from './labels'
const visible = ref(false)
const writable = ref(false)
const tab = ref('links')
const id = ref('')
const model = ref<Detail>()
const dialog = ref<InstanceType<typeof DeliveryDialog>>()
const links = ref<Link[]>([])
const candidates = ref<Candidate[]>([])
const measurementLabels: Record<Candidate['measurementStatus'], string> = {
  UNVERIFIED: '未验证',
  CONFIRMED: '已确认',
  REJECTED: '已拒绝'
}
const selection = ref<string[]>([])
const attachments = ref<Attachment[]>([])
const versions = ref<Revision[]>([])
const version = ref<Revision>()
const logs = ref<Array<{ id: string; actionCode: string; actedAt: string; reason?: string }>>([])
const linkPage = ref(1),
  candidatePage = ref(1),
  revisionPage = ref(1),
  logPage = ref(1)
const linkTotal = ref(0),
  candidateTotal = ref(0),
  revisionTotal = ref(0),
  logTotal = ref(0)
const mayAttach = computed(() => checkPermi(['sanitation:delivery:attachment']))
const canUpload = computed(
  () =>
    writable.value &&
    model.value?.batch.status !== 3 &&
    model.value?.delivery?.status !== 3 &&
    (model.value?.delivery?.status !== 2 || checkPermi(['sanitation:delivery:adjust']))
)
const versionFiles = computed<Array<{ id: string; name: string; sha256: string }>>(() =>
  version.value ? JSON.parse(version.value.attachmentData) : []
)
const emit = defineEmits<{ saved: [] }>()
async function open(batchId: string, allowWrite = false) {
  id.value = batchId
  writable.value = allowWrite
  model.value = undefined
  tab.value = 'links'
  linkPage.value = candidatePage.value = revisionPage.value = logPage.value = 1
  selection.value = []
  attachments.value = []
  version.value = undefined
  visible.value = true
  await load()
}
async function load() {
  model.value = await DeliveryApi.detail(id.value)
  if (model.value.delivery && mayAttach.value)
    attachments.value = (await DeliveryApi.attachments(model.value.delivery.id)).list
  await loadTab()
}
async function loadTab() {
  if (!model.value) return
  const { batch, delivery } = model.value
  if (tab.value === 'links') {
    const page = await DeliveryApi.links(batch.id, linkPage.value)
    links.value = page.list
    linkTotal.value = page.total
  } else if (tab.value === 'candidates') {
    const page = await DeliveryApi.candidates(batch.id, {
      projectId: batch.projectId,
      dateFrom: asDay(batch.windowStart),
      dateTo: asDay(batch.windowEnd),
      pageNo: candidatePage.value,
      pageSize: 20
    })
    candidates.value = page.list
    candidateTotal.value = page.total
  } else if (tab.value === 'versions' && delivery) {
    const page = await DeliveryApi.revisions(delivery.id, revisionPage.value)
    versions.value = page.list
    revisionTotal.value = page.total
  } else if (tab.value === 'logs') {
    const page = await DeliveryApi.logs(batch.id, logPage.value)
    logs.value = page.list
    logTotal.value = page.total
  }
}
function act(action: RecordAction) {
  if (model.value) dialog.value?.open(model.value, action, attachments.value)
}
async function ask(text: string) {
  return (
    await ElMessageBox.prompt(text, '操作说明', {
      inputValidator: (value) => !!value?.trim() && value.length <= 512
    })
  ).value
}
async function associate(action: 'link' | 'unlink', ids: string[]) {
  if (!model.value || !ids.length) return
  const { batch } = model.value
  const adjust = batch.status === 2
  const reason = action === 'unlink' || adjust ? await ask('请输入本次关联调整原因') : ''
  await DeliveryApi.associate(
    action,
    command(batch.projectId, reason, batch.id, batch.version),
    ids,
    adjust
  )
  await refresh()
}
async function upload(option: UploadRequestOptions) {
  if (!model.value?.delivery) return
  const { batch, delivery } = model.value
  const data = new FormData()
  const meta = command(batch.projectId, '', delivery.id, delivery.version)
  for (const [key, value] of Object.entries(meta)) {
    if (value !== undefined) data.append(key, String(value))
  }
  data.append('batchId', batch.id)
  data.append('batchVersion', String(batch.version))
  data.append('file', option.file)
  await DeliveryApi.upload(data, delivery.status === 2)
  await refresh()
}
async function downloadFile(file: { id: string; name: string }) {
  const data = await DeliveryApi.download(file.id)
  const url = URL.createObjectURL(data)
  const anchor = document.createElement('a')
  anchor.href = url
  anchor.download = file.name
  anchor.click()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}
async function refresh() {
  await load()
  emit('saved')
}
defineExpose({ open })
</script>
