<template>
  <span v-if="visible" class="festival-scene" :class="'scene-' + effectiveHoliday" aria-hidden="true">
    <i class="scene-halo"></i><i class="scene-object"></i><i class="scene-sparks"></i>
  </span>
</template>

<script setup>
import { computed } from 'vue'
import { effectiveHoliday, holidayDecor, visitorEffectsPaused } from '../stores/theme'
const visible = computed(() => effectiveHoliday.value !== 'none' && holidayDecor.value && !visitorEffectsPaused.value)
</script>

<style scoped>
.festival-scene { position:relative; display:block; width:8em; height:5em; font-size:16px; pointer-events:none; isolation:isolate; }
.scene-halo,.scene-object,.scene-sparks { position:absolute; display:block; }
.scene-halo { inset:4% 0; border-radius:50%; background:radial-gradient(ellipse,color-mix(in srgb,var(--accent) 45%,transparent),transparent 69%); }
.scene-object { width:3.1em; height:3.1em; top:16%; left:30%; filter:drop-shadow(0 .35em .35em #13081666); }
.scene-sparks { inset:0; background:radial-gradient(circle at 19% 28%,#ffdfa2 0 1px,transparent 2px),radial-gradient(circle at 77% 12%,white 0 1px,transparent 2px),radial-gradient(circle at 84% 59%,#ffc264 0 1.5px,transparent 2px),radial-gradient(circle at 29% 86%,white 0 1px,transparent 2px); }
.scene-christmas .scene-object { transform:rotate(-9deg); border-radius:3px; background:linear-gradient(90deg,transparent 40%,#fbe092 40% 54%,transparent 54%),linear-gradient(transparent 22%,#ffd378 22% 32%,transparent 32%),linear-gradient(135deg,#fc5968,#951729 65%,#57091e); box-shadow:inset -.38em -.22em #600c2755; }
.scene-christmas .scene-object::before,.scene-christmas .scene-object::after { content:''; position:absolute; width:36%; height:24%; top:-25%; border:.18em solid #ffd981; border-radius:70% 60% 10% 65%; left:12%; }
.scene-christmas .scene-object::after { left:48%; scale:-1 1; }
.scene-tet .scene-object { border-radius:44%; background:repeating-linear-gradient(90deg,transparent 0 17%,#ffd97c80 19%,transparent 21%),radial-gradient(ellipse at 37% 35%,#ffb340,#e3381b 52%,#860d13); border-block:.22em solid #ffce68; transform-origin:50% -12%; }
.scene-tet .scene-object::after { content:''; position:absolute; height:.65em; width:.15em; background:#fbd26c; top:100%; left:48%; }
.scene-midautumn .scene-object,.scene-halloween .scene-object { border-radius:50%; background:radial-gradient(circle at 31% 30%,#d89c5e 0 8%,transparent 10%),radial-gradient(circle at 65% 64%,#e7af68 0 12%,transparent 14%),radial-gradient(circle at 40% 35%,#fff6cd,#ffcf75 64%,#c58742); box-shadow:0 0 1.4em #ffdb796e; }
.scene-halloween .scene-object { background:radial-gradient(ellipse at 64% 43%,#211031 0 52%,transparent 54%),linear-gradient(135deg,#ffba43,#f6721f 65%,#762cab); box-shadow:0 0 1.4em #af53ee77; }
.scene-national .scene-object { width:4em; height:2.55em; top:25%; left:24%; border-radius:3% 18% 7% 3%; transform:skewY(-7deg); background:linear-gradient(108deg,#800316,#fa302a 29%,#ac071b 56%,#ff3a2d 83%,#a70717); }
.scene-national .scene-object::after { content:''; position:absolute; inset:17% 28%; background:linear-gradient(135deg,#fff19f,#ffb52a); clip-path:polygon(50% 0,61% 35%,99% 35%,68% 58%,80% 96%,50% 73%,18% 96%,31% 58%,0 35%,39% 35%); }
.scene-valentine .scene-object { background:linear-gradient(130deg,#ffbdd9,#ff467f 43%,#b4114f 75%); clip-path:polygon(50% 96%,9% 56%,0 32%,6% 13%,24% 6%,39% 10%,50% 23%,62% 10%,77% 6%,95% 16%,100% 35%,91% 57%); }
.scene-spring .scene-object { width:1.35em; height:1.35em; left:43%; top:38%; border-radius:50%; background:#ffdb79; box-shadow:0 -.86em #ffb8ce,.84em -.24em #ffd1db,.58em .72em #ff9bbb,-.58em .72em #ffc8d8,-.84em -.24em #f789ac; }
.scene-blackfriday .scene-object { background:linear-gradient(120deg,#fffab4,#ffb527 50%,#ff5400); clip-path:polygon(51% 0,100% 0,63% 40%,87% 40%,11% 100%,38% 52%,12% 52%); }
@media (prefers-reduced-motion:no-preference) {
  html[data-holiday-motion="1"] .scene-object { animation:festival-hover 4.5s ease-in-out infinite alternate; }
  html[data-holiday-motion="1"] .scene-tet .scene-object { animation:festival-swing 3.4s ease-in-out infinite alternate; }
  html[data-holiday-motion="1"] .scene-sparks { animation:festival-twinkle 3s ease-in-out infinite alternate; }
  html[data-holiday-motion="1"] .scene-blackfriday .scene-object { animation:festival-dash 2.8s ease-in-out infinite; }
}
@keyframes festival-hover { from { translate:0 3%; rotate:-4deg; } to { translate:0 -8%; rotate:4deg; } }
@keyframes festival-swing { from { rotate:-9deg; } to { rotate:9deg; } }
@keyframes festival-twinkle { from { opacity:.4; scale:.94; } to { opacity:1; scale:1.04; } }
@keyframes festival-dash { 0%,65%,100% { translate:0 0; } 78% { translate:8% -4%; } }
</style>
