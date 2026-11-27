import { ref, reactive, watch } from 'vue'

const ls = (k, d) => { try { return localStorage.getItem(k) ?? d } catch { return d } }

export const assistantState = reactive({
  chatOpen: false,
  panelOpen: false,
  mood: 'idle', // 'idle' | 'walk' | 'run' | 'jump' | 'spin' | 'wave' | 'greet' | 'cheer' | 'think' | 'happy' | 'celebrate' | 'point'
  roamMode: ls('ares_bot_roam', 'free'), // 'free' | 'dock'
  costumeOverride: ls('ares_bot_costume', 'auto'), // 'auto' | costume key
  minimized: ls('ares_bot_min', '0') === '1',
  modelVariant: ls('ares_bot_model', 'a'), // 'a' | 'b'
  chibiMode: ls('ares_bot_chibi', '1') === '1',
  talkNonce: 0,
  talkMs: 0,
  bubbleText: '',
  bubbleActions: [],
  bubbleVisible: false,
  lastActionNote: '',
  spotlightSelector: '',
  pendingFlightTarget: null // { x, y, message, mood }
})

export const assistantAskBusy = ref(false)

let moodTimer = 0
let bubbleTimer = 0
let spotTimer = 0
let spotEl = null

watch(() => assistantState.roamMode, v => {
  try { localStorage.setItem('ares_bot_roam', v) } catch {}
})
watch(() => assistantState.costumeOverride, v => {
  try { localStorage.setItem('ares_bot_costume', v) } catch {}
})
watch(() => assistantState.minimized, v => {
  try { localStorage.setItem('ares_bot_min', v ? '1' : '0') } catch {}
})
watch(() => assistantState.modelVariant, v => {
  try { localStorage.setItem('ares_bot_model', v) } catch {}
})
watch(() => assistantState.chibiMode, v => {
  try { localStorage.setItem('ares_bot_chibi', v ? '1' : '0') } catch {}
})

export function triggerBotTalk(ms = 2400) {
  assistantState.talkMs = ms
  assistantState.talkNonce++
}

export function setBotMood(mood, resetMs = 0) {
  clearTimeout(moodTimer)
  assistantState.mood = mood
  if (resetMs > 0) {
    moodTimer = setTimeout(() => {
      if (assistantState.mood === mood) assistantState.mood = 'idle'
    }, resetMs)
  }
}

export function sayBot(text, actions = [], ms = 6500) {
  clearTimeout(bubbleTimer)
  assistantState.bubbleText = text
  assistantState.bubbleActions = Array.isArray(actions) ? actions : []
  assistantState.bubbleVisible = !!text
  if (text) triggerBotTalk(Math.min(3600, Math.max(1500, text.length * 38)))
  if (ms > 0) {
    bubbleTimer = setTimeout(() => {
      assistantState.bubbleVisible = false
    }, ms)
  }
}

export function clearSpotlight() {
  clearTimeout(spotTimer)
  if (spotEl) {
    spotEl.classList.remove('ares-bot-spotlight')
    spotEl = null
  }
}

export function highlightSelector(selector, message) {
  clearSpotlight()
  const el = document.querySelector(selector)
  if (!el) return false
  el.scrollIntoView({ behavior: 'smooth', block: 'center' })
  el.classList.add('ares-bot-spotlight')
  spotEl = el
  const r = el.getBoundingClientRect()
  assistantState.pendingFlightTarget = {
    x: Math.max(24, Math.min(window.innerWidth - 196, r.left - 165 > 12 ? r.left - 165 : r.right + 14)),
    y: Math.max(82, Math.min(window.innerHeight - 250, r.top + Math.min(60, r.height * 0.25))),
    message: message || 'Đây là khu vực bạn cần tìm nhé!',
    mood: 'point',
    nonce: Date.now()
  }
  spotTimer = setTimeout(clearSpotlight, 3000)
  return true
}

export function askBotFrom3D(prompt) {
  if (!prompt || !prompt.trim()) return
  window.dispatchEvent(new CustomEvent('ares:ask-ai', { detail: { prompt: prompt.trim(), from3d: true } }))
}
