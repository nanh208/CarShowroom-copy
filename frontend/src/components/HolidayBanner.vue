<template>
  <div v-if="show" class="hbar" :data-h="effectiveHoliday">
    <div class="hbar-in">
      <span class="hbar-txt">
        <b>{{ meta.icon }}</b>
        <span>{{ text }}</span>
      </span>
      <div class="hbar-acts">
        <router-link to="/promotions" class="hbar-cta">Xem ưu đãi →</router-link>
        <button v-if="holidayEffect" type="button" class="hbar-fx" @click="visitorEffectsPaused = !visitorEffectsPaused">
          {{ visitorEffectsPaused ? 'Bật hiệu ứng' : 'Tắt hiệu ứng' }}
        </button>
        <button type="button" class="hbar-x" aria-label="Ẩn thông báo lễ hội" @click="dismiss">✕</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRoute } from 'vue-router'
import { effectiveHoliday, holidayBanner, holidayEffect, visitorEffectsPaused } from '../stores/theme'
import { getHolidayMeta } from '../holidays'

const route = useRoute()
const dismissed = ref(typeof sessionStorage !== 'undefined' && sessionStorage.getItem('ares_hbar_off') === '1')
const meta = computed(() => getHolidayMeta(effectiveHoliday.value))
const text = computed(() => (holidayBanner.value || '').trim() || meta.value.defaultBanner)
const show = computed(() => !dismissed.value && effectiveHoliday.value !== 'none' && !route.path.startsWith('/admin') && !route.meta.bare)

function dismiss() {
  dismissed.value = true
  try { sessionStorage.setItem('ares_hbar_off', '1') } catch {}
}
</script>

<style scoped>
.hbar {
  position: relative;
  z-index: 95;
  background: linear-gradient(90deg, var(--primary), var(--accent));
  color: #fff;
  font-size: .82rem;
  line-height: 1.35;
}
.hbar[data-h="blackfriday"] { background: linear-gradient(90deg, #18181b, #f97316, #18181b); }
.hbar[data-h="halloween"] { background: linear-gradient(90deg, #311042, #ea580c); }
.hbar[data-h="midautumn"] { background: linear-gradient(90deg, #1e293b, #b45309, #1e293b); }
.hbar-in { max-width: 1440px; margin: 0 auto; padding: 7px 20px; display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; }
.hbar-txt { display: flex; align-items: center; gap: 8px; font-weight: 500; }
.hbar-acts { display: flex; align-items: center; gap: 8px; }
.hbar-cta { color: #fff; background: rgba(255,255,255,.18); padding: 3px 10px; border-radius: 99px; font-weight: 700; font-size: .76rem; white-space: nowrap; }
.hbar-cta:hover { background: rgba(255,255,255,.3); color: #fff; }
.hbar-fx, .hbar-x { border: 1px solid rgba(255,255,255,.35); background: transparent; color: #fff; border-radius: 99px; padding: 2px 9px; font-size: .74rem; cursor: pointer; font-family: inherit; }
.hbar-x { border: none; font-size: .9rem; padding: 2px 6px; }
</style>
