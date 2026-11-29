<template>
  <div class="adm-loader" role="status" aria-live="polite">
    <!-- Thanh Telemetry Pit-Stop: xe đua lướt trên làn pit + dãy đèn tua máy RPM -->
    <div class="adm-pit-banner card">
      <div class="adm-pit-left">
        <div class="adm-mini-wheel" aria-hidden="true" />
        <div class="adm-pit-copy">
          <b>{{ label }}</b>
          <small class="muted">Đang kết nối dữ liệu thời gian thực từ máy chủ ARES</small>
        </div>
      </div>
      <div class="adm-pit-right" aria-hidden="true">
        <div class="adm-rpm-leds">
          <i class="g" /><i class="g" /><i class="y" /><i class="y" /><i class="r" />
        </div>
        <div class="adm-track">
          <span class="adm-lane-dash" />
          <svg class="adm-pit-car" viewBox="0 0 36 16" width="32" height="14">
            <path d="M2 11h31l-2.4-4.5a2.6 2.6 0 0 0-2.3-1.5H23l-4-3.8H11L7.3 5H4.5A2.5 2.5 0 0 0 2 7.5z" fill="#f05a1a" />
            <path d="M11.6 3.5h6l2.8 2.5H9.4z" fill="#e0f2fe" />
            <circle cx="9.2" cy="12" r="2.9" fill="#18181b" stroke="#cbd5e1" stroke-width="1" />
            <circle cx="26.5" cy="12" r="2.9" fill="#18181b" stroke="#cbd5e1" stroke-width="1" />
            <circle cx="32.5" cy="8.5" r="1.1" fill="#fde047" />
          </svg>
        </div>
      </div>
    </div>

    <!-- Preset: Dashboard KPI + Chart + Panels -->
    <template v-if="variant === 'dashboard'">
      <div class="adm-sk-grid adm-sk-4">
        <div v-for="i in 4" :key="'k' + i" class="card adm-sk-kpi">
          <div class="sk adm-sk-line w-45" />
          <div class="sk adm-sk-line h-lg w-70" />
          <div class="sk adm-sk-line w-55" />
        </div>
      </div>
      <div class="card adm-sk-chart">
        <div class="sk adm-sk-line w-35" style="margin-bottom:14px" />
        <div class="adm-sk-bars">
          <div v-for="b in 10" :key="'bar' + b" class="sk adm-sk-bar" :style="{ height: (35 + ((b * 19) % 55)) + '%', animationDelay: (b * 70) + 'ms' }" />
        </div>
      </div>
      <div class="adm-sk-grid adm-sk-2">
        <div v-for="j in 2" :key="'b' + j" class="card">
          <div class="sk adm-sk-line w-45" style="margin-bottom:14px" />
          <div v-for="r in 4" :key="r" class="sk adm-sk-row" />
        </div>
      </div>
    </template>

    <!-- Preset: Analytics KPI + Horizontal Progress Bars -->
    <template v-else-if="variant === 'analytics'">
      <div class="adm-sk-grid adm-sk-3">
        <div v-for="i in 3" :key="'ak' + i" class="card adm-sk-kpi">
          <div class="sk adm-sk-line w-45" />
          <div class="sk adm-sk-line h-lg w-70" />
        </div>
      </div>
      <div class="card" style="display:flex;flex-direction:column;gap:12px">
        <div v-for="r in 5" :key="'ar' + r" class="adm-sk-hbar">
          <div class="sk adm-sk-line" style="width:130px" />
          <div class="sk adm-sk-line" :style="{ flex: 1, maxWidth: (95 - r * 12) + '%' }" />
          <div class="sk adm-sk-line" style="width:85px" />
        </div>
      </div>
    </template>

    <!-- Preset: Cards Grid -->
    <template v-else-if="variant === 'cards'">
      <div class="adm-sk-grid adm-sk-3">
        <div v-for="i in count" :key="i" class="card adm-sk-card">
          <div class="sk" style="height:130px;margin-bottom:12px" />
          <div class="sk adm-sk-line w-70" />
          <div class="sk adm-sk-line w-45" />
        </div>
      </div>
    </template>

    <!-- Preset: Table (mặc định cho màn quản trị danh sách) -->
    <template v-else>
      <div class="card adm-sk-table">
        <div class="adm-sk-thead">
          <div v-for="c in 5" :key="'h' + c" class="sk adm-sk-line" />
        </div>
        <div v-for="r in rows" :key="'r' + r" class="adm-sk-trow" :style="{ animationDelay: (r * 55) + 'ms' }">
          <div class="sk adm-sk-thumb" />
          <div class="adm-sk-col">
            <div class="sk adm-sk-line w-70" />
            <div class="sk adm-sk-line w-45" />
          </div>
          <div class="sk adm-sk-line w-55" />
          <div class="sk adm-sk-pill" />
          <div class="sk adm-sk-btn" />
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
defineProps({
  variant: { type: String, default: 'table' },
  label: { type: String, default: 'Đang tải dữ liệu từ máy chủ…' },
  rows: { type: Number, default: 6 },
  count: { type: Number, default: 6 }
})
</script>

<style scoped>
.adm-loader { display: flex; flex-direction: column; gap: 14px; animation: adm-fade-up .22s ease-out both; }
.adm-pit-banner {
  display: flex; align-items: center; justify-content: space-between; gap: 16px; flex-wrap: wrap;
  padding: 14px 18px !important;
  border-left: 4px solid #f05a1a !important;
  background: linear-gradient(135deg, var(--surface) 0%, var(--bg-2) 100%);
}
.adm-pit-left { display: flex; align-items: center; gap: 12px; min-width: 0; }
.adm-pit-copy { display: flex; flex-direction: column; line-height: 1.3; }
.adm-pit-copy b { font-size: .92rem; }
.adm-pit-right { display: flex; align-items: center; gap: 14px; }
.adm-rpm-leds { display: flex; gap: 5px; align-items: center; }
.adm-rpm-leds i { display: block; width: 9px; height: 9px; border-radius: 50%; opacity: .25; animation: adm-rpm 1.2s ease-in-out infinite; }
.adm-rpm-leds i.g { background: #22c55e; }
.adm-rpm-leds i.y { background: #f59e0b; }
.adm-rpm-leds i.r { background: #ef4444; }
.adm-rpm-leds i:nth-child(2) { animation-delay: .14s; }
.adm-rpm-leds i:nth-child(3) { animation-delay: .28s; }
.adm-rpm-leds i:nth-child(4) { animation-delay: .42s; }
.adm-rpm-leds i:nth-child(5) { animation-delay: .56s; }
@keyframes adm-rpm { 0%, 100% { opacity: .22; transform: scale(.9); } 45% { opacity: 1; transform: scale(1.15); } }

.adm-track { position: relative; width: 140px; height: 18px; border-radius: 999px; background: #1e293b; overflow: hidden; display: flex; align-items: center; padding: 0 8px; }
.adm-lane-dash { position: absolute; left: 0; right: 0; top: 50%; height: 2px; transform: translateY(-50%); background: repeating-linear-gradient(90deg, rgba(250,204,21,.65) 0 10px, transparent 10px 20px); animation: adm-lane .65s linear infinite; }
@keyframes adm-lane { from { transform: translate(0, -50%); } to { transform: translate(-20px, -50%); } }
.adm-pit-car { position: relative; z-index: 1; filter: drop-shadow(0 2px 3px rgba(0,0,0,.45)); animation: adm-car-cruise 2.4s ease-in-out infinite; }
@keyframes adm-car-cruise { 0%, 100% { transform: translateX(0); } 50% { transform: translateX(92px); } }

.adm-mini-wheel {
  width: 24px; height: 24px; border-radius: 50%; flex-shrink: 0;
  border: 3px solid #26262a;
  background: radial-gradient(circle, #777 0 18%, transparent 20%), repeating-conic-gradient(from 0deg, #f05a1a 0 12deg, #e5e7eb 12deg 72deg);
  animation: spin .8s linear infinite;
}
.adm-sk-grid { display: grid; gap: 12px; }
.adm-sk-4 { grid-template-columns: repeat(auto-fit, minmax(190px, 1fr)); }
.adm-sk-3 { grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); }
.adm-sk-2 { grid-template-columns: repeat(auto-fit, minmax(280px, 1fr)); }
.adm-sk-kpi { display: flex; flex-direction: column; gap: 10px; }
.adm-sk-line { height: 12px; border-radius: 6px; }
.adm-sk-line.h-lg { height: 24px; }
.w-35 { width: 35%; } .w-45 { width: 45%; } .w-55 { width: 55%; } .w-70 { width: 70%; }
.adm-sk-row { height: 34px; margin-bottom: 10px; border-radius: 8px; }
.adm-sk-bars { height: 150px; display: flex; align-items: flex-end; gap: 12px; padding-top: 10px; }
.adm-sk-bar { flex: 1; border-radius: 6px 6px 2px 2px; }
.adm-sk-hbar { display: flex; align-items: center; gap: 12px; }
.adm-sk-table { display: flex; flex-direction: column; gap: 12px; }
.adm-sk-thead { display: grid; grid-template-columns: 44px 2fr 1fr 90px 100px; gap: 12px; padding-bottom: 10px; border-bottom: 1px solid var(--border); }
.adm-sk-trow { display: grid; grid-template-columns: 44px 2fr 1fr 90px 100px; gap: 12px; align-items: center; padding: 6px 0; animation: adm-fade-up .26s ease-out both; }
.adm-sk-thumb { width: 44px; height: 36px; border-radius: 6px; }
.adm-sk-col { display: flex; flex-direction: column; gap: 6px; }
.adm-sk-pill { height: 22px; width: 76px; border-radius: 999px; }
.adm-sk-btn { height: 30px; width: 90px; border-radius: 8px; }
@media (max-width: 680px) {
  .adm-pit-right { display: none; }
  .adm-sk-thead, .adm-sk-trow { grid-template-columns: 36px 1fr 80px; }
  .adm-sk-thead > :nth-child(n+4), .adm-sk-trow > :nth-child(n+4) { display: none; }
}
@media (prefers-reduced-motion: reduce) {
  .adm-mini-wheel, .adm-loader, .adm-sk-trow, .adm-rpm-leds i, .adm-lane-dash, .adm-pit-car { animation: none !important; }
}
</style>
