<template>
  <el-select
    :model-value="normalizedValue"
    :disabled="disabled"
    :clearable="clearable"
    :placeholder="placeholder"
    :loading="loading"
    :remote-method="remoteSearch"
    :no-data-text="noDataText"
    :no-match-text="noDataText"
    :reserve-keyword="false"
    class="w-full"
    filterable
    maxlength="128"
    remote
    @update:model-value="handleChange"
  >
    <el-option
      v-for="option in visibleOptions"
      :key="optionValue(option)"
      :label="optionLabel(option)"
      :value="optionValue(option)"
    />
  </el-select>
</template>

<script lang="ts" setup>
type RemoteEntityOption = any

const props = withDefaults(
  defineProps<{
    modelValue?: string | number | null
    selectedLabel?: string
    remoteMethod: (keyword: string) => Promise<RemoteEntityOption[]>
    valueKey?: string
    labelKey?: string
    labelFormatter?: (option: RemoteEntityOption) => string
    lettersOnly?: boolean
    disabled?: boolean
    clearable?: boolean
    placeholder?: string
    maxResults?: number
    scopeKey?: string | number | null
  }>(),
  {
    modelValue: '',
    selectedLabel: '',
    valueKey: 'id',
    labelKey: 'name',
    lettersOnly: false,
    disabled: false,
    clearable: true,
    placeholder: '输入至少2个字符搜索',
    maxResults: 10,
    scopeKey: ''
  }
)

const emit = defineEmits<{
  (event: 'update:modelValue', value: string): void
  (event: 'update:selectedLabel', value: string): void
  (event: 'selected', option: RemoteEntityOption): void
  (event: 'cleared'): void
}>()

const options = ref<RemoteEntityOption[]>([])
const loading = ref(false)
const lastQuery = ref<'short' | 'valid'>('short')
let requestSequence = 0

const normalizedValue = computed(() =>
  props.modelValue === null || props.modelValue === undefined ? '' : String(props.modelValue)
)

watch(
  () => props.scopeKey,
  (next, previous) => {
    if (String(next ?? '') !== String(previous ?? '')) invalidateQuery()
  },
  { flush: 'sync' }
)

watch(
  () => normalizedValue.value,
  (next, previous) => {
    if (!next && previous) invalidateQuery()
  },
  { flush: 'sync' }
)

watch(
  () => props.disabled,
  (disabled) => {
    if (disabled) invalidateQuery()
  },
  { flush: 'sync' }
)

onBeforeUnmount(invalidateQuery)

const noDataText = computed(() =>
  lastQuery.value === 'valid'
    ? '暂无匹配数据'
    : props.lettersOnly
      ? '请输入至少2个中文字符或英文字母'
      : '请输入至少2个中文字符、英文字母或数字'
)

const visibleOptions = computed(() => {
  const result = options.value.slice(0, props.maxResults)
  if (
    normalizedValue.value &&
    props.selectedLabel &&
    !result.some((item) => optionValue(item) === normalizedValue.value)
  ) {
    return [
      {
        [props.valueKey]: normalizedValue.value,
        __selectedLabel: props.selectedLabel
      },
      ...result
    ]
  }
  return result
})

function optionValue(option: RemoteEntityOption) {
  const value = option[props.valueKey]
  return value === null || value === undefined ? '' : String(value)
}

function optionLabel(option: RemoteEntityOption) {
  if (option.__selectedLabel !== undefined) {
    return String(option.__selectedLabel)
  }
  if (props.labelFormatter) {
    return String(props.labelFormatter(option) ?? '')
  }
  const value = option[props.labelKey]
  return value === null || value === undefined ? '' : String(value)
}

function meaningfulCharacters(value: string) {
  const matcher = props.lettersOnly ? /\p{L}/u : /[\p{L}\p{N}]/u
  return Array.from(value).filter((character) => matcher.test(character)).length
}

async function remoteSearch(query: string) {
  const keyword = String(query ?? '').trim()
  const sequence = ++requestSequence
  const scope = String(props.scopeKey ?? '')
  if (meaningfulCharacters(keyword) < 2) {
    lastQuery.value = 'short'
    options.value = []
    loading.value = false
    return
  }
  lastQuery.value = 'valid'
  options.value = []
  loading.value = true
  try {
    const rows = await props.remoteMethod(keyword)
    if (sequence === requestSequence && scope === String(props.scopeKey ?? '')) {
      options.value = (rows || []).slice(0, props.maxResults)
    }
  } catch {
    if (sequence === requestSequence && scope === String(props.scopeKey ?? '')) {
      options.value = []
    }
  } finally {
    if (sequence === requestSequence && scope === String(props.scopeKey ?? '')) {
      loading.value = false
    }
  }
}

function invalidateQuery() {
  requestSequence++
  options.value = []
  loading.value = false
  lastQuery.value = 'short'
}

function handleChange(value: unknown) {
  const nextValue = value === null || value === undefined ? '' : String(value)
  emit('update:modelValue', nextValue)
  if (!nextValue) {
    invalidateQuery()
    emit('update:selectedLabel', '')
    emit('cleared')
    return
  }
  const selected = visibleOptions.value.find((option) => optionValue(option) === nextValue)
  if (selected) {
    emit('update:selectedLabel', optionLabel(selected))
    emit('selected', selected)
  }
}
</script>
