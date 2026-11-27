<template>
  <transition name="qv">
    <div v-if="quickViewId" class="qv-bg" role="dialog" aria-modal="true" aria-label="Xem nhanh sản phẩm" @click.self="close">
      <div class="qv card">
        <button type="button" class="qv-x" aria-label="Đóng xem nhanh" @click="close">✕</button>
        <div v-if="loading" class="qv-load">Đang tải thông tin sản phẩm…</div>
        <div v-else-if="p" class="qv-grid">
          <div class="qv-media">
            <img :src="curImg || '/images/logo-mark.png'" :alt="p.name" class="qv-main" />
            <div v-if="imgs.length > 1" class="qv-thumbs">
              <button v-for="(u, i) in imgs" :key="u + i" type="button" :class="{ on: u === curImg }" @click="imgIdx = i">
                <img :src="u" alt="" />
              </button>
            </div>
          </div>
          <div class="qv-info">
            <div class="qv-brand">{{ p.brand?.name }} · {{ TYPES[p.type] || p.type }} <span v-if="p.scale">· {{ p.scale }}</span></div>
            <h2 class="qv-title">{{ p.name }}</h2>
            <div class="qv-price">
              <b>{{ vnd(unitPrice) }}</b>
              <span v-if="oldPrice" class="old-price">{{ vnd(oldPrice) }}</span>
              <span v-if="activeFlash" class="badge qv-fs">⚡ Flash sale</span>
            </div>
            <p class="muted small qv-desc">{{ p.description }}</p>

            <div v-if="variants.length" class="qv-vars">
              <span class="small"><b>Phiên bản:</b> {{ variant?.name }}</span>
              <div class="qv-vlist">
                <button v-for="v in variants" :key="v.id" type="button" :disabled="v.stock <= 0" :class="['vbtn', { on: variant?.id === v.id }]" @click="variant = v">
                  <i v-if="v.color" :style="{ background: v.color }" />
                  <span>{{ v.name }}</span>
                </button>
              </div>
            </div>

            <div class="qv-specs">
              <span v-if="p.sku"><b>SKU:</b> {{ p.sku }}</span>
              <span v-if="p.material"><b>Chất liệu:</b> {{ p.material }}</span>
              <span v-if="p.warrantyMonths"><b>Bảo hành:</b> {{ p.warrantyMonths }} tháng</span>
              <span><b>Tình trạng:</b> {{ effStock > 0 ? `Còn ${effStock}` : 'Hết hàng' }}</span>
            </div>

            <div class="qv-actions">
              <div class="qty">
                <button type="button" @click="qty = Math.max(1, qty - 1)">−</button>
                <span>{{ qty }}</span>
                <button type="button" :disabled="qty >= effStock" @click="qty = Math.min(Math.max(1, effStock), qty + 1)">+</button>
              </div>
              <button type="button" class="btn grow" :disabled="effStock <= 0" @click="addCart">
                {{ effStock > 0 ? 'Thêm vào giỏ' : 'Tạm hết hàng' }}
              </button>
              <button type="button" :class="['btn btn-outline', { on: prefs.isWished(p.id) }]" title="Yêu thích" @click="prefs.toggleWish(p)">♥</button>
              <button type="button" :class="['btn btn-outline', { on: prefs.inCompare(p.id) }]" title="So sánh" @click="prefs.toggleCompare(p)">⇄</button>
            </div>
            <router-link :to="`/products/${p.id}`" class="qv-more" @click="close">Xem chi tiết đầy đủ & đánh giá →</router-link>
          </div>
        </div>
      </div>
    </div>
  </transition>
</template>

<script setup>
import { ref, computed, watch, onMounted, onUnmounted } from 'vue'
import api from '../api'
import { quickViewId } from '../stores/ui'
import { useCart } from '../stores/cart'
import { usePrefs, toast } from '../stores/prefs'
import { vnd, TYPES } from '../format'

const cart = useCart(), prefs = usePrefs()
const loading = ref(false), p = ref(null), variants = ref([]), variant = ref(null), flashes = ref([]), imgIdx = ref(0), qty = ref(1)

const close = () => { quickViewId.value = null }
watch(quickViewId, async id => {
  if (!id) { p.value = null; return }
  loading.value = true; imgIdx.value = 0; qty.value = 1; variant.value = null
  try {
    const { data } = await api.get(`/products/${id}`)
    p.value = data.product
    variants.value = data.variants || []
    flashes.value = Array.isArray(data.flash) ? data.flash : (data.flash ? [data.flash] : [])
    variant.value = variants.value.find(v => v.stock > 0) || variants.value[0] || null
  } catch {
    close()
  } finally {
    loading.value = false
  }
})

const imgs = computed(() => {
  const arr = [...(p.value?.images || [])]
  if (variant.value?.image && !arr.includes(variant.value.image)) arr.unshift(variant.value.image)
  return arr
})
const curImg = computed(() => imgs.value[imgIdx.value] || imgs.value[0] || '')
const activeFlash = computed(() => {
  if (!flashes.value.length) return null
  if (variant.value) return flashes.value.find(f => f.variantId === variant.value.id) || flashes.value.find(f => !f.variantId)
  return flashes.value[0]
})
const effStock = computed(() => variant.value ? variant.value.stock : (p.value?.stock || 0))
const unitPrice = computed(() => activeFlash.value?.salePrice || variant.value?.price || p.value?.price || 0)
const oldPrice = computed(() => activeFlash.value?.salePrice ? (variant.value?.price || p.value?.price) : (variant.value?.oldPrice || p.value?.oldPrice))

function addCart() {
  if (!p.value || effStock.value <= 0) return
  cart.add({
    productId: p.value.id,
    variantId: variant.value?.id || null,
    variantName: variant.value?.name || null,
    name: p.value.name,
    image: curImg.value,
    unitPrice: unitPrice.value,
    oldPrice: oldPrice.value,
    quantity: qty.value,
    stock: effStock.value,
    flash: !!activeFlash.value
  })
  toast(`Đã thêm “${p.value.name}” vào giỏ`)
  close()
}

const onKey = e => { if (e.key === 'Escape' && quickViewId.value) close() }
onMounted(() => document.addEventListener('keydown', onKey))
onUnmounted(() => document.removeEventListener('keydown', onKey))
</script>

<style scoped>
.qv-bg { position: fixed; inset: 0; z-index: 330; background: rgba(12, 14, 18, .62); display: grid; place-items: center; padding: 16px; }
.qv { position: relative; width: min(860px, 100%); max-height: 90vh; overflow-y: auto; padding: 24px; background: var(--surface); border-radius: 14px; }
.qv-x { position: absolute; right: 14px; top: 14px; width: 34px; height: 34px; border-radius: 50%; border: 1px solid var(--border); background: var(--surface); color: var(--text); cursor: pointer; }
.qv-load { padding: 48px; text-align: center; color: var(--muted); }
.qv-grid { display: grid; grid-template-columns: 1fr 1.1fr; gap: 22px; align-items: start; }
.qv-main { width: 100%; aspect-ratio: 4/3; object-fit: cover; border-radius: 10px; background: var(--tile); }
.qv-thumbs { display: flex; gap: 8px; margin-top: 8px; overflow-x: auto; }
.qv-thumbs button { width: 58px; height: 44px; padding: 0; border: 2px solid transparent; border-radius: 6px; overflow: hidden; cursor: pointer; background: none; flex-shrink: 0; }
.qv-thumbs button.on { border-color: var(--primary); }
.qv-thumbs img { width: 100%; height: 100%; object-fit: cover; }
.qv-brand { font-size: .8rem; color: var(--muted); font-weight: 600; text-transform: uppercase; letter-spacing: .04em; }
.qv-title { margin: 6px 0 10px; font-size: 1.35rem; }
.qv-price { display: flex; align-items: baseline; gap: 10px; flex-wrap: wrap; margin-bottom: 10px; }
.qv-price b { font-size: 1.4rem; color: var(--primary); }
.qv-fs { background: #c62828; color: #fff; font-size: .74rem; padding: 3px 8px; border-radius: 4px; }
.qv-desc { line-height: 1.5; margin-bottom: 12px; display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden; }
.qv-vlist { display: flex; gap: 8px; flex-wrap: wrap; margin: 6px 0 12px; }
.vbtn { display: inline-flex; align-items: center; gap: 6px; padding: 6px 10px; border: 1px solid var(--border); border-radius: 8px; background: var(--bg); color: var(--text); cursor: pointer; font-size: .82rem; }
.vbtn.on { border-color: var(--primary); background: var(--bronze-soft); font-weight: 700; }
.vbtn:disabled { opacity: .45; cursor: not-allowed; }
.vbtn i { width: 12px; height: 12px; border-radius: 50%; border: 1px solid rgba(0,0,0,.2); }
.qv-specs { display: flex; flex-wrap: wrap; gap: 8px 16px; padding: 10px 0; border-top: 1px solid var(--border); border-bottom: 1px solid var(--border); font-size: .82rem; margin-bottom: 14px; }
.qv-actions { display: flex; gap: 8px; align-items: center; flex-wrap: wrap; margin-bottom: 12px; }
.qty { display: inline-flex; align-items: center; border: 1px solid var(--border); border-radius: 8px; overflow: hidden; }
.qty button { width: 32px; height: 38px; border: none; background: var(--bg); color: var(--text); cursor: pointer; font-weight: 700; }
.qty span { min-width: 30px; text-align: center; font-weight: 600; }
.qv-more { font-size: .88rem; font-weight: 600; color: var(--primary); }
@media (max-width: 720px) { .qv-grid { grid-template-columns: 1fr; } }
.qv-enter-active, .qv-leave-active { transition: opacity .15s ease; }
.qv-enter-from, .qv-leave-to { opacity: 0; }
</style>
