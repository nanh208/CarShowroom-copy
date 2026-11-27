<template>
  <transition name="btt">
    <button
      v-if="show"
      type="button"
      class="btt"
      aria-label="Lên đầu trang"
      title="Lên đầu trang"
      @click="top"
    >
      <svg viewBox="0 0 40 40" class="ring" aria-hidden="true">
        <circle cx="20" cy="20" r="17" class="track" />
        <circle cx="20" cy="20" r="17" class="prog" :style="{ strokeDashoffset: dashOffset }" />
      </svg>
      <span class="arr" aria-hidden="true">↑</span>
    </button>
  </transition>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'

const show = ref(false)
const pct = ref(0)
const CIRC = 2 * Math.PI * 17
const dashOffset = computed(() => CIRC * (1 - Math.min(1, Math.max(0, pct.value))))

const onScroll = () => {
  const y = window.scrollY || 0
  const max = Math.max(1, document.documentElement.scrollHeight - window.innerHeight)
  show.value = y > 400
  pct.value = y / max
}
const top = () => {
  const reduced = typeof matchMedia !== 'undefined' && matchMedia('(prefers-reduced-motion: reduce)').matches
  window.scrollTo({ top: 0, behavior: reduced ? 'auto' : 'smooth' })
}
onMounted(() => { window.addEventListener('scroll', onScroll, { passive: true }); onScroll() })
onUnmounted(() => window.removeEventListener('scroll', onScroll))
</script>

<style scoped>
.btt {
  position: fixed;
  right: 16px;
  bottom: 16px;
  z-index: 95;
  width: 40px;
  height: 40px;
  border-radius: 50%;
  border: 1px solid var(--border);
  background: var(--surface);
  color: var(--text);
  box-shadow: 0 8px 24px rgba(0, 0, 0, .18);
  cursor: pointer;
  display: grid;
  place-items: center;
  padding: 0;
}
.btt:hover { border-color: var(--primary); color: var(--primary); }
.ring { position: absolute; inset: 0; width: 40px; height: 40px; transform: rotate(-90deg); }
.track { fill: none; stroke: var(--border); stroke-width: 2.4; }
.prog { fill: none; stroke: var(--primary); stroke-width: 2.6; stroke-dasharray: 106.814; stroke-linecap: round; transition: stroke-dashoffset .08s linear; }
.arr { position: relative; font-weight: 800; font-size: .95rem; line-height: 1; }
.btt-enter-active, .btt-leave-active { transition: opacity .18s ease, transform .18s ease; }
.btt-enter-from, .btt-leave-to { opacity: 0; transform: translateY(8px); }
@media (max-width: 899px) { .btt { bottom: 76px; right: 14px; } }
@media (prefers-reduced-motion: reduce) { .prog, .btt-enter-active, .btt-leave-active { transition: none; } }
</style>
