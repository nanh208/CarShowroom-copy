<template>
  <div v-if="activeHoliday !== 'none' && show" :class="['hcframe', `v-${variant}`, `h-${activeHoliday}`]" aria-hidden="true">
    <!-- ==================== 1. GIÁNG SINH / NOEL ==================== -->
    <template v-if="activeHoliday === 'christmas'">
      <!-- Tuyết đọng mép trên (mỏng gọn cho card, dày mềm cho banner/hero) -->
      <svg class="hcf-top" viewBox="0 0 320 34" preserveAspectRatio="none">
        <defs>
          <linearGradient :id="`${uid}-snow`" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stop-color="#ffffff" />
            <stop offset="72%" stop-color="#e0f2fe" />
            <stop offset="100%" stop-color="#bae6fd" stop-opacity="0.88" />
          </linearGradient>
        </defs>
        <path d="M0,0 L320,0 L320,13 Q296,24 272,12 Q248,4 224,15 Q200,26 174,13 Q150,4 126,15 Q102,25 78,12 Q54,4 28,16 Q12,21 0,11 Z" :fill="`url(#${uid}-snow)`" opacity="0.96" />
        <path d="M0,0 L320,0 L320,6 Q284,14 250,7 Q214,2 182,9 Q146,16 112,7 Q76,1 42,10 Q18,14 0,6 Z" fill="#ffffff" />
      </svg>

      <!-- Variant card: giữ góc trên phải TRỐNG hoàn toàn để không che .tools -->
      <template v-if="variant !== 'card'">
        <svg class="hcf-tl" viewBox="0 0 110 110">
          <defs>
            <radialGradient :id="`${uid}-bell`" cx="35%" cy="30%">
              <stop offset="0%" stop-color="#fef08a" /><stop offset="55%" stop-color="#eab308" /><stop offset="100%" stop-color="#854d0e" />
            </radialGradient>
            <radialGradient :id="`${uid}-berry`" cx="32%" cy="28%">
              <stop offset="0%" stop-color="#fca5a5" /><stop offset="45%" stop-color="#dc2626" /><stop offset="100%" stop-color="#7f1d1d" />
            </radialGradient>
          </defs>
          <path d="M2,8 Q26,22 44,12 Q28,34 62,30 Q34,44 46,66 Q22,42 4,48 Z" fill="#14532d" />
          <path d="M4,6 Q22,18 38,10 Q24,28 52,25 Q28,36 38,54 Q18,36 4,40 Z" fill="#16a34a" opacity="0.9" />
          <path d="M12,18 Q28,6 42,16 Q32,26 38,38 Q22,32 12,18 Z" fill="#15803d" stroke="#052e16" stroke-width="1" />
          <g transform="translate(26,34) rotate(-14)">
            <path d="M-8,12 C-8,2 -4,-2 0,-2 C4,-2 8,2 8,12 L11,16 L-11,16 Z" :fill="`url(#${uid}-bell)`" stroke="#713f12" stroke-width="0.8" />
            <circle cx="0" cy="17" r="2.4" fill="#92400e" />
          </g>
          <g transform="translate(42,30) rotate(16)">
            <path d="M-7,10 C-7,2 -3.5,-2 0,-2 C3.5,-2 7,2 7,10 L9.5,14 L-9.5,14 Z" :fill="`url(#${uid}-bell)`" stroke="#713f12" stroke-width="0.8" />
            <circle cx="0" cy="15" r="2.2" fill="#92400e" />
          </g>
          <path d="M22,22 C12,14 10,28 22,25 C12,34 26,36 27,25 C34,36 44,30 33,24 C44,20 38,10 28,22 Z" fill="#b91c1c" stroke="#7f1d1d" stroke-width="0.8" />
          <circle cx="24" cy="24" r="4" :fill="`url(#${uid}-berry)`" />
          <circle cx="31" cy="21" r="3.4" :fill="`url(#${uid}-berry)`" />
          <circle cx="28" cy="29" r="3.6" :fill="`url(#${uid}-berry)`" />
        </svg>

        <svg class="hcf-tr sway" viewBox="0 0 110 110">
          <line x1="68" y1="0" x2="68" y2="30" stroke="#facc15" stroke-width="1.5" />
          <circle cx="68" cy="42" r="12" fill="#dc2626" stroke="#facc15" stroke-width="1.4" />
          <circle cx="63" cy="37" r="3" fill="#fecaca" opacity="0.7" />
          <line x1="90" y1="0" x2="90" y2="22" stroke="#facc15" stroke-width="1.5" />
          <circle cx="90" cy="32" r="9.5" fill="#eab308" stroke="#fef08a" stroke-width="1.2" />
          <circle cx="87" cy="28" r="2.2" fill="#ffffff" opacity="0.7" />
        </svg>

        <svg v-if="isHeroOrSide" class="hcf-br" viewBox="0 0 120 100">
          <rect x="64" y="64" width="28" height="24" rx="3" fill="#b91c1c" stroke="#fef08a" stroke-width="1.2" />
          <rect x="75" y="64" width="5" height="24" fill="#facc15" />
          <rect x="64" y="73" width="28" height="5" fill="#facc15" />
          <rect x="34" y="72" width="24" height="18" rx="3" fill="#15803d" stroke="#fde047" stroke-width="1.1" />
          <rect x="44" y="72" width="4" height="18" fill="#ef4444" />
        </svg>
      </template>

      <div v-else class="hcf-pill christmas">
        <svg viewBox="0 0 16 16" width="11" height="11"><path d="M8,1 L8,15 M1.5,4.5 L14.5,11.5 M14.5,4.5 L1.5,11.5" stroke="#fef08a" stroke-width="1.7" stroke-linecap="round" /></svg>
        <span>Noel</span>
      </div>
    </template>

    <!-- ==================== 2. TẾT NGUYÊN ĐÁN ==================== -->
    <template v-else-if="activeHoliday === 'tet'">
      <svg class="hcf-corners" viewBox="0 0 320 240" preserveAspectRatio="none">
        <path d="M4,30 L4,4 L30,4 M10,20 L10,10 L20,10" fill="none" stroke="#facc15" stroke-width="2" />
        <path d="M290,4 L316,4 L316,30 M300,10 L310,10 L310,20" fill="none" stroke="#facc15" stroke-width="2" />
        <path d="M4,210 L4,236 L30,236 M10,220 L10,230 L20,230" fill="none" stroke="#facc15" stroke-width="2" />
        <path d="M290,236 L316,236 L316,210 M300,230 L310,230 L310,220" fill="none" stroke="#facc15" stroke-width="2" />
      </svg>

      <template v-if="variant !== 'card'">
        <svg class="hcf-tl" viewBox="0 0 110 110">
          <path d="M0,16 Q30,18 68,36 M28,22 Q44,38 52,58" fill="none" stroke="#78350f" stroke-width="3.2" stroke-linecap="round" />
          <g v-for="(fl, fi) in TET_FLOWERS" :key="fi" :transform="`translate(${fl.x},${fl.y}) scale(${fl.s})`">
            <circle v-for="k in 5" :key="k" :cx="Math.cos(k*1.256)*5.5" :cy="Math.sin(k*1.256)*5.5" r="4.2" fill="#facc15" stroke="#eab308" stroke-width="0.6" />
            <circle cx="0" cy="0" r="2.6" fill="#dc2626" />
          </g>
        </svg>
        <svg class="hcf-tr sway" viewBox="0 0 90 100">
          <line x1="60" y1="0" x2="60" y2="16" stroke="#facc15" stroke-width="1.8" />
          <rect x="52" y="16" width="16" height="4" rx="1" fill="#eab308" />
          <ellipse cx="60" cy="36" rx="16" ry="18" fill="#dc2626" stroke="#facc15" stroke-width="1.5" />
          <ellipse cx="60" cy="36" rx="8" ry="18" fill="none" stroke="#fde047" stroke-width="0.9" opacity="0.7" />
          <rect x="52" y="53" width="16" height="4" rx="1" fill="#eab308" />
          <path d="M55,57 L53,72 M60,57 L60,76 M65,57 L67,72" stroke="#facc15" stroke-width="1.6" stroke-linecap="round" />
        </svg>
      </template>

      <div v-else class="hcf-pill tet">
        <span>Tết</span>
      </div>
    </template>

    <!-- ==================== 3. MÙA XUÂN / HOA ĐÀO ==================== -->
    <template v-else-if="activeHoliday === 'spring'">
      <svg class="hcf-corners" viewBox="0 0 320 240" preserveAspectRatio="none">
        <path d="M5,26 L5,5 L26,5" fill="none" stroke="#f472b6" stroke-width="1.8" />
        <path d="M294,5 L315,5 L315,26" fill="none" stroke="#f59e0b" stroke-width="1.8" />
        <path d="M5,214 L5,235 L26,235" fill="none" stroke="#f59e0b" stroke-width="1.8" />
        <path d="M294,235 L315,235 L315,214" fill="none" stroke="#f472b6" stroke-width="1.8" />
      </svg>

      <template v-if="variant !== 'card'">
        <svg class="hcf-tl" viewBox="0 0 110 110">
          <path d="M0,14 Q36,16 74,40 M24,20 Q42,40 50,62" fill="none" stroke="#7c2d52" stroke-width="2.6" stroke-linecap="round" />
          <g v-for="(fl, fi) in TET_FLOWERS" :key="'sp'+fi" :transform="`translate(${fl.x},${fl.y}) scale(${fl.s})`">
            <circle v-for="k in 5" :key="k" :cx="Math.cos(k*1.256)*5.2" :cy="Math.sin(k*1.256)*5.2" r="4.1" fill="#fbcfe8" stroke="#f472b6" stroke-width="0.6" />
            <circle cx="0" cy="0" r="2.2" fill="#be185d" />
          </g>
        </svg>
        <svg class="hcf-tr sway" viewBox="0 0 96 100">
          <line x1="66" y1="0" x2="66" y2="18" stroke="#f59e0b" stroke-width="1.5" />
          <ellipse cx="66" cy="36" rx="13" ry="17" fill="#fbcfe8" stroke="#f59e0b" stroke-width="1.4" />
          <line x1="56" y1="36" x2="76" y2="36" stroke="#f472b6" stroke-width="0.9" />
          <path d="M63,53 L62,67 M66,53 L66,70 M69,53 L70,67" stroke="#f59e0b" stroke-width="1.4" />
        </svg>
      </template>

      <div v-else class="hcf-pill spring">
        <span>Xuân</span>
      </div>
    </template>

    <!-- ==================== 4. VALENTINE 14/2 ==================== -->
    <template v-else-if="activeHoliday === 'valentine'">
      <template v-if="variant !== 'card'">
        <svg class="hcf-top" viewBox="0 0 320 26" preserveAspectRatio="none">
          <path d="M0,4 Q40,16 80,4 Q120,16 160,4 Q200,16 240,4 Q280,16 320,4" fill="none" stroke="#f472b6" stroke-width="2" stroke-dasharray="4 4" />
        </svg>
        <svg class="hcf-tl" viewBox="0 0 100 100">
          <path d="M6,28 C16,8 34,12 46,20" fill="none" stroke="#db2777" stroke-width="2.2" />
          <circle cx="24" cy="24" r="13" fill="#be123c" />
          <circle cx="22" cy="22" r="9.5" fill="#e11d48" />
          <circle cx="24" cy="24" r="5.5" fill="#fb7185" />
          <circle cx="44" cy="18" r="7.5" fill="#f43f5e" />
        </svg>
        <svg class="hcf-tr sway" viewBox="0 0 90 90">
          <line x1="64" y1="0" x2="64" y2="18" stroke="#f9a8d4" stroke-width="1.4" />
          <path d="M64,38 C51,25 51,16 59.5,16 C64,16 64,20.5 64,20.5 C64,20.5 64,16 68.5,16 C77,16 77,25 64,38 Z" fill="#ec4899" stroke="#fbcfe8" stroke-width="1.4" />
        </svg>
      </template>

      <div v-else class="hcf-pill valentine">
        <span>14/2</span>
      </div>
    </template>

    <!-- ==================== 5. TẾT TRUNG THU ==================== -->
    <template v-else-if="activeHoliday === 'midautumn'">
      <svg class="hcf-corners" viewBox="0 0 320 240" preserveAspectRatio="none">
        <path d="M5,26 L5,5 L26,5" fill="none" stroke="#fbbf24" stroke-width="1.8" />
        <path d="M294,5 L315,5 L315,26" fill="none" stroke="#fbbf24" stroke-width="1.8" />
        <path d="M5,214 L5,235 L26,235" fill="none" stroke="#fbbf24" stroke-width="1.8" />
        <path d="M294,235 L315,235 L315,214" fill="none" stroke="#fbbf24" stroke-width="1.8" />
      </svg>

      <template v-if="variant !== 'card'">
        <svg class="hcf-tl" viewBox="0 0 110 100">
          <path d="M8,28 Q20,12 34,22 Q46,10 60,24 Q46,34 12,32 Z" fill="#f59e0b" opacity="0.9" stroke="#fef08a" stroke-width="1.1" />
          <circle cx="80" cy="24" r="3" fill="#fde047" />
        </svg>
        <svg class="hcf-tr sway" viewBox="0 0 96 96">
          <circle cx="72" cy="22" r="12" fill="#fde047" opacity="0.92" />
          <line x1="46" y1="0" x2="46" y2="20" stroke="#facc15" stroke-width="1.4" />
          <polygon points="46,20 50,30 60,30 52,36 55,46 46,40 37,46 40,36 32,30 42,30" fill="#ef4444" stroke="#fde047" stroke-width="1.4" />
        </svg>
      </template>

      <div v-else class="hcf-pill midautumn">
        <span>Trung Thu</span>
      </div>
    </template>

    <!-- ==================== 6. HALLOWEEN ==================== -->
    <template v-else-if="activeHoliday === 'halloween'">
      <template v-if="variant !== 'card'">
        <svg class="hcf-tl" viewBox="0 0 100 100">
          <g stroke="#e9d5ff" stroke-opacity="0.72" stroke-width="1.3" fill="none">
            <path d="M0,0 L86,20 M0,0 L68,68 M0,0 L20,86" />
            <path d="M24,6 Q18,18 6,24 M46,11 Q34,34 11,46 M68,16 Q50,50 16,68" />
          </g>
          <line x1="56" y1="14" x2="56" y2="42" stroke="#e2e8f0" stroke-width="1" />
          <circle cx="56" cy="45" r="4.5" fill="#1e1b4b" stroke="#fb923c" stroke-width="1.1" />
        </svg>
        <svg class="hcf-tr" viewBox="0 0 100 100">
          <g stroke="#e9d5ff" stroke-opacity="0.7" stroke-width="1.2" fill="none">
            <path d="M100,0 L16,20 M100,0 L34,68 M100,0 L80,86" />
            <path d="M76,6 Q82,18 94,24 M54,11 Q66,34 89,46" />
          </g>
          <path d="M56,28 Q48,20 42,26 Q48,30 56,31 Q64,30 70,26 Q64,20 56,28 Z" fill="#1e1b4b" stroke="#fb923c" stroke-width="0.7" />
        </svg>
        <svg v-if="isHeroOrSide" class="hcf-br" viewBox="0 0 100 80">
          <ellipse cx="64" cy="54" rx="22" ry="16" fill="#ea580c" stroke="#7c2d12" stroke-width="1.5" />
          <rect x="61" y="32" width="6" height="8" rx="1" fill="#15803d" />
          <polygon points="53,51 59,51 56,46" fill="#fef08a" /><polygon points="69,51 75,51 72,46" fill="#fef08a" />
          <path d="M53,59 Q64,65 75,59" fill="none" stroke="#fef08a" stroke-width="2" />
        </svg>
      </template>

      <div v-else class="hcf-pill halloween">
        <span>Spooky</span>
      </div>
    </template>

    <!-- ==================== 7. LỄ 30/4 - 2/9 ==================== -->
    <template v-else-if="activeHoliday === 'national'">
      <template v-if="variant !== 'card'">
        <svg class="hcf-top" viewBox="0 0 320 24" preserveAspectRatio="none">
          <path d="M0,12 Q80,2 160,12 Q240,22 320,12 L320,0 L0,0 Z" fill="#dc2626" opacity="0.88" />
          <path d="M0,13 Q80,3 160,13 Q240,23 320,13" fill="none" stroke="#facc15" stroke-width="2" />
        </svg>
        <svg class="hcf-tr" viewBox="0 0 100 100">
          <polygon points="66,18 70,29 82,29 72,36 76,47 66,40 56,47 60,36 50,29 62,29" fill="#facc15" stroke="#b45309" stroke-width="1" />
        </svg>
      </template>

      <div v-else class="hcf-pill national">
        <span>2/9</span>
      </div>
    </template>

    <!-- ==================== 8. BLACK FRIDAY ==================== -->
    <template v-else-if="activeHoliday === 'blackfriday'">
      <svg class="hcf-corners" viewBox="0 0 320 240" preserveAspectRatio="none">
        <path d="M3,26 L3,3 L26,3" fill="none" stroke="#f97316" stroke-width="3" />
        <path d="M294,3 L317,3 L317,26" fill="none" stroke="#ef4444" stroke-width="3" />
        <path d="M3,214 L3,237 L26,237" fill="none" stroke="#ef4444" stroke-width="3" />
        <path d="M294,237 L317,237 L317,214" fill="none" stroke="#f97316" stroke-width="3" />
      </svg>
      <div v-if="variant === 'card'" class="hcf-pill blackfriday">
        <span>⚡ Sale</span>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { effectiveHoliday, holidayDecor, visitorEffectsPaused } from '../stores/theme'

const props = defineProps({
  holiday: { type: String, default: '' },
  variant: { type: String, default: 'card' } // 'card' | 'banner' | 'hero' | 'side-left' | 'side-right'
})

const uid = 'hcf' + Math.random().toString(36).slice(2, 8)
const activeHoliday = computed(() => props.holiday || effectiveHoliday.value)
const show = computed(() => (props.holiday ? props.holiday !== 'none' : (holidayDecor.value && !visitorEffectsPaused.value)))
const isHeroOrSide = computed(() => props.variant === 'hero' || props.variant === 'side-left' || props.variant === 'side-right')

const TET_FLOWERS = [
  { x: 18, y: 18, s: 1.05 },
  { x: 40, y: 24, s: 0.9 },
  { x: 64, y: 35, s: 0.85 },
  { x: 34, y: 39, s: 0.8 },
  { x: 50, y: 54, s: 0.9 }
]
</script>

<style scoped>
.hcframe { position: absolute; inset: 0; pointer-events: none; z-index: 3; overflow: hidden; border-radius: inherit; }
.hcf-top { position: absolute; top: 0; left: 0; width: 100%; height: 11px; }
.v-hero .hcf-top, .v-banner .hcf-top, .v-side-left .hcf-top, .v-side-right .hcf-top { height: 26px; }

.hcf-tl { position: absolute; top: 0; left: 0; width: 72px; height: 72px; }
.hcf-tr { position: absolute; top: 0; right: 0; width: 68px; height: 68px; }
.hcf-br { position: absolute; bottom: 0; right: 0; width: 88px; height: 74px; }
.v-hero .hcf-tl, .v-banner .hcf-tl { width: 100px; height: 100px; }
.v-hero .hcf-tr, .v-banner .hcf-tr { width: 92px; height: 92px; }
.v-side-left .hcf-tl, .v-side-right .hcf-tr { width: 86px; height: 86px; }

.hcf-corners { position: absolute; inset: 0; width: 100%; height: 100%; }

/* Nhãn pill gọn gàng ở góc trên trái thẻ sản phẩm — không che tên/xe/nút .tools bên phải */
.hcf-pill {
  position: absolute;
  left: 7px;
  top: 7px;
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 2px 8px;
  border-radius: 99px;
  font-size: .62rem;
  font-weight: 800;
  letter-spacing: .04em;
  color: #fff;
  box-shadow: 0 3px 8px rgba(0, 0, 0, .25);
  border: 1px solid rgba(255, 255, 255, .45);
}
.hcf-pill.christmas { background: linear-gradient(90deg, #b91c1c, #dc2626); }
.hcf-pill.tet { background: linear-gradient(90deg, #b91c1c, #d97706); color: #fef08a; border-color: #facc15; }
.hcf-pill.spring { background: linear-gradient(90deg, #db2777, #f472b6); color: #fff; border-color: #fbcfe8; }
.hcf-pill.valentine { background: linear-gradient(90deg, #be185d, #f43f5e); }
.hcf-pill.midautumn { background: linear-gradient(90deg, #1e293b, #b45309); color: #fef08a; border-color: #fbbf24; }
.hcf-pill.halloween { background: linear-gradient(90deg, #4c1d95, #ea580c); border-color: #fb923c; }
.hcf-pill.national { background: linear-gradient(90deg, #dc2626, #b45309); color: #fef08a; border-color: #facc15; }
.hcf-pill.blackfriday { background: linear-gradient(90deg, #18181b, #f97316); border-color: #f97316; }

.sway { transform-origin: top center; animation: hcfSway 3.4s ease-in-out infinite; }
@keyframes hcfSway { 0%, 100% { transform: rotate(-4deg); } 50% { transform: rotate(4deg); } }
</style>
