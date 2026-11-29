import { describe, it, expect, beforeEach, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { flashPhase, countdownParts, saleTimestamp } from '../src/flash-countdown.js'
import { prepareSavedCart } from '../src/saved-cart-restore.js'

function mockStorage() {
  const map = new Map()
  globalThis.localStorage = {
    getItem: k => map.get(k) ?? null,
    setItem: (k, v) => map.set(k, String(v)),
    removeItem: k => map.delete(k)
  }
  return map
}

describe('Flash Countdown Logic', () => {
  it('computes Vietnam timestamps, live countdown, upcoming and ended states', () => {
    const now = Date.parse('2026-11-19T12:00:00+07:00')
    expect(saleTimestamp('2026-11-19T12:00:00')).toBe(now)

    const live = { flash: { startTime: '2026-11-19T11:00:00', endTime: '2026-11-19T12:05:10', active: true } }
    expect(flashPhase([live], now)).toEqual({ status: 'live', label: 'Kết thúc sau', target: now + 310000 })
    expect(countdownParts(now + 310000, now).map(p => p.value)).toEqual(['00', '05', '10'])
    expect(countdownParts(now + 310000, now + 1000).map(p => p.value)).toEqual(['00', '05', '09'])
    expect(flashPhase([live], now + 310000).status).toBe('ended')
    expect(flashPhase([{ flash: { startTime: '2026-11-19T13:00:00', endTime: '2026-11-19T14:00:00', active: true } }], now).status).toBe('upcoming')
    expect(flashPhase([], now).status).toBe('empty')
  })
})

describe('Cart Store & Saved Cart Restore', () => {
  let storage

  beforeEach(() => {
    storage = mockStorage()
    setActivePinia(createPinia())
  })

  it('tracks selected items, retains unselected and saved items across checkout', async () => {
    const { useCart } = await import('../src/stores/cart.js')
    const cart = useCart()
    cart.add({ productId: 1, variantId: 2, name: 'A', unitPrice: 100, quantity: 2, stock: 10 })
    cart.add({ productId: 3, name: 'B', unitPrice: 300, quantity: 1, stock: 10 })

    expect(cart.checkoutCount).toBe(3)
    cart.setSelected('1|2', false)
    expect(cart.checkoutCount).toBe(1)
    expect(cart.checkoutSubtotal).toBe(300)

    cart.saved = [{ key: 'saved', productId: 7, quantity: 1 }]
    cart.clearCheckout()
    expect(cart.items).toHaveLength(1)
    expect(cart.saved).toHaveLength(1)
    expect(cart.checkoutItems).toHaveLength(0)

    cart.selectAll(true)
    expect(cart.checkoutCount).toBe(2)
    expect(JSON.parse(storage.get('cart'))[0].selected).toBe(true)
  })

  it('repairs legacy bundles, preserves unavailable items, and supports undo restore', async () => {
    const { useCart } = await import('../src/stores/cart.js')
    const cart = useCart()
    const products = {
      31: { id: 31, name: 'Crawler', price: 100, stock: 5, active: true, images: ['crawler.jpg'] },
      42: { id: 42, name: 'Battery', price: 20, stock: 7, active: true, images: ['battery.jpg'] },
      43: { id: 43, name: 'Charger', price: 30, stock: 8, active: true, images: ['charger.jpg'] },
      14: { id: 14, name: 'Countach', price: 300, stock: 0, active: true, images: ['countach.jpg'] }
    }
    const bundles = [{ bundle: { id: 2, title: 'Combo Crawler sẵn sàng chạy', kind: 'FIXED', bundlePrice: 140 }, products: [products[31], products[42], products[43]], sum: 150, save: 10 }]
    const deps = { getProduct: async id => ({ product: products[id], variants: [], flash: [] }), getBundles: async () => bundles }
    const snapshot = [{ productId: 31, name: bundles[0].bundle.title, quantity: 1, unitPrice: 140 }, { productId: 14, name: 'Countach', quantity: 2, unitPrice: 300 }]

    const result = await prepareSavedCart(snapshot, deps)
    expect(result.lines).toHaveLength(2)
    expect(result.lines[0].isBundle).toBe(true)
    expect(result.lines[1].selected).toBe(false)
    expect(result.lines[1].unavailableReason).toMatch(/hết hàng/)

    cart.add({ productId: 31, name: 'Crawler', unitPrice: 100, quantity: 2, stock: 5 })
    cart.replaceFromSaved(result.lines)
    expect(cart.checkoutSubtotal).toBe(140)
    cart.undoRestore()
    expect(cart.items).toHaveLength(1)
    expect(cart.items[0].quantity).toBe(2)
  })
})

describe('Auth Store', () => {
  beforeEach(() => {
    mockStorage()
    setActivePinia(createPinia())
  })

  it('invokes server logout revocation and clears local token', async () => {
    const apiMod = await import('../src/api.js')
    const postSpy = vi.spyOn(apiMod.default, 'post').mockResolvedValue({ data: { ok: true } })
    const { useAuth } = await import('../src/stores/auth.js')
    const auth = useAuth()
    auth.setSession('jwt-abc', { id: 1, role: 'USER', email: 'test@ares.vn' })

    auth.logout()
    expect(postSpy).toHaveBeenCalledWith('/auth/logout')
    expect(auth.token).toBeNull()
    expect(auth.user).toBeNull()
    expect(localStorage.getItem('token')).toBeNull()
    postSpy.mockRestore()
  })

  it('tracks global apiPending counter across request and response lifecycle', async () => {
    const apiMod = await import('../src/api.js')
    apiMod.apiPending.value = 0
    const reqHandler = apiMod.default.interceptors.request.handlers[0]
    const resHandler = apiMod.default.interceptors.response.handlers[0]

    const cfg = reqHandler.fulfilled({ headers: {} })
    expect(apiMod.apiPending.value).toBe(1)
    resHandler.fulfilled({ data: 'ok', config: cfg })
    expect(apiMod.apiPending.value).toBe(0)

    reqHandler.fulfilled({ headers: {} })
    expect(apiMod.apiPending.value).toBe(1)
    await expect(resHandler.rejected({ message: 'fail' })).rejects.toEqual({ message: 'fail' })
    expect(apiMod.apiPending.value).toBe(0)
  })
})
