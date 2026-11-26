<template>
  <div class="container page studio-page">
    <Breadcrumb :items="[{ label: 'Thiết kế Kệ Trưng Bày Ảo' }]" />
    <div class="sthead card">
      <div>
        <small class="eyebrow">INTERACTIVE DISPLAY SHELF STUDIO</small>
        <h1>Phòng Thiết Kế Kệ Trưng Bày &amp; Tính Kích Thước Tỷ Lệ</h1>
        <p class="muted">Ướm thử kích thước kệ theo cm, sắp xếp đội hình xe theo tỷ lệ chuẩn, xuất ảnh PNG khoe góc trưng bày và thêm nhanh toàn bộ mẫu trên kệ vào giỏ.</p>
      </div>
      <div class="sthead-acts">
        <button type="button" class="btn btn-outline" :disabled="!totalPlaced" @click="exportPoster">📷 Xuất ảnh kệ (PNG)</button>
        <button type="button" class="btn" :disabled="!buyableCount" @click="buyShelf">🛒 Mua các mẫu trên kệ ({{ buyableCount }})</button>
      </div>
    </div>

    <div class="stlayout">
      <div class="card stcontrols">
        <h3>Cấu hình Tủ / Kệ</h3>
        <div class="field">
          <label>Phong cách kệ</label>
          <select v-model="preset" class="input">
            <option value="showroom">Tủ kính Showroom tối (LED ấm)</option>
            <option value="acrylic">Kệ Mica trong suốt Studio</option>
            <option value="pitlane">Pitlane Carbon Garage</option>
          </select>
        </div>
        <div class="form-grid" style="margin-top:8px">
          <div class="field"><label>Rộng kệ (cm)</label><input v-model.number="widthCm" type="number" min="40" max="240" step="10" class="input" /></div>
          <div class="field"><label>Sâu kệ (cm)</label><input v-model.number="depthCm" type="number" min="15" max="80" step="5" class="input" /></div>
        </div>
        <div class="field" style="margin-top:8px">
          <label>Màu đèn LED viền</label>
          <div class="ledrow">
            <button v-for="c in LEDS" :key="c" type="button" :class="['leddot', { on: ledColor === c }]" :style="{ background: c }" @click="ledColor = c" />
          </div>
        </div>

        <div class="capbox">
          <b>Sức chứa ước tính / tầng ({{ widthCm }} × {{ depthCm }} cm)</b>
          <div v-for="(cap, sc) in capacities" :key="sc" class="caprow">
            <span>Tỷ lệ {{ sc }}</span><b>~{{ cap }} xe / tầng</b>
          </div>
        </div>

        <h3 style="margin-top:16px">Chọn xe đặt vào Tầng {{ activeTier + 1 }}</h3>
        <input v-model="search" class="input" placeholder="Tìm xe hoặc tỷ lệ (1:18, 1:64...)" />
        <div class="stcat">
          <button v-for="p in filteredCatalog" :key="p.id" type="button" class="stpick" @click="placeCar(p)">
            <img :src="p.images?.[0] || '/images/logo-mark.png'" alt="" />
            <div>
              <b>{{ p.name }}</b>
              <small>{{ p.scale || p.type }} · {{ vnd(p.price) }}</small>
            </div>
            <span>+</span>
          </button>
        </div>
      </div>

      <div class="card stcanvas" :data-preset="preset" :style="{ '--led': ledColor }">
        <div class="stbar">
          <div class="row" style="gap:6px">
            <button v-for="(tier, ti) in tiers" :key="ti" type="button" :class="['chip', { on: activeTier === ti }]" @click="activeTier = ti">
              Tầng {{ ti + 1 }} ({{ tier.length }})
            </button>
          </div>
          <button type="button" class="btn btn-sm btn-outline" @click="clearAll">Làm mới kệ</button>
        </div>

        <div class="cabinet">
          <div v-for="(tier, ti) in tiers" :key="ti" :class="['tier', { active: activeTier === ti }]" @click="activeTier = ti">
            <div class="tier-led" />
            <div class="tier-head">
              <span>TẦNG {{ ti + 1 }} · {{ widthCm }}cm</span>
              <small>{{ tier.length }} mẫu</small>
            </div>
            <div v-if="!tier.length" class="tier-empty">Chọn mẫu xe bên trái để đặt vào Tầng {{ ti + 1 }}</div>
            <div v-else class="tier-cars">
              <div v-for="(car, ci) in tier" :key="car.uid" :class="['carspot', { lit: car.spot }]">
                <img :src="car.image" :alt="car.name" :style="{ transform: car.flip ? 'scaleX(-1)' : 'none' }" />
                <div class="plaque">{{ car.brand || 'ARES' }} · {{ car.scale || 'MODEL' }}</div>
                <div class="spot-ctrl" @click.stop>
                  <button type="button" title="Đảo hướng xe" @click="car.flip = !car.flip">⇄</button>
                  <button type="button" title="Bật/tắt đèn rọi" @click="car.spot = !car.spot">✦</button>
                  <button type="button" title="Gỡ khỏi kệ" @click="tier.splice(ci, 1)">✕</button>
                </div>
              </div>
            </div>
            <div class="tier-deck" />
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import api from '../api'
import { vnd } from '../format'
import { useCart } from '../stores/cart'
import { toast } from '../stores/prefs'
import Breadcrumb from '../components/Breadcrumb.vue'

const LEDS = ['#f59e0b', '#38bdf8', '#ef4444', '#a855f7', '#ffffff']
const CAR_DIM = { '1:64': [7.5, 3.2], '1:43': [11, 4.6], '1:24': [19, 8.5], '1:18': [26, 11.5], '1:10': [46, 23] }

const cart = useCart()
const preset = ref('showroom'), widthCm = ref(120), depthCm = ref(35), ledColor = ref('#f59e0b')
const activeTier = ref(0), search = ref(''), catalog = ref([])
const saved = (() => { try { return JSON.parse(localStorage.getItem('ares_shelf_studio') || 'null') } catch { return null } })()
const tiers = ref(saved?.tiers || [[], [], []])
if (saved) { preset.value = saved.preset || 'showroom'; widthCm.value = saved.widthCm || 120; depthCm.value = saved.depthCm || 35; ledColor.value = saved.ledColor || '#f59e0b' }

watch([tiers, preset, widthCm, depthCm, ledColor], () => {
  localStorage.setItem('ares_shelf_studio', JSON.stringify({ tiers: tiers.value, preset: preset.value, widthCm: widthCm.value, depthCm: depthCm.value, ledColor: ledColor.value }))
}, { deep: true })

const capacities = computed(() => {
  const out = {}
  for (const [sc, [len]] of Object.entries(CAR_DIM)) {
    out[sc] = Math.max(1, Math.floor((widthCm.value - 4) / (len + 2.5)))
  }
  return out
})

const filteredCatalog = computed(() => {
  const q = search.value.trim().toLowerCase()
  return catalog.value.filter(p => !q || (p.name + ' ' + (p.scale || '') + ' ' + (p.brand?.name || '')).toLowerCase().includes(q)).slice(0, 18)
})

const totalPlaced = computed(() => tiers.value.reduce((s, t) => s + t.length, 0))
const uniqueBuyable = computed(() => {
  const map = new Map()
  for (const t of tiers.value) {
    for (const c of t) if (c.stock > 0 && !map.has(c.productId)) map.set(c.productId, c)
  }
  return [...map.values()]
})
const buyableCount = computed(() => uniqueBuyable.value.length)

function placeCar(p) {
  if (tiers.value[activeTier.value].length >= 8) return toast('Mỗi tầng tối đa 8 mẫu để hiển thị rõ nét', 'info')
  tiers.value[activeTier.value].push({
    uid: Date.now() + Math.random(),
    productId: p.id,
    name: p.name,
    brand: p.brand?.name || '',
    scale: p.scale || '',
    price: p.price,
    oldPrice: p.oldPrice,
    stock: p.stock,
    image: p.images?.[0] || '/images/logo-mark.png',
    flip: false,
    spot: true
  })
}

function clearAll() { tiers.value = [[], [], []] }

function buyShelf() {
  for (const c of uniqueBuyable.value) {
    cart.add({ productId: c.productId, name: c.name, image: c.image, unitPrice: c.price, oldPrice: c.oldPrice, quantity: 1, stock: c.stock })
  }
  toast(`Đã thêm ${uniqueBuyable.value.length} mẫu trên kệ vào giỏ hàng!`)
}

function exportPoster() {
  const cv = document.createElement('canvas')
  cv.width = 1200; cv.height = 720
  const ctx = cv.getContext('2d')
  ctx.fillStyle = preset.value === 'acrylic' ? '#f4f4f6' : '#121318'
  ctx.fillRect(0, 0, 1200, 720)
  ctx.fillStyle = ledColor.value
  ctx.fillRect(40, 34, 1120, 4)
  ctx.fillStyle = preset.value === 'acrylic' ? '#111' : '#fff'
  ctx.font = 'bold 28px sans-serif'
  ctx.fillText(`ARES TOYS · DISPLAY SHELF STUDIO (${widthCm.value}×${depthCm.value} cm)`, 40, 80)
  tiers.value.forEach((tier, ti) => {
    const y = 115 + ti * 192
    ctx.strokeStyle = ledColor.value
    ctx.lineWidth = 2
    ctx.strokeRect(40, y, 1120, 170)
    ctx.fillStyle = ledColor.value
    ctx.font = 'bold 14px sans-serif'
    ctx.fillText(`TẦNG ${ti + 1} · ${tier.length} MẪU`, 56, y + 24)
    tier.forEach((c, ci) => {
      const x = 60 + ci * 135
      ctx.fillStyle = 'rgba(255,255,255,0.08)'
      ctx.fillRect(x, y + 38, 122, 112)
      ctx.fillStyle = preset.value === 'acrylic' ? '#111' : '#e5e7eb'
      ctx.font = '12px sans-serif'
      ctx.fillText((c.scale || 'MODEL') + ' · ' + (c.brand || 'ARES'), x + 8, y + 72, 106)
      ctx.fillText(c.name.slice(0, 18), x + 8, y + 96, 106)
    })
  })
  const a = document.createElement('a')
  a.download = `ares-shelf-${Date.now()}.png`
  a.href = cv.toDataURL('image/png')
  a.click()
  toast('Đã tải xuống ảnh thiết kế kệ trưng bày!')
}

onMounted(async () => {
  try { catalog.value = (await api.get('/products', { params: { grp: 'TOY', size: 48 } })).data?.content || [] } catch {}
})
</script>

<style scoped>
.sthead { display: flex; justify-content: space-between; align-items: center; gap: 16px; flex-wrap: wrap; padding: 20px; margin-bottom: 16px; }
.eyebrow { letter-spacing: .12em; color: var(--primary); font-weight: 700; display: block; margin-bottom: 4px; }
.sthead-acts { display: flex; gap: 8px; flex-wrap: wrap; }
.stlayout { display: grid; grid-template-columns: 340px 1fr; gap: 16px; align-items: start; }
.stcontrols { padding: 16px; }
.ledrow { display: flex; gap: 8px; margin-top: 4px; }
.leddot { width: 24px; height: 24px; border-radius: 50%; border: 2px solid var(--border); cursor: pointer; }
.leddot.on { outline: 2px solid var(--primary); outline-offset: 2px; }
.capbox { margin-top: 12px; padding: 10px 12px; border: 1px solid var(--border); border-radius: 8px; background: var(--bg); font-size: .82rem; }
.caprow { display: flex; justify-content: space-between; padding: 3px 0; }
.stcat { margin-top: 10px; max-height: 330px; overflow-y: auto; display: flex; flex-direction: column; gap: 6px; }
.stpick { display: flex; align-items: center; gap: 10px; padding: 6px; border: 1px solid var(--border); border-radius: 8px; background: var(--bg); color: var(--text); text-align: left; cursor: pointer; }
.stpick:hover { border-color: var(--primary); }
.stpick img { width: 52px; height: 38px; object-fit: cover; border-radius: 6px; flex-shrink: 0; }
.stpick div { flex: 1; min-width: 0; }
.stpick b { display: block; font-size: .82rem; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.stpick small { color: var(--muted); font-size: .74rem; }
.stpick span { font-weight: 800; color: var(--primary); padding: 0 6px; }
.stcanvas { padding: 18px; }
.stcanvas[data-preset="showroom"] .cabinet { background: linear-gradient(180deg, #161820, #0d0e13); color: #f8fafc; }
.stcanvas[data-preset="acrylic"] .cabinet { background: linear-gradient(180deg, #f8fafc, #e2e8f0); color: #0f172a; }
.stcanvas[data-preset="pitlane"] .cabinet { background: repeating-linear-gradient(45deg, #1b1b22 0 12px, #14141a 12px 24px); color: #f8fafc; }
.stbar { display: flex; justify-content: space-between; align-items: center; gap: 10px; flex-wrap: wrap; margin-bottom: 12px; }
.cabinet { padding: 16px; border-radius: 14px; border: 2px solid var(--border); display: flex; flex-direction: column; gap: 14px; }
.tier { position: relative; padding: 12px; border-radius: 10px; border: 1px solid rgba(255,255,255,.15); min-height: 150px; cursor: pointer; }
.tier.active { box-shadow: 0 0 0 2px var(--led); }
.tier-led { height: 3px; background: var(--led); box-shadow: 0 0 14px var(--led); border-radius: 99px; margin-bottom: 8px; }
.tier-head { display: flex; justify-content: space-between; font-size: .72rem; letter-spacing: .08em; opacity: .75; margin-bottom: 8px; }
.tier-empty { padding: 28px; text-align: center; opacity: .65; font-size: .88rem; }
.tier-cars { display: grid; grid-template-columns: repeat(auto-fill, minmax(120px, 1fr)); gap: 10px; }
.carspot { position: relative; padding: 8px; border-radius: 8px; background: rgba(255,255,255,.06); text-align: center; }
.carspot.lit { box-shadow: 0 -8px 18px -6px var(--led) inset; }
.carspot img { width: 100%; aspect-ratio: 4/3; object-fit: cover; border-radius: 6px; display: block; }
.plaque { margin-top: 6px; padding: 2px 6px; font-size: .68rem; font-weight: 700; letter-spacing: .04em; background: rgba(0,0,0,.55); color: #f8fafc; border-radius: 4px; }
.spot-ctrl { position: absolute; right: 6px; top: 6px; display: flex; gap: 3px; }
.spot-ctrl button { width: 22px; height: 22px; border-radius: 4px; border: none; background: rgba(0,0,0,.72); color: #fff; font-size: .72rem; cursor: pointer; }
.tier-deck { height: 6px; margin-top: 10px; border-radius: 4px; background: linear-gradient(90deg, rgba(255,255,255,.15), rgba(255,255,255,.45), rgba(255,255,255,.15)); }
@media (max-width: 920px) { .stlayout { grid-template-columns: 1fr; } }
</style>
