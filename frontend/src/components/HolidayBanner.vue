<template>
  <div v-if="show" class="hbar" :data-h="effectiveHoliday" :style="bannerBgStyle">
    <div class="hbar-scrim" />
    <div class="hbar-in">
      <span class="hbar-txt">
        <b class="hbar-ico">{{ meta.icon }}</b>
        <span>{{ text }}</span>
      </span>
      <div class="hbar-acts">
        <router-link to="/promotions" class="hbar-cta">Xem ưu đãi →</router-link>
        <button v-if="holidayEffect || holidayDecor" type="button" class="hbar-fx" @click="visitorEffectsPaused = !visitorEffectsPaused">
          {{ visitorEffectsPaused ? 'Bật trang trí' : 'Tắt trang trí' }}
        </button>
        <button type="button" class="hbar-x" aria-label="Ẩn thông báo lễ hội" @click="dismiss">✕</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRoute } from 'vue-router'
import { effectiveHoliday, holidayBanner, holidayEffect, holidayDecor, visitorEffectsPaused } from '../stores/theme'
import { getHolidayMeta } from '../holidays'

const route = useRoute()
const dismissed = ref(typeof sessionStorage !== 'undefined' && sessionStorage.getItem('ares_hbar_off') === '1')
const meta = computed(() => getHolidayMeta(effectiveHoliday.value))
const text = computed(() => (holidayBanner.value || '').trim() || meta.value.defaultBanner)
const show = computed(() => !dismissed.value && effectiveHoliday.value !== 'none' && effectiveHoliday.value !== 'kitty' && !route.path.startsWith('/admin') && !route.meta.bare)
const bannerBgStyle = computed(() => effectiveHoliday.value !== 'none'
  ? { backgroundImage: `url('/images/holidays/${effectiveHoliday.value}-banner.jpg')` }
  : {})

function dismiss() {
  dismissed.value = true
  try { sessionStorage.setItem('ares_hbar_off', '1') } catch {}
}
</script>

<style scoped>
.hbar {
  position: relative;
  z-index: 95;
  background-color: var(--primary);
  background-size: cover;
  background-position: center;
  color: #fff;
  font-size: .82rem;
  line-height: 1.35;
  border-bottom: 2px solid color-mix(in srgb, var(--accent) 75%, #fde047);
  overflow: hidden;
}
.hbar-scrim {
  position: absolute;
  inset: 0;
  background: linear-gradient(90deg, rgba(15,15,20,.62), rgba(15,15,20,.38), rgba(15,15,20,.62));
  pointer-events: none;
}
.hbar-in {
  position: relative;
  z-index: 1;
  max-width: 1440px;
  margin: 0 auto;
  padding: 8px 20px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}
.hbar-txt { display: flex; align-items: center; gap: 8px; font-weight: 600; text-shadow: 0 1px 4px rgba(0,0,0,.6); }
.hbar-acts { display: flex; align-items: center; gap: 8px; }
.hbar-cta { color: #fff; background: rgba(255,255,255,.2); backdrop-filter: blur(4px); padding: 3px 11px; border-radius: 99px; font-weight: 700; font-size: .76rem; white-space: nowrap; border: 1px solid rgba(255,255,255,.35); }
.hbar-cta:hover { background: rgba(255,255,255,.34); color: #fff; }
.hbar-fx, .hbar-x { border: 1px solid rgba(255,255,255,.4); background: rgba(0,0,0,.22); color: #fff; border-radius: 99px; padding: 2px 9px; font-size: .74rem; cursor: pointer; font-family: inherit; }
.hbar-x { border: none; background: transparent; font-size: .9rem; padding: 2px 6px; }
</style>
