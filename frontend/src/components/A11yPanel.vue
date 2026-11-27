<template>
  <div class="a11y" role="group" aria-label="Hiển thị và trợ năng">
    <div class="row-a">
      <span class="lb">Chế độ</span>
      <div class="seg" role="radiogroup" aria-label="Chế độ sáng tối">
        <button type="button" role="radio" :aria-checked="mode === 'light'" :class="{ on: mode === 'light' }" @click="mode = 'light'">☀ Sáng</button>
        <button type="button" role="radio" :aria-checked="mode === 'dark'" :class="{ on: mode === 'dark' }" @click="mode = 'dark'">☾ Tối</button>
      </div>
    </div>
    <div class="row-a">
      <span class="lb">Cỡ chữ</span>
      <div class="seg" role="radiogroup" aria-label="Cỡ chữ">
        <button v-for="(s, i) in FONT_STEPS" :key="s" type="button" role="radio" :aria-checked="fontScale === s" :class="{ on: fontScale === s }" :style="{ fontSize: (0.78 + i * 0.1) + 'rem' }" :aria-label="`Cỡ chữ ${Math.round(s * 100)}%`" @click="fontScale = s">A</button>
      </div>
    </div>
    <label class="row-a sw"><span class="lb">Hiển thị gọn (compact)</span><input type="checkbox" role="switch" :checked="density === 'compact'" @change="density = $event.target.checked ? 'compact' : 'comfy'" /><i aria-hidden="true" /></label>
    <label class="row-a sw"><span class="lb">Tương phản cao</span><input v-model="contrast" type="checkbox" role="switch" /><i aria-hidden="true" /></label>
    <label v-if="assistant3d" class="row-a sw"><span class="lb">Hiển thị model 3D</span><input type="checkbox" role="switch" :checked="!visitorAssistantHidden" @change="visitorAssistantHidden = !$event.target.checked" /><i aria-hidden="true" /></label>
    <div v-if="showTheme" class="row-a"><span class="lb">Giao diện</span><ThemeSwitch /></div>
    <div v-if="showTheme" class="hpick">
      <span class="lb">Giao diện ngày lễ</span>
      <div class="hpick-grid">
        <button
          v-for="h in HOLIDAYS"
          :key="h.key"
          type="button"
          :class="['hpick-btn', { on: effectiveHoliday === h.key }]"
          @click="pickHoliday(h.key)"
        >
          <span>{{ h.icon }}</span>
          <small>{{ shortName(h) }}</small>
        </button>
      </div>
    </div>
  </div>
</template>
<script setup>
import { theme, mode, fontScale, contrast, density, FONT_STEPS, holiday, holidayDecor, visitorEffectsPaused, effectiveHoliday, assistant3d, visitorAssistantHidden } from '../stores/theme'
import { HOLIDAYS } from '../holidays'
import ThemeSwitch from './ThemeSwitch.vue'
defineProps({ showTheme: { type: Boolean, default: false } })

function pickHoliday(key) {
  holiday.value = key
  if (key === 'kitty') theme.value = 'v1'
  if (key !== 'none') {
    holidayDecor.value = true
    visitorEffectsPaused.value = false
  }
}

function shortName(h) {
  switch (h.key) {
    case 'none': return 'Mặc định'
    case 'christmas': return 'Noel'
    case 'tet': return 'Tết'
    case 'spring': return 'Mùa Xuân'
    case 'valentine': return 'Valentine'
    case 'midautumn': return 'Trung Thu'
    case 'halloween': return 'Halloween'
    case 'national': return '2/9'
    case 'kitty': return 'Kitty Racing'
    case 'blackfriday': return 'Black Fri'
    default: return h.name
  }
}
</script>
<style scoped>
.a11y { display: flex; flex-direction: column; gap: 12px; min-width: 240px; }
.row-a { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.lb { font-size: .85rem; font-weight: 600; color: var(--text); }
.seg { display: inline-flex; border: 1px solid var(--border); }
.seg button { min-width: 34px; height: 32px; padding: 0 10px; border: none; background: var(--surface); color: var(--text); font: 600 .8rem/1 inherit; font-family: inherit; cursor: pointer; }
.seg button + button { border-left: 1px solid var(--border); }
.seg button.on { background: var(--accent); color: #fff; }
.sw { cursor: pointer; margin: 0; } .sw input { position: absolute; opacity: 0; width: 1px; height: 1px; }
.sw i { width: 40px; height: 22px; background: var(--tile-2); position: relative; transition: background-color .15s ease-out; flex-shrink: 0; }
.sw i::after { content: ''; position: absolute; top: 3px; left: 3px; width: 16px; height: 16px; background: #fff; transition: transform .15s ease-out; }
.sw input:checked + i { background: var(--accent); } .sw input:checked + i::after { transform: translateX(18px); }
.sw input:focus-visible + i { outline: 2px solid var(--accent); outline-offset: 2px; }
.hpick { display: flex; flex-direction: column; gap: 6px; padding-top: 8px; border-top: 1px solid var(--border); }
.hpick-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 6px; }
.hpick-btn { display: flex; align-items: center; gap: 4px; padding: 5px 6px; border: 1px solid var(--border); border-radius: 6px; background: var(--surface); color: var(--text); cursor: pointer; font-family: inherit; font-size: .72rem; line-height: 1.1; transition: border-color .15s, background .15s; }
.hpick-btn:hover { border-color: var(--primary); }
.hpick-btn.on { background: var(--bronze-soft); border-color: var(--primary); color: var(--primary); font-weight: 700; }
.hpick-btn small { font-size: .7rem; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
</style>
