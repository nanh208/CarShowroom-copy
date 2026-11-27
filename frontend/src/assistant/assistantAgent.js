// Bộ thực thi thao tác hỗ trợ khách hàng trực tiếp trên trình duyệt cho ARES-Bot 3D

import { cartOpen, quickViewId } from '../stores/ui'
import { mode, theme, visitorEffectsPaused, visitorAssistantHidden } from '../stores/theme'
import { highlightSelector, sayBot, setBotMood, assistantState } from '../stores/assistant'
import api from '../api'

const HIGHLIGHT_SELECTORS = {
  flash: '.jh-flash, .block',
  search: '.v1-search input, .search input',
  cart: '#cart-target',
  reviews: '.jh-reviews, .rev'
}

export async function executeCommands(commands, { router, cart, prefs, toast }) {
  if (!Array.isArray(commands) || !commands.length) return []
  const executed = []

  for (const cmd of commands) {
    if (!cmd || !cmd.type) continue
    switch (cmd.type) {
      case 'NAVIGATE': {
        if (cmd.to) {
          await router.push(cmd.to).catch(() => {})
          setBotMood('happy', 2200)
          executed.push(cmd.label || `Đi tới ${cmd.to}`)
        }
        break
      }
      case 'FILTER_PRODUCTS': {
        await router.push({ path: '/products', query: cmd.query || {} }).catch(() => {})
        setBotMood('happy', 2400)
        executed.push(cmd.label || 'Đã lọc danh mục sản phẩm')
        break
      }
      case 'ADD_TO_CART': {
        const p = cmd.product
        if (!p?.id) break
        try {
          const { data } = await api.get(`/products/${p.id}`)
          const variants = (data.variants || []).filter(v => v.active !== false && v.stock > 0).sort((a, b) => a.price - b.price)
          if (variants.length) {
            const v = variants[0]
            cart.add({
              productId: data.id, variantId: v.id, variantName: v.name,
              name: data.name, image: v.image || data.images?.[0],
              unitPrice: v.price, oldPrice: v.oldPrice,
              quantity: cmd.quantity || 1, stock: v.stock
            })
          } else {
            cart.add({
              productId: data.id, name: data.name, image: data.images?.[0],
              unitPrice: data.price, oldPrice: data.oldPrice,
              quantity: cmd.quantity || 1, stock: data.stock || 99
            })
          }
          toast?.(`ARES-Bot đã thêm “${p.name}” vào giỏ hàng`)
          setBotMood('celebrate', 2800)
          highlightSelector('#cart-target', `Đã thêm ${p.name} vào giỏ cho bạn! 🎉`)
          executed.push(cmd.label || `Đã thêm ${p.name} vào giỏ`)
        } catch {
          cart.add({
            productId: p.id, name: p.name, image: p.image,
            unitPrice: p.price, quantity: cmd.quantity || 1, stock: p.stock || 99
          })
          setBotMood('celebrate', 2500)
          executed.push(cmd.label || `Đã thêm ${p.name} vào giỏ`)
        }
        break
      }
      case 'OPEN_CART': {
        cartOpen.value = true
        setBotMood('happy', 1800)
        executed.push(cmd.label || 'Đã mở giỏ hàng')
        break
      }
      case 'QUICK_VIEW': {
        if (cmd.productId) {
          quickViewId.value = Number(cmd.productId)
          setBotMood('happy', 1800)
          executed.push(cmd.label || 'Đã mở xem nhanh sản phẩm')
        }
        break
      }
      case 'ADD_WISHLIST': {
        if (cmd.product?.id) {
          if (!prefs.isWished(cmd.product.id)) prefs.toggleWish(cmd.product)
          setBotMood('happy', 2000)
          executed.push(cmd.label || 'Đã lưu vào Yêu thích')
        }
        break
      }
      case 'ADD_COMPARE': {
        if (cmd.product?.id) {
          if (!prefs.inCompare(cmd.product.id)) prefs.toggleCompare(cmd.product)
          setBotMood('happy', 2000)
          executed.push(cmd.label || 'Đã thêm vào So sánh')
        }
        break
      }
      case 'SET_MODE': {
        if (cmd.mode === 'dark' || cmd.mode === 'light') {
          mode.value = cmd.mode
          toast?.(`Đã chuyển sang chế độ ${cmd.mode === 'dark' ? 'Tối 🌙' : 'Sáng ☀'}`)
          setBotMood('happy', 2000)
          executed.push(cmd.label || `Chế độ ${cmd.mode}`)
        }
        break
      }
      case 'SET_THEME': {
        if (cmd.theme === 'v1' || cmd.theme === 'v2') {
          theme.value = cmd.theme
          toast?.(`Đã chuyển giao diện ${cmd.theme === 'v2' ? '2.0 Racing Poster' : '1.0 Collector Studio'}`)
          setBotMood('celebrate', 2400)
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
          setBotMood('wave', 1800)
          executed.push('Đã cuộn lên đầu trang')
        } else {
          const sel = HIGHLIGHT_SELECTORS[cmd.target]
          if (sel) highlightSelector(sel, cmd.label)
          executed.push(cmd.label || 'Đã chỉ tới khu vực yêu cầu')
        }
        break
      }
      case 'BOT_EMOTE': {
        setBotMood(cmd.emote || 'celebrate', 2800)
        sayBot('Ta-da! ✨ Cần mình hỗ trợ gì cứ gọi nhé!', [], 4000)
        executed.push(cmd.label || 'Biểu diễn 3D')
        break
      }
      case 'BOT_ROAM': {
        assistantState.roamMode = cmd.roam || 'free'
        sayBot(cmd.roam === 'dock' ? 'Ok! Mình sẽ đứng gọn ở góc chờ bạn nhé.' : 'Yay! Mình đi dạo tham quan showroom cùng bạn đây! 🚀', [], 4500)
        executed.push(cmd.label || 'Cập nhật di chuyển Trợ lý 3D')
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
  if (/đi dạo|tự đi/.test(n)) {
    executeCommands([{ type: 'BOT_ROAM', roam: 'free' }], ctx)
    return 'Mình đang tự do đi dạo quanh showroom đây!'
  }
  if (/đứng yên|ở yên/.test(n)) {
    executeCommands([{ type: 'BOT_ROAM', roam: 'dock' }], ctx)
    return 'Mình sẽ đứng yên gọn gàng ở góc nhé!'
  }
  if (/nhảy|biểu diễn|lộn vòng/.test(n)) {
    executeCommands([{ type: 'BOT_EMOTE', emote: 'celebrate' }], ctx)
    return 'Xem màn xoay người 3D của ARES-Bot nè! 🎉'
  }
  if (/(ẩn|tắt)\s*(model|mô hình|trợ lý|quýt nhỏ|3d)/.test(n)) {
    assistantState.panelOpen = false
    assistantState.bubbleVisible = false
    visitorAssistantHidden.value = true
    ctx?.toast?.('Đã ẩn model 3D Quýt Nhỏ. Bật lại tại biểu tượng ☀/☾ trên thanh menu.')
    return 'Đã ẩn model 3D Quýt Nhỏ!'
  }
  if (/(hiện|bật)\s*(model|mô hình|trợ lý|quýt nhỏ|3d)/.test(n)) {
    visitorAssistantHidden.value = false
    assistantState.minimized = false
    ctx?.toast?.('Đã bật lại model 3D Quýt Nhỏ!')
    return 'Quýt Nhỏ đã xuất hiện trở lại!'
  }
  return null
}
