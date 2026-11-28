<template>
  <div class="container page tm-page">
    <div class="tm-hero card">
      <div>
        <span class="tm-kick">CỘNG ĐỒNG SƯU TẦM ARES</span>
        <h1>Sàn Giao Lưu &amp; Ký Gửi Xe Hiếm</h1>
        <p class="muted">Trao đổi, mua bán và ký gửi mô hình chính hãng trực tiếp từ Garage thành viên — có kiểm định ARES Certified.</p>
      </div>
      <div class="tm-tabs">
        <button :class="['tab-btn', { on: tab === 'market' }]" @click="tab = 'market'">Sàn giao lưu ({{ listings.length }})</button>
        <button :class="['tab-btn', { on: tab === 'post' }]" @click="openPostTab">+ Đăng tin mới</button>
        <button v-if="auth.loggedIn" :class="['tab-btn', { on: tab === 'mine' }]" @click="tab = 'mine'; loadMine()">Quản lý tin &amp; Đề nghị</button>
      </div>
    </div>

    <template v-if="tab === 'market'">
      <div class="tm-filters">
        <div class="tm-chips">
          <button v-for="t in TYPES" :key="t[0]" :class="['chip', { on: filterType === t[0] }]" @click="filterType = t[0]; loadMarket()">{{ t[1] }}</button>
        </div>
        <input v-model="q" class="input tm-search" placeholder="Tìm mẫu xe, thương hiệu, xe muốn đổi…" @input="loadMarket" />
      </div>

      <div v-if="!listings.length" class="card empty-box">Chưa có tin giao lưu nào phù hợp bộ lọc.</div>
      <div v-else class="tm-grid">
        <article v-for="l in listings" :key="l.id" class="card tm-card">
          <div class="tm-thumb">
            <img :src="l.imageUrl || '/images/logo-mark.png'" :alt="l.title" loading="lazy" />
            <span :class="['tm-type', l.listingType]">{{ typeLabel(l.listingType) }}</span>
            <span v-if="l.verifiedGrade" class="tm-cert">✓ {{ l.verifiedGrade }}</span>
          </div>
          <div class="tm-body">
            <div class="tm-meta">
              <span class="badge">{{ l.brandName || 'Diecast' }}</span>
              <span v-if="l.scale" class="badge">{{ l.scale }}</span>
              <span class="badge">{{ gradeLabel(l.conditionGrade) }}</span>
            </div>
            <h3>{{ l.title }}</h3>
            <p class="muted small">{{ l.description }}</p>
            <div v-if="l.desiredTrade" class="tm-want"><b>Mong muốn:</b> {{ l.desiredTrade }}</div>
            <div class="tm-foot">
              <div>
                <small class="muted">Giá tham chiếu / bán</small>
                <b class="price">{{ l.askingPrice > 0 ? vnd(l.askingPrice) : 'Trao đổi ngang' }}</b>
              </div>
              <button class="btn btn-sm" @click="openOfferModal(l)">Gửi đề nghị</button>
            </div>
            <div class="tm-seller">
              <span>Chủ xe: <b>{{ l.sellerName }}</b> ({{ l.sellerTier }})</span>
              <router-link v-if="l.sellerGarageSlug" :to="`/garage/${l.sellerGarageSlug}`">Xem Garage ↗</router-link>
            </div>
          </div>
        </article>
      </div>
    </template>

    <template v-else-if="tab === 'post'">
      <div class="card tm-form-card">
        <h2>Đăng tin Giao lưu / Ký gửi mới</h2>
        <div v-if="myGarage.length" class="tm-import">
          <label>Chọn nhanh từ Garage của bạn:</label>
          <select class="input" @change="pickFromGarage($event.target.value)">
            <option value="">-- Nhập thủ công hoặc chọn xe từ Garage --</option>
            <option v-for="g in myGarage" :key="g.id" :value="g.id">{{ g.title }} ({{ g.scale || 'Diecast' }})</option>
          </select>
        </div>
        <form class="tm-form" @submit.prevent="submitListing">
          <div class="g2">
            <label>Tên mẫu xe *<input v-model="form.title" class="input" required placeholder="VD: Mini GT Nissan GT-R R35..." /></label>
            <label>Thương hiệu<input v-model="form.brandName" class="input" placeholder="Hot Wheels, Mini GT, Kyosho..." /></label>
            <label>Tỷ lệ<input v-model="form.scale" class="input" placeholder="1:64, 1:18..." /></label>
            <label>Hình thức
              <select v-model="form.listingType" class="input">
                <option value="TRADE">Trao đổi (Trade)</option>
                <option value="SELL">Nhượng lại (Sell)</option>
                <option value="CONSIGN">Ký gửi ARES (Consign)</option>
              </select>
            </label>
            <label>Tình trạng
              <select v-model="form.conditionGrade" class="input">
                <option value="MINT_SEALED">Nguyên seal (Mint Sealed)</option>
                <option value="BOXED">Full box (Boxed)</option>
                <option value="LOOSE">Trưng bày (Loose)</option>
                <option value="CUSTOM">Đã độ / Custom</option>
              </select>
            </label>
            <label>Giá tham chiếu / giá bán (đ)<input v-model.number="form.askingPrice" type="number" min="0" class="input" /></label>
          </div>
          <label>Ảnh sản phẩm (URL)<input v-model="form.imageUrl" class="input" placeholder="/images/toys/hw-r34-0.jpg" /></label>
          <label>Mẫu xe mong muốn đổi / điều kiện giao dịch<input v-model="form.desiredTrade" class="input" placeholder="VD: Đổi Porsche GT3 RS hoặc bù trừ hợp lý" /></label>
          <label>Mô tả chi tiết<textarea v-model="form.description" rows="3" class="input" placeholder="Tình trạng sơn, hộp, lịch sử bảo quản..." /></label>
          <button class="btn" :disabled="busy">{{ busy ? 'Đang gửi...' : 'Đăng tin lên sàn' }}</button>
        </form>
      </div>
    </template>

    <template v-else-if="tab === 'mine'">
      <div class="g2">
        <div class="card">
          <h3>Tin bạn đã đăng ({{ mine.listings.length }})</h3>
          <div v-if="!mine.listings.length" class="muted small">Bạn chưa đăng tin nào.</div>
          <div v-for="l in mine.listings" :key="l.id" class="tm-mine-item">
            <div class="row between">
              <b>{{ l.title }}</b>
              <span class="badge">{{ l.status }}</span>
            </div>
            <small class="muted">{{ typeLabel(l.listingType) }} · {{ vnd(l.askingPrice) }}</small>
            <div v-if="l.offers?.length" class="tm-offers-box">
              <div v-for="o in l.offers" :key="o.id" class="tm-offer-row">
                <div>
                  <b>{{ o.buyerName }}</b> ({{ o.offerType === 'BUY' ? 'Mua' : 'Đổi' }}): {{ o.offeredItemTitle || 'Không đổi xe' }}
                  <span v-if="o.cashTopUp > 0"> · Bù/Giá: <b>{{ vnd(o.cashTopUp) }}</b></span>
                  <div class="small muted">{{ o.message }}</div>
                </div>
                <div v-if="o.status === 'PENDING'" class="row gap">
                  <button class="btn btn-sm" @click="respondOffer(o.id, 'ACCEPT')">Chấp nhận</button>
                  <button class="btn btn-sm btn-outline" @click="respondOffer(o.id, 'DECLINE')">Từ chối</button>
                </div>
                <span v-else class="badge">{{ o.status }}</span>
              </div>
            </div>
            <button class="btn btn-sm btn-outline" style="margin-top:8px" @click="deleteListing(l.id)">Xoá tin</button>
          </div>
        </div>
        <div class="card">
          <h3>Đề nghị bạn đã gửi ({{ mine.sentOffers.length }})</h3>
          <div v-if="!mine.sentOffers.length" class="muted small">Bạn chưa gửi đề nghị nào.</div>
          <div v-for="o in mine.sentOffers" :key="o.id" class="tm-mine-item">
            <div class="row between">
              <b>{{ o.listingTitle || 'Tin #' + o.listingId }}</b>
              <span class="badge">{{ o.status }}</span>
            </div>
            <small class="muted">Đề nghị: {{ o.offeredItemTitle || '-' }} · Tiền: {{ vnd(o.cashTopUp) }}</small>
            <p class="small" style="margin:4px 0 0">{{ o.message }}</p>
          </div>
        </div>
      </div>
    </template>

    <!-- Modal gửi đề nghị -->
    <div v-if="offerTarget" class="modal-bg" @click.self="offerTarget = null">
      <div class="card modal-box">
        <div class="row between"><h3>Gửi đề nghị: {{ offerTarget.title }}</h3><button class="btn btn-sm btn-outline" @click="offerTarget = null">✕</button></div>
        <form class="tm-form" @submit.prevent="submitOffer">
          <label>Loại đề nghị
            <select v-model="offerForm.offerType" class="input">
              <option value="SWAP">Đề nghị trao đổi xe (Swap)</option>
              <option value="BUY">Đề nghị mua lại (Buy)</option>
            </select>
          </label>
          <label v-if="offerForm.offerType === 'SWAP'">Mẫu xe bạn muốn đem đổi<input v-model="offerForm.offeredItemTitle" class="input" placeholder="VD: Hot Wheels Supra R34 + box" /></label>
          <label>{{ offerForm.offerType === 'BUY' ? 'Mức giá đề xuất (đ)' : 'Tiền bù thêm (nếu có, đ)' }}<input v-model.number="offerForm.cashTopUp" type="number" min="0" class="input" /></label>
          <label>Lời nhắn cho chủ xe<textarea v-model="offerForm.message" rows="3" class="input" placeholder="SĐT/Zalo hoặc thời gian giao lưu tại Showroom ARES..." /></label>
          <button class="btn" :disabled="busy">{{ busy ? 'Đang gửi...' : 'Gửi đề nghị ngay' }}</button>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import api, { errMsg } from '../api'
import { useAuth } from '../stores/auth'
import { toast } from '../stores/prefs'
import { vnd } from '../format'

const auth = useAuth(), router = useRouter()
const TYPES = [['ALL', 'Tất cả'], ['TRADE', 'Trao đổi'], ['SELL', 'Bán lại'], ['CONSIGN', 'Ký gửi']]
const tab = ref('market'), filterType = ref('ALL'), q = ref(''), busy = ref(false)
const listings = ref([]), myGarage = ref([]), mine = ref({ listings: [], sentOffers: [] })
const offerTarget = ref(null)
const form = ref({ garageItemId: null, title: '', brandName: '', scale: '1:64', listingType: 'TRADE', conditionGrade: 'MINT_SEALED', askingPrice: 0, desiredTrade: '', imageUrl: '/images/toys/hw-r34-0.jpg', description: '' })
const offerForm = ref({ offerType: 'SWAP', offeredItemTitle: '', cashTopUp: 0, message: '' })

const typeLabel = t => ({ TRADE: 'Trao đổi', SELL: 'Bán lại', CONSIGN: 'Ký gửi ARES' }[t] || t)
const gradeLabel = g => ({ MINT_SEALED: 'Mint Sealed', BOXED: 'Full Box', LOOSE: 'Trưng bày', CUSTOM: 'Custom' }[g] || g)

async function loadMarket() {
  const { data } = await api.get('/public/trade', { params: { type: filterType.value, q: q.value || undefined } })
  listings.value = data
}
async function loadMine() {
  if (!auth.loggedIn) return
  const { data } = await api.get('/trade/mine')
  mine.value = data
}
async function openPostTab() {
  if (!auth.loggedIn) return router.push({ path: '/login', query: { redirect: '/trade' } })
  tab.value = 'post'
  try { myGarage.value = (await api.get('/account/garage')).data.items || [] } catch {}
}
function pickFromGarage(id) {
  const g = myGarage.value.find(x => String(x.id) === String(id))
  if (!g) return
  form.value.garageItemId = g.id
  form.value.title = g.title
  form.value.brandName = g.brandName || ''
  form.value.scale = g.scale || '1:64'
  form.value.conditionGrade = g.conditionGrade || 'MINT_SEALED'
  form.value.askingPrice = g.estimatedValue || g.purchasePrice || 0
  form.value.imageUrl = g.imageUrl || '/images/toys/hw-r34-0.jpg'
  form.value.description = g.notes || ''
}
async function submitListing() {
  busy.value = true
  try {
    await api.post('/trade', form.value)
    toast('Đã gửi tin! Tin sẽ hiển thị sau khi Admin kiểm định.')
    tab.value = 'mine'
    await loadMine()
    await loadMarket()
  } catch (e) { toast(errMsg(e), 'error') } finally { busy.value = false }
}
function openOfferModal(l) {
  if (!auth.loggedIn) return router.push({ path: '/login', query: { redirect: '/trade' } })
  offerTarget.value = l
  offerForm.value = { offerType: l.listingType === 'SELL' ? 'BUY' : 'SWAP', offeredItemTitle: '', cashTopUp: l.askingPrice || 0, message: '' }
}
async function submitOffer() {
  busy.value = true
  try {
    await api.post(`/trade/${offerTarget.value.id}/offers`, offerForm.value)
    toast('Đã gửi đề nghị giao lưu tới chủ xe!')
    offerTarget.value = null
  } catch (e) { toast(errMsg(e), 'error') } finally { busy.value = false }
}
async function respondOffer(id, action) {
  await api.post(`/trade/offers/${id}/respond`, { action })
  toast(action === 'ACCEPT' ? 'Đã chấp nhận giao lưu!' : 'Đã từ chối đề nghị')
  await loadMine()
  await loadMarket()
}
async function deleteListing(id) {
  await api.delete(`/trade/${id}`)
  toast('Đã xoá tin')
  await loadMine()
  await loadMarket()
}

onMounted(loadMarket)
</script>

<style scoped>
.tm-page { display: flex; flex-direction: column; gap: 18px; }
.tm-hero { display: flex; flex-wrap: wrap; justify-content: space-between; align-items: flex-end; gap: 16px; }
.tm-kick { font-size: .72rem; font-weight: 800; letter-spacing: .16em; color: var(--primary); }
.tm-tabs { display: flex; flex-wrap: wrap; gap: 8px; }
.tab-btn { padding: 8px 14px; border: 1px solid var(--border); background: var(--bg); color: var(--text); border-radius: 8px; font-weight: 600; cursor: pointer; }
.tab-btn.on { background: var(--primary); border-color: var(--primary); color: #fff; }
.tm-filters { display: flex; flex-wrap: wrap; gap: 12px; justify-content: space-between; align-items: center; }
.tm-chips { display: flex; flex-wrap: wrap; gap: 8px; }
.tm-search { max-width: 320px; }
.tm-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(290px, 1fr)); gap: 16px; }
.tm-card { display: flex; flex-direction: column; overflow: hidden; padding: 0; }
.tm-thumb { position: relative; aspect-ratio: 16/10; background: var(--bg-2); overflow: hidden; }
.tm-thumb img { width: 100%; height: 100%; object-fit: cover; }
.tm-type { position: absolute; top: 10px; left: 10px; padding: 3px 9px; border-radius: 6px; background: #111; color: #fff; font-size: .72rem; font-weight: 700; }
.tm-type.TRADE { background: var(--primary); }
.tm-type.CONSIGN { background: #0f766e; }
.tm-cert { position: absolute; bottom: 8px; left: 10px; padding: 3px 9px; border-radius: 99px; background: rgba(16,185,129,.92); color: #fff; font-size: .7rem; font-weight: 700; }
.tm-body { padding: 14px 16px; display: flex; flex-direction: column; gap: 8px; flex: 1; }
.tm-meta { display: flex; flex-wrap: wrap; gap: 6px; }
.tm-want { background: var(--bg-2); border-left: 3px solid var(--primary); padding: 6px 10px; font-size: .8rem; border-radius: 4px; }
.tm-foot { margin-top: auto; display: flex; justify-content: space-between; align-items: center; padding-top: 8px; border-top: 1px solid var(--border); }
.tm-foot .price { display: block; font-size: 1.08rem; }
.tm-seller { display: flex; justify-content: space-between; font-size: .76rem; color: var(--muted); }
.tm-form-card { max-width: 780px; }
.tm-form { display: flex; flex-direction: column; gap: 12px; margin-top: 12px; }
.tm-form label { display: flex; flex-direction: column; gap: 5px; font-weight: 600; font-size: .86rem; }
.tm-import { display: flex; flex-direction: column; gap: 6px; padding: 12px; background: var(--bg-2); border-radius: 8px; }
.g2 { display: grid; grid-template-columns: repeat(auto-fit, minmax(260px, 1fr)); gap: 14px; }
.tm-mine-item { padding: 12px 0; border-bottom: 1px solid var(--border); }
.tm-offers-box { margin-top: 8px; padding: 8px; background: var(--bg-2); border-radius: 8px; display: flex; flex-direction: column; gap: 8px; }
.tm-offer-row { display: flex; justify-content: space-between; align-items: center; gap: 10px; flex-wrap: wrap; }
.modal-bg { position: fixed; inset: 0; background: rgba(0,0,0,.6); z-index: 200; display: grid; place-items: center; padding: 16px; }
.modal-box { width: min(480px, 100%); }
</style>
