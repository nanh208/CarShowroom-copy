<template>
  <div class="container page rcb-page">
    <div class="card rcb-head">
      <div>
        <span class="rcb-kick">ARES WORKBENCH · CONFIGURATOR</span>
        <h1>Trình Lắp Ráp &amp; Cấu Hình Xe RC Tuỳ Biến</h1>
        <p class="muted">Chọn từng linh kiện chuẩn xác, kiểm tra tương thích điện/tỷ lệ tự động, ước tính tốc độ tối đa và nhận ngay ưu đãi giảm 5–8% khi mua trọn bộ.</p>
      </div>
    </div>

    <div class="rcb-layout">
      <div class="rcb-slots">
        <section v-for="slot in SLOTS" :key="slot.key" class="card rcb-slot">
          <header class="row between">
            <div>
              <h3>{{ slot.step }}. {{ slot.label }}</h3>
              <small class="muted">{{ slot.hint }}</small>
            </div>
            <button v-if="picked[slot.field]" class="btn btn-sm btn-outline" @click="selectPart(slot.field, null)">Bỏ chọn</button>
          </header>
          <div class="rcb-part-grid">
            <button
              v-for="p in slots[slot.key]"
              :key="p.id"
              type="button"
              :class="['rcb-part', { on: picked[slot.field] === p.id }]"
              @click="selectPart(slot.field, p.id)"
            >
              <img :src="p.image" :alt="p.name" loading="lazy" />
              <div class="rcb-pinfo">
                <b>{{ p.name }}</b>
                <small>{{ p.brandName }} <template v-if="p.scale">· {{ p.scale }}</template></small>
                <span class="price">{{ vnd(p.price) }}</span>
              </div>
            </button>
          </div>
        </section>
      </div>

      <aside class="card rcb-summary">
        <h2>Bảng Thông Số Build RC</h2>
        <div class="rcb-stats">
          <div>
            <small>Tốc độ tối đa (ước tính)</small>
            <b>{{ evalRes.estimatedTopSpeedKmh || 0 }} km/h</b>
          </div>
          <div>
            <small>Hạng hiệu năng</small>
            <b>{{ evalRes.powerRating || '—' }}</b>
          </div>
        </div>

        <div class="rcb-checks">
          <div v-for="(c, i) in evalRes.checks" :key="i" :class="['rcb-chk', c.level]">
            <span>{{ c.level === 'OK' ? '✓' : c.level === 'WARN' ? '!' : 'i' }}</span>
            <span>{{ c.text }}</span>
          </div>
        </div>

        <div class="rcb-picked">
          <h4>Linh kiện đã chọn ({{ evalRes.slotsCount || 0 }}/5)</h4>
          <div v-for="it in evalRes.items" :key="it.id" class="rcb-line">
            <span>{{ it.name }}</span>
            <b>{{ vnd(it.price) }}</b>
          </div>
          <div v-if="!evalRes.items?.length" class="muted small">Hãy chọn ít nhất 1 khung xe ở cột bên trái.</div>
        </div>

        <div class="rcb-totals">
          <div class="row between"><span>Tổng giá lẻ:</span><span>{{ vnd(evalRes.rawPrice || 0) }}</span></div>
          <div v-if="evalRes.discountPercent" class="row between ok">
            <span>Ưu đãi combo build (-{{ evalRes.discountPercent }}%):</span>
            <b>−{{ vnd(evalRes.bundleDiscount) }}</b>
          </div>
          <div class="row between grand"><span>Thành tiền dự kiến:</span><b class="price">{{ vnd(evalRes.finalPrice || 0) }}</b></div>
        </div>

        <div class="rcb-actions">
          <button class="btn" :disabled="!evalRes.items?.length" @click="addAllToCart">Thêm trọn bộ vào giỏ (1 click)</button>
          <div class="rcb-save-row">
            <input v-model="buildTitle" class="input" placeholder="Đặt tên cấu hình để lưu / chia sẻ..." />
            <button class="btn btn-outline" :disabled="!evalRes.items?.length || busy" @click="saveBuild">{{ busy ? '…' : 'Lưu cấu hình' }}</button>
          </div>
          <div v-if="lastShareCode" class="rcb-share-box">
            Mã chia sẻ: <b>{{ lastShareCode }}</b>
            <button class="btn btn-sm btn-outline" @click="copyShareLink">Chép link</button>
          </div>
        </div>
      </aside>
    </div>

    <section class="card rcb-community">
      <header class="row between">
        <h2>Cấu hình RC từ cộng đồng ({{ communityBuilds.length }})</h2>
      </header>
      <div class="rcb-bgrid">
        <article v-for="b in communityBuilds" :key="b.id" class="rcb-bcard">
          <div class="row between"><span class="badge">{{ b.shareCode }}</span><b>{{ b.estimatedTopSpeedKmh }} km/h</b></div>
          <h3>{{ b.title }}</h3>
          <small class="muted">Tác giả: {{ b.authorName }} · {{ b.compatibilitySummary }}</small>
          <div class="row between" style="margin-top:auto;padding-top:10px">
            <b class="price">{{ vnd(b.totalPrice) }}</b>
            <div class="row gap">
              <button class="btn btn-sm btn-outline" @click="likeBuild(b)">♥ {{ b.likesCount }}</button>
              <button class="btn btn-sm" @click="applyCommunityBuild(b)">Nạp cấu hình</button>
            </div>
          </div>
        </article>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import api, { errMsg } from '../api'
import { useAuth } from '../stores/auth'
import { useCart } from '../stores/cart'
import { cartOpen } from '../stores/ui'
import { toast } from '../stores/prefs'
import { vnd } from '../format'

const auth = useAuth(), cart = useCart(), route = useRoute(), router = useRouter()
const SLOTS = [
  { key: 'chassis', field: 'chassisProductId', step: 1, label: 'Khung xe RC / Bộ Kit', hint: 'Nền tảng truyền động 4WD / RWD / Crawler' },
  { key: 'batteries', field: 'batteryProductId', step: 2, label: 'Pin LiPo / NiMH & Sạc', hint: 'Chọn 2S cho người mới hoặc 3S để bứt tốc tối đa' },
  { key: 'remotes', field: 'remoteProductId', step: 3, label: 'Tay điều khiển TX/RX', hint: 'Sóng 2.4GHz phản hồi độ trễ thấp' },
  { key: 'wheels', field: 'wheelProductId', step: 4, label: 'Bộ bánh & Lốp xe', hint: 'Lốp gai địa hình hoặc lốp nhựa Drift' },
  { key: 'parts', field: 'partProductId', step: 5, label: 'Nâng cấp Brushless & Phụ kiện', hint: 'Tăng công suất & độ bền' }
]

const slots = ref({ chassis: [], batteries: [], remotes: [], wheels: [], parts: [] })
const communityBuilds = ref([])
const picked = ref({ chassisProductId: null, batteryProductId: null, remoteProductId: null, wheelProductId: null, partProductId: null })
const evalRes = ref({ items: [], checks: [], rawPrice: 0, discountPercent: 0, bundleDiscount: 0, finalPrice: 0, estimatedTopSpeedKmh: 0, powerRating: '—', slotsCount: 0 })
const buildTitle = ref(''), lastShareCode = ref(''), busy = ref(false)

async function loadParts() {
  const { data } = await api.get('/public/rc-builder/parts')
  slots.value = data.slots
  communityBuilds.value = data.communityBuilds || []
  if (route.query.code) {
    try {
      const r = await api.get('/public/rc-builder/share/' + route.query.code)
      const s = r.data.saved
      if (s) applyCommunityBuild(s)
    } catch {}
  } else if (slots.value.chassis?.length) {
    picked.value.chassisProductId = slots.value.chassis[0].id
    await evaluate()
  }
}

async function selectPart(field, id) {
  picked.value[field] = picked.value[field] === id ? null : id
  await evaluate()
}

async function evaluate() {
  const { data } = await api.post('/public/rc-builder/evaluate', picked.value)
  evalRes.value = data
}

function addAllToCart() {
  for (const it of evalRes.value.items || []) {
    cart.add({ productId: it.id, name: it.name, image: it.image, unitPrice: it.price, quantity: 1, stock: it.stock || 99 })
  }
  toast(`Đã thêm ${evalRes.value.items.length} linh kiện từ cấu hình RC vào giỏ!`)
  cartOpen.value = true
}

async function saveBuild() {
  if (!auth.loggedIn) return router.push({ path: '/login', query: { redirect: '/rc-builder' } })
  busy.value = true
  try {
    const { data } = await api.post('/rc-builds', { ...picked.value, title: buildTitle.value })
    lastShareCode.value = data.shareCode
    toast('Đã lưu cấu hình ' + data.shareCode)
    await loadParts()
  } catch (e) { toast(errMsg(e), 'error') } finally { busy.value = false }
}

function copyShareLink() {
  const url = `${window.location.origin}/rc-builder?code=${lastShareCode.value}`
  navigator.clipboard?.writeText(url)
  toast('Đã chép link chia sẻ cấu hình!')
}

async function applyCommunityBuild(b) {
  picked.value = {
    chassisProductId: b.chassisProductId || null,
    batteryProductId: b.batteryProductId || null,
    remoteProductId: b.remoteProductId || null,
    wheelProductId: b.wheelProductId || null,
    partProductId: b.partProductId || null
  }
  await evaluate()
  toast('Đã nạp cấu hình: ' + b.title)
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

async function likeBuild(b) {
  const { data } = await api.post(`/public/rc-builder/${b.id}/like`)
  b.likesCount = data.likesCount
}

onMounted(loadParts)
</script>

<style scoped>
.rcb-page { display: flex; flex-direction: column; gap: 20px; }
.rcb-kick { font-size: .72rem; font-weight: 800; letter-spacing: .16em; color: var(--primary); }
.rcb-layout { display: grid; grid-template-columns: minmax(0, 1.55fr) minmax(300px, 1fr); gap: 20px; align-items: start; }
.rcb-slots { display: flex; flex-direction: column; gap: 14px; }
.rcb-slot h3 { margin: 0 0 2px; font-size: 1.05rem; }
.rcb-part-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(195px, 1fr)); gap: 10px; margin-top: 12px; }
.rcb-part { display: flex; gap: 10px; align-items: center; text-align: left; padding: 8px; border: 1.5px solid var(--border); border-radius: 10px; background: var(--bg); color: var(--text); cursor: pointer; transition: border-color .15s, background .15s; }
.rcb-part:hover { border-color: var(--primary); }
.rcb-part.on { border-color: var(--primary); background: color-mix(in srgb, var(--primary) 10%, var(--surface)); }
.rcb-part img { width: 52px; height: 42px; object-fit: cover; border-radius: 6px; flex-shrink: 0; }
.rcb-pinfo { display: flex; flex-direction: column; min-width: 0; gap: 2px; }
.rcb-pinfo b { font-size: .8rem; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.rcb-pinfo small { font-size: .7rem; color: var(--muted); }
.rcb-summary { position: sticky; top: 84px; display: flex; flex-direction: column; gap: 14px; }
.rcb-stats { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
.rcb-stats > div { padding: 10px 12px; background: var(--bg-2); border-radius: 10px; }
.rcb-stats small { display: block; font-size: .72rem; color: var(--muted); }
.rcb-stats b { font-size: 1.15rem; color: var(--primary); }
.rcb-checks { display: flex; flex-direction: column; gap: 6px; }
.rcb-chk { display: flex; gap: 8px; padding: 7px 10px; border-radius: 8px; font-size: .8rem; background: var(--bg-2); }
.rcb-chk.OK { border-left: 3px solid #16a34a; }
.rcb-chk.WARN { border-left: 3px solid #eab308; }
.rcb-chk.INFO { border-left: 3px solid var(--primary); }
.rcb-picked h4 { margin: 0 0 8px; font-size: .88rem; }
.rcb-line { display: flex; justify-content: space-between; gap: 8px; padding: 5px 0; border-bottom: 1px dashed var(--border); font-size: .82rem; }
.rcb-totals { display: flex; flex-direction: column; gap: 6px; padding-top: 8px; border-top: 1px solid var(--border); font-size: .88rem; }
.rcb-totals .ok { color: #16a34a; }
.rcb-totals .grand { font-size: 1.08rem; font-weight: 700; }
.rcb-actions { display: flex; flex-direction: column; gap: 8px; }
.rcb-save-row { display: flex; gap: 8px; }
.rcb-save-row .input { flex: 1; }
.rcb-share-box { display: flex; justify-content: space-between; align-items: center; padding: 8px 10px; background: var(--bg-2); border-radius: 8px; font-size: .84rem; }
.rcb-bgrid { display: grid; grid-template-columns: repeat(auto-fill, minmax(260px, 1fr)); gap: 14px; margin-top: 12px; }
.rcb-bcard { display: flex; flex-direction: column; gap: 6px; padding: 14px; border: 1px solid var(--border); border-radius: 10px; background: var(--bg); }
@media (max-width: 960px) { .rcb-layout { grid-template-columns: 1fr; } .rcb-summary { position: static; } }
</style>
