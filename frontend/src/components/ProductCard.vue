<template>
  <div :class="['pcard', { 'pcard-list': viewMode === 'list' }]" :data-product-type="p.type">
    <router-link
      ref="thumb"
      :to="`/products/${p.id}`"
      class="thumb"
      @mouseenter="hovering = true; if ((p.images?.length || 0) > 1 && hoverIdx === 0) hoverIdx = 1"
      @mouseleave="hovering = false; hoverIdx = 0"
    >
      <ProductImage :product="p" :index="hoverIdx" />
      <HolidayCardFrame v-if="effectiveHoliday !== 'kitty'" variant="card" />
      <template v-if="effectiveHoliday === 'kitty'">
        <span v-if="kittyCorner === 'check'" class="kitty-corner-check" aria-hidden="true" />
        <img v-else-if="kittyCorner === 'bow' || kittySticker" class="kitty-corner-bow" src="/images/holidays/kitty-bow.svg" alt="" aria-hidden="true" />
        <img v-if="kittySticker === 'track'" class="kitty-track-decal" src="/images/holidays/kitty-tire-track.png" alt="" loading="lazy" />
        <svg v-else-if="kittySticker === 'spark'" class="kitty-spark-decal" viewBox="0 0 56 36" aria-hidden="true" fill="none"><path d="M18,18 L20,12 L22,18 L28,20 L22,22 L20,28 L18,22 L12,20 Z" fill="#f472b6"/><path d="M40,10 L41.5,6 L43,10 L47,11.5 L43,13 L41.5,17 L40,13 L36,11.5 Z" fill="#fb7185"/><path d="M36,28 Q46,24 54,18" stroke="#e11d48" stroke-width="1.8" stroke-dasharray="3 3" opacity=".5"/></svg>
        <img v-else-if="kittySticker && kittySticker !== 'check'" class="kitty-decal" :src="'/images/holidays/kitty-' + kittySticker + '.png'" alt="" loading="lazy" />
      </template>
      <span v-if="flashPrice" class="flash">⚡ Flash sale</span>
      <div v-if="hovering && (p.images?.length || 0) > 1" class="angbar" @click.prevent>
        <span class="angcnt">{{ hoverIdx + 1 }}/{{ Math.min(p.images.length, 4) }}</span>
        <button
          v-for="n in Math.min(p.images.length, 4)"
          :key="n"
          type="button"
          :class="['angdot', { on: hoverIdx === n - 1 }]"
          :aria-label="`Góc ảnh ${n}`"
          @mouseenter="hoverIdx = n - 1"
          @click.prevent="hoverIdx = n - 1"
        />
      </div>
      <div class="tools" @click.prevent>
        <button :class="['tool wish', { on: prefs.isWished(p.id) }]" :aria-pressed="prefs.isWished(p.id)" title="Yêu thích" @click.prevent="prefs.toggleWish(p)">
          <svg viewBox="0 0 24 24" width="18" height="18" :fill="prefs.isWished(p.id) ? 'currentColor' : 'none'" stroke="currentColor" stroke-width="2"><path d="M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.7l-1-1.1a5.5 5.5 0 0 0-7.8 7.8l1 1.1L12 21l7.8-7.5 1-1.1a5.5 5.5 0 0 0 0-7.8z"/></svg></button>
        <button :class="['tool', { on: prefs.inCompare(p.id) }]" title="So sánh" @click.prevent="prefs.toggleCompare(p)">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><path d="M16 3h5v5M8 21H3v-5M21 3l-7 7M3 21l7-7"/></svg></button>
        <button class="tool" title="Xem nhanh" aria-label="Xem nhanh" @click.prevent="quickViewId = p.id">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><path d="M1 12s4-7 11-7 11 7 11 7-4 7-11 7-11-7-11-7z"/><circle cx="12" cy="12" r="3"/></svg></button>
      </div>
    </router-link>
    <div class="body">
      <router-link :to="`/products/${p.id}`" class="name">{{ p.name }}</router-link>
      <div v-if="viewMode === 'list'" class="list-specs">
        <span v-if="p.sku"><b>SKU:</b> {{ p.sku }}</span>
        <span v-if="p.scale"><b>Tỷ lệ:</b> {{ p.scale }}</span>
        <span v-if="p.material"><b>Chất liệu:</b> {{ p.material }}</span>
        <span v-if="p.warrantyMonths"><b>BH:</b> {{ p.warrantyMonths }}T</span>
        <span><b>Kho:</b> {{ p.stock > 0 ? p.stock : 'Hết' }}</span>
      </div>
      <div v-if="theme !== 'v1'" class="tagrow">
        <span class="badge tag-yellow">{{ tag }}</span>
        <span v-if="p.scale" class="meta">{{ p.scale }}</span>
        <span class="meta">{{ p.ageMin }}+</span>
        <span v-if="p.reviewCount" class="rate">★ {{ p.rating }}</span>
        <span v-if="p.active === false" class="badge" style="background:#64748b;color:#fff">Tạm ẩn</span>
        <span v-else-if="p.stock <= 0" class="out">Hết hàng</span>
      </div>
      <div v-if="theme === 'v1'" class="journal-product-details">
        <span class="journal-product-scale">{{ p.scale }}<template v-if="p.scale"> / </template>{{ TYPES[p.type] }}</span>
        <span v-if="p.reviewCount" class="journal-product-rating"><Stars :value="p.rating" size="12px"/><b>{{ p.rating }}</b><span>({{ p.reviewCount }})</span></span>
        <span v-else class="journal-product-unrated"><Stars :value="0" size="12px"/><span>0 đánh giá</span></span>
      </div>
      <div v-if="flashPrice && flash.quota" class="fstock" :aria-label="`Flash sale còn ${flash.quota - flash.sold} suất`">
        <div class="fbar"><i :style="{ width: Math.min(100, flash.sold * 100 / flash.quota) + '%' }" /></div>
        <small>{{ flash.quota - flash.sold <= 3 ? `🔥 Chỉ còn ${flash.quota - flash.sold} suất` : `Đã bán ${flash.sold}/${flash.quota}` }}</small>
      </div>
      <div class="foot">
        <div>
          <div class="price"><small v-if="p.hasVariants">từ </small>{{ vnd(flashPrice || p.price) }}</div>
          <span v-if="flashPrice || p.oldPrice" class="old-price">{{ vnd(flashPrice ? p.price : p.oldPrice) }}</span>
        </div>
        <button
          v-if="p.active !== false && p.stock > 0"
          type="button"
          class="btn btn-sm buy btn-red"
          :disabled="busy"
          :aria-label="`Thêm ${p.name} vào giỏ`"
          @click="add"
        >
          {{ busy ? '…' : offerCard ? 'Thêm vào giỏ' : '+ Giỏ' }}
        </button>
        <button
          v-else-if="p.stock <= 0"
          type="button"
          class="btn btn-sm buy buy-out"
          title="Sản phẩm tạm hết hàng — Bấm để xem chi tiết & nhận thông báo"
          @click="handleOutClick"
        >
          Hết hàng
        </button>
        <button
          v-else
          type="button"
          class="btn btn-sm buy buy-out"
          disabled
          title="Sản phẩm tạm ẩn"
        >
          Tạm ẩn
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { theme, effectiveHoliday } from '../stores/theme'
import Stars from './Stars.vue'
import { useRouter } from 'vue-router'
import { vnd, TYPES } from '../format'
import { useCart } from '../stores/cart'
import ProductImage from './ProductImage.vue'
import HolidayCardFrame from './HolidayCardFrame.vue'
import { usePrefs, toast } from '../stores/prefs'
import { quickViewId } from '../stores/ui'
import { flyToCart } from '../motion'
import api from '../api'
const prefs = usePrefs(), router = useRouter(), thumb = ref(null)
const hoverIdx = ref(0), hovering = ref(false)
const props = defineProps({ kittySticker: String, kittyCorner: String, p: Object, flash: Object, offerCard: Boolean, viewMode: { type: String, default: 'grid' } })
const cart = useCart()
const flashPrice = computed(() => props.flash?.live !== false && props.flash?.salePrice ? props.flash.salePrice : null)
const tag = computed(() => {
  const p = props.p, sale = flashPrice.value || p.price, base = flashPrice.value ? p.price : p.oldPrice
  if (base && sale > 0 && sale < base) {
    return `Giảm ${Math.min(99, Math.max(1, Math.round(100 - sale * 100 / base)))}%`
  }
  return p.isNew ? 'Mới' : TYPES[p.type] || p.type
})
const busy = ref(false)
// Thêm nhanh: sản phẩm có biến thể thì lấy biến thể còn hàng rẻ nhất (đổi được trong giỏ / trang chi tiết)
const add = async (e) => {
  const p = props.p, el = e.currentTarget
  if (p.hasVariants) {
    busy.value = true
    try {
      const { data } = await api.get(`/products/${p.id}`)
      const v = (data.variants || []).filter(x => x.active !== false && x.stock > 0).sort((a, b) => a.price - b.price)[0]
      if (!v) return router.push(`/products/${p.id}`)
      const fsList = Array.isArray(data.flash) ? data.flash : (data.flash ? [data.flash] : [])
      const vf = fsList.find(f => f.variantId === v.id) || (v.price === p.price ? fsList.find(f => !f.variantId) : (flashPrice.value && v.price === p.price ? { salePrice: flashPrice.value } : null))
      const uPrice = vf ? vf.salePrice : v.price
      const oPrice = vf ? v.price : v.oldPrice
      cart.add({ productId: p.id, variantId: v.id, variantName: v.name, name: p.name, image: v.image || p.images?.[0], unitPrice: uPrice, oldPrice: oPrice,
        quantity: 1, stock: v.stock, flash: !!vf })
      flyToCart(v.image || p.images?.[0], thumb.value?.$el || el)
      toast(`Đã thêm “${p.name} – ${v.name}” vào giỏ`)
    } catch { router.push(`/products/${p.id}`) } finally { busy.value = false }
    return
  }
  cart.add({ productId: p.id, name: p.name, image: p.images?.[0], unitPrice: flashPrice.value || p.price, oldPrice: p.oldPrice,
    quantity: 1, stock: p.stock, flash: !!flashPrice.value })
  flyToCart(p.images?.[0], thumb.value?.$el || el)
  toast(`Đã thêm “${p.name}” vào giỏ hàng`)
}

const handleOutClick = () => {
  router.push(`/products/${props.p.id}`)
  toast('Sản phẩm tạm hết hàng. Bạn có thể xem chi tiết và đăng ký nhận thông báo khi có hàng lại.', 'info')
}
</script>

<style scoped>
.pcard { position: relative; background: var(--surface); border-radius: 10px; display: flex; flex-direction: column; }
.thumb { position: relative; display: block; overflow: hidden; aspect-ratio: 4/3; background: var(--tile); border-radius: 10px; }
.thumb :deep(.pimg) { width: 100%; height: 100%; aspect-ratio: auto; border-radius: 0; }
.flash { position: absolute; left: 10px; top: 10px; z-index: 5; background: #c62828; color: #fff; font-size: .72rem; font-weight: 700; padding: 3px 8px; border-radius: 4px; }
.body { padding: 10px 2px 4px; display: flex; flex-direction: column; gap: 6px; flex: 1; }
.name { color: var(--text); font-weight: 600; font-size: .95rem; line-height: 1.3; min-height: 2.6em; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.name { transition: color .15s ease-out; } .name:hover { color: var(--bronze); }
.tagrow { display: flex; gap: 6px; align-items: center; font-size: .75rem; flex-wrap: wrap; }
.meta { color: var(--muted); border: 1px solid var(--border); border-radius: 4px; padding: 0 5px; }
.rate { color: #b58a00; font-weight: 600; } .out { color: var(--danger); font-weight: 600; }
.foot { margin-top: auto; display: flex; justify-content: space-between; align-items: flex-end; gap: 8px; }
.foot .price { font-size: 1.05rem; font-weight: 700; color: var(--text); } .price small { font-weight: 500; color: var(--muted); font-size: .75rem; }
.foot .old-price { display: block; margin: 0; font-size: .78rem; }
.buy { padding: 7px 18px; flex-shrink: 0; }
.buy.buy-out,
.buy:disabled {
  background: #e6dfd1 !important;
  color: #6d6455 !important;
  border: 1.5px solid #cbbfab !important;
  cursor: pointer !important;
  opacity: 1 !important;
  font-weight: 700 !important;
  letter-spacing: .04em !important;
}
.buy.buy-out:hover {
  background: #dbd2c2 !important;
  color: #4a4336 !important;
  border-color: #b5a993 !important;
}
.buy:disabled:not(.buy-out) {
  cursor: not-allowed !important;
  opacity: .6 !important;
}
.fstock { margin: 2px 0 8px; } .fbar { height: 6px; background: #f3d6d6; overflow: hidden; } .fbar i { display: block; height: 100%; background: linear-gradient(90deg, #ff7a00, #c62828); transition: width .5s ease-out; }
.fstock small { font-size: .72rem; font-weight: 600; color: #c62828; }
@media (prefers-reduced-motion: reduce) { .fbar i { transition: none; } }
.foot > div { min-width: 0; }
.angbar { position: absolute; left: 8px; right: 8px; bottom: 8px; display: flex; align-items: center; gap: 4px; background: rgba(12,14,18,.68); padding: 4px 7px; border-radius: 99px; backdrop-filter: blur(4px); z-index: 2; }
.angcnt { color: #fff; font-size: .68rem; font-weight: 700; margin-right: 4px; }
.angdot { flex: 1; height: 4px; border: none; border-radius: 99px; background: rgba(255,255,255,.35); cursor: pointer; padding: 0; }
.angdot.on { background: #fff; }
.list-specs { display: flex; flex-wrap: wrap; gap: 6px 12px; font-size: .78rem; color: var(--muted); }
.pcard.pcard-list { flex-direction: row; padding: 10px; border: 1px solid var(--border); gap: 14px; align-items: center; }
.pcard.pcard-list .thumb { width: 170px; flex-shrink: 0; }
.pcard.pcard-list .flash { top: auto; bottom: 8px; left: 8px; font-size: .66rem; padding: 2px 6px; }
.pcard.pcard-list .tools { top: 6px; right: 6px; gap: 4px; }
.pcard.pcard-list .tool { width: 26px; height: 26px; }
.pcard.pcard-list .name { min-height: auto; }
@media (max-width: 640px) { .pcard.pcard-list { flex-direction: column; align-items: stretch; } .pcard.pcard-list .thumb { width: 100%; } }
.body, .info { container-type: inline-size; }
@container (max-width: 190px) { .foot { flex-wrap: wrap; } .foot .buy { width: 100%; padding: 8px 10px; } .foot .price { font-size: .95rem; } }
.tools { position: absolute; top: 10px; right: 10px; z-index: 5; display: flex; gap: 6px; }
.tool { width: 32px; height: 32px; border-radius: 50%; border: 1px solid var(--border); background: color-mix(in srgb, var(--surface) 92%, transparent); transition: color .15s ease-out; color: var(--text); cursor: pointer; display: flex; align-items: center; justify-content: center; box-shadow: 0 2px 6px rgba(0,0,0,.1); }
.tool.on { color: #e53935; } .tool:nth-child(2).on { color: var(--bronze); }
</style>
