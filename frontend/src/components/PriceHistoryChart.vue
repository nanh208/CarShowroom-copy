<template>
  <div v-if="data && data.points?.length" class="card phcard">
    <div class="phhead">
      <div>
        <b>Lịch sử biến động giá</b>
        <small class="muted">Theo dõi giá bán thực tế tại ARES Toys</small>
      </div>
      <span v-if="data.isLowest90d" class="badge bestpill">✓ Giá tốt nhất 90 ngày</span>
    </div>
    <svg v-if="coords.length" viewBox="0 0 360 96" class="phsvg" role="img" aria-label="Biểu đồ biến động giá">
      <defs>
        <linearGradient id="phGrad" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stop-color="var(--primary)" stop-opacity="0.28" />
          <stop offset="100%" stop-color="var(--primary)" stop-opacity="0.02" />
        </linearGradient>
      </defs>
      <polygon :points="areaPoints" fill="url(#phGrad)" />
      <polyline :points="linePoints" fill="none" stroke="var(--primary)" stroke-width="2.5" stroke-linejoin="round" stroke-linecap="round" />
      <circle v-for="(c, i) in coords" :key="i" :cx="c.x" :cy="c.y" :r="i === coords.length - 1 ? 4.2 : 2.8" :fill="i === coords.length - 1 ? 'var(--primary)' : 'var(--surface)'" stroke="var(--primary)" stroke-width="2">
        <title>{{ vnd(c.price) }} · {{ d(c.recordedAt) }}</title>
      </circle>
    </svg>
    <div class="phstats">
      <span>Thấp nhất: <b>{{ vnd(data.lowestPrice) }}</b></span>
      <span>Hiện tại: <b class="cur">{{ vnd(data.currentPrice) }}</b></span>
      <span>Cao nhất: <b>{{ vnd(data.highestPrice) }}</b></span>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import api from '../api'
import { vnd, d } from '../format'

const props = defineProps({ productId: [Number, String] })
const data = ref(null)

async function load() {
  if (!props.productId) return
  try {
    data.value = (await api.get(`/products/${props.productId}/price-history`)).data
  } catch {
    data.value = null
  }
}
watch(() => props.productId, load, { immediate: true })

const coords = computed(() => {
  const pts = data.value?.points || []
  if (!pts.length) return []
  const prices = pts.map(p => Number(p.price || 0))
  const min = Math.min(...prices), max = Math.max(...prices)
  const span = Math.max(1, max - min)
  const n = Math.max(1, pts.length - 1)
  return pts.map((p, i) => ({
    ...p,
    x: pts.length === 1 ? 180 : 14 + (i / n) * 332,
    y: pts.length === 1 ? 48 : (max === min ? 48 : 78 - ((Number(p.price) - min) / span) * 60)
  }))
})

const linePoints = computed(() => coords.value.map(c => `${c.x.toFixed(1)},${c.y.toFixed(1)}`).join(' '))
const areaPoints = computed(() => {
  if (!coords.value.length) return ''
  const first = coords.value[0], last = coords.value[coords.value.length - 1]
  return `${first.x.toFixed(1)},88 ${linePoints.value} ${last.x.toFixed(1)},88`
})
</script>

<style scoped>
.phcard { padding: 14px 16px; margin-top: 14px; }
.phhead { display: flex; justify-content: space-between; align-items: flex-start; gap: 10px; margin-bottom: 8px; }
.phhead small { display: block; font-size: .78rem; margin-top: 2px; }
.bestpill { background: #16a34a; color: #fff; font-size: .74rem; padding: 4px 8px; border-radius: 6px; white-space: nowrap; }
.phsvg { width: 100%; height: 92px; display: block; }
.phstats { display: flex; justify-content: space-between; gap: 10px; flex-wrap: wrap; font-size: .82rem; padding-top: 6px; border-top: 1px solid var(--border); margin-top: 4px; }
.phstats .cur { color: var(--primary); }
</style>
