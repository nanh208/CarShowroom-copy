<template>
  <div v-if="enabled" class="bot3d-root">
    <!-- Nút gọi lại khi khách thu nhỏ Quýt Nhỏ -->
    <button
      v-if="assistantState.minimized"
      type="button"
      class="bot3d-mini"
      :style="{ borderColor: activeCostume.borderColor }"
      title="Gọi Trợ lý Quýt Nhỏ"
      @click="restoreBot"
    >
      <img :src="activeCostume.avatar" class="bot3d-mini-av" :style="{ borderColor: activeCostume.borderColor }" alt="Quýt Nhỏ" />
      <small>Quýt Nhỏ</small>
    </button>

    <!-- Trợ lý Chibi HD Quýt Nhỏ 60fps không reactivity lag -->
    <div
      v-else
      ref="actorRef"
      class="bot3d-actor"
      :class="{ dragging, 'panel-open': assistantState.panelOpen }"
    >
      <!-- Bong bóng thoại tự động & tương tác -->
      <transition name="bb">
        <div
          v-if="assistantState.bubbleVisible && !assistantState.panelOpen"
          :class="['bot3d-bubble', flipLeft ? 'left' : 'right']"
          :style="{ borderColor: activeCostume.borderColor }"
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

      <!-- Bảng điều khiển trang phục, biểu cảm & hỏi đáp trực tiếp -->
      <transition name="bb">
        <section
          v-if="assistantState.panelOpen"
          :class="['bot3d-panel', flipLeft ? 'left' : 'right', flipUp ? 'up' : 'down']"
          :style="{ borderColor: activeCostume.borderColor }"
          aria-label="Điều khiển Trợ lý Quýt Nhỏ"
          @click.stop
        >
          <header class="bp-head" :style="{ background: activeCostume.headBg, borderBottomColor: activeCostume.borderColor }">
            <div class="bp-title">
              <img :src="activeCostume.avatar" class="bp-av" :style="{ borderColor: activeCostume.borderColor }" alt="Quýt Nhỏ" />
              <div>
                <b>Quýt Nhỏ · Trợ lý ARES</b>
                <small>{{ activeCostume.label }} · AI 2.0</small>
              </div>
            </div>
            <div class="bp-ctrl">
              <button type="button" title="Vẫy tay chào" aria-label="Vẫy tay" @click="doEmote('wave', 2600)">
                <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2"><path d="M18 11V6a2 2 0 0 0-4 0v4M14 10V4a2 2 0 0 0-4 0v6M10 10.5V6a2 2 0 0 0-4 0v8l-1.5-1.5a2 2 0 0 0-2.8 2.8l4.8 4.8A5 5 0 0 0 10 22h4a6 6 0 0 0 6-6v-5a2 2 0 0 0-2-2z"/></svg>
              </button>
              <button type="button" title="Xoay 360 độ" aria-label="Xoay 360 độ" @click="doEmote('spin', 2600)">
                <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 12a9 9 0 1 1-3-6.7L21 8"/><path d="M21 3v5h-5"/></svg>
              </button>
              <button type="button" title="Thu nhỏ" aria-label="Thu nhỏ" @click="minimizeBot">—</button>
              <button type="button" title="Ẩn model 3D" aria-label="Ẩn model 3D" @click="hideModel3d">
                <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2"><path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24"/><line x1="1" y1="1" x2="23" y2="23"/></svg>
              </button>
              <button type="button" title="Đóng bảng" aria-label="Đóng bảng" @click="assistantState.panelOpen = false">✕</button>
            </div>
          </header>

          <!-- Tabs gọn 2 chế độ: Hỏi AI & Trang phục -->
          <div class="bp-tabs" role="tablist">
            <button type="button" role="tab" :aria-selected="panelTab === 'chat'" :class="{ on: panelTab === 'chat' }" @click="panelTab = 'chat'">
              <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/></svg>
              Hỏi &amp; Lệnh nhanh
            </button>
            <button type="button" role="tab" :aria-selected="panelTab === 'style'" :class="{ on: panelTab === 'style' }" @click="panelTab = 'style'">
              <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2"><path d="M20.38 3.46 16 2a4 4 0 0 1-8 0L3.62 3.46a2 2 0 0 0-1.34 2.23l.58 3.47a1 1 0 0 0 .99.84H6v10c0 1.1.9 2 2 2h8a2 2 0 0 0 2-2V10h2.15a1 1 0 0 0 .99-.84l.58-3.47a2 2 0 0 0-1.34-2.23z"/></svg>
              Trang phục &amp; Điệu bộ
            </button>
          </div>

          <template v-if="panelTab === 'style'">
            <div class="bp-wardrobe">
              <button
                type="button"
                :class="{ on: assistantState.costumeOverride === 'auto' }"
                @click="setCostume('auto')"
              >Tự động theo lễ</button>
              <button
                v-for="c in QUYTNHO_COSTUME_LIST"
                :key="c.key"
                type="button"
                :class="{ on: assistantState.costumeOverride === c.key }"
                @click="setCostume(c.key)"
              >{{ c.shortLabel }}</button>
            </div>
            <div class="bp-rigbar">
              <button type="button" :class="{ on: assistantState.mood === 'wave' }" @click="doEmote('wave', 2600)">Vẫy tay</button>
              <button type="button" :class="{ on: assistantState.mood === 'spin' }" @click="doEmote('spin', 2600)">Xoay 360°</button>
              <button type="button" :class="{ on: assistantState.mood === 'celebrate' }" @click="doEmote('celebrate', 2800)">Cổ vũ</button>
              <button type="button" class="roam-btn" @click="toggleRoam">{{ assistantState.roamMode === 'free' ? 'Đang đi dạo' : 'Đang đứng yên' }}</button>
            </div>
            <div class="bp-hide-row">
              <button type="button" class="bp-hide-action" @click="hideModel3d">
                <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2"><path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24"/><line x1="1" y1="1" x2="23" y2="23"/></svg>
                Ẩn model 3D Quýt Nhỏ
              </button>
            </div>
          </template>

          <template v-else>
            <div class="bp-body">
              <div v-if="miniReply" class="bp-reply">
                <div class="bp-reply-txt" v-html="renderMiniMd(miniReply.text)" />
                <div v-if="miniReply.executed?.length" class="bp-exec">
                  <span v-for="(ex, ei) in miniReply.executed" :key="ei">{{ ex }}</span>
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
                Mình là <b>Quýt Nhỏ</b> ({{ activeCostume.label }}). Kéo mình đi quanh showroom, chọn trang phục hoặc nhờ mình tìm xe &amp; thêm giỏ giúp bạn!
              </p>
            </div>

            <div class="bp-quick">
              <button type="button" @click="submitMini('Flash sale hôm nay')">Flash Sale</button>
              <button type="button" @click="submitMini('Lọc xe RC dưới 2 triệu')">Xe RC &lt; 2tr</button>
              <button type="button" @click="submitMini('Mở giỏ hàng')">Mở giỏ</button>
              <button type="button" @click="submitMini('Gợi ý quà tặng dưới 1tr')">Quà &lt; 1tr</button>
              <button type="button" @click="toggleModeCmd">{{ mode === 'dark' ? 'Nền sáng' : 'Nền tối' }}</button>
              <button type="button" class="full" @click="openFullChat">Khung Chat Lớn</button>
            </div>
          </template>

          <form class="bp-form" @submit.prevent="submitMini()">
            <button v-if="hasVoice" type="button" :class="['bp-mic', { rec: listening }]" title="Nói tiếng Việt" aria-label="Nói tiếng Việt" @click="toggleVoice">
              <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2"><rect x="9" y="2" width="6" height="11" rx="3"/><path d="M5 10a7 7 0 0 0 14 0M12 17v5M8 22h8"/></svg>
            </button>
            <input v-model="miniInput" maxlength="300" placeholder="Hỏi Quýt Nhỏ hoặc ra lệnh thao tác…" :disabled="miniBusy" />
            <button type="submit" :disabled="!miniInput.trim() || miniBusy">{{ miniBusy ? '…' : 'Gửi' }}</button>
          </form>
        </section>
      </transition>

      <!-- Sân khấu HD 2x Retina Quýt Nhỏ (6 lớp góc xoay giải mã sẵn, không lag/chớp) -->
      <div
        class="bot3d-stage"
        :title="`Quýt Nhỏ (${activeCostume.label}) · Bấm để trò chuyện · Nắm kéo để di chuyển`"
        @pointerdown="onPointerDown"
      >
        <button
          type="button"
          class="bot3d-quick-hide"
          title="Ẩn model 3D Quýt Nhỏ"
          aria-label="Ẩn model 3D Quýt Nhỏ"
          @pointerdown.stop
          @click.stop="hideModel3d"
        >✕</button>
        <div ref="shadowRef" class="bot3d-shadow" />
        <span v-if="fxBadge" ref="fxRef" class="bot3d-fx" aria-hidden="true">{{ fxBadge }}</span>
        <div ref="wrapRef" :class="['bot3d-sprite-wrap', { fastfade: isFastAngle }]">
          <img
            v-for="ang in TURNAROUND_ANGLES"
            :key="ang"
            :src="activeCostume.views[ang]"
            :class="['bot3d-sprite', { on: currentAngle === ang }]"
            :alt="ang === currentAngle ? `Quýt Nhỏ - ${activeCostume.label}` : ''"
            draggable="false"
          />
        </div>
        <span
          class="bot3d-tag"
          :style="{ background: activeCostume.badgeBg, color: activeCostume.badgeColor, borderColor: activeCostume.borderColor }"
        >
          <svg viewBox="0 0 16 16" width="10" height="10" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true"><path d="M3 2v12M3 3h8l-1.5 2.5L11 8H3"/></svg>
          Quýt Nhỏ
        </span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showAssistant3d, visitorAssistantHidden, effectiveHoliday, mode } from '../stores/theme'
import { assistantState, setBotMood, sayBot, triggerBotTalk } from '../stores/assistant'
import {
  QUYTNHO_COSTUME_LIST,
  getCostumeMeta,
  preloadCostume,
  resolveCostumeKey
} from '../assistant/quytNhoSprites'
import { executeCommands, tryLocalQuickCommand } from '../assistant/assistantAgent'
import { useCart } from '../stores/cart'
import { usePrefs, toast } from '../stores/prefs'
import { vnd } from '../format'
import api from '../api'

const route = useRoute(), router = useRouter(), cart = useCart(), prefs = usePrefs()
const enabled = computed(() => showAssistant3d.value && !route.path.startsWith('/admin') && !route.meta.bare)

const activeCostumeKey = computed(() => resolveCostumeKey(effectiveHoliday.value, mode.value, assistantState.costumeOverride))
const activeCostume = computed(() => getCostumeMeta(activeCostumeKey.value))

const TURNAROUND_ANGLES = ['front', 'frontRight', 'right', 'back', 'left', 'frontLeft']

const actorRef = ref(null)
const wrapRef = ref(null)
const shadowRef = ref(null)
const fxRef = ref(null)

const dragging = ref(false)
const isTalking = ref(false)
const currentAngle = ref('front')
const flipLeft = ref(true)
const flipUp = ref(true)

const isFastAngle = computed(() => assistantState.mood === 'spin' || assistantState.mood === 'celebrate')

// Plain non-reactive physics state -> ZERO Vue VDOM overhead at 60-120fps!
let px = 30, py = 300
let tx = 30, ty = 300
let vx = 0, vy = 0
let dragVelX = 0, lastDragX = 0, dragRot = 0
let cursorNormX = 0
let idleGaze = 'front'
let lastTickMs = 0
let walkPhase = 0
let breathPhase = 0
let spinPhase = 0
let talkPhase = 0
let moveBlend = 0
let spinBlend = 0
let waveBlend = 0
let dragBlend = 0
let smoothTy = 0
let smoothRot = 0
let smoothSx = 1
let smoothSy = 1
let smoothShadow = 1
let lastMood = 'idle'

let talkTimer = 0
let dragInfo = null
let moveRaf = 0
let roamInterval = 0
let roamPausedUntil = 0

const fxBadge = computed(() => {
  if (dragging.value) return '!'
  switch (assistantState.mood) {
    case 'wave':
    case 'greet':
      return 'Hi'
    case 'think':
      return '...'
    case 'happy':
    case 'celebrate':
      return '★'
    case 'point':
      return '↗'
    default:
      return ''
  }
})

const panelTab = ref('chat')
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
  const maxX = Math.max(12, window.innerWidth - 160)
  const maxY = Math.max(76, window.innerHeight - 236)
  return {
    x: Math.max(12, Math.min(maxX, x)),
    y: Math.max(76, Math.min(maxY, y))
  }
}

function defaultDock() {
  return clampPos(window.innerWidth - 172, window.innerHeight - 236)
}

function syncFlipSide() {
  if (typeof window === 'undefined') return
  const nextLeft = px > window.innerWidth * 0.54
  const nextUp = py > window.innerHeight * 0.48
  if (flipLeft.value !== nextLeft) flipLeft.value = nextLeft
  if (flipUp.value !== nextUp) flipUp.value = nextUp
}

function pickNextRoamDestination() {
  if (!enabled.value || assistantState.minimized || assistantState.panelOpen || dragging.value) return
  if (Date.now() < roamPausedUntil) return
  if (matchMedia('(prefers-reduced-motion: reduce)').matches || window.innerWidth < 640) return
  if (assistantState.roamMode === 'dock') {
    const d = defaultDock()
    tx = d.x; ty = d.y
    return
  }

  const cards = Array.from(document.querySelectorAll('.pcard, .tile, .ccard, .fcard, .acard, .jh-flash-product'))
    .filter(el => {
      const r = el.getBoundingClientRect()
      return r.width > 80 && r.top > 90 && r.bottom < window.innerHeight - 110
    })

  if (cards.length && Math.random() < 0.45) {
    const pick = cards[Math.floor(Math.random() * cards.length)]
    const r = pick.getBoundingClientRect()
    const dest = clampPos(r.right - 72, r.top - 36)
    tx = dest.x; ty = dest.y
    const nameEl = pick.querySelector('.name, .cap span, h3, :scope > div > span')
    const prodLink = pick.matches('a[href*="/products/"]') ? pick : pick.querySelector('a[href*="/products/"]')
    const prodId = prodLink ? prodLink.getAttribute('href')?.match(/\/products\/(\d+)/)?.[1] : null
    if (nameEl && !assistantState.bubbleVisible && Math.random() < 0.6) {
      const pname = nameEl.textContent?.trim()
      if (pname && !/^\d+$/.test(pname)) {
        const ptype = pick.getAttribute('data-product-type') || ''
        const isAcc = ['BATTERY', 'PART', 'WHEEL', 'REMOTE', 'APPAREL'].includes(ptype) || /(pin|lipo|sạc|khiển|motor|servo|bánh|lốp|phuộc|cánh|áo|mũ)/i.test(pname)
        const acts = []
        if (prodId) {
          acts.push({ label: isAcc ? 'Xem sản phẩm' : 'Xem mẫu này', type: 'nav', to: `/products/${prodId}` })
          acts.push({ label: 'Hỏi Quýt Nhỏ', type: 'ask', prompt: `Tư vấn sản phẩm ${pname}` })
        }
        const msg = isAcc
          ? `Món “${pname.slice(0, 40)}” này đang rất được chuộng! Để Quýt Nhỏ kiểm tra giúp bạn nhé?`
          : `Mẫu “${pname.slice(0, 40)}” này đẹp quá! Để Quýt Nhỏ xem chi tiết giúp bạn nhé?`
        setTimeout(() => {
          if (!assistantState.panelOpen && !dragging.value) {
            setBotMood('wave', 2300)
            sayBot(msg, acts, 6000)
          }
        }, 1250)
      }
    }
    return
  }

  const w = window.innerWidth, h = window.innerHeight
  const onLeft = Math.random() < 0.5
  const rx = onLeft ? 18 + Math.random() * Math.min(180, w * 0.2) : w - 180 - Math.random() * Math.min(200, w * 0.2)
  const ry = 100 + Math.random() * Math.max(120, h - 320)
  const dest = clampPos(rx, ry)
  tx = dest.x; ty = dest.y
}

function applyDomTransforms() {
  if (actorRef.value) {
    actorRef.value.style.transform = `translate3d(${px.toFixed(2)}px, ${py.toFixed(2)}px, 0)`
  }
  if (wrapRef.value) {
    wrapRef.value.style.transform = `translate3d(0, ${smoothTy.toFixed(2)}px, 0) rotate(${smoothRot.toFixed(2)}deg) scale(${smoothSx.toFixed(4)}, ${smoothSy.toFixed(4)})`
  }
  if (shadowRef.value) {
    shadowRef.value.style.transform = `scale(${smoothShadow.toFixed(3)})`
  }
  if (fxRef.value) {
    fxRef.value.style.transform = `translate3d(0, ${(smoothTy * 0.65).toFixed(2)}px, 0)`
  }
}

function tickMove(now) {
  moveRaf = requestAnimationFrame(tickMove)
  if (!enabled.value || assistantState.minimized || document.hidden) {
    lastTickMs = now || performance.now()
    return
  }
  const curMs = now || performance.now()
  if (!lastTickMs) lastTickMs = curMs
  const dt = Math.min(0.05, Math.max(0.001, (curMs - lastTickMs) / 1000))
  lastTickMs = curMs

  const lerp = (cur, tgt, speed) => cur + (tgt - cur) * (1 - Math.exp(-speed * dt))

  // 1) Delta-time normalized steering kinematics (zero 1px rounding staircase & zero tail stall)
  let movingNow = false
  let runningNow = false
  if (!dragging.value) {
    dragVelX *= Math.exp(-12 * dt)
    const dx = tx - px
    const dy = ty - py
    const dist = Math.hypot(dx, dy)
    const flight = !!assistantState.pendingFlightTarget
    if (dist > 0.6) {
      const maxSpd = flight ? 360 : 152
      const slowR = flight ? 130 : 115
      const desiredSpd = maxSpd * Math.min(1, dist / slowR)
      const invD = 1 / dist
      vx = lerp(vx, dx * invD * desiredSpd, flight ? 9.5 : 6.2)
      vy = lerp(vy, dy * invD * desiredSpd, flight ? 9.5 : 6.2)
      px += vx * dt
      py += vy * dt
      if (Math.hypot(vx, vy) > 12) movingNow = true
      runningNow = flight || Math.hypot(vx, vy) > 142
    } else {
      px = tx
      py = ty
      vx = lerp(vx, 0, 16)
      vy = lerp(vy, 0, 16)
      if (assistantState.pendingFlightTarget) assistantState.pendingFlightTarget = null
    }
    syncFlipSide()
  } else {
    vx = 0; vy = 0
    dragVelX *= Math.exp(-10 * dt)
  }

  // 2) Continuous phase accumulators (ZERO discontinuous sin(t*freq) phase jumps!)
  const mood = assistantState.mood
  if (mood !== lastMood) {
    lastMood = mood
    if (mood === 'spin' || mood === 'celebrate' || mood === 'jump') spinPhase = 0
  }

  const spd = Math.hypot(vx, vy)
  const spdRatio = Math.min(1, spd / 220)
  breathPhase += dt * 2.5
  walkPhase += dt * (7.4 + spdRatio * 6.2)
  talkPhase += dt * 11.2

  const isSpin = !movingNow && !dragging.value && (mood === 'spin' || mood === 'celebrate')
  const isWave = !movingNow && !dragging.value && (mood === 'wave' || mood === 'greet')
  if (isSpin) spinPhase += dt * (mood === 'spin' ? 6.2 : 4.2)

  moveBlend = lerp(moveBlend, movingNow ? 1 : 0, 11)
  spinBlend = lerp(spinBlend, isSpin ? 1 : 0, 10)
  waveBlend = lerp(waveBlend, isWave ? 1 : 0, 10)
  dragBlend = lerp(dragBlend, dragging.value ? 1 : 0, 14)

  // 3) Smooth blended procedural motion + turnaround angle
  const breath = Math.sin(breathPhase)
  const talkHop = isTalking.value ? Math.abs(Math.sin(talkPhase)) * 3.8 : 0

  let tgtTy = -breath * 1.6 - talkHop
  let tgtRot = cursorNormX * 2.0
  let tgtSx = 1 - breath * 0.011
  let tgtSy = 1 + breath * 0.013

  if (moveBlend > 0.02) {
    const step = Math.abs(Math.sin(walkPhase))
    const hopAmp = 7.5 + spdRatio * 6.0
    const walkTy = -step * hopAmp
    const walkRot = Math.max(-7.5, Math.min(7.5, (vx / 140) * 5.2)) * (0.45 + step * 0.55)
    const sq = Math.max(0, 1 - step * 3.5) * 0.036
    tgtTy = tgtTy * (1 - moveBlend) + walkTy * moveBlend
    tgtRot = tgtRot * (1 - moveBlend) + walkRot * moveBlend
    tgtSx = tgtSx * (1 - moveBlend) + (1 + sq) * moveBlend
    tgtSy = tgtSy * (1 - moveBlend) + (1 - sq) * moveBlend
  }

  if (spinBlend > 0.02) {
    const bounce = Math.abs(Math.sin(walkPhase * 1.15))
    tgtTy = tgtTy * (1 - spinBlend) - bounce * 14 * spinBlend
    tgtRot = tgtRot * (1 - spinBlend) + Math.sin(walkPhase * 1.15) * 4 * spinBlend
  }

  if (waveBlend > 0.02) {
    const bob = Math.abs(Math.sin(walkPhase * 0.95))
    tgtTy = tgtTy * (1 - waveBlend) - bob * 6.5 * waveBlend
    tgtRot = tgtRot * (1 - waveBlend) + Math.sin(walkPhase * 0.95) * 5 * waveBlend
  }

  if (dragBlend > 0.02) {
    const targetDragRot = Math.max(-16, Math.min(16, dragVelX * 1.1))
    dragRot = lerp(dragRot, targetDragRot, 16)
    tgtTy = tgtTy * (1 - dragBlend) + (-6 + Math.sin(breathPhase * 4.5) * 1.6) * dragBlend
    tgtRot = tgtRot * (1 - dragBlend) + dragRot * dragBlend
    tgtSx = 1.02; tgtSy = 0.99
  }

  if (!movingNow && !dragging.value && !isSpin && !isWave) {
    if (mood === 'think') {
      tgtTy = Math.sin(breathPhase * 1.2) * 1.8
      tgtRot = -3.5 + Math.sin(breathPhase) * 2.2
    } else if (mood === 'point' || mood === 'happy') {
      const hop = Math.abs(Math.sin(walkPhase * 0.85))
      tgtTy = -hop * 5.5
      tgtRot = Math.sin(walkPhase * 0.85) * 3.2
    }
  }

  smoothTy = lerp(smoothTy, tgtTy, 18)
  smoothRot = lerp(smoothRot, tgtRot, 16)
  smoothSx = lerp(smoothSx, tgtSx, 18)
  smoothSy = lerp(smoothSy, tgtSy, 18)
  const tgtShadow = Math.max(0.72, Math.min(1.06, 1 + smoothTy * 0.016))
  smoothShadow = lerp(smoothShadow, tgtShadow, 18)

  // Turnaround angle selection with hysteresis (prevents jitter on edges)
  let nextAngle = currentAngle.value
  if (dragging.value) {
    nextAngle = dragVelX < -2.2 ? 'frontLeft' : dragVelX > 2.2 ? 'frontRight' : 'front'
  } else if (movingNow) {
    if (vx < -14) nextAngle = runningNow ? 'left' : 'frontLeft'
    else if (vx > 14) nextAngle = runningNow ? 'right' : 'frontRight'
  } else if (isSpin) {
    nextAngle = TURNAROUND_ANGLES[Math.floor(spinPhase) % TURNAROUND_ANGLES.length]
  } else if (isWave) {
    nextAngle = Math.sin(walkPhase * 0.65) > 0 ? 'frontRight' : 'front'
  } else if (mood === 'think') {
    nextAngle = 'frontLeft'
  } else if (mood === 'point' || mood === 'happy') {
    nextAngle = cursorNormX < 0 ? 'frontLeft' : 'frontRight'
  } else {
    if (cursorNormX < -0.28) idleGaze = 'frontLeft'
    else if (cursorNormX > 0.28) idleGaze = 'frontRight'
    else if (Math.abs(cursorNormX) < 0.18) idleGaze = 'front'
    nextAngle = idleGaze
  }
  if (currentAngle.value !== nextAngle) currentAngle.value = nextAngle

  applyDomTransforms()
}

function onWinMouseMove(e) {
  if (dragging.value && dragInfo) {
    const moved = Math.hypot(e.clientX - dragInfo.sx, e.clientY - dragInfo.sy)
    if (moved >= 6) dragInfo.moved = true
    dragVelX = Math.max(-18, Math.min(18, e.clientX - lastDragX))
    lastDragX = e.clientX
    const c = clampPos(dragInfo.ox + (e.clientX - dragInfo.sx), dragInfo.oy + (e.clientY - dragInfo.sy))
    px = tx = c.x
    py = ty = c.y
    syncFlipSide()
    applyDomTransforms()
    return
  }
  const nx = (e.clientX - (px + 74)) / Math.max(240, window.innerWidth * 0.42)
  cursorNormX = Math.max(-1, Math.min(1, nx))
}

function onPointerDown(e) {
  if (e.button !== 0) return
  e.preventDefault()
  dragInfo = { sx: e.clientX, sy: e.clientY, ox: px, oy: py, moved: false }
  lastDragX = e.clientX
  dragVelX = 0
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
      setBotMood('wave', 1800)
      triggerBotTalk(1400)
    }
  }
}

function onResize() {
  const c = clampPos(px, py)
  px = tx = c.x
  py = ty = c.y
  syncFlipSide()
  applyDomTransforms()
}

function setCostume(key) {
  assistantState.costumeOverride = key
  preloadCostume(resolveCostumeKey(effectiveHoliday.value, mode.value, key))
  setBotMood('spin', 2200)
  triggerBotTalk(1500)
}

function toggleRoam() {
  assistantState.roamMode = assistantState.roamMode === 'free' ? 'dock' : 'free'
  roamPausedUntil = 0
  pickNextRoamDestination()
}

function doEmote(mood, ms = 2600) {
  setBotMood(mood, ms)
  triggerBotTalk(Math.min(ms, 2000))
}

function minimizeBot() {
  assistantState.panelOpen = false
  assistantState.bubbleVisible = false
  assistantState.minimized = true
}

function hideModel3d() {
  assistantState.panelOpen = false
  assistantState.bubbleVisible = false
  assistantState.minimized = false
  visitorAssistantHidden.value = true
  toast('Đã ẩn model 3D Quýt Nhỏ. Bật lại tại biểu tượng ☀/☾ trên thanh menu.', 'info')
}

function restoreBot() {
  assistantState.minimized = false
  nextTick(() => applyDomTransforms())
  setBotMood('wave', 2200)
  sayBot(activeCostume.value.greeting, [], 6000)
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
    triggerBotTalk(2000)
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
      setBotMood('happy', 2600)
    }
    triggerBotTalk(2800)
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

watch(activeCostumeKey, (k, prev) => {
  preloadCostume(k)
  if (prev && prev !== k && enabled.value && !assistantState.minimized) {
    setBotMood('spin', 2400)
    if (!assistantState.panelOpen) sayBot(getCostumeMeta(k).greeting, [], 6000)
  }
})

watch(() => assistantState.talkNonce, () => {
  clearTimeout(talkTimer)
  isTalking.value = true
  talkTimer = setTimeout(() => { isTalking.value = false }, assistantState.talkMs || 2400)
})

watch(() => assistantState.pendingFlightTarget, ft => {
  if (!ft) return
  const c = clampPos(ft.x, ft.y)
  tx = c.x; ty = c.y
  roamPausedUntil = Date.now() + 12000
  if (ft.mood) setBotMood(ft.mood, 2800)
  if (ft.message) sayBot(ft.message, [], 5500)
})

watch(() => cart.fly, () => {
  if (!enabled.value || assistantState.minimized) return
  setBotMood('celebrate', 2400)
  sayBot('Tuyệt vời! Bạn có thể bấm “Mở giỏ” hoặc hỏi Quýt Nhỏ mã giảm giá tốt nhất nhé!', [{ label: 'Mở giỏ hàng', type: 'nav', to: '/cart' }], 5000)
})

watch(() => route.path, (p) => {
  if (!enabled.value || assistantState.minimized || assistantState.panelOpen) return
  if (/^\/products\/\d+/.test(p)) {
    sayBot('Bạn đang xem chi tiết xe! Bấm vào Quýt Nhỏ để hỏi thông số hoặc nhờ mình thêm vào giỏ nhé.', [{ label: 'Tư vấn mẫu này', type: 'ask', prompt: 'Tư vấn mẫu xe đang xem' }], 5500)
  } else if (p === '/checkout') {
    sayBot('Cần Quýt Nhỏ hỗ trợ kiểm tra mã giảm giá hay phương thức thanh toán Sandbox không?', [{ label: 'Hỏi thanh toán', type: 'ask', prompt: 'Các phương thức thanh toán' }], 5000)
  }
})

watch([enabled, () => assistantState.minimized], ([en, min]) => {
  if (en && !min) nextTick(() => applyDomTransforms())
})

onMounted(() => {
  preloadCostume(activeCostumeKey.value)
  const start = defaultDock()
  px = tx = start.x
  py = ty = start.y
  syncFlipSide()
  nextTick(() => applyDomTransforms())
  lastTickMs = performance.now()
  moveRaf = requestAnimationFrame(tickMove)
  roamInterval = setInterval(pickNextRoamDestination, 8500)
  window.addEventListener('pointermove', onWinMouseMove, { passive: true })
  window.addEventListener('pointerup', onPointerUp)
  window.addEventListener('resize', onResize)
  setTimeout(() => {
    if (enabled.value && !assistantState.minimized && !assistantState.panelOpen) {
      setBotMood('wave', 2500)
      sayBot(activeCostume.value.greeting, [], 6500)
    }
  }, 2200)
})

onUnmounted(() => {
  cancelAnimationFrame(moveRaf)
  clearInterval(roamInterval)
  clearTimeout(talkTimer)
  window.removeEventListener('pointermove', onWinMouseMove)
  window.removeEventListener('pointerup', onPointerUp)
  window.removeEventListener('resize', onResize)
  rec?.stop()
})
</script>

<style scoped>
.bot3d-root { position: fixed; inset: 0; pointer-events: none; z-index: 82; }
.bot3d-mini {
  position: fixed; right: 86px; bottom: 22px; pointer-events: auto;
  display: inline-flex; align-items: center; gap: 7px; padding: 6px 13px 6px 8px;
  border-radius: 99px; border: 2px solid #ffd83d;
  background: #1c1917; color: #fff; font: 800 .78rem inherit;
  box-shadow: 0 8px 24px rgba(0,0,0,.28); cursor: pointer;
}
.bot3d-mini:hover { transform: translateY(-2px); }
.bot3d-mini-av {
  width: 28px; height: 28px; border-radius: 50%; object-fit: cover;
  background: #fff8dc; border: 1.5px solid #ffd83d;
}

.bot3d-actor {
  position: fixed; top: 0; left: 0; width: 148px; height: 184px;
  pointer-events: none; user-select: none; will-change: transform;
  contain: layout style;
}
.bot3d-stage {
  position: relative; width: 148px; height: 184px; pointer-events: auto;
  cursor: grab; display: flex; flex-direction: column; align-items: center; justify-content: flex-end;
  padding-bottom: 18px;
}
.bot3d-actor.dragging .bot3d-stage { cursor: grabbing; }
.bot3d-sprite-wrap {
  position: relative; width: 144px; height: 174px;
  transform-origin: 50% 90%; will-change: transform;
}
.bot3d-sprite {
  position: absolute; inset: 0; width: 100%; height: 100%; object-fit: contain; display: block;
  pointer-events: none; opacity: 0; backface-visibility: hidden;
  transition: opacity 110ms cubic-bezier(0.22, 1, 0.36, 1);
  filter: drop-shadow(0 8px 12px rgba(0,0,0,.22));
}
.bot3d-sprite-wrap.fastfade .bot3d-sprite {
  transition-duration: 55ms;
}
.bot3d-sprite.on { opacity: 1; }
.bot3d-shadow {
  position: absolute; bottom: 16px; width: 78px; height: 13px; border-radius: 50%;
  background: radial-gradient(circle, rgba(0,0,0,.32), transparent 72%);
  pointer-events: none; will-change: transform;
}
.bot3d-fx {
  position: absolute; top: 6px; right: 12px; z-index: 3;
  padding: 2px 7px; border-radius: 99px; font-size: .66rem; font-weight: 800;
  background: #1c1917; color: #fde047; border: 1.5px solid #eab308;
  box-shadow: 0 4px 10px rgba(0,0,0,.25); pointer-events: none; will-change: transform;
}
.bot3d-tag {
  position: absolute; bottom: 0; padding: 2px 10px; border-radius: 99px;
  border: 1.5px solid #222; font-size: .67rem; font-weight: 800;
  display: inline-flex; align-items: center; gap: 4px;
  box-shadow: 0 4px 10px rgba(0,0,0,.2); white-space: nowrap;
}

.bot3d-bubble {
  position: absolute; top: 8px; width: 252px; pointer-events: auto;
  background: var(--surface); color: var(--text);
  border: 1.5px solid #ffd83d; border-radius: 14px;
  padding: 10px 12px; font-size: .78rem; line-height: 1.45;
  box-shadow: 0 14px 32px -8px rgba(0,0,0,.28);
}
.bot3d-bubble.right { left: 154px; }
.bot3d-bubble.left { right: 154px; }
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
  position: absolute; width: 342px; pointer-events: auto;
  background: var(--surface); color: var(--text);
  border: 1.5px solid #ffd83d; border-radius: 16px;
  box-shadow: 0 24px 54px -14px rgba(0,0,0,.38); overflow: hidden;
  display: flex; flex-direction: column;
}
.bot3d-panel.right { left: 154px; }
.bot3d-panel.left { right: 154px; }
.bot3d-panel.down { top: 0; }
.bot3d-panel.up { bottom: 0; }

.bp-head {
  display: flex; justify-content: space-between; align-items: center; gap: 6px;
  padding: 9px 11px; color: #fff; border-bottom: 2px solid #ffd83d;
}
.bp-title { display: flex; align-items: center; gap: 8px; min-width: 0; }
.bp-av {
  width: 34px; height: 34px; border-radius: 50%; object-fit: cover; flex-shrink: 0;
  background: #fff8dc; border: 1.5px solid #ffd83d;
}
.bp-head b { display: block; font-size: .84rem; color: #fde047; }
.bp-head small { display: block; font-size: .66rem; color: #e2e8f0; }
.bp-ctrl { display: flex; gap: 4px; align-items: center; }
.bp-ctrl button {
  background: rgba(255,255,255,.14); border: 1px solid rgba(255,255,255,.24);
  color: #fff; border-radius: 6px; width: 26px; height: 26px; display: inline-flex;
  align-items: center; justify-content: center; font-size: .7rem; font-weight: 700; cursor: pointer;
}
.bp-tabs {
  display: grid; grid-template-columns: 1fr 1fr; background: var(--bg-2);
  border-bottom: 1px solid var(--border);
}
.bp-tabs button {
  display: inline-flex; align-items: center; justify-content: center; gap: 5px;
  padding: 7px 8px; border: none; border-bottom: 2px solid transparent;
  background: transparent; color: var(--muted); font-size: .72rem; font-weight: 700; cursor: pointer;
}
.bp-tabs button.on { color: var(--primary); border-bottom-color: var(--primary); background: var(--surface); }

.bp-wardrobe {
  display: flex; flex-wrap: wrap; gap: 5px; padding: 9px 10px;
  background: var(--bg); border-bottom: 1px solid var(--border);
}
.bp-wardrobe button {
  border: 1px solid var(--border); background: var(--surface); color: var(--text);
  border-radius: 99px; padding: 4px 9px; font-size: .68rem; font-weight: 700; cursor: pointer;
}
.bp-wardrobe button:hover { border-color: var(--primary); }
.bp-wardrobe button.on { background: var(--primary); color: #fff; border-color: var(--primary); }

.bp-rigbar {
  display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 5px;
  padding: 8px 10px; background: var(--bg-2);
}
.bp-rigbar button {
  border: 1px solid var(--border); background: var(--surface); color: var(--text);
  border-radius: 7px; padding: 4px 4px; font-size: .66rem; font-weight: 700; cursor: pointer; white-space: nowrap;
}
.bp-rigbar button:hover,
.bp-rigbar button.on { border-color: #eab308; background: rgba(250,204,21,.18); color: var(--text); }
.bp-rigbar button.roam-btn { border-color: color-mix(in srgb, var(--primary) 50%, var(--border)); }

.bp-body { padding: 10px 12px; max-height: 176px; overflow-y: auto; font-size: .78rem; line-height: 1.45; }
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

.bot3d-quick-hide {
  position: absolute; top: 6px; left: 10px; z-index: 6;
  width: 24px; height: 24px; border-radius: 50%;
  border: 1.5px solid rgba(255,255,255,.5);
  background: rgba(17,17,20,.78); color: #fff;
  font-size: .72rem; font-weight: 800; line-height: 1;
  display: inline-flex; align-items: center; justify-content: center;
  cursor: pointer; opacity: 0; transform: scale(.86);
  transition: opacity .16s ease, transform .16s ease, background .15s ease;
  box-shadow: 0 4px 10px rgba(0,0,0,.28);
}
.bot3d-stage:hover .bot3d-quick-hide,
.bot3d-quick-hide:focus-visible {
  opacity: 1; transform: scale(1);
}
.bot3d-quick-hide:hover {
  background: var(--danger, #dc2626); border-color: #fff;
}
@media (hover: none) {
  .bot3d-quick-hide { opacity: .82; transform: scale(1); }
}
.bp-hide-row {
  padding: 0 10px 9px; background: var(--bg-2);
  border-bottom: 1px solid var(--border);
}
.bp-hide-action {
  width: 100%; display: inline-flex; align-items: center; justify-content: center; gap: 6px;
  padding: 6px 10px; border-radius: 8px;
  border: 1px dashed var(--border); background: var(--surface); color: var(--muted);
  font-size: .72rem; font-weight: 700; cursor: pointer;
  transition: border-color .15s, color .15s, background .15s;
}
.bp-hide-action:hover {
  border-color: var(--danger, #dc2626); color: var(--danger, #dc2626);
  background: color-mix(in srgb, var(--danger, #dc2626) 8%, var(--surface));
}

.bb-enter-active, .bb-leave-active { transition: opacity .18s ease, transform .18s ease; }
.bb-enter-from, .bb-leave-to { opacity: 0; transform: scale(.92); }

@media (max-width: 899px) {
  .bot3d-mini { right: 76px; bottom: calc(74px + env(safe-area-inset-bottom)); }
  .bot3d-panel { position: fixed !important; left: 10px !important; right: 10px !important; bottom: calc(140px + env(safe-area-inset-bottom)) !important; top: auto !important; width: auto; }
  .bot3d-bubble { width: 200px; }
}
</style>
