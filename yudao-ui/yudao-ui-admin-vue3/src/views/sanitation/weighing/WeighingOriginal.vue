<template>
  <Dialog v-model="visible" title="称重原件" width="880px" @closed="clear">
    <div v-loading="loading" class="min-h-120px">
      <el-alert v-if="error" :title="error" type="error" :closable="false" />
      <template v-if="original">
        <el-descriptions border :column="1">
          <el-descriptions-item label="称重 ID">{{ original.weighingId }}</el-descriptions-item>
          <el-descriptions-item label="源事件 ID">{{
            original.sourceEventId
          }}</el-descriptions-item>
          <el-descriptions-item label="SHA-256">{{ original.sha256 }}</el-descriptions-item>
          <el-descriptions-item label="字节数">{{ bytes?.byteLength ?? '—' }}</el-descriptions-item>
        </el-descriptions>
        <pre class="max-h-280px overflow-auto whitespace-pre-wrap break-all">{{ preview }}</pre>
        <el-button
          type="primary"
          :disabled="!bytes"
          v-hasPermi="['sanitation:weighing:original']"
          @click="downloadOriginal"
        >
          下载已校验原件
        </el-button>
      </template>
    </div>
  </Dialog>
</template>

<script setup lang="ts">
import { ref, shallowRef } from 'vue'
import { WeighingApi, type WeighingId, type WeighingOriginal } from '@/api/sanitation/weighing'

const visible = ref(false)
const loading = ref(false)
const error = ref('')
const preview = ref('')
const original = shallowRef<WeighingOriginal>()
const bytes = shallowRef<Uint8Array<ArrayBuffer>>()
let requestNumber = 0

function clear() {
  requestNumber++
  original.value = undefined
  bytes.value = undefined
  error.value = ''
  preview.value = ''
  loading.value = false
}

async function open(id: WeighingId) {
  clear()
  const number = requestNumber
  visible.value = true
  loading.value = true
  try {
    const result = await WeighingApi.original(id)
    const binary = atob(result.originalBase64)
    const decoded = Uint8Array.from(binary, (value) => value.charCodeAt(0))
    const digest = new Uint8Array(await crypto.subtle.digest('SHA-256', decoded))
    const sha = Array.from(digest, (value) => value.toString(16).padStart(2, '0')).join('')
    if (number !== requestNumber || !visible.value) return
    if (sha !== result.sha256.toLowerCase()) {
      error.value = '原件 SHA-256 核验失败'
      return
    }
    bytes.value = decoded
    original.value = result
    preview.value = new TextDecoder().decode(decoded)
  } catch {
    if (number === requestNumber && visible.value) error.value = '无法获取或校验原件'
  } finally {
    if (number === requestNumber) loading.value = false
  }
}

function downloadOriginal() {
  if (!bytes.value || !original.value) return
  const url = URL.createObjectURL(new Blob([bytes.value], { type: 'application/octet-stream' }))
  const link = document.createElement('a')
  link.href = url
  link.download = 'weighing-' + original.value.weighingId + '.bin'
  link.click()
  setTimeout(() => URL.revokeObjectURL(url), 0)
}

defineExpose({ open })
</script>
