<template>
  <section class="track-trace">
    <p>经纬度示意，无底图，角度差不表示实际距离</p>
    <el-empty v-if="!points.length" description="当前时间范围内无有效定位" />
    <template v-else>
      <canvas ref="surface" width="800" height="310" role="img" aria-label="本地经纬度轨迹示意" />
      <div class="track-controls">
        <el-button @click="toggle">{{ playing ? '暂停' : '回放' }}</el-button>
        <el-slider v-model="position" :min="1" :max="points.length" :disabled="points.length <= 1" />
      </div>
      <div>
        第 {{ position }} / {{ points.length }} 点 · {{ trackSources[current?.sourceKind ?? 0] }}
        · {{ shanghaiTime(current?.capturedAt) }}（上海）
      </div>
    </template>
  </section>
</template>

<script setup lang="ts">
import { shanghaiTime, trackSources, type TrackPoint } from '@/api/sanitation/track'

const props = defineProps<{ points: TrackPoint[] }>()
const surface = ref<HTMLCanvasElement>()
const position = ref(1)
const current = computed(() => props.points[position.value - 1])
const playing = ref(false)
let timer: ReturnType<typeof setInterval> | undefined
const colors = ['#00779c', '#24784b', '#a45b06']

function stop() {
  if (timer !== undefined) clearInterval(timer)
  timer = undefined
  playing.value = false
}

function toggle() {
  if (playing.value) return stop()
  if (props.points.length < 2) return
  if (position.value >= props.points.length) position.value = 1
  playing.value = true
  timer = setInterval(() => {
    if (position.value < props.points.length) position.value++
    else stop()
  }, 260)
}

function render() {
  const canvas = surface.value
  if (!canvas) return
  const ctx = canvas.getContext('2d')
  if (!ctx) return
  const pts = props.points
  const { width, height } = canvas
  ctx.clearRect(0, 0, width, height)
  if (!pts.length) return
  const xy = pts.map(p => [Number(p.longitude), Number(p.latitude)])
  const lx = xy.map(p => p[0]), ly = xy.map(p => p[1])
  const xmin = Math.min(...lx), xmax = Math.max(...lx)
  const ymin = Math.min(...ly), ymax = Math.max(...ly)
  const x = (v: number) => xmax === xmin ? width / 2 : 28 + (v - xmin) / (xmax - xmin) * (width - 56)
  const y = (v: number) => ymax === ymin ? height / 2 : height - 28 - (v - ymin) / (ymax - ymin) * (height - 56)
  ctx.strokeStyle = '#b8cbd4'
  ctx.strokeRect(22, 22, width - 44, height - 44)
  for (let i = 0; i < position.value; i++) {
    const point = pts[i]
    if (!point) break
    const [lon, lat] = xy[i]
    const previous = pts[i - 1]
    ctx.strokeStyle = ctx.fillStyle = colors[point.sourceKind] ?? colors[0]
    if (previous && previous.sourceKind === point.sourceKind && previous.historyId === point.historyId &&
        Date.parse(point.capturedAt) - Date.parse(previous.capturedAt) <= 180_000) {
      ctx.beginPath()
      ctx.moveTo(x(xy[i - 1][0]), y(xy[i - 1][1]))
      ctx.lineTo(x(lon), y(lat))
      ctx.stroke()
    }
    ctx.beginPath()
    ctx.arc(x(lon), y(lat), i === position.value - 1 ? 5 : 2.6, 0, Math.PI * 2)
    ctx.fill()
  }
}

watch(() => props.points, () => {
  stop()
  position.value = Math.max(1, props.points.length)
}, { immediate: true })
watch([position, () => props.points, surface], render, { flush: 'post' })
onBeforeUnmount(stop)
</script>

<style scoped>
.track-trace canvas { width: 100%; max-width: 800px; background: #f9fcfd; border: 1px solid #e3edf1; }
.track-controls { display: flex; align-items: center; gap: 16px; max-width: 800px; margin: 12px 0; }
</style>
