<template>
  <div class="dpwrap">
    <button
      type="button"
      class="dptrig"
      :title="`Chế độ ${mode === 'dark' ? 'Tối' : 'Sáng'} & Trợ năng (Shift+D)`"
      :aria-expanded="open"
      aria-label="Hiển thị sáng/tối và trợ năng"
      @click="open = !open"
    >
      <span aria-hidden="true">{{ mode === 'dark' ? '☾' : '☀' }}</span>
    </button>
    <transition name="dp-pop">
      <div v-show="open" class="dppop card" role="dialog" aria-label="Tuỳ chỉnh hiển thị">
        <div class="dphead">
          <b>Hiển thị & Trợ năng</b>
          <kbd class="dpkbd">Shift+D</kbd>
        </div>
        <A11yPanel :show-theme="true" />
        <HolidayMusic />
      </div>
    </transition>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { mode } from '../stores/theme'
import HolidayMusic from './HolidayMusic.vue'
import A11yPanel from './A11yPanel.vue'

const open = ref(false)
const onClick = e => { if (open.value && !e.target.closest('.dpwrap')) open.value = false }
const onKey = e => {
  if (e.key === 'Escape' && open.value) open.value = false
  if (e.shiftKey && !e.ctrlKey && !e.altKey && !e.metaKey && e.key.toLowerCase() === 'd' && !/INPUT|TEXTAREA|SELECT/.test(document.activeElement?.tagName)) {
    e.preventDefault()
    mode.value = mode.value === 'dark' ? 'light' : 'dark'
  }
}
onMounted(() => { document.addEventListener('click', onClick); document.addEventListener('keydown', onKey) })
onUnmounted(() => { document.removeEventListener('click', onClick); document.removeEventListener('keydown', onKey) })
</script>

<style scoped>
.dpwrap { position: relative; display: inline-flex; align-items: center; }
.dptrig { width: 34px; height: 34px; border-radius: 50%; border: 1px solid var(--border); background: var(--surface); color: var(--text); display: grid; place-items: center; cursor: pointer; font-size: 1rem; transition: border-color .15s, transform .15s; }
.dptrig:hover { border-color: var(--primary); transform: translateY(-1px); }
.dppop { position: absolute; right: 0; top: calc(100% + 10px); z-index: 220; width: min(344px, calc(100vw - 24px)); padding: 14px; background: var(--surface); border: 1px solid var(--border); border-radius: 12px; box-shadow: 0 18px 44px rgba(0,0,0,.22); color: var(--text); }
.dphead { display: flex; align-items: center; justify-content: space-between; margin-bottom: 10px; padding-bottom: 8px; border-bottom: 1px solid var(--border); font-size: .88rem; }
.dpkbd { font: 600 .68rem/1 ui-monospace, monospace; padding: 3px 6px; border: 1px solid var(--border); border-radius: 4px; color: var(--muted); }
.dp-pop-enter-active, .dp-pop-leave-active { transition: opacity .15s ease, transform .15s ease; }
.dp-pop-enter-from, .dp-pop-leave-to { opacity: 0; transform: translateY(-4px); }
</style>
