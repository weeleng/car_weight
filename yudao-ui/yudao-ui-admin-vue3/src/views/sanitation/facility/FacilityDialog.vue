<template>
  <Dialog v-model="visible" :title="data.id ? '编辑末端设施' : '新增末端设施'" width="720px">
    <el-form :model="data" label-width="110px">
      <el-form-item label="项目" required>
        <el-select v-model="data.projectId" filterable :disabled="!!data.id">
          <el-option
            v-for="item in projects"
            :key="item.id"
            :label="String(item.projectName)"
            :value="String(item.id)"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="设施编码" required
        ><el-input v-model="data.code" maxlength="64" :disabled="!!data.id"
      /></el-form-item>
      <el-form-item label="设施名称" required
        ><el-input v-model="data.name" maxlength="256"
      /></el-form-item>
      <el-form-item label="设施类型">
        <el-select v-model="data.type"
          ><el-option v-for="(label, i) in types" :key="i" :value="i" :label="label"
        /></el-select>
      </el-form-item>
      <el-form-item label="运营单位" required
        ><el-input v-model="data.operator" maxlength="256"
      /></el-form-item>
      <el-form-item label="接收类别" required>
        <el-checkbox-group v-model="selected">
          <el-checkbox v-for="[name, bit] in categories" :key="bit" :value="bit">{{
            name
          }}</el-checkbox>
        </el-checkbox-group>
      </el-form-item>
      <el-form-item label="地址" required
        ><el-input v-model="data.address" maxlength="512"
      /></el-form-item>
      <el-form-item label="联系人"
        ><el-input v-model="data.contactName" maxlength="128"
      /></el-form-item>
      <el-form-item label="联系电话"
        ><el-input v-model="data.contactPhone" maxlength="64"
      /></el-form-item>
      <el-form-item label="接收时间"
        ><el-input v-model="data.receivingHours" maxlength="256"
      /></el-form-item>
      <el-form-item label="经纬度">
        <el-input v-model="data.longitude" placeholder="经度" class="!w-40 mr-3" />
        <el-input v-model="data.latitude" placeholder="纬度" class="!w-40" />
      </el-form-item>
      <el-form-item label="状态"
        ><el-switch v-model="enabled" active-text="启用" inactive-text="停用"
      /></el-form-item>
      <el-form-item label="备注"
        ><el-input v-model="data.remark" maxlength="512" type="textarea"
      /></el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="save">保存</el-button>
    </template>
  </Dialog>
</template>

<script setup lang="ts">
import { FacilityApi, type Facility, type FacilityInput } from '@/api/sanitation/facility'
import { ArchiveApi, type ArchiveRow } from '@/api/sanitation/project'
const types = ['中转站', '厨余处理', '焚烧', '其他']
const categories = [
  ['其他', 1],
  ['厨余', 2],
  ['可回收', 4],
  ['有害', 8]
] as const
const blank = (): FacilityInput => ({
  projectId: '',
  code: '',
  name: '',
  type: 0,
  operator: '',
  mask: 0,
  address: '',
  status: 0
})
const data = ref<FacilityInput>(blank())
const selected = ref<number[]>([])
const projects = ref<ArchiveRow[]>([])
const enabled = ref(true)
const saving = ref(false)
const visible = ref(false)
const message = useMessage()
const emit = defineEmits<{ saved: [] }>()
async function open(row?: Facility) {
  data.value = row
    ? {
        id: row.id,
        projectId: row.projectId,
        expectedVersion: row.version,
        code: row.facilityCode,
        name: row.facilityName,
        type: row.facilityType,
        operator: row.operatorName,
        mask: row.wasteMask,
        address: row.address,
        contactName: row.contactName,
        contactPhone: row.contactPhone,
        receivingHours: row.receivingHours,
        longitude: row.longitude,
        latitude: row.latitude,
        remark: row.remark,
        status: row.status
      }
    : blank()
  enabled.value = !data.value.status
  selected.value = categories
    .filter(([, bit]) => (data.value.mask & bit) !== 0)
    .map(([, bit]) => bit)
  visible.value = true
  projects.value = (await ArchiveApi.page({ pageNo: 1, pageSize: 100 })).list
}
async function save() {
  if (
    !data.value.projectId ||
    !data.value.code ||
    !data.value.name.trim() ||
    !data.value.operator.trim() ||
    !data.value.address.trim() ||
    !selected.value.length
  ) {
    message.warning('请填写项目、设施资料及接收类别')
    return
  }
  saving.value = true
  try {
    const mask = selected.value.reduce((sum, bit) => sum | bit, 0)
    await FacilityApi.save({
      ...data.value,
      mask,
      status: enabled.value ? 0 : 1,
      longitude: data.value.longitude || undefined,
      latitude: data.value.latitude || undefined
    })
    visible.value = false
    emit('saved')
  } finally {
    saving.value = false
  }
}
defineExpose({ open })
</script>
