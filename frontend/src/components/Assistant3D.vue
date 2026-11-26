<template>
  <div v-if="enabled" class="bot3d-root">
    <!-- Nút gọi lại khi khách thu nhỏ Trợ lý 3D -->
    <button v-if="assistantState.minimized" type="button" class="bot3d-mini" title="Gọi Trợ lý Model 3D ARES-Bot" @click="restoreBot">
      <span>🤖</span><small>Trợ lý 3D</small>
    </button>

    <!-- Trợ lý Model 3D di động trên màn hình -->
    <div
      v-else
      ref="actorRef"
      class="bot3d-actor"
      :class="{ dragging, panel: assistantState.panelOpen }"
      :style="{ transform: `translate3d(${Math.round(pos.x)}px, ${Math.round(pos.y)}px, 0)` }"
    >
      <!-- Bong bóng thoại tự động & tương tác -->
      <transition name="bb">
        <div
          v-if="assistantState.bubbleVisible && !assistantState.panelOpen"
          :class="['bot3d-bubble', flipLeft ? 'left' : 'right']"
          @click.stop
        >
          <button type="button" class="bb-close" aria-label="Đóng lời thoại" @click="assistantState.bubbleVisible = false">✕</button>
          <p class="bb-txt">{{ assistantState.bubbleText }}</p>
          <div v-if="assistantState.bubbleActions?.length" class="bb-acts">
            <button
              v-for="(ac, idx) in assistantState.bubbleActions"
              :key="idx"
              type="button"
              @click="runBubbleAction(ac)"
            >{{ ac.label }}</button>
          </div>
        </div>
      </transition>

      <!-- Bảng điều khiển & hỏi đáp trực tiếp bên cạnh Model 3D -->
      <transition name="bb">
        <section
          v-if="assistantState.panelOpen"
          :class="['bot3d-panel', flipLeft ? 'left' : 'right', flipUp ? 'up' : 'down']"
          aria-label="Điều khiển Trợ lý 3D ARES"
          @click.stop
        >
          <header class="bp-head">
            <div>
              <b>🤖 ARES-Bot 3D</b>
              <small>{{ holidayMeta.icon }} {{ holidayMeta.botCostume }}</small>
            </div>
            <div class="bp-ctrl">
              <button type="button" :title="assistantState.roamMode === 'free' ? 'Đang tự đi dạo' : 'Đứng yên ở góc'" @click="toggleRoam">
                {{ assistantState.roamMode === 'free' ? '🏃 Đi dạo' : '📌 Đứng yên' }}
              </button>
              <button type="button" title="Biểu diễn xoay 3D" @click="doCelebrate">🎉</button>
              <button type="button" title="Thu nhỏ trợ lý 3D" @click="minimizeBot">—</button>
              <button type="button" title="Đóng bảng" @click="assistantState.panelOpen = false">✕</button>
            </div>
          </header>

          <div class="bp-body">
            <div v-if="miniReply" class="bp-reply">
              <div class="bp-reply-txt" v-html="renderMiniMd(miniReply.text)" />
              <div v-if="miniReply.executed?.length" class="bp-exec">
                <span v-for="(ex, ei) in miniReply.executed" :key="ei">⚡ {{ ex }}</span>
              </div>
              <div v-if="miniReply.products?.length" class="bp-prods">
                <div v-for="p in miniReply.products.slice(0, 3)" :key="p.id" class="bp-prod">
                  <img :src="p.image || '/images/logo-mark.png'" alt="" />
                  <div class="bp-pi">
                    <b @click="goProduct(p.id)">{{ p.name }}</b>
                    <small>{{ vnd(p.price) }}</small>
                  </div>
                  <button type="button" :disabled="!p.stock" @click="quickAdd(p)">+ Giỏ</button>
                </div>
              </div>
            </div>
            <p v-else class="bp-hint">
              Hỏi bất cứ điều gì hoặc ra lệnh cho mình thao tác trực tiếp giúp bạn (ví dụ: <i>"Lọc xe RC dưới 2 triệu"</i>, <i>"Bật chế độ tối"</i>, <i>"Thêm xe này vào giỏ"</i>).
            </p>
          </div>

          <div class="bp-quick">
            <button type="button" @click="submitMini('Flash sale hôm nay')">⚡ Flash Sale</button>
            <button type="button" @click="submitMini('Lọc xe RC dưới 2 triệu')">🔍 Lọc RC &lt; 2tr</button>
            <button type="button" @click="submitMini('Mở giỏ hàng')">🛒 Mở giỏ</button>
            <button type="button" @click="submitMini('Gợi ý quà tặng dưới 1tr')">🎁 Quà &lt; 1tr</button>
            <button type="button" @click="toggleModeCmd">{{ mode === 'dark' ? '☀ Chế độ sáng' : '🌙 Chế độ tối' }}</button>
            <button type="button" class="full" @click="openFullChat">💬 Mở khung Chat lớn</button>
          </div>

          <form class="bp-form" @submit.prevent="submitMini()">
            <button v-if="hasVoice" type="button" :class="['bp-mic', { rec: listening }]" title="Nói tiếng Việt" @click="toggleVoice">🎤</button>
            <input v-model="miniInput" maxlength="300" placeholder="Hỏi AI hoặc ra lệnh thao tác…" :disabled="miniBusy" />
            <button type="submit" :disabled="!miniInput.trim() || miniBusy">{{ miniBusy ? '…' : 'Gửi' }}</button>
          </form>
        </section>
      </transition>

      <!-- Sân khấu Model 3D Three.js (hoặc SVG chibi fallback) -->
      <div
        class="bot3d-stage"
        title="Bấm để hỏi & điều khiển ARES-Bot 3D · Kéo để di chuyển"
        @pointerdown="onPointerDown"
      >
        <div class="bot3d-shadow" />
        <canvas v-show="webglReady" ref="cvRef" class="bot3d-cv" />
        <div v-if="!webglReady" class="bot3d-svg-fb">
          <svg viewBox="0 0 120 130" width="110" height="120">
            <ellipse cx="60" cy="116" rx="26" ry="7" fill="rgba(0,0,0,.22)" />
            <rect x="34" y="64" width="52" height="40" rx="16" fill="#f8fafc" stroke="#c81e1e" stroke-width="3" />
            <circle cx="60" cy="84" r="9" fill="#38bdf8" />
            <circle cx="60" cy="40" r="28" fill="#f8fafc" stroke="#c81e1e" stroke-width="3" />
            <rect x="40" y="29" width="40" height="18" rx="9" fill="#0f172a" />
            <circle cx="51" cy="38" r="4" fill="#38bdf8" />
            <circle cx="69" cy="38" r="4" fill="#38bdf8" />
          </svg>
        </div>
        <span class="bot3d-tag">{{ holidayMeta.icon }} ARES-Bot 3D</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { assistant3d, effectiveHoliday, mode } from '../stores/theme'
import { assistantState, setBotMood, sayBot } from '../stores/assistant'
import { getHolidayMeta } from '../holidays'
import { mountAssistant3D } from '../assistant/assistant3dScene'
import { executeCommands, tryLocalQuickCommand } from '../assistant/assistantAgent'
import { useCart } from '../stores/cart'
import { usePrefs, toast } from '../stores/prefs'
import { vnd } from '../format'
import api from '../api'

const route = useRoute(), router = useRouter(), cart = useCart(), prefs = usePrefs()
const enabled = computed(() => assistant3d.value && !route.path.startsWith('/admin') && !route.meta.bare)
const holidayMeta = computed(() => getHolidayMeta(effectiveHoliday.value))

const cvRef = ref(null)
const actorRef = ref(null)
const webglReady = ref(false)
let sceneCtrl = null

// Vị trí màn hình & chuyển động tự do
const pos = reactive({ x: 30, y: 300 })
const target = reactive({ x: 30, y: 300 })
const dragging = ref(false)
let dragInfo = null
let moveRaf = 0
let roamInterval = 0
let roamPausedUntil = 0

const flipLeft = computed(() => typeof window !== 'undefined' && pos.x > window.innerWidth * 0.56)
const flipUp = computed(() => typeof window !== 'undefined' && pos.y > window.innerHeight * 0.52)

// Bảng hỏi đáp mini
const miniInput = ref('')
const miniBusy = ref(false)
const miniReply = ref(null)
const listening = ref(false)
const SpeechRec = typeof window !== 'undefined' && (window.SpeechRecognition || window.webkitSpeechRecognition)
const hasVoice = !!SpeechRec
let rec = null

function renderMiniMd(raw) {
  return String(raw || '')
    .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
    .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
    .replace(/\*(.+?)\*/g, '<em>$1</em>')
    .replace(/\n/g, '<br>')
}

function clampPos(x, y) {
  const maxX = Math.max(12, window.innerWidth - 156)
  const maxY = Math.max(82, window.innerHeight - 178)
  return {
    x: Math.max(12, Math.min(maxX, x)),
    y: Math.max(82, Math.min(maxY, y))
  }
}

function defaultDock() {
  return clampPos(window.innerWidth - 178, window.innerHeight - 250)
}

function pickNextRoamDestination() {
  if (!enabled.value || assistantState.minimized || assistantState.panelOpen || dragging.value) return
  if (Date.now() < roamPausedUntil) return
  if (matchMedia('(prefers-reduced-motion: reduce)').matches || window.innerWidth < 640) return
  if (assistantState.roamMode === 'dock') {
    const d = defaultDock()
    target.x = d.x; target.y = d.y
    return
  }

  // 45% xác suất ghé thăm một thẻ sản phẩm hoặc khung nổi bật đang hiển thị trong viewport!
  const cards = Array.from(document.querySelectorAll('.pcard, .jh-flash, .tile, .ccard'))
    .filter(el => {
      const r = el.getBoundingClientRect()
      return r.width > 80 && r.top > 90 && r.bottom < window.innerHeight - 80
    })

  if (cards.length && Math.random() < 0.45) {
    const pick = cards[Math.floor(Math.random() * cards.length)]
    const r = pick.getBoundingClientRect()
    const dest = clampPos(r.right - 65, r.top - 30)
    target.x = dest.x; target.y = dest.y
    const nameEl = pick.querySelector('.name, h3, b')
    const prodLink = pick.querySelector('a[href*="/products/"]')
    const prodId = prodLink ? prodLink.getAttribute('href')?.match(/\/products\/(\d+)/)?.[1] : null
    if (nameEl && !assistantState.bubbleVisible && Math.random() < 0.65) {
      const pname = nameEl.textContent?.trim()
      if (pname) {
        const acts = []
        if (prodId) {
          acts.push({ label: 'Xem mẫu này', type: 'nav', to: `/products/${prodId}` })
          acts.push({ label: 'Hỏi AI về xe này', type: 'ask', prompt: `Tư vấn mẫu ${pname}` })
        }
        setTimeout(() => {
          if (!assistantState.panelOpen && !dragging.value) {
            setBotMood('wave', 2200)
            sayBot(`Mẫu “${pname.slice(0, 42)}” này đang rất hot đó! Bạn muốn mình xem chi tiết không?`, acts, 6000)
          }
        }, 1200)
      }
    }
    return
  }

  // Đi dạo ngẫu nhiên ở vùng rìa đẹp mắt (tránh che chính giữa màn hình)
  const w = window.innerWidth, h = window.innerHeight
  const onLeft = Math.random() < 0.5
  const rx = onLeft ? 22 + Math.random() * Math.min(180, w * 0.22) : w - 180 - Math.random() * Math.min(220, w * 0.22)
  const ry = 110 + Math.random() * Math.max(120, h - 320)
  const dest = clampPos(rx, ry)
  target.x = dest.x; target.y = dest.y
}

function tickMove() {
  moveRaf = requestAnimationFrame(tickMove)
  if (!enabled.value || assistantState.minimized || dragging.value || document.hidden) return

  const dx = target.x - pos.x
  const dy = target.y - pos.y
  const dist = Math.hypot(dx, dy)

  if (dist > 1.5) {
    const speed = assistantState.pendingFlightTarget ? 0.1 : 0.042
    const vx = dx * speed
    const vy = dy * speed
    pos.x += vx
    pos.y += vy
    sceneCtrl?.setVelocity(vx, vy)
    if (assistantState.mood === 'idle') sceneCtrl?.setMood('walk')
  } else {
    pos.x = target.x
    pos.y = target.y
    sceneCtrl?.setVelocity(0, 0)
    if (assistantState.mood === 'idle') sceneCtrl?.setMood('idle')
  }
}

function onWinMouseMove(e) {
  if (dragging.value && dragInfo) {
    const moved = Math.hypot(e.clientX - dragInfo.sx, e.clientY - dragInfo.sy)
    if (moved >= 6) dragInfo.moved = true
    const c = clampPos(dragInfo.ox + (e.clientX - dragInfo.sx), dragInfo.oy + (e.clientY - dragInfo.sy))
    pos.x = target.x = c.x
    pos.y = target.y = c.y
    return
  }
  if (!sceneCtrl) return
  const nx = ((e.clientX - (pos.x + 75)) / Math.max(250, window.innerWidth * 0.45))
  const ny = ((e.clientY - (pos.y + 70)) / Math.max(250, window.innerHeight * 0.45))
  sceneCtrl.setLookTarget(nx, ny)
}

function onPointerDown(e) {
  if (e.button !== 0) return
  e.preventDefault()
  dragInfo = { sx: e.clientX, sy: e.clientY, ox: pos.x, oy: pos.y, moved: false }
  dragging.value = true
  roamPausedUntil = Date.now() + 20000
}

function onPointerUp() {
  if (!dragging.value) return
  const wasClick = dragInfo && !dragInfo.moved
  dragging.value = false
  dragInfo = null
  if (wasClick) {
    assistantState.panelOpen = !assistantState.panelOpen
    if (assistantState.panelOpen) {
      assistantState.bubbleVisible = false
      setBotMood('wave', 1500)
    }
  }
}

function onResize() {
  const c = clampPos(pos.x, pos.y)
  pos.x = target.x = c.x
  pos.y = target.y = c.y
}

function toggleRoam() {
  assistantState.roamMode = assistantState.roamMode === 'free' ? 'dock' : 'free'
  roamPausedUntil = 0
  pickNextRoamDestination()
}

function doCelebrate() {
  setBotMood('celebrate', 2600)
  toast('ARES-Bot 3D vừa biểu diễn xoay người chào bạn!')
}

function minimizeBot() {
  assistantState.panelOpen = false
  assistantState.bubbleVisible = false
  assistantState.minimized = true
}

function restoreBot() {
  assistantState.minimized = false
  nextTick(initThree)
  setBotMood('wave', 2200)
  sayBot(holidayMeta.value.botGreet, [], 6000)
}

function openFullChat() {
  assistantState.panelOpen = false
  assistantState.chatOpen = true
  window.dispatchEvent(new CustomEvent('ares:open-chat'))
}

function toggleModeCmd() {
  const nextMode = mode.value === 'dark' ? 'light' : 'dark'
  executeCommands([{ type: 'SET_MODE', mode: nextMode, label: nextMode === 'dark' ? 'Đã bật chế độ Tối' : 'Đã bật chế độ Sáng' }], { router, cart, prefs, toast })
}

function goProduct(id) {
  assistantState.panelOpen = false
  router.push(`/products/${id}`)
}

function quickAdd(p) {
  executeCommands([{ type: 'ADD_TO_CART', product: p, quantity: 1 }], { router, cart, prefs, toast })
}

async function submitMini(preset) {
  const q = (preset ?? miniInput.value).trim()
  if (!q || miniBusy.value) return
  if (!preset) miniInput.value = ''

  const localMsg = tryLocalQuickCommand(q, { router, cart, prefs, toast })
  if (localMsg) {
    miniReply.value = { text: localMsg, executed: [q], products: [] }
    return
  }

  miniBusy.value = true
  setBotMood('think')
  try {
    const sid = localStorage.getItem('chatSession') || ('c' + Date.now().toString(36))
    localStorage.setItem('chatSession', sid)
    const m = route.path.match(/^\/products\/(\d+)/)
    const productId = m ? Number(m[1]) : null
    const { data } = await api.post(`/public/bot/${sid}`, { text: q, productId, page: route.path })
    let executed = []
    if (data.commands?.length) {
      executed = await executeCommands(data.commands, { router, cart, prefs, toast })
    } else {
      setBotMood('happy', 2200)
    }
    miniReply.value = { text: data.text, products: data.products || [], executed }
  } catch {
    miniReply.value = { text: 'Mạng hơi chậm chút, bạn thử lại hoặc mở Khung Chat Lớn nhé!', products: [], executed: [] }
    setBotMood('idle')
  } finally {
    miniBusy.value = false
  }
}

function runBubbleAction(ac) {
  assistantState.bubbleVisible = false
  if (ac.type === 'nav' && ac.to) router.push(ac.to)
  else if (ac.type === 'ask' && ac.prompt) {
    assistantState.panelOpen = true
    submitMini(ac.prompt)
  }
}

function toggleVoice() {
  if (!SpeechRec) return
  if (listening.value) { rec?.stop(); listening.value = false; return }
  rec = new SpeechRec()
  rec.lang = 'vi-VN'
  rec.interimResults = false
  rec.onresult = e => {
    const t = e.results?.[0]?.[0]?.transcript || ''
    if (t.trim()) { miniInput.value = t.trim(); submitMini(t.trim()) }
    listening.value = false
  }
  rec.onerror = () => { listening.value = false }
  rec.onend = () => { listening.value = false }
  listening.value = true
  rec.start()
}

async function initThree() {
  if (sceneCtrl) { sceneCtrl.dispose(); sceneCtrl = null }
  if (!enabled.value || assistantState.minimized || !cvRef.value) return
  const ctrl = await mountAssistant3D(cvRef.value)
  if (ctrl) {
    sceneCtrl = ctrl
    webglReady.value = true
    ctrl.setHoliday(effectiveHoliday.value)
    ctrl.setMood(assistantState.mood)
  } else {
    webglReady.value = false
  }
}

watch(effectiveHoliday, h => { sceneCtrl?.setHoliday(h) })
watch(() => assistantState.mood, m => { sceneCtrl?.setMood(m) })
watch(() => assistantState.pendingFlightTarget, ft => {
  if (!ft) return
  const c = clampPos(ft.x, ft.y)
  target.x = c.x; target.y = c.y
  roamPausedUntil = Date.now() + 12000
  if (ft.mood) setBotMood(ft.mood, 2800)
  if (ft.message) sayBot(ft.message, [], 5500)
})
watch(() => cart.fly, () => {
  if (!enabled.value || assistantState.minimized) return
  setBotMood('celebrate', 2400)
  sayBot('Tuyệt vời! Bạn có thể bấm “Mở giỏ” hoặc hỏi mình mã giảm giá tốt nhất nhé!', [{ label: 'Mở giỏ hàng', type: 'nav', to: '/cart' }], 5000)
})
watch(() => route.path, (p) => {
  if (!enabled.value || assistantState.minimized || assistantState.panelOpen) return
  if (/^\/products\/\d+/.test(p)) {
    sayBot('Bạn đang xem chi tiết xe! Bấm vào mình để hỏi thông số hoặc nhờ mình thêm vào giỏ nhé.', [{ label: 'Tư vấn mẫu này', type: 'ask', prompt: 'Tư vấn mẫu xe đang xem' }], 5500)
  } else if (p === '/checkout') {
    sayBot('Cần mình hỗ trợ kiểm tra mã giảm giá hay phương thức thanh toán Sandbox không?', [{ label: 'Hỏi thanh toán', type: 'ask', prompt: 'Các phương thức thanh toán' }], 5000)
  }
})
watch([enabled, () => assistantState.minimized], ([en, min]) => {
  if (en && !min) nextTick(initThree)
  else if (sceneCtrl) { sceneCtrl.dispose(); sceneCtrl = null }
})

onMounted(() => {
  const start = defaultDock()
  pos.x = target.x = start.x
  pos.y = target.y = start.y
  nextTick(initThree)
  moveRaf = requestAnimationFrame(tickMove)
  roamInterval = setInterval(pickNextRoamDestination, 8500)
  window.addEventListener('pointermove', onWinMouseMove, { passive: true })
  window.addEventListener('pointerup', onPointerUp)
  window.addEventListener('resize', onResize)
  setTimeout(() => {
    if (enabled.value && !assistantState.minimized && !assistantState.panelOpen) {
      setBotMood('wave', 2500)
      sayBot(holidayMeta.value.botGreet, [], 6500)
    }
  }, 1600)
})

onUnmounted(() => {
  cancelAnimationFrame(moveRaf)
  clearInterval(roamInterval)
  window.removeEventListener('pointermove', onWinMouseMove)
  window.removeEventListener('pointerup', onPointerUp)
  window.removeEventListener('resize', onResize)
  sceneCtrl?.dispose()
  rec?.stop()
})
</script>

<style scoped>
.bot3d-root { position: fixed; inset: 0; pointer-events: none; z-index: 108; }
.bot3d-mini {
  position: fixed; right: 86px; bottom: 22px; pointer-events: auto;
  display: inline-flex; align-items: center; gap: 6px; padding: 9px 14px;
  border-radius: 99px; border: 1.5px solid var(--primary);
  background: var(--surface); color: var(--text); font: 700 .78rem inherit;
  box-shadow: 0 8px 24px rgba(0,0,0,.22); cursor: pointer;
}
.bot3d-mini:hover { transform: translateY(-2px); }

.bot3d-actor {
  position: fixed; top: 0; left: 0; width: 146px; height: 168px;
  pointer-events: none; user-select: none; will-change: transform;
}
.bot3d-stage {
  position: relative; width: 146px; height: 164px; pointer-events: auto;
  cursor: grab; display: flex; flex-direction: column; align-items: center; justify-content: center;
}
.bot3d-actor.dragging .bot3d-stage { cursor: grabbing; transform: scale(1.04); }
.bot3d-cv { width: 146px; height: 152px; display: block; filter: drop-shadow(0 10px 16px rgba(0,0,0,.25)); }
.bot3d-shadow {
  position: absolute; bottom: 16px; width: 64px; height: 14px; border-radius: 50%;
  background: radial-gradient(circle, rgba(0,0,0,.32), transparent 72%);
  pointer-events: none;
}
.bot3d-tag {
  position: absolute; bottom: 2px; padding: 2px 9px; border-radius: 99px;
  background: color-mix(in srgb, var(--surface) 92%, transparent);
  color: var(--text); border: 1px solid color-mix(in srgb, var(--primary) 45%, var(--border));
  font-size: .66rem; font-weight: 800; box-shadow: 0 4px 10px rgba(0,0,0,.15);
  white-space: nowrap;
}

.bot3d-bubble {
  position: absolute; top: 4px; width: 248px; pointer-events: auto;
  background: var(--surface); color: var(--text);
  border: 1.5px solid var(--primary); border-radius: 14px;
  padding: 10px 12px; font-size: .78rem; line-height: 1.45;
  box-shadow: 0 14px 32px -8px rgba(0,0,0,.28);
}
.bot3d-bubble.right { left: 152px; }
.bot3d-bubble.left { right: 152px; }
.bb-close {
  position: absolute; top: 5px; right: 7px; border: none; background: transparent;
  color: var(--muted); cursor: pointer; font-size: .75rem;
}
.bb-txt { margin: 0; padding-right: 14px; }
.bb-acts { display: flex; flex-wrap: wrap; gap: 5px; margin-top: 7px; }
.bb-acts button {
  border: 1px solid var(--primary); background: var(--bronze-soft); color: var(--text);
  border-radius: 99px; padding: 3px 9px; font-size: .7rem; font-weight: 700; cursor: pointer;
}
.bb-acts button:hover { background: var(--primary); color: #fff; }

.bot3d-panel {
  position: absolute; width: 320px; pointer-events: auto;
  background: var(--surface); color: var(--text);
  border: 1.5px solid var(--primary); border-radius: 16px;
  box-shadow: 0 24px 54px -14px rgba(0,0,0,.38); overflow: hidden;
  display: flex; flex-direction: column;
}
.bot3d-panel.right { left: 154px; }
.bot3d-panel.left { right: 154px; }
.bot3d-panel.down { top: 0; }
.bot3d-panel.up { bottom: 0; }

.bp-head {
  display: flex; justify-content: space-between; align-items: center; gap: 6px;
  padding: 10px 12px; background: #111; color: #fff; border-bottom: 2px solid var(--primary);
}
.bp-head b { display: block; font-size: .85rem; }
.bp-head small { display: block; font-size: .68rem; color: #cbd5e1; }
.bp-ctrl { display: flex; gap: 4px; align-items: center; }
.bp-ctrl button {
  background: rgba(255,255,255,.12); border: 1px solid rgba(255,255,255,.22);
  color: #fff; border-radius: 6px; padding: 3px 7px; font-size: .68rem; font-weight: 700; cursor: pointer;
}
.bp-body { padding: 10px 12px; max-height: 205px; overflow-y: auto; font-size: .78rem; line-height: 1.45; }
.bp-hint { margin: 0; color: var(--muted); }
.bp-exec { display: flex; flex-wrap: wrap; gap: 4px; margin-top: 6px; }
.bp-exec span {
  background: var(--bronze-soft); color: var(--primary); border: 1px solid var(--primary);
  padding: 2px 7px; border-radius: 99px; font-size: .68rem; font-weight: 700;
}
.bp-prods { display: flex; flex-direction: column; gap: 6px; margin-top: 8px; }
.bp-prod {
  display: flex; align-items: center; gap: 7px; padding: 5px;
  border: 1px solid var(--border); border-radius: 8px; background: var(--bg);
}
.bp-prod img { width: 38px; height: 28px; object-fit: cover; border-radius: 4px; }
.bp-pi { flex: 1; min-width: 0; }
.bp-pi b { display: block; font-size: .74rem; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; cursor: pointer; }
.bp-pi small { color: var(--muted); font-size: .68rem; }
.bp-prod button {
  border: 1px solid var(--primary); background: var(--primary); color: #fff;
  padding: 3px 7px; border-radius: 6px; font-size: .68rem; font-weight: 700; cursor: pointer;
}

.bp-quick {
  display: flex; flex-wrap: wrap; gap: 5px; padding: 8px 10px;
  border-top: 1px solid var(--border); background: var(--bg-2);
}
.bp-quick button {
  border: 1px solid var(--border); background: var(--surface); color: var(--text);
  padding: 3px 8px; border-radius: 99px; font-size: .69rem; font-weight: 600; cursor: pointer;
}
.bp-quick button:hover { border-color: var(--primary); color: var(--primary); }
.bp-quick button.full { background: var(--primary); color: #fff; border-color: var(--primary); }

.bp-form { display: flex; gap: 5px; padding: 8px 10px; border-top: 1px solid var(--border); }
.bp-form input {
  flex: 1; min-width: 0; border: 1px solid var(--border); border-radius: 8px;
  padding: 6px 9px; font-size: .78rem; background: var(--bg); color: var(--text);
}
.bp-form button[type="submit"] {
  border: none; border-radius: 8px; padding: 6px 11px;
  background: var(--primary); color: #fff; font-weight: 700; font-size: .76rem; cursor: pointer;
}
.bp-mic {
  width: 30px; border: 1px solid var(--border); border-radius: 8px; background: var(--bg); cursor: pointer;
}
.bp-mic.rec { border-color: var(--danger); background: #fee2e2; }

.bb-enter-active, .bb-leave-active { transition: opacity .18s ease, transform .18s ease; }
.bb-enter-from, .bb-leave-to { opacity: 0; transform: scale(.92); }

@media (max-width: 899px) {
  .bot3d-mini { right: 76px; bottom: calc(74px + env(safe-area-inset-bottom)); }
  .bot3d-panel { position: fixed !important; left: 10px !important; right: 10px !important; bottom: calc(140px + env(safe-area-inset-bottom)) !important; top: auto !important; width: auto; }
  .bot3d-bubble { width: 200px; }
}
</style>
