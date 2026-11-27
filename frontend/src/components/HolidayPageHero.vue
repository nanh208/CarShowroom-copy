<template>
  <section v-if="show" class="hphero" :style="bgStyle">
    <HolidayCardFrame variant="hero" />
    <div class="hph-scrim" />
    <div class="hph-body">
      <div class="hph-copy">
        <span class="hph-badge">{{ meta.icon }} {{ badge || meta.name }}</span>
        <h2>{{ title || meta.tagline }}</h2>
        <p>{{ subtitle || meta.defaultBanner }}</p>
      </div>
      <div class="hph-acts">
        <router-link v-if="ctaText && ctaTo" :to="ctaTo" class="hph-btn primary">{{ ctaText }} →</router-link>
        <button type="button" class="hph-btn ai" @click="askAi">✨ Hỏi Trợ lý 3D</button>
      </div>
    </div>
  </section>
</template>

<script setup>
import { computed } from 'vue'
import { effectiveHoliday, holidayDecor, visitorEffectsPaused } from '../stores/theme'
import { getHolidayMeta } from '../holidays'
import HolidayCardFrame from './HolidayCardFrame.vue'

const props = defineProps({
  title: { type: String, default: '' },
  subtitle: { type: String, default: '' },
  badge: { type: String, default: '' },
  ctaText: { type: String, default: '' },
  ctaTo: { type: [String, Object], default: '' },
  aiPrompt: { type: String, default: '' }
})

const meta = computed(() => getHolidayMeta(effectiveHoliday.value))
const show = computed(() => effectiveHoliday.value !== 'none' && holidayDecor.value && !visitorEffectsPaused.value)
const bgStyle = computed(() => effectiveHoliday.value !== 'none'
  ? { backgroundImage: `url('/images/holidays/${effectiveHoliday.value}-banner.jpg')` }
  : {})

function askAi() {
  const prompt = props.aiPrompt || `Gợi ý ưu đãi và sản phẩm ${meta.value.name} nổi bật nhất hiện nay`
  window.dispatchEvent(new CustomEvent('ares:ask-ai', { detail: { prompt } }))
}
</script>

<style scoped>
.hphero {
  position: relative;
  border-radius: 14px;
  overflow: hidden;
  margin-bottom: 24px;
  padding: 26px 28px;
  background-color: var(--primary);
  background-size: cover;
  background-position: center;
  border: 2px solid color-mix(in srgb, var(--accent) 70%, #fde047);
  box-shadow: 0 16px 36px -14px color-mix(in srgb, var(--primary) 45%, transparent);
  color: #fff;
}
.hph-scrim {
  position: absolute;
  inset: 0;
  background: linear-gradient(100deg, rgba(14,15,20,.82) 0%, rgba(14,15,20,.58) 55%, rgba(14,15,20,.45) 100%);
  pointer-events: none;
}
.hph-body {
  position: relative;
  z-index: 4;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 20px;
  flex-wrap: wrap;
}
.hph-copy { max-width: 640px; }
.hph-badge {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 99px;
  background: rgba(255,255,255,.16);
  border: 1px solid rgba(255,255,255,.38);
  font-size: .74rem;
  font-weight: 800;
  letter-spacing: .06em;
  text-transform: uppercase;
  margin-bottom: 8px;
}
.hphero h2 { margin: 0 0 6px; font-size: clamp(1.35rem, 2.5vw, 1.95rem); color: #fff; text-shadow: 0 2px 10px rgba(0,0,0,.55); }
.hphero p { margin: 0; font-size: .92rem; color: rgba(255,255,255,.9); line-height: 1.5; }
.hph-acts { display: flex; gap: 10px; flex-wrap: wrap; }
.hph-btn {
  padding: 9px 16px;
  border-radius: 10px;
  font-size: .84rem;
  font-weight: 700;
  cursor: pointer;
  border: 1.5px solid rgba(255,255,255,.5);
  font-family: inherit;
  text-decoration: none;
  transition: transform .15s ease, background .15s ease;
}
.hph-btn:hover { transform: translateY(-1px); }
.hph-btn.primary { background: var(--primary); color: #fff; border-color: color-mix(in srgb, var(--accent) 60%, #fff); }
.hph-btn.ai { background: rgba(255,255,255,.16); backdrop-filter: blur(4px); color: #fff; }
@media (max-width: 640px) { .hphero { padding: 18px 16px; } }
</style>
