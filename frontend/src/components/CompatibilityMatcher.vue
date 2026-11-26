<template>
  <section v-if="items.length" class="card cmbox">
    <div class="cmhead">
      <div>
        <h3>Phụ kiện & Trưng bày tương thích</h3>
        <p class="muted small">Gợi ý thông minh dựa theo dòng xe, tỷ lệ và thông số của mẫu hiện tại</p>
      </div>
      <button type="button" class="btn btn-sm" @click="addAll">+ Thêm tất cả ({{ items.length }})</button>
    </div>
    <div class="cmgrid">
      <div v-for="it in items" :key="it.product.id" class="cmitem">
        <router-link :to="`/products/${it.product.id}`" class="cmthumb">
          <img :src="it.product.images?.[0] || '/images/logo-mark.png'" :alt="it.product.name" loading="lazy" />
        </router-link>
        <div class="cmmeta">
          <span class="cmtag">{{ it.reason }}</span>
          <router-link :to="`/products/${it.product.id}`" class="cmname">{{ it.product.name }}</router-link>
          <div class="cmfoot">
            <b>{{ vnd(it.product.price) }}</b>
            <button type="button" class="btn btn-sm btn-outline" @click="addOne(it.product)">+ Giỏ</button>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup>
import { ref, watch } from 'vue'
import api from '../api'
import { vnd } from '../format'
import { useCart } from '../stores/cart'
import { toast } from '../stores/prefs'

const props = defineProps({ productId: [Number, String] })
const cart = useCart()
const items = ref([])

async function load() {
  if (!props.productId) return
  try {
    items.value = (await api.get(`/products/${props.productId}/compatible`)).data?.items || []
  } catch {
    items.value = []
  }
}
watch(() => props.productId, load, { immediate: true })

function addOne(p) {
  cart.add({ productId: p.id, name: p.name, image: p.images?.[0], unitPrice: p.price, oldPrice: p.oldPrice, quantity: 1, stock: p.stock })
  toast(`Đã thêm “${p.name}” vào giỏ hàng`)
}
function addAll() {
  let n = 0
  for (const it of items.value) {
    const p = it.product
    if (p.stock > 0) {
      cart.add({ productId: p.id, name: p.name, image: p.images?.[0], unitPrice: p.price, oldPrice: p.oldPrice, quantity: 1, stock: p.stock })
      n++
    }
  }
  if (n) toast(`Đã thêm ${n} phụ kiện tương thích vào giỏ hàng`)
}
</script>

<style scoped>
.cmbox { margin: 22px 0; padding: 18px; }
.cmhead { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; margin-bottom: 14px; }
.cmhead h3 { margin: 0 0 2px; }
.cmgrid { display: grid; grid-template-columns: repeat(auto-fit, minmax(230px, 1fr)); gap: 12px; }
.cmitem { display: flex; gap: 12px; padding: 10px; border: 1px solid var(--border); border-radius: 10px; background: var(--bg); }
.cmthumb { width: 78px; height: 64px; flex-shrink: 0; border-radius: 8px; overflow: hidden; background: var(--tile); }
.cmthumb img { width: 100%; height: 100%; object-fit: cover; display: block; }
.cmmeta { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 4px; }
.cmtag { font-size: .7rem; font-weight: 700; color: var(--primary); background: var(--bronze-soft); padding: 2px 6px; border-radius: 4px; align-self: flex-start; }
.cmname { font-size: .88rem; font-weight: 600; color: var(--text); display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.cmfoot { margin-top: auto; display: flex; justify-content: space-between; align-items: center; gap: 8px; }
</style>
