import { ref, reactive, watch, nextTick } from 'vue'
import api from '../api'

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

// ==================== GLOBAL AGENT VISUAL CURSOR WALKTHROUGH ====================
export const agentWalk = reactive({
  active: false,
  visible: false,
  completed: false,
  x: 0,
  y: 0,
  clicking: false,
  selecting: false,
  badge: '',
  stepTitle: '',
  stepIndex: 0,
  stepTotal: 5,
  highlightRect: null
})

let walkRunToken = 0
let lastHighlightEl = null

const isReducedMotion = () =>
  typeof window !== 'undefined' && window.matchMedia?.('(prefers-reduced-motion: reduce)').matches

function sleep(ms, token) {
  if (token !== walkRunToken) return Promise.reject(new Error('WALK_CANCELLED'))
  return new Promise((resolve, reject) => {
    setTimeout(() => {
      if (token !== walkRunToken) reject(new Error('WALK_CANCELLED'))
      else resolve()
    }, isReducedMotion() ? Math.min(ms, 40) : ms)
  })
}

function clearWalkHighlight() {
  if (lastHighlightEl) {
    lastHighlightEl.classList.remove('ares-agent-focus', 'ares-agent-selecting')
    lastHighlightEl = null
  }
  agentWalk.highlightRect = null
}

async function waitForSelector(selector, token, timeoutMs = 4500) {
  const start = Date.now()
  while (Date.now() - start < timeoutMs) {
    if (token !== walkRunToken) throw new Error('WALK_CANCELLED')
    const el = document.querySelector(selector)
    if (el && el.offsetParent !== null) return el
    await sleep(90, token)
  }
  return document.querySelector(selector)
}

async function glideToEl(el, badge, token) {
  if (!el) return null
  clearWalkHighlight()
  el.scrollIntoView({ behavior: isReducedMotion() ? 'auto' : 'smooth', block: 'center' })
  await sleep(320, token)
  const rect = el.getBoundingClientRect()
  const cx = Math.max(20, Math.min(window.innerWidth - 28, rect.left + Math.min(rect.width * 0.48, 180)))
  const cy = Math.max(20, Math.min(window.innerHeight - 28, rect.top + rect.height * 0.52))
  agentWalk.visible = true
  agentWalk.x = cx
  agentWalk.y = cy
  agentWalk.badge = badge || ''
  agentWalk.highlightRect = {
    top: Math.max(4, rect.top - 4),
    left: Math.max(4, rect.left - 4),
    width: Math.min(window.innerWidth - 8, rect.width + 8),
    height: rect.height + 8
  }
  el.classList.add('ares-agent-focus')
  lastHighlightEl = el
  await sleep(420, token)
  return el
}

async function pulseClick(el, token) {
  if (!el) return
  agentWalk.clicking = true
  await sleep(160, token)
  agentWalk.clicking = false
  el.focus?.()
  el.click?.()
  await sleep(160, token)
}

function setNativeValue(el, val) {
  const proto = el.tagName === 'TEXTAREA'
    ? HTMLTextAreaElement.prototype
    : HTMLInputElement.prototype
  const setter = Object.getOwnPropertyDescriptor(proto, 'value')?.set
  if (setter) setter.call(el, val)
  else el.value = val
  el.dispatchEvent(new Event('input', { bubbles: true }))
}

async function selectAndTypeField(el, text, label, token) {
  if (!el) return
  await glideToEl(el, `Bôi đen · ${label}`, token)

  // Phase 1: Bôi đen giá trị hiện tại / vùng nhập liệu
  agentWalk.selecting = true
  el.classList.add('ares-agent-selecting')
  el.focus?.()
  if (!el.value) {
    setNativeValue(el, '…')
  }
  el.select?.()
  await sleep(300, token)

  // Phase 2: Xoá giá trị cũ và gõ từng ký tự lần lượt
  agentWalk.selecting = false
  el.classList.remove('ares-agent-selecting')
  agentWalk.badge = `Đang gõ · ${label}`
  setNativeValue(el, '')
  const str = String(text || '')
  const charDelay = isReducedMotion() ? 4 : Math.max(18, Math.min(34, Math.floor(620 / Math.max(1, str.length))))
  for (let i = 1; i <= str.length; i++) {
    if (token !== walkRunToken) throw new Error('WALK_CANCELLED')
    setNativeValue(el, str.slice(0, i))
    await sleep(charDelay, token)
  }
  el.dispatchEvent(new Event('change', { bubbles: true }))
  await sleep(120, token)
}

function matchProvinceName(provinces, targetCity) {
  if (!Array.isArray(provinces) || !provinces.length) return targetCity || 'Thành phố Hồ Chí Minh'
  const raw = String(targetCity || '').toLowerCase()
  const hit = provinces.find(p => {
    const n = String(p[0] || '').toLowerCase()
    return raw && (n.includes(raw) || raw.includes(n.replace(/^(thành phố|tỉnh)\s+/i, '')))
  })
  return (hit || provinces[0])[0]
}

export function stopAgentWalkthrough(keepBadge = false) {
  walkRunToken++
  clearWalkHighlight()
  agentWalk.selecting = false
  agentWalk.clicking = false
  if (!keepBadge) {
    agentWalk.active = false
    agentWalk.visible = false
    agentWalk.completed = false
    agentWalk.badge = ''
    agentWalk.stepTitle = ''
  }
}

export async function runAgentOrderWalkthrough({ router, cart, auth, toast, product, draft }) {
  const token = ++walkRunToken
  clearWalkHighlight()

  // Bắt đầu vị trí chuột từ hộp chat / nút FAB ở góc phải dưới
  const chatEl = document.querySelector('.chat .box') || document.querySelector('.chat .fab')
  const startRect = chatEl?.getBoundingClientRect()
  agentWalk.x = startRect ? startRect.left + startRect.width * 0.45 : window.innerWidth - 120
  agentWalk.y = startRect ? startRect.top + startRect.height * 0.45 : window.innerHeight - 100
  agentWalk.active = true
  agentWalk.visible = true
  agentWalk.completed = false
  agentWalk.stepIndex = 1
  agentWalk.stepTotal = 5
  agentWalk.stepTitle = 'Chuẩn bị sản phẩm & ra khỏi khung chat'
  agentWalk.badge = 'Agent đang rời khung chat…'

  // Thu gọn khung chat để thấy toàn màn hình thao tác
  assistantState.chatOpen = false
  setBotMood('run')

  try {
    await sleep(280, token)

    // 1. Đảm bảo giỏ hàng có sản phẩm (Ưu tiên sản phẩm user chọn hoặc giỏ hiện có)
    if (product?.id) {
      const exists = cart.items.some(i => i.productId === product.id && i.selected !== false)
      if (!exists) {
        cart.add({
          productId: product.id,
          variantId: product.variantId || null,
          variantName: product.variantName || '',
          name: product.name,
          image: product.image,
          unitPrice: product.price || product.unitPrice,
          quantity: Math.max(1, Number(product.quantity || 1)),
          stock: product.stock || 99
        })
      }
    } else if (draft?.items?.length) {
      draft.items.forEach(it => {
        if (!cart.items.some(ci => ci.productId === it.productId && ci.selected !== false)) {
          cart.add({
            productId: it.productId,
            variantId: it.variantId || null,
            variantName: it.variantName || '',
            name: it.name,
            image: it.image,
            unitPrice: it.unitPrice,
            quantity: Math.max(1, Number(it.quantity || 1)),
            stock: it.stock || 99
          })
        }
      })
    } else if (!cart.checkoutItems.length) {
      const { data } = await api.get('/products', { params: { size: 6 } })
      const pick = (data?.content || []).find(x => x.stock > 0 && x.active !== false)
      if (pick) {
        cart.add({
          productId: pick.id,
          name: pick.name,
          image: pick.images?.[0] || pick.image,
          unitPrice: pick.price,
          quantity: 1,
          stock: pick.stock || 99
        })
      }
    }

    // Bước 1: Qua Giỏ hàng (Bước 1) trước khi bấm sang Bước 2 Thanh toán
    if (router.currentRoute.value.path !== '/checkout') {
      agentWalk.stepIndex = 1
      agentWalk.stepTitle = 'Bước 1/5: Vào Giỏ hàng kiểm tra sản phẩm'
      if (router.currentRoute.value.path !== '/cart') {
        await router.push('/cart').catch(() => {})
        await nextTick()
        await sleep(360, token)
      }
      const goCheckoutBtn = await waitForSelector('.reference-checkout, .summary .btn-primary, a[href="/checkout"], .summary .btn', token, 3500)
      if (goCheckoutBtn) {
        await glideToEl(goCheckoutBtn, 'Sang Bước 2: Thanh toán', token)
        await pulseClick(goCheckoutBtn, token)
      } else {
        await router.push('/checkout').catch(() => {})
      }
    }

    // Đảm bảo đã ở route /checkout (Bước 2 Thanh toán)
    if (router.currentRoute.value.path !== '/checkout') {
      await router.push('/checkout').catch(() => {})
    }
    await nextTick()
    await sleep(450, token)

    // Bước 2: Điền thông tin người nhận bằng hiệu ứng bôi đen -> gõ lần lượt
    agentWalk.stepIndex = 2
    agentWalk.stepTitle = 'Bước 2/5: Bôi đen & điền thông tin người nhận'

    // Nếu đang ẩn form vì có địa chỉ đã lưu, bấm "Nhập địa chỉ khác" nếu cần
    const formInputsVisible = document.querySelector('.journal-checkout .form-grid input')
    if (!formInputsVisible) {
      const otherAddrLabel = [...document.querySelectorAll('.addr-list label.addr')].pop()
      if (otherAddrLabel) {
        await glideToEl(otherAddrLabel, 'Mở biểu mẫu địa chỉ', token)
        await pulseClick(otherAddrLabel, token)
        await sleep(220, token)
      }
    }

    const formInputs = document.querySelectorAll('.journal-checkout .form-grid input')
    const buyerInput = formInputs[0]
    const phoneInput = formInputs[1]
    const emailInput = document.querySelector('.journal-checkout input[type="email"]')

    const buyerVal = draft?.buyerName || auth.user?.fullName || 'Nguyễn Minh Anh'
    const phoneVal = draft?.phone || auth.user?.phone || '0987654321'
    const emailVal = draft?.email || auth.user?.email || 'collector@ares.vn'

    if (buyerInput) await selectAndTypeField(buyerInput, buyerVal, 'Họ và tên', token)
    if (phoneInput) await selectAndTypeField(phoneInput, phoneVal, 'Số điện thoại', token)
    if (emailInput) await selectAndTypeField(emailInput, emailVal, 'Email', token)

    // Bước 3: Điền Địa chỉ & Áp mã giảm giá
    agentWalk.stepIndex = 3
    agentWalk.stepTitle = 'Bước 3/5: Điền địa chỉ giao hàng & áp mã ưu đãi'
    const provInput = document.querySelector('.ap input[autocomplete="address-level1"]')
    const distInput = document.querySelector('.ap input[autocomplete="address-level2"]')
    const wardInput = document.querySelector('.ap input[autocomplete="address-level3"]')
    const lineInput = document.querySelector('.ap input[autocomplete="address-line1"]')

    if (provInput) {
      let divData = []
      try { divData = await fetch('/vn-divisions.json').then(r => r.json()) } catch {}
      const provName = matchProvinceName(divData, draft?.city || 'Hồ Chí Minh')
      await selectAndTypeField(provInput, provName, 'Tỉnh / Thành phố', token)
      const provObj = divData.find(p => p[0] === provName) || divData[0]
      if (provObj && distInput) {
        await sleep(140, token)
        const distObj = provObj[1]?.[0]
        if (distObj) {
          await selectAndTypeField(distInput, distObj[0], 'Quận / Huyện', token)
          if (wardInput && distObj[1]?.[0]) {
            await sleep(140, token)
            await selectAndTypeField(wardInput, distObj[1][0], 'Phường / Xã', token)
          }
        }
      }
    }
    if (lineInput) {
      await selectAndTypeField(lineInput, draft?.shippingAddress || 'Số 12 Nguyễn Huệ', 'Số nhà, tên đường', token)
    }

    // Áp dụng mã ưu đãi nếu có
    const promoInput = document.querySelector('.journal-checkout .promo input')
    const promoBtn = document.querySelector('.journal-checkout .btn-promo')
    const desiredPromo = draft?.promoCode || document.querySelector('.journal-checkout .vchip')?.textContent?.trim()
    if (promoInput && promoBtn && desiredPromo) {
      await selectAndTypeField(promoInput, desiredPromo, 'Mã ưu đãi', token)
      await glideToEl(promoBtn, `Áp mã ${desiredPromo}`, token)
      await pulseClick(promoBtn, token)
    }

    // Bước 4: Tự chuyển xuống khu vực 2 — Chọn đơn vị vận chuyển
    agentWalk.stepIndex = 4
    agentWalk.stepTitle = 'Bước 4/5: Chọn đơn vị vận chuyển tối ưu'
    const carrierCard = document.querySelector('.shipping-block .carrier-card')
    if (carrierCard) {
      await glideToEl(carrierCard, 'Chọn đơn vị vận chuyển', token)
      await pulseClick(carrierCard, token)
    }

    // Bước 5: Đưa tới Bước 2 Thanh toán — AI dừng lại để người dùng tự kiểm tra & bấm thanh toán
    agentWalk.stepIndex = 5
    agentWalk.stepTitle = 'Bước 5/5: Tới Bước 2 Thanh toán — Mời bạn tự chọn & bấm Đặt hàng'
    const payGrid = document.querySelector('.pay-grid')
    if (payGrid) {
      await glideToEl(payGrid, 'Bạn tự chọn phương thức thanh toán ở đây', token)
      await sleep(360, token)
    }

    const placeBtn = document.querySelector('.journal-checkout .summary .place')
    if (placeBtn) {
      await glideToEl(placeBtn, '✓ AI dừng tại đây — Bạn tự kiểm tra & bấm Đặt hàng!', token)
    }

    clearWalkHighlight()
    agentWalk.completed = true
    agentWalk.stepTitle = 'Đã điền giúp tới Bước 2 — Vui lòng tự bấm Đặt hàng / Thanh toán!'
    setBotMood('celebrate', 2400)
    toast?.('Agent đã điền sẵn thông tin. Bước Thanh toán & Đặt hàng bạn tự kiểm tra và bấm nhé!')
  } catch (err) {
    if (err?.message !== 'WALK_CANCELLED') {
      toast?.('Agent tạm dừng thao tác tự động.')
      stopAgentWalkthrough(false)
    }
  }
}
