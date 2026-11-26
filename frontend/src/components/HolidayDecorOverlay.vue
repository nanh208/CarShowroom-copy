<template>
  <div v-if="activeHoliday !== 'none' && show" :class="['hdecor', { preview: isPreview }]" :data-h="activeHoliday" aria-hidden="true">
    <!-- TRANG TRÍ MÉP TRÊN -->
    <div v-if="activeHoliday === 'christmas'" class="top-christmas">
      <svg viewBox="0 0 1200 54" preserveAspectRatio="none" class="garland-svg">
        <path d="M0,4 Q150,42 300,6 Q450,42 600,6 Q750,42 900,6 Q1050,42 1200,4" fill="none" stroke="#15803d" stroke-width="5" stroke-linecap="round" />
        <path d="M0,6 Q150,44 300,8 Q450,44 600,8 Q750,44 900,8 Q1050,44 1200,6" fill="none" stroke="#166534" stroke-width="2" stroke-dasharray="6 4" />
      </svg>
      <div class="bulbs">
        <i v-for="n in (isPreview ? 10 : 18)" :key="n" :style="{ animationDelay: (n * 0.14) + 's' }" />
      </div>
    </div>

    <div v-else-if="activeHoliday === 'tet'" class="top-tet">
      <!-- Cành mai vàng góc trái + lồng đèn Phúc -->
      <svg viewBox="0 0 180 110" class="corner-svg tl">
        <path d="M0,12 Q60,24 118,52 M48,24 Q72,48 92,80" fill="none" stroke="#78350f" stroke-width="4" stroke-linecap="round" />
        <circle cx="62" cy="26" r="7" fill="#facc15" /><circle cx="96" cy="40" r="6" fill="#fde047" />
        <circle cx="118" cy="52" r="7" fill="#facc15" /><circle cx="92" cy="78" r="6" fill="#fde047" />
        <circle cx="38" cy="42" r="5" fill="#fb7185" />
      </svg>
      <!-- Cành đào hồng góc phải + lồng đèn Lộc -->
      <svg viewBox="0 0 180 110" class="corner-svg tr">
        <path d="M180,12 Q120,24 62,52 M132,24 Q108,48 88,80" fill="none" stroke="#78350f" stroke-width="4" stroke-linecap="round" />
        <circle cx="118" cy="26" r="7" fill="#fb7185" /><circle cx="84" cy="40" r="6" fill="#f43f5e" />
        <circle cx="62" cy="52" r="7" fill="#fda4af" /><circle cx="88" cy="78" r="6" fill="#fb7185" />
      </svg>
      <div class="lantern l"><span>福</span></div>
      <div class="lantern r"><span>祿</span></div>
    </div>

    <div v-else-if="activeHoliday === 'valentine'" class="top-valentine">
      <svg viewBox="0 0 1200 44" preserveAspectRatio="none" class="garland-svg">
        <path d="M0,2 Q200,32 400,6 Q600,32 800,6 Q1000,32 1200,2" fill="none" stroke="rgba(236,72,153,.55)" stroke-width="2.5" stroke-dasharray="8 6" />
      </svg>
      <div class="hang-hearts">
        <span v-for="n in (isPreview ? 7 : 13)" :key="n" :style="{ animationDelay: (n * 0.25) + 's' }">💗</span>
      </div>
    </div>

    <div v-else-if="activeHoliday === 'midautumn'" class="top-midautumn">
      <div class="moon-orb" />
      <div class="lantern moon l"><span>月</span></div>
      <div class="lantern moon r"><span>圓</span></div>
    </div>

    <div v-else-if="activeHoliday === 'halloween'" class="top-halloween">
      <svg viewBox="0 0 140 120" class="corner-svg tl">
        <g stroke="rgba(255,255,255,.55)" stroke-width="1.4" fill="none">
          <path d="M0,0 L130,28 M0,0 L100,90 M0,0 L28,118" />
          <path d="M40,9 Q28,28 9,40 M76,17 Q56,56 17,76 M112,24 Q82,82 24,112" />
        </g>
        <line x1="92" y1="20" x2="92" y2="70" stroke="rgba(255,255,255,.6)" stroke-width="1.2" class="spider-line" />
        <circle cx="92" cy="74" r="6" fill="#1f1635" class="spider-body" />
      </svg>
      <svg viewBox="0 0 140 120" class="corner-svg tr">
        <g stroke="rgba(255,255,255,.55)" stroke-width="1.4" fill="none">
          <path d="M140,0 L10,28 M140,0 L40,90 M140,0 L112,118" />
          <path d="M100,9 Q112,28 131,40 M64,17 Q84,56 123,76 M28,24 Q58,82 116,112" />
        </g>
      </svg>
    </div>

    <div v-else-if="activeHoliday === 'national'" class="top-national">
      <div class="flags-row">
        <i v-for="n in (isPreview ? 12 : 24)" :key="n" :class="{ star: n % 2 === 0 }" />
      </div>
    </div>

    <div v-else-if="activeHoliday === 'blackfriday'" class="top-bf">
      <span class="hud-corner tl" />
      <span class="hud-corner tr" />
      <span class="hud-tag">⚡ CYBER SHOWROOM</span>
    </div>

    <!-- TRANG TRÍ GÓC DƯỚI NHẸ NHÀNG (DESKTOP) -->
    <div v-if="!isPreview" class="bot-corners">
      <div v-if="activeHoliday === 'christmas'" class="bc bl">🎄🎁</div>
      <div v-else-if="activeHoliday === 'tet'" class="bc bl">🏮🧧</div>
      <div v-else-if="activeHoliday === 'valentine'" class="bc bl">🌹💝</div>
      <div v-else-if="activeHoliday === 'midautumn'" class="bc bl">🏮🥮</div>
      <div v-else-if="activeHoliday === 'halloween'" class="bc bl">🎃🕸️</div>
      <div v-else-if="activeHoliday === 'national'" class="bc bl">🇻🇳🎆</div>
      <div v-else-if="activeHoliday === 'blackfriday'" class="bc bl">⚡🔥</div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { effectiveHoliday, holidayDecor, visitorEffectsPaused } from '../stores/theme'

const props = defineProps({
  previewHoliday: { type: String, default: '' }
})
const isPreview = computed(() => !!props.previewHoliday)
const activeHoliday = computed(() => props.previewHoliday || effectiveHoliday.value)
const show = computed(() => isPreview.value || (holidayDecor.value && !visitorEffectsPaused.value))
</script>

<style scoped>
.hdecor { position: fixed; inset: 0; pointer-events: none; z-index: 64; overflow: hidden; }
.hdecor.preview { position: absolute; z-index: 3; }

.garland-svg { position: absolute; top: 0; left: 0; width: 100%; height: 42px; opacity: .9; }
.hdecor.preview .garland-svg { height: 24px; }

.bulbs { position: absolute; top: 6px; left: 0; right: 0; display: flex; justify-content: space-around; padding: 0 18px; }
.bulbs i {
  width: 9px; height: 13px; border-radius: 50%;
  background: #fde047; box-shadow: 0 0 10px #fde047;
  animation: bulbTwinkle 1.4s infinite alternate;
}
.bulbs i:nth-child(3n) { background: #ef4444; box-shadow: 0 0 10px #ef4444; }
.bulbs i:nth-child(3n+1) { background: #22c55e; box-shadow: 0 0 10px #22c55e; }

.corner-svg { position: absolute; top: 0; width: 160px; height: 100px; opacity: .92; }
.corner-svg.tl { left: 0; }
.corner-svg.tr { right: 0; }
.hdecor.preview .corner-svg { width: 92px; height: 58px; }

.lantern {
  position: absolute; top: 10px; width: 38px; height: 46px; border-radius: 18px;
  background: radial-gradient(circle at 35% 35%, #f87171, #b91c1c);
  border: 2px solid #facc15; color: #fef08a; font-weight: 800; font-size: .9rem;
  display: grid; place-items: center; transform-origin: top center;
  animation: sway 3.4s ease-in-out infinite;
  box-shadow: 0 8px 18px rgba(185, 28, 28, .38);
}
.lantern.moon {
  background: radial-gradient(circle at 35% 35%, #fde047, #d97706);
  color: #78350f;
  box-shadow: 0 8px 18px rgba(217, 119, 6, .42);
}
.lantern::after { content: ''; position: absolute; bottom: -11px; width: 2px; height: 11px; background: #facc15; }
.lantern.l { left: 22px; }
.lantern.r { right: 22px; animation-delay: 1.2s; }
.hdecor.preview .lantern { width: 26px; height: 32px; font-size: .7rem; top: 26px; }

.hang-hearts { position: absolute; top: 4px; left: 0; right: 0; display: flex; justify-content: space-around; font-size: .85rem; }
.hang-hearts span { display: inline-block; animation: floatHeart 2.4s ease-in-out infinite alternate; }

.moon-orb {
  position: absolute; top: 16px; right: 72px; width: 64px; height: 64px; border-radius: 50%;
  background: radial-gradient(circle, rgba(254,240,138,.95), rgba(245,158,11,.28) 65%, transparent 72%);
  opacity: .85;
}
.hdecor.preview .moon-orb { width: 40px; height: 40px; right: 44px; top: 28px; }

.spider-body { animation: spiderBob 2.6s ease-in-out infinite alternate; transform-origin: center; }

.flags-row { position: absolute; top: 0; left: 0; right: 0; display: flex; justify-content: space-between; overflow: hidden; }
.flags-row i {
  width: 0; height: 0;
  border-left: 16px solid transparent; border-right: 16px solid transparent;
  border-top: 22px solid #dc2626;
  filter: drop-shadow(0 2px 3px rgba(0,0,0,.2));
}
.flags-row i.star { border-top-color: #facc15; }

.hud-corner { position: absolute; top: 10px; width: 42px; height: 42px; border-top: 3px solid #f97316; }
.hud-corner.tl { left: 10px; border-left: 3px solid #f97316; }
.hud-corner.tr { right: 10px; border-right: 3px solid #ef4444; border-top-color: #ef4444; }
.hud-tag {
  position: absolute; top: 12px; left: 60px;
  font: 800 .66rem 'Oswald', sans-serif; letter-spacing: .12em;
  color: #fff; background: rgba(24,24,27,.82); border: 1px solid #f97316;
  padding: 2px 8px; border-radius: 4px;
}

.bot-corners .bc {
  position: fixed; left: 14px; bottom: 14px;
  font-size: 1.4rem; padding: 6px 10px; border-radius: 14px;
  background: color-mix(in srgb, var(--surface) 78%, transparent);
  backdrop-filter: blur(6px);
  border: 1px solid color-mix(in srgb, var(--primary) 30%, var(--border));
  box-shadow: 0 8px 20px rgba(0,0,0,.14);
}
@media (max-width: 900px) {
  .bot-corners { display: none; }
  .corner-svg { width: 96px; height: 64px; }
}

@keyframes bulbTwinkle { from { opacity: .45; transform: scale(.85); } to { opacity: 1; transform: scale(1.12); } }
@keyframes sway { 0%, 100% { transform: rotate(-6deg); } 50% { transform: rotate(6deg); } }
@keyframes floatHeart { from { transform: translateY(0) scale(.9); } to { transform: translateY(5px) scale(1.08); } }
@keyframes spiderBob { from { transform: translateY(-6px); } to { transform: translateY(8px); } }
</style>
