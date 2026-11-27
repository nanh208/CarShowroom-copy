<template>
  <div v-if="artwork" class="holiday-artwork" :class="'at-' + placement" :style="{ '--holiday-art': artwork }" aria-hidden="true" />
</template>

<script setup>
import { computed } from 'vue'
import { effectiveHoliday, holidayDecor, mode, theme, visitorEffectsPaused } from '../stores/theme'
import { getHolidayShowcase } from '../holidays'

const props = defineProps({
  placement: { type: String, required: true },
  previewShowcase: { type: String, default: '' }
})

const artwork = computed(() => {
  if (props.placement !== 'preview' && (theme.value !== 'v1' || !holidayDecor.value || visitorEffectsPaused.value)) return ''
  const showcase = props.placement === 'preview'
    ? props.previewShowcase
    : getHolidayShowcase(effectiveHoliday.value, mode.value)
  return showcase ? `url('${showcase.replace('-showcase.jpg', '-art.jpg')}')` : ''
})
</script>

<style scoped>
.holiday-artwork {
  position: absolute;
  inset: 0;
  overflow: hidden;
  pointer-events: none;
}
.holiday-artwork::before, .holiday-artwork::after {
  content: '';
  position: absolute;
  top: 0;
  background-image: var(--holiday-art);
  background-repeat: no-repeat;
}
.holiday-artwork::before {
  left: 0;
  mask-image: linear-gradient(90deg, black 48%, transparent);
}
.holiday-artwork::after {
  right: 0;
  mask-image: linear-gradient(270deg, black 48%, transparent);
}
.at-header::before, .at-header::after {
  width: clamp(0px, calc((100vw - 1380px) / 2), 140px);
  height: 100%;
  background-size: 200% 733.333%;
  z-index: 0;
}
.at-preview::before, .at-preview::after {
  width: clamp(26px, (100vw - 1280px) / 2, 150px);
  height: 100%;
  background-size: 200% 733.333%;
}
.at-header::before, .at-preview::before { background-position: left top; }
.at-header::after, .at-preview::after { background-position: right top; }
.at-preview::before, .at-preview::after { width: 15%; height: 32px; z-index: 5; }
.at-content::before, .at-content::after, .at-footer::before, .at-footer::after {
  width: clamp(20px, (100vw - 1480px) / 2, 142px);
  height: min(100%, calc(clamp(20px, (100vw - 1480px) / 2, 142px) * 3.1));
  background-size: 200% 115.789%;
  mask-composite: intersect;
}
.at-content::before, .at-footer::before {
  background-position: left bottom;
  mask-image: linear-gradient(90deg, black 46%, transparent), linear-gradient(180deg, black 72%, transparent);
}
.at-content::after, .at-footer::after {
  background-position: right bottom;
  mask-image: linear-gradient(270deg, black 46%, transparent), linear-gradient(180deg, black 72%, transparent);
}
.at-content { height: 380px; }
html[data-holiday="national"] .at-content::before,
html[data-holiday="national"] .at-content::after {
  width: clamp(34px, (100vw - 1410px) / 2, 202px);
  height: clamp(26px, (100vw - 1410px) / 3.5, 115px);
}
.at-footer::before, .at-footer::after { opacity: .6; }
@media (max-width: 650px) {
  .at-header, .at-footer { display: none; }
  .at-content::before, .at-content::after { width: 14px; height: 180px; }
}
</style>
