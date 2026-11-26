<template>
  <div v-if="activeHoliday !== 'none' && shouldRun" :class="['hfx', { preview: isPreview }]" :data-h="activeHoliday" aria-hidden="true">
    <canvas ref="cv" class="hfx-cv" />
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onUnmounted } from 'vue'
import { effectiveHoliday, holidayEffect, holidayIntensity, holidayCursor, visitorEffectsPaused } from '../stores/theme'

const props = defineProps({
  previewHoliday: { type: String, default: '' },
  previewIntensity: { type: String, default: '' }
})

const isPreview = computed(() => !!props.previewHoliday)
const activeHoliday = computed(() => props.previewHoliday || effectiveHoliday.value)
const intensity = computed(() => props.previewIntensity || holidayIntensity.value || 'medium')
const reduced = typeof matchMedia !== 'undefined' && matchMedia('(prefers-reduced-motion: reduce)').matches
const shouldRun = computed(() => !reduced && (isPreview.value || (holidayEffect.value && !visitorEffectsPaused.value)))

const cv = ref(null)
let raf = 0, ctx = null, w = 0, h = 0
let particles = [], bursts = [], cursorTrail = [], tick = 0, sleighX = -180, lastCursorAt = 0

const COUNT_MULT = { low: 0.55, medium: 1, high: 1.65 }

function resize() {
  if (!cv.value) return
  const box = cv.value.parentElement
  const dpr = Math.min(window.devicePixelRatio || 1, 2)
  w = isPreview.value && box ? box.clientWidth : window.innerWidth
  h = isPreview.value && box ? box.clientHeight : window.innerHeight
  cv.value.width = Math.max(1, Math.floor(w * dpr))
  cv.value.height = Math.max(1, Math.floor(h * dpr))
  ctx = cv.value.getContext('2d')
  if (ctx) ctx.setTransform(dpr, 0, 0, dpr, 0, 0)
}

function initParticles() {
  particles = []
  bursts = []
  cursorTrail = []
  sleighX = -180
  const kind = activeHoliday.value
  if (kind === 'none' || !w || !h) return
  const base = isPreview.value ? 20 : 42
  const count = Math.round(base * (COUNT_MULT[intensity.value] || 1))
  for (let i = 0; i < count; i++) particles.push(spawnParticle(kind, true))
}

function spawnParticle(kind, randomY = false) {
  const depth = Math.random() // 0 = xa (mờ), 1 = gần (to rõ)
  const scale = 0.55 + depth * 0.9
  const x = Math.random() * w
  const y = randomY ? Math.random() * h : (kind === 'valentine' || kind === 'midautumn' ? h + 24 : -24)
  return {
    x, y, depth,
    r: (3.2 + Math.random() * (kind === 'midautumn' ? 7 : 5.2)) * scale,
    vx: (Math.random() - 0.5) * (kind === 'halloween' ? 2.6 : kind === 'blackfriday' ? 4.4 : 1.0) * scale,
    vy: (kind === 'valentine' || kind === 'midautumn')
      ? -(0.45 + Math.random() * 0.95) * scale
      : (kind === 'blackfriday' ? (3.4 + Math.random() * 3.8) * scale : (0.65 + Math.random() * 1.35) * scale),
    rot: Math.random() * Math.PI * 2,
    vrot: (Math.random() - 0.5) * 0.045,
    phase: Math.random() * Math.PI * 2,
    alpha: (0.28 + depth * 0.55),
    hue: Math.random()
  }
}

function addFirework(colors) {
  const cx = 0.14 * w + Math.random() * 0.72 * w
  const cy = 0.1 * h + Math.random() * 0.42 * h
  const n = isPreview.value ? 18 : 30
  const col = colors[Math.floor(Math.random() * colors.length)]
  for (let i = 0; i < n; i++) {
    const ang = (Math.PI * 2 * i) / n + (Math.random() - 0.5) * 0.16
    const spd = 1.5 + Math.random() * 3.1
    bursts.push({ x: cx, y: cy, px: cx, py: cy, vx: Math.cos(ang) * spd, vy: Math.sin(ang) * spd, life: 1, col, ring: i % 2 === 0 })
  }
}

function cursorColors(kind) {
  switch (kind) {
    case 'christmas': return ['#ffffff', '#fde047', '#ef4444']
    case 'tet': return ['#facc15', '#ef4444', '#fde047']
    case 'valentine': return ['#f472b6', '#fb7185', '#ffffff']
    case 'midautumn': return ['#fde047', '#f59e0b', '#fef3c7']
    case 'halloween': return ['#fb923c', '#a855f7', '#fde047']
    case 'national': return ['#facc15', '#ef4444', '#ffffff']
    case 'blackfriday': return ['#f97316', '#ef4444', '#fde047']
    default: return ['#ffffff']
  }
}

function emitCursorSparks(x, y, n = 2) {
  if (isPreview.value || !holidayCursor.value || !shouldRun.value || activeHoliday.value === 'none') return
  const palette = cursorColors(activeHoliday.value)
  for (let i = 0; i < n; i++) {
    if (cursorTrail.length >= 64) cursorTrail.shift()
    cursorTrail.push({
      x: x + (Math.random() - 0.5) * 8,
      y: y + (Math.random() - 0.5) * 8,
      vx: (Math.random() - 0.5) * 1.8,
      vy: (Math.random() - 0.8) * 1.8,
      r: 2 + Math.random() * 3.2,
      life: 1,
      col: palette[Math.floor(Math.random() * palette.length)]
    })
  }
}

function onPointerMove(e) {
  const now = performance.now()
  if (now - lastCursorAt < 28) return
  lastCursorAt = now
  emitCursorSparks(e.clientX, e.clientY, 2)
}

function onPointerDown(e) {
  emitCursorSparks(e.clientX, e.clientY, 8)
}

function drawCrystalSnow(r) {
  for (let k = 0; k < 6; k++) {
    ctx.rotate(Math.PI / 3)
    ctx.beginPath(); ctx.moveTo(0, 0); ctx.lineTo(0, -r); ctx.stroke()
    ctx.beginPath(); ctx.moveTo(0, -r * 0.55); ctx.lineTo(r * 0.25, -r * 0.78); ctx.stroke()
    ctx.beginPath(); ctx.moveTo(0, -r * 0.55); ctx.lineTo(-r * 0.25, -r * 0.78); ctx.stroke()
  }
}

function drawSleigh() {
  if (isPreview.value || w < 640) return
  sleighX += 1.15
  if (sleighX > w + 200) sleighX = -220
  const sy = 76 + Math.sin(tick * 0.04) * 10
  ctx.save()
  ctx.translate(sleighX, sy)
  ctx.globalAlpha = 0.55
  ctx.fillStyle = '#fde047'
  ctx.beginPath(); ctx.arc(-42, 4, 2.2, 0, Math.PI * 2); ctx.arc(-58, 6, 1.6, 0, Math.PI * 2); ctx.arc(-74, 3, 1.2, 0, Math.PI * 2); ctx.fill()
  ctx.fillStyle = '#991b1b'
  ctx.beginPath(); ctx.roundRect(-24, -4, 34, 12, 4); ctx.fill()
  ctx.fillStyle = '#facc15'
  ctx.fillRect(-28, 8, 42, 2.2)
  ctx.fillStyle = '#ef4444'
  ctx.beginPath(); ctx.arc(-6, -9, 6, 0, Math.PI * 2); ctx.fill()
  ctx.fillStyle = '#ffffff'
  ctx.beginPath(); ctx.arc(24, -4, 5, 0, Math.PI * 2); ctx.fill()
  ctx.restore()
}

function draw() {
  if (!ctx || document.hidden || !shouldRun.value || activeHoliday.value === 'none') {
    raf = requestAnimationFrame(draw)
    return
  }
  tick++
  const kind = activeHoliday.value
  ctx.clearRect(0, 0, w, h)

  const fwRate = intensity.value === 'high' ? 46 : intensity.value === 'low' ? 110 : 72
  if ((kind === 'tet' || kind === 'national') && tick % fwRate === 15) {
    addFirework(kind === 'tet'
      ? ['#fde047', '#ef4444', '#fb7185', '#f59e0b']
      : ['#ef4444', '#facc15', '#ffffff'])
  }

  if (kind === 'christmas') drawSleigh()

  for (let i = 0; i < particles.length; i++) {
    const p = particles[i]
    p.phase += 0.025
    p.rot += p.vrot
    if (kind === 'christmas') p.x += Math.sin(p.phase) * 0.6
    else if (kind === 'tet' || kind === 'valentine') p.x += Math.sin(p.phase) * 0.8 + p.vx
    else if (kind === 'halloween') { p.x += p.vx || 1.6; p.y += Math.sin(p.phase * 2) * 0.9 }
    else if (kind === 'blackfriday') p.x += 2.6
    else p.x += p.vx
    p.y += p.vy

    if ((p.vy > 0 && p.y > h + 30) || (p.vy < 0 && p.y < -30) || p.x < -36 || p.x > w + 36) {
      particles[i] = spawnParticle(kind, false)
      continue
    }

    ctx.save()
    ctx.translate(p.x, p.y)
    ctx.rotate(p.rot)
    ctx.globalAlpha = p.alpha

    if (kind === 'christmas') {
      if (p.hue > 0.62) {
        ctx.strokeStyle = 'rgba(255,255,255,0.92)'
        ctx.lineWidth = 1.1
        drawCrystalSnow(p.r * 1.1)
      } else {
        ctx.fillStyle = p.hue > 0.18 ? '#ffffff' : 'rgba(224,242,254,0.85)'
        ctx.beginPath(); ctx.arc(0, 0, p.r * 0.55, 0, Math.PI * 2); ctx.fill()
      }
    } else if (kind === 'tet') {
      if (p.hue < 0.09) {
        // Bao lì xì mini
        ctx.rotate(-p.rot * 0.4)
        ctx.fillStyle = '#dc2626'
        ctx.beginPath(); ctx.roundRect(-p.r * 0.7, -p.r, p.r * 1.4, p.r * 2, 2); ctx.fill()
        ctx.fillStyle = '#facc15'
        ctx.beginPath(); ctx.arc(0, -p.r * 0.2, p.r * 0.28, 0, Math.PI * 2); ctx.fill()
      } else {
        ctx.fillStyle = p.hue > 0.34 ? '#facc15' : '#fb7185'
        for (let k = 0; k < 5; k++) {
          ctx.rotate((Math.PI * 2) / 5)
          ctx.beginPath(); ctx.ellipse(0, p.r * 0.72, p.r * 0.35, p.r * 0.62, 0, 0, Math.PI * 2); ctx.fill()
        }
        ctx.fillStyle = '#b45309'
        ctx.beginPath(); ctx.arc(0, 0, p.r * 0.24, 0, Math.PI * 2); ctx.fill()
      }
    } else if (kind === 'valentine') {
      ctx.rotate(-p.rot * 0.5)
      const s = p.r * 1.2
      ctx.fillStyle = p.hue > 0.4 ? '#ec4899' : '#f43f5e'
      ctx.beginPath()
      ctx.moveTo(0, s * 0.35)
      ctx.bezierCurveTo(-s, -s * 0.3, -s * 0.5, -s * 1.1, 0, -s * 0.4)
      ctx.bezierCurveTo(s * 0.5, -s * 1.1, s, -s * 0.3, 0, s * 0.35)
      ctx.fill()
    } else if (kind === 'midautumn') {
      ctx.rotate(-p.rot)
      if (p.hue > 0.75) {
        ctx.fillStyle = '#fef08a'
        ctx.beginPath(); ctx.arc(0, 0, p.r * 0.28, 0, Math.PI * 2); ctx.fill()
      } else {
        const rw = p.r * 1.15, rh = p.r * 1.45
        ctx.fillStyle = 'rgba(245, 158, 11, 0.88)'
        ctx.beginPath(); ctx.roundRect(-rw / 2, -rh / 2, rw, rh, 3); ctx.fill()
        ctx.fillStyle = '#fef08a'
        ctx.beginPath(); ctx.arc(0, rh * 0.16, rw * 0.24, 0, Math.PI * 2); ctx.fill()
      }
    } else if (kind === 'halloween') {
      ctx.rotate(-p.rot)
      if (p.hue > 0.52) {
        const wing = Math.sin(tick * 0.22 + p.phase) * 3.5
        ctx.fillStyle = '#1f1635'
        ctx.beginPath()
        ctx.moveTo(0, 0)
        ctx.quadraticCurveTo(-p.r * 1.35, -p.r + wing, -p.r * 2.2, wing)
        ctx.quadraticCurveTo(-p.r, p.r * 0.5, 0, p.r * 0.4)
        ctx.quadraticCurveTo(p.r, p.r * 0.5, p.r * 2.2, wing)
        ctx.quadraticCurveTo(p.r * 1.35, -p.r + wing, 0, 0)
        ctx.fill()
      } else if (p.hue < 0.12) {
        // Bóng ma chibi đáng yêu
        ctx.fillStyle = 'rgba(255,255,255,0.72)'
        ctx.beginPath(); ctx.arc(0, -p.r * 0.3, p.r * 0.75, Math.PI, 0); ctx.lineTo(p.r * 0.75, p.r * 0.8); ctx.lineTo(-p.r * 0.75, p.r * 0.8); ctx.closePath(); ctx.fill()
        ctx.fillStyle = '#1f1635'
        ctx.beginPath(); ctx.arc(-p.r * 0.24, -p.r * 0.25, 1.2, 0, Math.PI * 2); ctx.arc(p.r * 0.24, -p.r * 0.25, 1.2, 0, Math.PI * 2); ctx.fill()
      } else {
        ctx.fillStyle = p.hue > 0.28 ? '#fb923c' : '#a855f7'
        ctx.beginPath(); ctx.arc(0, 0, p.r * 0.55, 0, Math.PI * 2); ctx.fill()
      }
    } else if (kind === 'national') {
      ctx.fillStyle = p.hue > 0.22 ? '#facc15' : '#ef4444'
      ctx.beginPath()
      for (let k = 0; k < 5; k++) {
        const a1 = (k * 4 * Math.PI) / 5 - Math.PI / 2
        const px = Math.cos(a1) * p.r, py = Math.sin(a1) * p.r
        if (k === 0) ctx.moveTo(px, py); else ctx.lineTo(px, py)
      }
      ctx.closePath(); ctx.fill()
    } else if (kind === 'blackfriday') {
      ctx.rotate(-p.rot + Math.PI / 4)
      ctx.strokeStyle = p.hue > 0.4 ? '#f97316' : '#ef4444'
      ctx.lineWidth = 2.2
      ctx.beginPath(); ctx.moveTo(0, -p.r * 2.6); ctx.lineTo(0, p.r * 2.6); ctx.stroke()
    }
    ctx.restore()
  }

  // Pháo hoa có đuôi vệt sáng
  for (let i = bursts.length - 1; i >= 0; i--) {
    const b = bursts[i]
    b.px = b.x; b.py = b.y
    b.x += b.vx; b.y += b.vy; b.vy += 0.045; b.life -= 0.022
    if (b.life <= 0) { bursts.splice(i, 1); continue }
    ctx.save()
    ctx.globalAlpha = b.life
    ctx.strokeStyle = b.col
    ctx.lineWidth = b.ring ? 2.2 : 1.5
    ctx.beginPath(); ctx.moveTo(b.px, b.py); ctx.lineTo(b.x, b.y); ctx.stroke()
    ctx.restore()
  }

  // Vệt tương tác theo chuột
  for (let i = cursorTrail.length - 1; i >= 0; i--) {
    const c = cursorTrail[i]
    c.x += c.vx; c.y += c.vy; c.vy += 0.03; c.life -= 0.04
    if (c.life <= 0) { cursorTrail.splice(i, 1); continue }
    ctx.save()
    ctx.globalAlpha = c.life * 0.85
    ctx.fillStyle = c.col
    ctx.beginPath(); ctx.arc(c.x, c.y, c.r * c.life, 0, Math.PI * 2); ctx.fill()
    ctx.restore()
  }

  raf = requestAnimationFrame(draw)
}

function restart() {
  cancelAnimationFrame(raf)
  resize()
  initParticles()
  if (shouldRun.value && activeHoliday.value !== 'none') raf = requestAnimationFrame(draw)
}

watch([activeHoliday, intensity, shouldRun], () => setTimeout(restart, 20))

onMounted(() => {
  restart()
  window.addEventListener('resize', restart)
  window.addEventListener('pointermove', onPointerMove, { passive: true })
  window.addEventListener('pointerdown', onPointerDown, { passive: true })
})
onUnmounted(() => {
  cancelAnimationFrame(raf)
  window.removeEventListener('resize', restart)
  window.removeEventListener('pointermove', onPointerMove)
  window.removeEventListener('pointerdown', onPointerDown)
})
</script>

<style scoped>
.hfx { position: fixed; inset: 0; pointer-events: none; z-index: 65; overflow: hidden; }
.hfx.preview { position: absolute; z-index: 4; }
.hfx-cv { width: 100%; height: 100%; display: block; }
</style>
