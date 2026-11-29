// Giao diện: 'v1' (Collector Studio 1.0) hoặc 'v2' (Racing Poster 2.0) + Ngày lễ. Gắn vào <html>.
import { ref, watch, reactive, computed } from 'vue'
import { resolveHoliday } from '../holidays'

const saved = typeof localStorage !== 'undefined' ? localStorage.getItem('theme') : null
export const theme = ref(saved || 'v1')
const apply = v => { document.documentElement.dataset.theme = v || 'v1' }
apply(theme.value)
watch(theme, v => {
  const finalVal = v || 'v1'
  localStorage.setItem('theme', finalVal)
  apply(finalVal)
})
export const toggleTheme = () => { theme.value = theme.value === 'v1' ? 'v2' : 'v1' }

// ===== Hiển thị & trợ năng: sáng/tối, cỡ chữ, tương phản cao (lưu localStorage, gắn vào <html>) =====
const ls = (k, d) => { try { return localStorage.getItem(k) ?? d } catch { return d } }
export const mode = ref(ls('mode', 'light'))         // 'light' | 'dark'
export const fontScale = ref(+ls('fontScale', 1))                          // 0.9 | 1 | 1.125 | 1.25
export const contrast = ref(ls('contrast', '0') === '1')
let applyingServerAppearance = false
const applyA11y = () => {
  const h = document.documentElement
  h.dataset.mode = mode.value; h.style.setProperty('--fs', fontScale.value); h.dataset.contrast = contrast.value ? 'high' : 'normal'
  h.style.colorScheme = mode.value
}
applyA11y()
watch([mode, fontScale, contrast], ([nextMode], [prevMode]) => {
  try {
    if (!applyingServerAppearance && nextMode !== prevMode) {
      localStorage.setItem('ares_user_mode', nextMode)
    }
    localStorage.setItem('mode', mode.value)
    localStorage.setItem('fontScale', fontScale.value)
    localStorage.setItem('contrast', contrast.value ? '1' : '0')
  } catch {}
  applyA11y()
})
export const FONT_STEPS = [0.9, 1, 1.125, 1.25]

// Mật độ hiển thị: 'comfy' (mặc định) | 'compact' (giảm khoảng cách, thẻ nhỏ hơn)
export const density = ref(ls('density', 'comfy'))
const applyDensity = () => { document.documentElement.dataset.density = density.value }
applyDensity()
watch(density, v => { localStorage.setItem('density', v); applyDensity() })

// ===== Giao diện ngày lễ toàn site =====
export const holiday = ref(ls('holiday', 'none'))
export const holidayEffect = ref(ls('holidayEffect', '1') === '1')
export const holidayIntensity = ref(ls('holidayIntensity', 'medium'))
export const holidayBanner = ref(ls('holidayBanner', ''))
export const holidayAuto = ref(ls('holidayAuto', '0') === '1')
export const holidayDecor = ref(ls('holidayDecor', '1') === '1')
export const holidayCursor = ref(ls('holidayCursor', '1') === '1')
export const assistant3d = ref(false)
export const visitorAssistantHidden = ref(true)
export const showAssistant3d = computed(() => false)
export const visitorEffectsPaused = ref(ls('ares_pause_fx', '0') === '1')
watch(visitorEffectsPaused, v => { try { localStorage.setItem('ares_pause_fx', v ? '1' : '0') } catch {} })

export const effectiveHoliday = computed(() => resolveHoliday(holiday.value, holidayAuto.value))
const applyHoliday = () => {
  const h = effectiveHoliday.value || 'none'
  document.documentElement.dataset.holiday = h
  document.documentElement.dataset.holidayDecor = (h !== 'none' && holidayDecor.value && !visitorEffectsPaused.value) ? '1' : '0'
  document.documentElement.dataset.holidayMotion = (h !== 'none' && holidayEffect.value && !visitorEffectsPaused.value) ? '1' : '0'
}
applyHoliday()
watch([holiday, holidayAuto, holidayDecor, holidayEffect, holidayIntensity, holidayBanner, holidayCursor, assistant3d, effectiveHoliday, visitorEffectsPaused], () => {
  try {
    localStorage.setItem('holiday', holiday.value)
    localStorage.setItem('holidayAuto', holidayAuto.value ? '1' : '0')
    localStorage.setItem('holidayEffect', holidayEffect.value ? '1' : '0')
    localStorage.setItem('holidayIntensity', holidayIntensity.value)
    localStorage.setItem('holidayBanner', holidayBanner.value)
    localStorage.setItem('holidayDecor', holidayDecor.value ? '1' : '0')
    localStorage.setItem('holidayCursor', holidayCursor.value ? '1' : '0')
  } catch {}
  applyHoliday()
})

// ===== Giao diện toàn site do admin cấu hình (backend /api/public/appearance) =====
// Giá trị localStorage chỉ là bộ nhớ đệm để tránh nháy khi tải; nguồn chuẩn là backend.
export const BG_DEFAULT = { bgImage: '', bgOverlay: 0.78, bgBlur: 0, bgFit: 'cover', bgAttach: 'fixed', bgPages: 'all' }
export const bg = reactive({ ...BG_DEFAULT, ...(() => { try { return JSON.parse(ls('bgCache', '{}')) } catch { return {} } })() })
watch(bg, v => localStorage.setItem('bgCache', JSON.stringify(v)))
export function applyAppearance(a) {
  if (!a) return
  applyingServerAppearance = true
  try {
    if (a.theme) theme.value = a.theme
    if (a.mode && !ls('ares_user_mode', '')) mode.value = a.mode
    if (a.fontScale) fontScale.value = +a.fontScale
    contrast.value = !!a.contrast
    if (a.density) density.value = a.density
    if (a.holiday !== undefined) holiday.value = a.holiday || 'none'
    if (a.holidayEffect !== undefined) holidayEffect.value = !!a.holidayEffect
    if (a.holidayIntensity) holidayIntensity.value = a.holidayIntensity
    if (a.holidayBanner !== undefined) holidayBanner.value = a.holidayBanner || ''
    if (a.holidayAuto !== undefined) holidayAuto.value = !!a.holidayAuto
    if (a.holidayDecor !== undefined) holidayDecor.value = !!a.holidayDecor
    if (a.holidayCursor !== undefined) holidayCursor.value = !!a.holidayCursor
    Object.keys(BG_DEFAULT).forEach(k => { if (a[k] !== undefined) bg[k] = a[k] })
  } finally {
    applyingServerAppearance = false
  }
}
export const snapshot = () => ({
  theme: theme.value, mode: mode.value, fontScale: fontScale.value, contrast: contrast.value, density: density.value,
  holiday: holiday.value, holidayEffect: holidayEffect.value, holidayIntensity: holidayIntensity.value,
  holidayBanner: holidayBanner.value, holidayAuto: holidayAuto.value,
  holidayDecor: holidayDecor.value, holidayCursor: holidayCursor.value, assistant3d: assistant3d.value, ...bg
})
export async function loadAppearance() {
  try { const r = await fetch('/api/public/appearance'); if (r.ok) applyAppearance(await r.json()) } catch { /* giữ bộ nhớ đệm */ }
}
