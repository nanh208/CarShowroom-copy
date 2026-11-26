<template>
  <div v-if="ordered.length >= 2" class="card bcwrap">
    <div class="bchead">
      <b>Biểu đồ leo thang giá đấu</b>
      <small class="muted">{{ ordered.length }} lượt gần nhất</small>
    </div>
    <svg viewBox="0 0 360 110" class="bcsv" role="img" aria-label="Biểu đồ lịch sử giá đấu">
      <polyline :points="linePoints" fill="none" stroke="var(--primary)" stroke-width="2.5" stroke-linejoin="round" stroke-linecap="round" />
      <circle v-for="(c, i) in coords" :key="i" :cx="c.x" :cy="c.y" :r="i === coords.length - 1 ? 4.5 : 3" :fill="i === coords.length - 1 ? 'var(--primary)' : 'var(--surface)'" stroke="var(--primary)" stroke-width="2">
        <title>{{ c.bidderName }}: {{ vnd(c.amount) }}</title>
      </circle>
    </svg>
    <div class="bcrange small muted">
      <span>Khởi điểm trong biểu đồ: <b>{{ vnd(minVal) }}</b></span>
      <span>Hiện tại: <b style="color:var(--primary)">{{ vnd(maxVal) }}</b></span>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { vnd } from '../format'

const props = defineProps({ bids: { type: Array, default: () => [] } })
const ordered = computed(() => [...(props.bids || [])].reverse())
const minVal = computed(() => ordered.value.reduce((m, b) => Math.min(m, b.amount), ordered.value[0]?.amount || 0))
const maxVal = computed(() => ordered.value.reduce((m, b) => Math.max(m, b.amount), 0))

const coords = computed(() => {
  const list = ordered.value
  if (!list.length) return []
  const span = Math.max(1, maxVal.value - minVal.value)
  const n = Math.max(1, list.length - 1)
  return list.map((b, i) => ({
    ...b,
    x: 14 + (i / n) * 332,
    y: maxVal.value === minVal.value ? 55 : 90 - ((b.amount - minVal.value) / span) * 70
  }))
})
const linePoints = computed(() => coords.value.map(c => `${c.x.toFixed(1)},${c.y.toFixed(1)}`).join(' '))
</script>

<style scoped>
.bcwrap { padding: 14px 16px; margin-top: 16px; }
.bchead { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; }
.bcsv { width: 100%; height: 105px; display: block; }
.bcrange { display: flex; justify-content: space-between; padding-top: 6px; border-top: 1px solid var(--border); }
</style>
