<template>
  <Dialog v-model="visible" :title="copy ? '复制收运计划' : row ? '编辑收运计划' : '新建收运计划'">
    <el-form ref="form" :model="data" label-width="100px" :rules="rules">
      <el-form-item label="项目编号" prop="projectId">
        <el-input v-model="data.projectId" :disabled="!!row" />
      </el-form-item>
      <el-form-item label="计划名称" prop="name">
        <el-input v-model="data.name" maxlength="128" :disabled="copy" />
      </el-form-item>
      <el-form-item label="作业日期" prop="workDate">
        <el-date-picker
          v-model="data.workDate"
          type="date"
          value-format="YYYY-MM-DD"
          :disabled="!!row && !copy"
        />
      </el-form-item>
      <el-form-item label="类型">
        <el-select v-model="data.type" :disabled="copy">
          <el-option v-for="(label, i) in kindLabels" :key="i" :value="i" :label="label" />
        </el-select>
      </el-form-item>
      <el-form-item v-if="!copy" label="备注">
        <el-input v-model="data.remark" maxlength="512" />
      </el-form-item>
      <el-form-item v-if="row && !copy" label="修改原因" prop="reason">
        <el-input v-model="data.reason" maxlength="512" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="submit">确认</el-button>
    </template>
  </Dialog>
</template>

<script setup lang="ts">
import type { FormInstance } from 'element-plus'
import { CollectionApi, type Plan } from '@/api/sanitation/collection'
import { businessDate, command, kindLabels, kinds } from './labels'

const visible = ref(false)
const saving = ref(false)
const row = ref<Plan>()
const copy = ref(false)
const form = ref<FormInstance>()
const data = reactive({ projectId: '', name: '', workDate: '', type: 0, remark: '', reason: '' })
const rules = {
  projectId: [{ required: true, pattern: /^[1-9]\d*$/, message: '请输入有效项目编号' }],
  name: [{ required: true, message: '请输入计划名称' }],
  workDate: [{ required: true, message: '请选择作业日期' }],
  reason: [{ required: true, message: '请输入修改原因' }]
}
const emit = defineEmits<{ saved: [] }>()
function open(plan?: Plan, cloning = false) {
  row.value = plan
  copy.value = cloning
  Object.assign(data, {
    projectId: plan?.projectId ?? '',
    name: plan?.name ?? '',
    workDate: plan?.workDate ?? businessDate(),
    type: plan?.type ?? 0,
    remark: plan?.remark ?? '',
    reason: ''
  })
  visible.value = true
}
async function submit() {
  await form.value?.validate()
  saving.value = true
  try {
    const meta = command({
      projectId: data.projectId,
      id: row.value?.id,
      version: row.value?.version
    })
    if (copy.value) {
      await CollectionApi.planAction('copy', { ...meta, workDate: data.workDate })
    } else {
      await CollectionApi.savePlan({
        ...meta,
        name: data.name,
        workDate: data.workDate,
        type: kinds[data.type],
        remark: data.remark,
        reason: data.reason
      })
    }
    visible.value = false
    emit('saved')
  } finally {
    saving.value = false
  }
}
defineExpose({ open })
</script>
