<template>
  <button v-if="score && supported" class="holiday-music" type="button" :aria-pressed="playing" @click="toggle">
    <span aria-hidden="true">♫</span> {{ playing ? 'Tắt nhạc chủ đề' : 'Bật nhạc chủ đề' }}
  </button>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { effectiveHoliday } from '../stores/theme'

// MIDI pitches; rests leave room between the two phrases.
const scores = {
  kitty: [72, 76, 79, 81, 0, 79, 76, 0, 74, 77, 81, 84, 79, 0, 0, 0],
  christmas: [76, 79, 83, 0, 81, 79, 74, 0, 71, 74, 78, 81, 79, 0, 0, 0],
  tet: [69, 72, 76, 79, 0, 76, 72, 0, 67, 69, 72, 74, 72, 0, 0, 0],
  spring: [74, 78, 81, 0, 83, 81, 78, 76, 74, 0, 69, 73, 74, 0, 0, 0],
  valentine: [65, 69, 72, 76, 0, 74, 72, 69, 67, 71, 74, 0, 72, 0, 0, 0],
  midautumn: [67, 0, 72, 74, 79, 0, 76, 74, 72, 0, 69, 67, 0, 0, 0, 0],
  halloween: [57, 0, 64, 63, 0, 60, 59, 0, 57, 60, 66, 0, 64, 0, 0, 0],
  national: [60, 67, 72, 0, 76, 74, 72, 0, 67, 69, 72, 74, 72, 0, 0, 0],
  blackfriday: [45, 57, 0, 52, 55, 0, 57, 60, 45, 0, 52, 55, 57, 0, 0, 0]
}
const score = computed(() => scores[effectiveHoliday.value])
const supported = typeof window.AudioContext === 'function'
const playing = ref(false)
let context, timer, beat

function stop() {
  clearInterval(timer)
  playing.value = false
  if (context) context.close().catch(() => {})
  context = null
}
function note() {
  const pitch = score.value?.[beat++ % 16]
  if (!pitch || !context) return
  const voice = context.createOscillator()
  const envelope = context.createGain()
  const t = context.currentTime
  voice.type = effectiveHoliday.value === 'blackfriday' ? 'triangle' : 'sine'
  voice.frequency.value = 440 * 2 ** ((pitch - 69) / 12)
  envelope.gain.setValueAtTime(.0001, t)
  envelope.gain.exponentialRampToValueAtTime(.07, t + .035)
  envelope.gain.exponentialRampToValueAtTime(.0001, t + .86)
  voice.connect(envelope).connect(context.destination)
  voice.start(t)
  voice.stop(t + .88)
}
async function toggle() {
  if (context) return stop()
  const next = new AudioContext()
  context = next
  try { await next.resume() } catch { if (context === next) stop(); return }
  if (context !== next) return
  playing.value = true
  beat = 0
  note()
  timer = setInterval(note, effectiveHoliday.value === 'blackfriday' ? 300 : 460)
}
function onVisibility() { if (document.hidden) stop() }
watch(effectiveHoliday, stop)
onMounted(() => document.addEventListener('visibilitychange', onVisibility))
onUnmounted(() => { document.removeEventListener('visibilitychange', onVisibility); stop() })
</script>

<style scoped>
.holiday-music { display:flex; align-items:center; justify-content:center; gap:.65em; margin-top:12px; width:100%; min-height:38px; border:1px solid var(--border); border-radius:8px; background:var(--surface); color:var(--text); cursor:pointer; }
.holiday-music[aria-pressed="true"] { background:var(--primary); color:white; }
</style>
