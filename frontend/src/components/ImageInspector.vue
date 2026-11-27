<template>
  <transition name="insp">
    <div v-if="open && images?.length" class="insp-bg" role="dialog" aria-modal="true" :aria-label="title || 'Xem ảnh phóng to'" @click.self="emit('close')">
      <div class="insp-top">
        <div class="insp-title">
          <b>{{ title }}</b>
          <span>{{ idx + 1 }} / {{ images.length }}</span>
        </div>
        <div class="insp-ctrl">
          <button v-for="z in [1, 2, 3]" :key="z" type="button" :class="['zbtn', { on: zoom === z }]" @click="setZoom(z)">{{ z }}x</button>
          <button type="button" class="zbtn close" aria-label="Đóng" @click="emit('close')">✕</button>
        </div>
      </div>

      <div
        class="insp-stage"
        @mousedown="startPan"
        @mousemove="onPan"
        @mouseup="panning = false"
        @mouseleave="panning = false"
      >
        <button v-if="images.length > 1" type="button" class="nav l" aria-label="Ảnh trước" @click="step(-1)">‹</button>
        <img
          :src="images[idx]"
          :alt="title || 'Ảnh sản phẩm'"
          draggable="false"
          class="insp-img"
          :class="{ zoomed: zoom > 1, dragging: panning }"
          :style="{ transform: `translate(${pan.x}px, ${pan.y}px) scale(${zoom})` }"
          @click="zoom === 1 ? setZoom(2) : setZoom(1)"
        />
        <button v-if="images.length > 1" type="button" class="nav r" aria-label="Ảnh sau" @click="step(1)">›</button>
      </div>

      <div v-if="images.length > 1" class="insp-thumbs">
        <button v-for="(u, i) in images" :key="u + i" type="button" :class="['ith', { on: i === idx }]" @click="pick(i)">
          <img :src="u" alt="" />
        </button>
      </div>
    </div>
  </transition>
</template>

<script setup>
import { ref, reactive, watch, onMounted, onUnmounted } from 'vue'

const props = defineProps({
  open: Boolean,
  images: { type: Array, default: () => [] },
  startIndex: { type: Number, default: 0 },
  title: { type: String, default: '' }
})
const emit = defineEmits(['close'])

const idx = ref(0), zoom = ref(1), panning = ref(false)
const pan = reactive({ x: 0, y: 0 })
let origin = { x: 0, y: 0 }

const setZoom = z => { zoom.value = z; if (z === 1) { pan.x = 0; pan.y = 0 } }
const pick = i => { idx.value = i; setZoom(1) }
const step = d => { const n = props.images.length; if (n) pick((idx.value + d + n) % n) }
const startPan = e => { if (zoom.value <= 1) return; panning.value = true; origin = { x: e.clientX - pan.x, y: e.clientY - pan.y } }
const onPan = e => { if (!panning.value) return; pan.x = e.clientX - origin.x; pan.y = e.clientY - origin.y }

watch(() => props.open, v => {
  if (v) {
    idx.value = Math.min(Math.max(0, props.startIndex || 0), Math.max(0, props.images.length - 1))
    setZoom(1)
  }
})

const onKey = e => {
  if (!props.open) return
  if (e.key === 'Escape') emit('close')
  else if (e.key === 'ArrowRight') step(1)
  else if (e.key === 'ArrowLeft') step(-1)
  else if (e.key === '+' || e.key === '=') setZoom(Math.min(3, zoom.value + 1))
  else if (e.key === '-') setZoom(Math.max(1, zoom.value - 1))
}
onMounted(() => document.addEventListener('keydown', onKey))
onUnmounted(() => document.removeEventListener('keydown', onKey))
</script>

<style scoped>
.insp-bg { position: fixed; inset: 0; z-index: 360; background: rgba(8, 10, 14, .94); color: #fff; display: flex; flex-direction: column; }
.insp-top { display: flex; justify-content: space-between; align-items: center; gap: 12px; padding: 14px 20px; border-bottom: 1px solid rgba(255,255,255,.12); }
.insp-title { display: flex; align-items: baseline; gap: 12px; min-width: 0; }
.insp-title b { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.insp-title span { color: rgba(255,255,255,.65); font-size: .85rem; }
.insp-ctrl { display: flex; gap: 6px; }
.zbtn { height: 34px; min-width: 38px; padding: 0 10px; border: 1px solid rgba(255,255,255,.25); background: rgba(255,255,255,.08); color: #fff; border-radius: 6px; cursor: pointer; font-weight: 700; }
.zbtn.on { background: var(--primary); border-color: var(--primary); }
.zbtn.close { margin-left: 8px; }
.insp-stage { flex: 1; position: relative; display: grid; place-items: center; overflow: hidden; padding: 16px; user-select: none; }
.insp-img { max-width: 90vw; max-height: 74vh; object-fit: contain; transition: transform .15s ease-out; cursor: zoom-in; }
.insp-img.zoomed { cursor: grab; }
.insp-img.dragging { cursor: grabbing; transition: none; }
.nav { position: absolute; top: 50%; transform: translateY(-50%); width: 46px; height: 46px; border-radius: 50%; border: 1px solid rgba(255,255,255,.25); background: rgba(0,0,0,.55); color: #fff; font-size: 1.7rem; cursor: pointer; z-index: 2; }
.nav.l { left: 18px; } .nav.r { right: 18px; }
.insp-thumbs { display: flex; gap: 8px; justify-content: center; padding: 12px 16px; border-top: 1px solid rgba(255,255,255,.12); overflow-x: auto; }
.ith { width: 64px; height: 46px; padding: 0; border: 2px solid transparent; border-radius: 6px; overflow: hidden; background: none; cursor: pointer; opacity: .65; flex-shrink: 0; }
.ith.on { border-color: var(--primary); opacity: 1; }
.ith img { width: 100%; height: 100%; object-fit: cover; display: block; }
.insp-enter-active, .insp-leave-active { transition: opacity .18s ease; }
.insp-enter-from, .insp-leave-to { opacity: 0; }
</style>
