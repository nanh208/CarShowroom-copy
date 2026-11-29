// Bộ thực thi thao tác tự động trên trình duyệt cho ARES AI Shopping Agent

import { cartOpen, quickViewId } from '../stores/ui'
import { mode, theme, visitorEffectsPaused } from '../stores/theme'
import { highlightSelector, setBotMood, assistantState } from '../stores/assistant'
import api from '../api'

const HIGHLIGHT_SELECTORS = {
  flash: '.jh-flash, .block',
  search: '.v1-search input, .search input',
  cart: '#cart-target',
  reviews: '.jh-reviews, .rev'
}

export async function executeCommands(commands, { router, cart, prefs, toast, onCheckout, onPromoCheck }) {
  if (!Array.isArray(commands) || !commands.length) return []
  const executed = []

  for (const cmd of commands) {
    if (!cmd || !cmd.type) continue
    switch (cmd.type) {
      case 'NAVIGATE': {
        if (cmd.to) {
          await router.push(cmd.to).catch(() => {})
          setBotMood('happy', 1800)
          executed.push(cmd.label || `Đi tới ${cmd.to}`)
        }
        break
      }
      case 'FILTER_PRODUCTS': {
        await router.push({ path: '/products', query: cmd.query || {} }).catch(() => {})
        setBotMood('happy', 1800)
        executed.push(cmd.label || 'Đã lọc danh mục sản phẩm')
        break
      }
      case 'ADD_TO_CART': {
        const p = cmd.product
        if (!p?.id) break
        const qty = Math.max(1, Number(cmd.quantity || 1))
        try {
          const { data } = await api.get(`/products/${p.id}`)
          const prod = data.product || data
          const variants = (data.variants || []).filter(v => v.active !== false && v.stock > 0).sort((a, b) => a.price - b.price)
          if (variants.length) {
            const v = variants[0]
            cart.add({
              productId: prod.id, variantId: v.id, variantName: v.name,
              name: prod.name, image: v.image || prod.images?.[0],
              unitPrice: v.price, oldPrice: v.oldPrice,
              quantity: qty, stock: v.stock
            })
          } else {
            cart.add({
              productId: prod.id, name: prod.name, image: prod.images?.[0],
              unitPrice: prod.price, oldPrice: prod.oldPrice,
              quantity: qty, stock: prod.stock || 99
            })
          }
          toast?.(`AI Agent đã thêm ${qty} × “${p.name}” vào giỏ`)
          highlightSelector('#cart-target', `Đã thêm ${p.name} vào giỏ!`)
          executed.push(cmd.label || `Đã thêm ${p.name} vào giỏ`)
        } catch {
          cart.add({
            productId: p.id, name: p.name, image: p.image,
            unitPrice: p.price, quantity: qty, stock: p.stock || 99
          })
          executed.push(cmd.label || `Đã thêm ${p.name} vào giỏ`)
        }
        break
      }
      case 'UPDATE_CART_QTY': {
        if (cart.items.length) {
          const last = cart.items[cart.items.length - 1]
          const nextQty = Math.max(1, Number(cmd.quantity || 1))
          cart.setQty(last.key, nextQty)
          toast?.(`Đã cập nhật số lượng “${last.name}” thành ${nextQty}`)
          executed.push(cmd.label || `Số lượng: ${nextQty}`)
        }
        break
      }
      case 'CLEAR_CART': {
        cart.items = []
        cart.save()
        toast?.('Đã làm trống giỏ hàng')
        executed.push(cmd.label || 'Đã làm trống giỏ hàng')
        break
      }
      case 'APPLY_BEST_PROMO': {
        await onPromoCheck?.(cmd)
        executed.push(cmd.label || 'Đã kiểm tra mã ưu đãi tốt nhất')
        break
      }
      case 'START_AGENT_CHECKOUT': {
        await onCheckout?.(cmd)
        executed.push(cmd.label || 'Khởi tạo đặt hàng nhanh trong chat')
        break
      }
      case 'OPEN_CART': {
        cartOpen.value = true
        executed.push(cmd.label || 'Đã mở giỏ hàng')
        break
      }
      case 'QUICK_VIEW': {
        if (cmd.productId) {
          quickViewId.value = Number(cmd.productId)
          executed.push(cmd.label || 'Đã mở xem nhanh sản phẩm')
        }
        break
      }
      case 'ADD_WISHLIST': {
        if (cmd.product?.id) {
          if (!prefs.isWished(cmd.product.id)) prefs.toggleWish(cmd.product)
          executed.push(cmd.label || 'Đã lưu vào Yêu thích')
        }
        break
      }
      case 'ADD_COMPARE': {
        if (cmd.product?.id) {
          if (!prefs.inCompare(cmd.product.id)) prefs.toggleCompare(cmd.product)
          executed.push(cmd.label || 'Đã thêm vào So sánh')
        }
        break
      }
      case 'SET_MODE': {
        if (cmd.mode === 'dark' || cmd.mode === 'light') {
          mode.value = cmd.mode
          toast?.(`Đã chuyển sang chế độ ${cmd.mode === 'dark' ? 'Tối' : 'Sáng'}`)
          executed.push(cmd.label || `Chế độ ${cmd.mode}`)
        }
        break
      }
      case 'SET_THEME': {
        if (cmd.theme === 'v1' || cmd.theme === 'v2') {
          theme.value = cmd.theme
          toast?.(`Đã chuyển giao diện ${cmd.theme === 'v2' ? '2.0 Racing Poster' : '1.0 Collector Studio'}`)
          executed.push(cmd.label || `Giao diện ${cmd.theme}`)
        }
        break
      }
      case 'TOGGLE_EFFECTS': {
        visitorEffectsPaused.value = !visitorEffectsPaused.value
        executed.push(visitorEffectsPaused.value ? 'Đã tạm tắt hiệu ứng' : 'Đã bật lại hiệu ứng')
        break
      }
      case 'SCROLL_HIGHLIGHT': {
        if (cmd.target === 'top') {
          window.scrollTo({ top: 0, behavior: 'smooth' })
          executed.push('Đã cuộn lên đầu trang')
        } else {
          const sel = HIGHLIGHT_SELECTORS[cmd.target]
          if (sel) highlightSelector(sel, cmd.label)
          executed.push(cmd.label || 'Đã chỉ tới khu vực yêu cầu')
        }
        break
      }
    }
  }
  if (executed.length) assistantState.lastActionNote = executed[executed.length - 1]
  return executed
}

/** Xử lý nhanh các thao tác UI thuần ngay lập tức không cần chờ mạng */
export function tryLocalQuickCommand(text, ctx) {
  const n = (text || '').toLowerCase()
  if (/lên đầu trang|cuộn lên đầu/.test(n)) {
    executeCommands([{ type: 'SCROLL_HIGHLIGHT', target: 'top', label: 'Cuộn lên đầu trang' }], ctx)
    return 'Mình đã đưa bạn lên đầu trang rồi nhé!'
  }
  return null
}
