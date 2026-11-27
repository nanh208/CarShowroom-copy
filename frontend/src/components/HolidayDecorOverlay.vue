<template>
  <div v-if="activeHoliday !== 'none' && show" :class="['hdecor', { preview: isPreview }]" :data-h="activeHoliday" aria-hidden="true">
    <!-- ==================== 1. GIÁNG SINH / NOEL ==================== -->
    <template v-if="activeHoliday === 'christmas'">
      <svg class="top-garland" viewBox="0 0 1200 100" preserveAspectRatio="none">
        <defs>
          <radialGradient :id="`${uid}-red`" cx="35%" cy="30%">
            <stop offset="0%" stop-color="#fca5a5" /><stop offset="45%" stop-color="#dc2626" /><stop offset="100%" stop-color="#7f1d1d" />
          </radialGradient>
          <radialGradient :id="`${uid}-gold`" cx="35%" cy="30%">
            <stop offset="0%" stop-color="#fef9c3" /><stop offset="50%" stop-color="#eab308" /><stop offset="100%" stop-color="#854d0e" />
          </radialGradient>
          <radialGradient :id="`${uid}-glow`" cx="50%" cy="50%">
            <stop offset="0%" stop-color="#fef08a" stop-opacity="0.95" /><stop offset="100%" stop-color="#f59e0b" stop-opacity="0" />
          </radialGradient>
        </defs>
        <g v-for="n in 12" :key="'b'+n" :transform="`translate(${(n-1)*100},0)`">
          <path d="M-8,0 Q25,40 50,16 Q75,40 108,0 Z" fill="#064e3b" />
          <path d="M0,0 Q22,30 48,12 Q74,30 100,0 Z" fill="#15803d" opacity="0.9" />
          <path d="M12,16 Q24,22 34,17" fill="none" stroke="#ffffff" stroke-width="2.2" stroke-linecap="round" opacity="0.85" />
          <path d="M66,16 Q78,22 88,17" fill="none" stroke="#ffffff" stroke-width="2.2" stroke-linecap="round" opacity="0.85" />
        </g>
        <g v-for="(orn, oi) in XMAS_ORNAMENTS" :key="'o'+oi">
          <line :x1="orn.x" y1="16" :x2="orn.x" :y2="orn.y" stroke="#facc15" stroke-width="1.5" />
          <circle :cx="orn.x" :cy="orn.y + orn.r" :r="orn.r" :fill="orn.red ? `url(#${uid}-red)` : `url(#${uid}-gold)`" stroke="#fef08a" stroke-width="1" />
        </g>
        <g v-for="l in 16" :key="'l'+l" class="led-pulse" :style="{ animationDelay: (l * 0.16) + 's' }">
          <circle :cx="l*72 - 20" :cy="20 + (l%2)*9" r="12" :fill="`url(#${uid}-glow)`" />
          <circle :cx="l*72 - 20" :cy="20 + (l%2)*9" r="3.6" fill="#fef08a" />
        </g>
      </svg>

      <template v-if="!isPreview">
        <div v-for="side in ['left','right']" :key="'xs'+side" :class="['side-rail', side, 'xmas-rail']">
          <div class="rail-wire" /><span class="rail-badge">❄ NOEL SALE</span><i class="rail-orb r" /><i class="rail-orb g" />
        </div>
        <!-- Người tuyết & cây thông tuyết góc dưới trái như mockup #1 -->
        <svg class="corner-scene bl" viewBox="0 0 180 180">
          <ellipse cx="82" cy="168" rx="82" ry="16" fill="#f8fafc" stroke="#cbd5e1" stroke-width="1.5" />
          <circle cx="52" cy="142" r="22" fill="#ffffff" stroke="#cbd5e1" stroke-width="1.4" />
          <circle cx="52" cy="112" r="16" fill="#ffffff" stroke="#cbd5e1" stroke-width="1.4" />
          <rect x="40" y="90" width="24" height="10" rx="2" fill="#1e293b" />
          <rect x="35" y="98" width="34" height="4" rx="1.5" fill="#1e293b" />
          <circle cx="47" cy="109" r="2" fill="#1e293b" /><circle cx="57" cy="109" r="2" fill="#1e293b" />
          <polygon points="52,113 64,115 52,117" fill="#f97316" />
          <path d="M38,124 Q52,130 66,124" fill="none" stroke="#dc2626" stroke-width="5.5" stroke-linecap="round" />
          <polygon points="94,148 124,90 154,148" fill="#14532d" />
          <polygon points="100,118 124,68 148,118" fill="#15803d" />
          <polygon points="108,88 124,48 140,88" fill="#16a34a" />
          <polygon points="124,34 126.5,41 134,41 128,45.5 130,53 124,48.5 118,53 120,45.5 114,41 121.5,41" fill="#facc15" />
          <rect x="78" y="142" width="26" height="22" rx="3" fill="#dc2626" stroke="#7f1d1d" stroke-width="1.2" />
          <rect x="88" y="142" width="5" height="22" fill="#facc15" />
        </svg>
      </template>
    </template>

    <!-- ==================== 2. TẾT NGUYÊN ĐÁN ==================== -->
    <template v-else-if="activeHoliday === 'tet'">
      <svg class="corner-top tl" viewBox="0 0 260 150">
        <path d="M0,18 Q74,26 154,58 Q192,74 226,96 M70,32 Q108,64 134,108" fill="none" stroke="#78350f" stroke-width="5" stroke-linecap="round" />
        <g v-for="(f, fi) in TET_MAI" :key="'tm'+fi" :transform="`translate(${f.x},${f.y}) scale(${f.s})`">
          <circle v-for="k in 5" :key="k" :cx="Math.cos(k*1.256)*6.5" :cy="Math.sin(k*1.256)*6.5" r="5" fill="#facc15" stroke="#eab308" stroke-width="0.7" />
          <circle cx="0" cy="0" r="3" fill="#dc2626" />
        </g>
        <g class="sway" transform="translate(46,24)">
          <line x1="0" y1="0" x2="0" y2="16" stroke="#facc15" stroke-width="2" />
          <ellipse cx="0" cy="36" rx="18" ry="20" fill="#dc2626" stroke="#facc15" stroke-width="2" />
          <text x="0" y="41" text-anchor="middle" fill="#fef08a" font-size="14" font-weight="800">福</text>
          <path d="M-5,56 L-7,74 M0,56 L0,78 M5,56 L7,74" stroke="#facc15" stroke-width="1.8" />
        </g>
      </svg>

      <svg class="corner-top tr" viewBox="0 0 260 150">
        <path d="M260,18 Q186,26 106,58 Q68,74 34,96 M190,32 Q152,64 126,108" fill="none" stroke="#78350f" stroke-width="5" stroke-linecap="round" />
        <g v-for="(f, fi) in TET_MAI" :key="'td'+fi" :transform="`translate(${260 - f.x},${f.y}) scale(${f.s})`">
          <circle v-for="k in 5" :key="k" :cx="Math.cos(k*1.256)*6.5" :cy="Math.sin(k*1.256)*6.5" r="5" fill="#facc15" stroke="#eab308" stroke-width="0.7" />
          <circle cx="0" cy="0" r="3" fill="#dc2626" />
        </g>
        <g class="sway" transform="translate(214,24)">
          <line x1="0" y1="0" x2="0" y2="16" stroke="#facc15" stroke-width="2" />
          <ellipse cx="0" cy="36" rx="18" ry="20" fill="#dc2626" stroke="#facc15" stroke-width="2" />
          <text x="0" y="41" text-anchor="middle" fill="#fef08a" font-size="14" font-weight="800">祿</text>
          <path d="M-5,56 L-7,74 M0,56 L0,78 M5,56 L7,74" stroke="#facc15" stroke-width="1.8" />
        </g>
      </svg>

      <template v-if="!isPreview">
        <div class="tet-scroll left">
          <i class="cap top" /><div class="scroll-body"><span>CHÚC</span><span>MỪNG</span><span>NĂM</span><span>MỚI</span></div><i class="cap bot" /><i class="tassel" />
        </div>
        <div class="tet-scroll right">
          <i class="cap top" /><div class="scroll-body"><span>VẠN</span><span>SỰ</span><span>NHƯ</span><span>Ý</span></div><i class="cap bot" /><i class="tassel" />
        </div>
        <svg class="corner-scene bl" viewBox="0 0 170 160">
          <polygon points="44,116 96,116 88,148 52,148" fill="#b91c1c" stroke="#facc15" stroke-width="2" />
          <path d="M70,116 Q56,74 36,52 M70,104 Q88,68 106,48 M70,92 L70,38" fill="none" stroke="#78350f" stroke-width="4" stroke-linecap="round" />
          <circle cx="36" cy="52" r="8" fill="#facc15" /><circle cx="70" cy="38" r="9" fill="#fde047" /><circle cx="106" cy="48" r="8" fill="#facc15" />
          <rect x="104" y="114" width="26" height="36" rx="3" fill="#dc2626" stroke="#facc15" stroke-width="1.6" />
          <circle cx="117" cy="128" r="5" fill="#facc15" />
        </svg>
      </template>
    </template>

    <!-- ==================== 3. MÙA XUÂN / HOA ĐÀO ==================== -->
    <template v-else-if="activeHoliday === 'spring'">
      <svg class="corner-top tl" viewBox="0 0 260 150">
        <path d="M0,18 Q74,26 154,58 Q192,74 226,96 M70,32 Q108,64 134,108" fill="none" stroke="#7c2d52" stroke-width="4.5" stroke-linecap="round" />
        <g v-for="(f, fi) in TET_DAO" :key="'sd1'+fi" :transform="`translate(${260 - f.x},${f.y}) scale(${f.s})`">
          <circle v-for="k in 5" :key="k" :cx="Math.cos(k*1.256)*6.5" :cy="Math.sin(k*1.256)*6.5" r="5" fill="#fbcfe8" stroke="#f472b6" stroke-width="0.7" />
          <circle cx="0" cy="0" r="2.8" fill="#be185d" />
        </g>
        <g class="sway" transform="translate(46,24)">
          <line x1="0" y1="0" x2="0" y2="16" stroke="#f59e0b" stroke-width="1.8" />
          <ellipse cx="0" cy="36" rx="16" ry="20" fill="#fbcfe8" stroke="#f59e0b" stroke-width="1.6" />
          <path d="M-4,56 L-5,72 M0,56 L0,76 M4,56 L5,72" stroke="#f59e0b" stroke-width="1.6" />
        </g>
      </svg>

      <svg class="corner-top tr" viewBox="0 0 260 150">
        <path d="M260,18 Q186,26 106,58 Q68,74 34,96 M190,32 Q152,64 126,108" fill="none" stroke="#7c2d52" stroke-width="4.5" stroke-linecap="round" />
        <g v-for="(f, fi) in TET_DAO" :key="'sd2'+fi" :transform="`translate(${f.x},${f.y}) scale(${f.s})`">
          <circle v-for="k in 5" :key="k" :cx="Math.cos(k*1.256)*6.5" :cy="Math.sin(k*1.256)*6.5" r="5" fill="#fbcfe8" stroke="#f472b6" stroke-width="0.7" />
          <circle cx="0" cy="0" r="2.8" fill="#be185d" />
        </g>
        <g class="sway" transform="translate(214,24)">
          <line x1="0" y1="0" x2="0" y2="16" stroke="#f59e0b" stroke-width="1.8" />
          <ellipse cx="0" cy="36" rx="16" ry="20" fill="#fbcfe8" stroke="#f59e0b" stroke-width="1.6" />
          <path d="M-4,56 L-5,72 M0,56 L0,76 M4,56 L5,72" stroke="#f59e0b" stroke-width="1.6" />
        </g>
      </svg>

      <template v-if="!isPreview">
        <div v-for="side in ['left','right']" :key="'sps'+side" :class="['side-rail', side, 'spring-rail']">
          <div class="rail-wire" /><span class="rail-badge">🌸 SẮC XUÂN</span>
        </div>
        <svg class="corner-scene bl" viewBox="0 0 170 150">
          <path d="M12,150 Q48,108 92,92" fill="none" stroke="#7c2d52" stroke-width="4" stroke-linecap="round" />
          <circle cx="34" cy="126" r="10" fill="#fbcfe8" stroke="#f472b6" /><circle cx="62" cy="108" r="12" fill="#f9a8d4" stroke="#ec4899" /><circle cx="92" cy="92" r="10" fill="#fbcfe8" stroke="#f472b6" />
        </svg>
      </template>
    </template>

    <!-- ==================== 4. VALENTINE 14/2 ==================== -->
    <template v-else-if="activeHoliday === 'valentine'">
      <svg class="top-garland" viewBox="0 0 1200 84" preserveAspectRatio="none">
        <path d="M0,10 Q150,44 300,14 Q450,44 600,14 Q750,44 900,14 Q1050,44 1200,10" fill="none" stroke="#f43f5e" stroke-width="2.6" stroke-dasharray="10 6" />
        <g v-for="n in 11" :key="'vh'+n" :transform="`translate(${n*100}, 26)`">
          <path d="M0,15 C-13,2 -13,-9 -5,-9 C0,-9 0,-4 0,-4 C0,-4 0,-9 5,-9 C13,-9 13,2 0,15 Z" fill="#ec4899" stroke="#fbcfe8" stroke-width="1.3" />
        </g>
      </svg>
      <template v-if="!isPreview">
        <div v-for="side in ['left','right']" :key="'vs'+side" :class="['side-rail', side, 'val-rail']">
          <div class="rail-wire" /><span class="rail-badge">14 · 02 LOVE</span>
        </div>
        <svg class="corner-scene bl" viewBox="0 0 160 150">
          <circle cx="42" cy="124" r="16" fill="#be123c" /><circle cx="68" cy="116" r="18" fill="#e11d48" /><circle cx="56" cy="96" r="14" fill="#fb7185" />
          <circle cx="88" cy="130" r="14" fill="#f43f5e" />
        </svg>
      </template>
    </template>

    <!-- ==================== 5. TẾT TRUNG THU ==================== -->
    <template v-else-if="activeHoliday === 'midautumn'">
      <svg class="corner-top tr" viewBox="0 0 240 150">
        <defs>
          <radialGradient :id="`${uid}-moon`" cx="40%" cy="35%">
            <stop offset="0%" stop-color="#fef9c3" /><stop offset="70%" stop-color="#fde047" /><stop offset="100%" stop-color="#f59e0b" />
          </radialGradient>
        </defs>
        <circle cx="170" cy="64" r="42" :fill="`url(#${uid}-moon)`" opacity="0.92" />
        <path d="M104,76 Q128,54 152,70 Q176,52 198,74 Q170,86 112,84 Z" fill="#f59e0b" opacity="0.72" />
      </svg>
      <svg class="corner-top tl" viewBox="0 0 200 130">
        <g class="sway" transform="translate(56,10)">
          <line x1="0" y1="0" x2="0" y2="24" stroke="#facc15" stroke-width="2" />
          <polygon points="0,24 8,44 28,44 12,56 18,76 0,64 -18,76 -12,56 -28,44 -8,44" fill="#ef4444" stroke="#fde047" stroke-width="2.2" />
          <circle cx="0" cy="52" r="7" fill="#fef08a" />
        </g>
      </svg>
      <template v-if="!isPreview">
        <div v-for="side in ['left','right']" :key="'ms'+side" :class="['side-rail', side, 'mid-rail']">
          <div class="rail-wire" /><span class="rail-badge">🏮 TRĂNG RẰM</span>
        </div>
        <svg class="corner-scene bl" viewBox="0 0 170 150">
          <path d="M10,136 Q38,112 72,126 Q106,108 140,138 Z" fill="#f59e0b" opacity="0.55" />
          <ellipse cx="64" cy="128" rx="18" ry="12" fill="#f59e0b" stroke="#fde047" stroke-width="1.5" />
          <circle cx="96" cy="122" r="13" fill="#fffbeb" stroke="#fde047" stroke-width="1.2" />
          <ellipse cx="92" cy="105" rx="3.5" ry="10" fill="#fffbeb" /><ellipse cx="100" cy="105" rx="3.5" ry="10" fill="#fffbeb" />
        </svg>
      </template>
    </template>

    <!-- ==================== 6. HALLOWEEN ==================== -->
    <template v-else-if="activeHoliday === 'halloween'">
      <svg class="corner-top tl" viewBox="0 0 200 170">
        <g stroke="rgba(233,213,255,0.68)" stroke-width="1.5" fill="none">
          <path d="M0,0 L185,36 M0,0 L146,120 M0,0 L42,162" />
          <path d="M52,10 Q38,38 11,52 M96,19 Q72,72 21,96 M140,28 Q106,106 31,140" />
        </g>
        <line x1="126" y1="24" x2="126" y2="92" stroke="rgba(255,255,255,0.75)" stroke-width="1.4" />
        <g class="spider-bob" transform="translate(126,96)">
          <circle cx="0" cy="0" r="8" fill="#1e1b4b" stroke="#fb923c" stroke-width="1.2" />
          <path d="M-8,-2 L-16,-8 M-8,1 L-17,2 M-7,4 L-14,10 M8,-2 L16,-8 M8,1 L17,2 M7,4 L14,10" stroke="#1e1b4b" stroke-width="1.8" stroke-linecap="round" />
        </g>
      </svg>
      <svg class="corner-top tr" viewBox="0 0 200 170">
        <g stroke="rgba(233,213,255,0.68)" stroke-width="1.5" fill="none">
          <path d="M200,0 L15,36 M200,0 L54,120 M200,0 L158,162" />
          <path d="M148,10 Q162,38 189,52 M104,19 Q128,72 179,96" />
        </g>
      </svg>
      <template v-if="!isPreview">
        <div v-for="side in ['left','right']" :key="'hs'+side" :class="['side-rail', side, 'hal-rail']">
          <div class="rail-wire" /><span class="rail-badge">🎃 SPOOKY NIGHT</span>
        </div>
        <svg class="corner-scene bl" viewBox="0 0 170 150">
          <ellipse cx="66" cy="112" rx="40" ry="30" fill="#ea580c" stroke="#7c2d12" stroke-width="2" />
          <ellipse cx="66" cy="112" rx="20" ry="30" fill="#f97316" stroke="#9a3412" stroke-width="1.4" />
          <rect x="61" y="72" width="10" height="14" rx="2" fill="#15803d" />
          <polygon points="48,106 58,106 53,98" fill="#fef08a" /><polygon points="74,106 84,106 79,98" fill="#fef08a" />
          <path d="M46,120 Q66,132 86,120 Z" fill="#fef08a" />
        </svg>
      </template>
    </template>

    <!-- ==================== 7. LỄ 30/4 - 2/9 ==================== -->
    <template v-else-if="activeHoliday === 'national'">
      <svg class="top-garland" viewBox="0 0 1200 60" preserveAspectRatio="none">
        <path d="M0,20 Q300,48 600,16 Q900,48 1200,20 L1200,0 L0,0 Z" fill="#dc2626" opacity="0.22" />
        <g v-for="n in 24" :key="'nf'+n" :transform="`translate(${(n-1)*50},0)`">
          <polygon points="0,0 50,0 25,30" :fill="n%2===0 ? '#facc15' : '#dc2626'" stroke="rgba(0,0,0,.12)" stroke-width="1" />
        </g>
      </svg>
      <template v-if="!isPreview">
        <div class="tet-scroll left nat-scroll">
          <i class="cap top" /><div class="scroll-body"><span>MỪNG</span><span>ĐẠI</span><span>LỄ</span></div><i class="cap bot" />
        </div>
        <div class="tet-scroll right nat-scroll">
          <i class="cap top" /><div class="scroll-body"><span>TỰ</span><span>HÀO</span><span>VN</span></div><i class="cap bot" />
        </div>
      </template>
    </template>

    <!-- ==================== 8. BLACK FRIDAY ==================== -->
    <template v-else-if="activeHoliday === 'blackfriday'">
      <svg class="top-garland" viewBox="0 0 1200 54" preserveAspectRatio="none">
        <path d="M12,38 L12,10 L180,10 L196,24 L360,24" fill="none" stroke="#f97316" stroke-width="3" />
        <path d="M1188,38 L1188,10 L1020,10 L1004,24 L840,24" fill="none" stroke="#ef4444" stroke-width="3" />
      </svg>
      <template v-if="!isPreview">
        <div v-for="side in ['left','right']" :key="'bfs'+side" :class="['side-rail', side, 'bf-rail']">
          <div class="rail-wire" /><span class="rail-badge">⚡ MEGA SALE</span>
        </div>
      </template>
    </template>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { effectiveHoliday, holidayDecor, theme, visitorEffectsPaused } from '../stores/theme'
import { getHolidayShowcase } from '../holidays'

const props = defineProps({
  previewHoliday: { type: String, default: '' }
})
const uid = 'hd' + Math.random().toString(36).slice(2, 7)
const isPreview = computed(() => !!props.previewHoliday)
const activeHoliday = computed(() => props.previewHoliday || effectiveHoliday.value)
const show = computed(() => isPreview.value || (
  holidayDecor.value && !visitorEffectsPaused.value &&
  activeHoliday.value !== 'kitty' &&
  !(theme.value === 'v1' && getHolidayShowcase(activeHoliday.value))
))

const XMAS_ORNAMENTS = [
  { x: 56, y: 22, r: 9.5, red: true },
  { x: 162, y: 18, r: 7.5, red: false },
  { x: 274, y: 25, r: 10, red: true },
  { x: 430, y: 18, r: 7.5, red: false },
  { x: 600, y: 23, r: 10, red: true },
  { x: 770, y: 18, r: 7.5, red: false },
  { x: 926, y: 25, r: 10, red: true },
  { x: 1038, y: 18, r: 7.5, red: false },
  { x: 1144, y: 22, r: 9.5, red: true }
]
const TET_MAI = [
  { x: 48, y: 20, s: 1.05 }, { x: 94, y: 34, s: 0.95 }, { x: 148, y: 54, s: 0.9 },
  { x: 196, y: 78, s: 1.0 }, { x: 102, y: 66, s: 0.88 }, { x: 128, y: 102, s: 0.85 }, { x: 174, y: 32, s: 0.85 }
]
const TET_DAO = [
  { x: 212, y: 20, s: 1.05 }, { x: 166, y: 34, s: 0.95 }, { x: 112, y: 54, s: 0.9 },
  { x: 64, y: 78, s: 1.0 }, { x: 158, y: 66, s: 0.88 }, { x: 132, y: 102, s: 0.85 }
]
</script>

<style scoped>
.hdecor { position: absolute; inset: 0 0 auto 0; height: 100vh; pointer-events: none; z-index: 35; overflow: hidden; }
.hdecor.preview { position: absolute; z-index: 5; }

.top-garland { position: absolute; top: 66px; left: 0; width: 100%; height: 68px; }
.hdecor.preview .top-garland { height: 46px; top: 28px; }

.corner-top { position: absolute; top: 66px; width: 200px; height: 124px; }
.corner-top.tl { left: 0; }
.corner-top.tr { right: 0; }
.hdecor.preview .corner-top { width: 130px; height: 82px; top: 26px; }

.corner-scene { position: fixed; bottom: 0; width: 148px; height: 138px; z-index: 35; }
.corner-scene.bl { left: 6px; bottom: 0; }

.tet-scroll {
  position: fixed; top: 220px; width: 40px; display: flex; flex-direction: column; align-items: center;
  z-index: 45; transform-origin: top center; animation: swayScroll 4.6s ease-in-out infinite;
}
.tet-scroll.left { left: 8px; }
.tet-scroll.right { right: 8px; animation-delay: 1.1s; }
.tet-scroll .cap {
  width: 48px; height: 8px; border-radius: 4px;
  background: linear-gradient(90deg, #92400e, #facc15, #92400e);
  box-shadow: 0 2px 5px rgba(0,0,0,.3);
}
.tet-scroll .scroll-body {
  width: 36px; padding: 11px 4px;
  background: linear-gradient(180deg, #b91c1c, #dc2626, #991b1b);
  border-inline: 2px solid #facc15;
  color: #fef08a; font-weight: 800; font-size: .66rem; letter-spacing: .04em;
  display: flex; flex-direction: column; align-items: center; gap: 5px;
  box-shadow: 0 10px 24px rgba(153, 27, 27, .35);
}
.tet-scroll .tassel { width: 3px; height: 20px; background: linear-gradient(180deg, #facc15, #dc2626); }

.side-rail {
  position: fixed; top: 195px; width: 26px; height: 220px; z-index: 45;
  display: flex; flex-direction: column; align-items: center; gap: 10px;
}
.side-rail.left { left: 8px; }
.side-rail.right { right: 8px; }
.rail-wire { width: 2px; height: 64px; background: linear-gradient(180deg, var(--primary), var(--accent)); opacity: .75; }
.rail-badge {
  writing-mode: vertical-rl; text-orientation: mixed;
  padding: 10px 4px; border-radius: 99px;
  font-size: .62rem; font-weight: 800; letter-spacing: .12em; color: #fff;
  background: linear-gradient(180deg, var(--primary), var(--accent));
  border: 1px solid rgba(255,255,255,.5);
  box-shadow: 0 8px 18px rgba(0,0,0,.22);
}
.rail-orb { width: 12px; height: 12px; border-radius: 50%; border: 1.5px solid #fef08a; }
.rail-orb.r { background: #dc2626; }
.rail-orb.g { background: #eab308; }

.sway { transform-box: fill-box; transform-origin: top center; animation: sway 3.4s ease-in-out infinite; }
.led-pulse { animation: ledGlow 1.5s infinite alternate; }
.spider-bob { animation: spiderBob 2.6s ease-in-out infinite alternate; }

@media (max-width: 1420px) {
  .tet-scroll, .side-rail, .corner-scene { display: none; }
}
@media (max-width: 960px) {
  .corner-scene { display: none; }
  .corner-top { width: 130px; height: 82px; top: 54px; }
  .top-garland { height: 46px; top: 54px; }
}

@keyframes sway { 0%, 100% { transform: rotate(-5deg); } 50% { transform: rotate(5deg); } }
@keyframes swayScroll { 0%, 100% { transform: rotate(-1.5deg); } 50% { transform: rotate(1.5deg); } }
@keyframes ledGlow { from { opacity: .45; } to { opacity: 1; } }
@keyframes spiderBob { from { transform: translate(126px, 84px); } to { transform: translate(126px, 102px); } }
</style>
