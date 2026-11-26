<template>
  <div class="container page garage-page">
    <Breadcrumb :items="[{ label: 'Tài khoản', to: '/account' }, { label: 'Garage Sưu Tầm' }]" />

    <div class="ghead card">
      <div>
        <small class="eyebrow">MY COLLECTOR GARAGE</small>
        <h1>{{ profile.title || 'Garage Sưu Tầm Cá Nhân' }}</h1>
        <p class="muted">{{ profile.bio || 'Quản lý bộ sưu tập xe mô hình & RC, theo dõi giá trị và chia sẻ Showroom công khai với cộng đồng.' }}</p>
      </div>
      <div class="ghead-acts">
        <button type="button" class="btn btn-outline" :disabled="importing" @click="importOrders">
          {{ importing ? 'Đang nhập...' : '⬇ Nhập từ đơn hàng ARES' }}
        </button>
        <button type="button" class="btn" @click="openAdd()">+ Thêm mẫu xe</button>
        <router-link to="/shelf-studio" class="btn btn-outline">Thiết kế Kệ Ảo ↗</router-link>
      </div>
    </div>

    <div class="grid grid-4 gstats">
      <div class="card stat"><span>Tổng số xe</span><b>{{ stats.totalCount || 0 }}</b></div>
      <div class="card stat"><span>Tổng chi phí mua</span><b>{{ vnd(stats.totalCost || 0) }}</b></div>
      <div class="card stat"><span>Ước tính thị trường</span><b class="hi">{{ vnd(stats.totalEstimatedValue || 0) }}</b></div>
      <div class="card stat"><span>Sẵn sàng giao lưu</span><b>{{ stats.forTradeCount || 0 }}</b></div>
    </div>

    <div class="grid grid-2 gpanels">
      <div class="card">
        <h3>Chia sẻ Showroom công khai</h3>
        <div class="shareform">
          <label class="swrow">
            <input v-model="profileForm.isPublic" type="checkbox" />
            <span>Mở Showroom công khai cho mọi người xem (không lộ giá mua cá nhân)</span>
          </label>
          <div class="form-grid" style="margin-top:10px">
            <div class="field"><label>Đường dẫn (/garage/...)</label><input v-model.trim="profileForm.slug" class="input" placeholder="vd: minh-jdm-vault" /></div>
            <div class="field"><label>Tên Showroom</label><input v-model="profileForm.title" class="input" placeholder="JDM & Porsche Vault" /></div>
          </div>
          <div class="field" style="margin-top:8px"><label>Giới thiệu ngắn</label><input v-model="profileForm.bio" class="input" placeholder="Chuyên tỷ lệ 1:18 và 1:64..." /></div>
          <div class="row between" style="margin-top:10px;gap:8px;flex-wrap:wrap">
            <button type="button" class="btn btn-sm" :disabled="savingProf" @click="saveProfile">Lưu thiết lập Showroom</button>
            <div v-if="profileForm.isPublic && profileForm.slug" class="row" style="gap:8px">
              <router-link :to="`/garage/${profileForm.slug}`" class="btn btn-sm btn-outline">Mở trang công khai ↗</router-link>
              <button type="button" class="btn btn-sm btn-outline" @click="copyShare">Sao chép link</button>
            </div>
          </div>
        </div>
      </div>

      <div class="card">
        <h3>Tiến độ hoàn thiện Bộ sưu tập ARES</h3>
        <p v-if="!setProgress.length" class="muted small">Chưa có bộ sưu tập Lookbook nào.</p>
        <div v-for="s in setProgress" :key="s.slug" class="setrow">
          <div class="row between small">
            <router-link :to="`/collections/${s.slug}`"><b>{{ s.title }}</b></router-link>
            <span>{{ s.ownedCount }} / {{ s.totalCount }} mẫu</span>
          </div>
          <div class="sbar"><i :style="{ width: (s.totalCount ? Math.round(s.ownedCount * 100 / s.totalCount) : 0) + '%' }" /></div>
        </div>
      </div>
    </div>

    <div class="gshelves">
      <button v-for="sh in shelfTabs" :key="sh" type="button" :class="['chip', { on: activeShelf === sh }]" @click="activeShelf = sh">
        {{ sh }}
      </button>
    </div>

    <div v-if="loading" class="spinner" />
    <div v-else-if="!filteredItems.length" class="empty card">
      Garage chưa có mẫu xe nào trong mục này. Bấm <b>+ Thêm mẫu xe</b> hoặc <b>Nhập từ đơn hàng ARES</b> để bắt đầu!
    </div>
    <div v-else class="grid grid-4 ggrid">
      <article v-for="it in filteredItems" :key="it.id" class="card gcard">
        <div class="gthumb">
          <img :src="it.imageUrl || '/images/logo-mark.png'" :alt="it.title" loading="lazy" />
          <span v-if="it.scale" class="gscale">{{ it.scale }}</span>
          <span v-if="it.forTrade" class="gtrade">Giao lưu</span>
        </div>
        <div class="gbody">
          <small class="muted">{{ it.brandName || 'Sưu tầm' }} · {{ it.shelfName || 'Kệ chính' }}</small>
          <h3>{{ it.title }}</h3>
          <div class="gmeta">
            <span class="badge">{{ GRADES[it.conditionGrade] || it.conditionGrade }}</span>
            <span v-if="it.editionNumber" class="small muted">{{ it.editionNumber }}</span>
          </div>
          <div class="gvals">
            <span class="small muted">Mua: {{ vnd(it.purchasePrice) }}</span>
            <b>{{ vnd(it.estimatedValue) }}</b>
          </div>
          <div class="gacts">
            <button type="button" class="btn btn-sm btn-outline" @click="openEdit(it)">Sửa</button>
            <button type="button" class="btn btn-sm btn-outline" @click="removeItem(it)">Xoá</button>
          </div>
        </div>
      </article>
    </div>

    <div v-if="modal" class="modal-bg" @click.self="modal = false">
      <div class="modal card">
        <h3>{{ form.id ? 'Cập nhật mẫu xe' : 'Thêm mẫu xe vào Garage' }}</h3>
        <div v-if="!form.id" class="field" style="margin-top:10px">
          <label>Chọn nhanh từ danh mục ARES (tuỳ chọn)</label>
          <select v-model="pickId" class="input" @change="prefillCatalog">
            <option value="">-- Nhập thủ công mẫu bất kỳ --</option>
            <option v-for="p in catalogList" :key="p.id" :value="p.id">{{ p.name }} ({{ p.scale || p.type }})</option>
          </select>
        </div>
        <div class="form-grid" style="margin-top:10px">
          <div class="field"><label>Tên mẫu xe *</label><input v-model="form.title" class="input" required /></div>
          <div class="field"><label>Thương hiệu</label><input v-model="form.brandName" class="input" placeholder="Mini GT, Kyosho..." /></div>
          <div class="field"><label>Tỷ lệ</label><input v-model="form.scale" class="input" placeholder="1:64, 1:18..." /></div>
          <div class="field"><label>Tình trạng</label>
            <select v-model="form.conditionGrade" class="input">
              <option v-for="(lbl, k) in GRADES" :key="k" :value="k">{{ lbl }}</option>
            </select>
          </div>
          <div class="field"><label>Kệ trưng bày</label><input v-model="form.shelfName" class="input" placeholder="Kệ JDM, Tủ kính..." /></div>
          <div class="field"><label>Số giới hạn / Serial</label><input v-model="form.editionNumber" class="input" placeholder="#042/500" /></div>
          <div class="field"><label>Giá mua (VNĐ)</label><input v-model.number="form.purchasePrice" type="number" min="0" class="input" /></div>
          <div class="field"><label>Giá thị trường ước tính</label><input v-model.number="form.estimatedValue" type="number" min="0" class="input" /></div>
        </div>
        <div class="field" style="margin-top:10px">
          <label>Ảnh trưng bày (URL hoặc tải ảnh lên)</label>
          <div class="row" style="gap:8px">
            <input v-model="form.imageUrl" class="input grow" placeholder="/images/... hoặc https://..." />
            <label class="btn btn-sm btn-outline" style="cursor:pointer">Tải ảnh<input type="file" accept="image/*" style="display:none" @change="uploadPhoto" /></label>
          </div>
        </div>
        <label class="swrow" style="margin-top:10px"><input v-model="form.forTrade" type="checkbox" /><span>Đánh dấu sẵn sàng giao lưu / trao đổi</span></label>
        <div class="row" style="margin-top:16px;gap:8px">
          <button type="button" class="btn" :disabled="saving" @click="saveItem">{{ saving ? 'Đang lưu...' : 'Lưu mẫu xe' }}</button>
          <button type="button" class="btn btn-outline" @click="modal = false">Huỷ</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import api, { errMsg, uploadImage } from '../api'
import { vnd } from '../format'
import { toast } from '../stores/prefs'
import Breadcrumb from '../components/Breadcrumb.vue'

const GRADES = { MINT_SEALED: 'Nguyên seal (Mint)', BOXED: 'Full box', LOOSE: 'Trần / Đã mở hộp', CUSTOM: 'Độ / Custom' }
const loading = ref(true), importing = ref(false), savingProf = ref(false), saving = ref(false), modal = ref(false)
const profile = ref({}), items = ref([]), stats = ref({}), setProgress = ref([]), catalogList = ref([])
const activeShelf = ref('Tất cả'), pickId = ref('')
const profileForm = reactive({ slug: '', title: '', bio: '', isPublic: false })
const form = reactive({ id: null, productId: null, title: '', brandName: '', scale: '', conditionGrade: 'MINT_SEALED', shelfName: 'Kệ chính', editionNumber: '', purchasePrice: 0, estimatedValue: 0, imageUrl: '', forTrade: false })

const shelfTabs = computed(() => ['Tất cả', ...new Set(items.value.map(i => i.shelfName || 'Kệ chính'))])
const filteredItems = computed(() => activeShelf.value === 'Tất cả' ? items.value : items.value.filter(i => (i.shelfName || 'Kệ chính') === activeShelf.value))

async function load() {
  loading.value = true
  try {
    const { data } = await api.get('/account/garage')
    applyData(data)
  } catch (e) {
    toast(errMsg(e), 'error')
  } finally {
    loading.value = false
  }
}

function applyData(data) {
  profile.value = data.profile || {}
  items.value = data.items || []
  stats.value = data.stats || {}
  setProgress.value = data.setProgress || []
  Object.assign(profileForm, {
    slug: profile.value.slug || '',
    title: profile.value.title || '',
    bio: profile.value.bio || '',
    isPublic: !!profile.value.isPublic
  })
}

async function ensureCatalog() {
  if (catalogList.value.length) return
  try { catalogList.value = (await api.get('/products', { params: { size: 50 } })).data?.content || [] } catch {}
}

function openAdd() {
  ensureCatalog()
  pickId.value = ''
  Object.assign(form, { id: null, productId: null, title: '', brandName: '', scale: '', conditionGrade: 'MINT_SEALED', shelfName: 'Kệ chính', editionNumber: '', purchasePrice: 0, estimatedValue: 0, imageUrl: '', forTrade: false })
  modal.value = true
}
function openEdit(it) {
  Object.assign(form, { ...it })
  modal.value = true
}
function prefillCatalog() {
  const p = catalogList.value.find(x => String(x.id) === String(pickId.value))
  if (!p) return
  form.productId = p.id; form.title = p.name; form.brandName = p.brand?.name || ''; form.scale = p.scale || ''
  form.purchasePrice = p.price; form.estimatedValue = p.price; form.imageUrl = p.images?.[0] || ''
}
async function uploadPhoto(e) {
  const f = e.target.files?.[0]
  if (!f) return
  try { form.imageUrl = await uploadImage(f) } catch (er) { toast(errMsg(er), 'error') }
}
async function saveItem() {
  if (!form.title?.trim()) return toast('Vui lòng nhập tên mẫu xe', 'error')
  saving.value = true
  try {
    if (form.id) await api.put(`/account/garage/${form.id}`, form)
    else await api.post('/account/garage', form)
    modal.value = false
    toast('Đã lưu mẫu xe vào Garage!')
    await load()
  } catch (e) { toast(errMsg(e), 'error') } finally { saving.value = false }
}
async function removeItem(it) {
  if (!confirm(`Xoá “${it.title}” khỏi Garage?`)) return
  await api.delete(`/account/garage/${it.id}`)
  toast('Đã xoá khỏi Garage')
  await load()
}
async function importOrders() {
  importing.value = true
  try {
    const { data } = await api.post('/account/garage/import-orders')
    applyData(data)
    toast(data.importedCount ? `Đã nhập thêm ${data.importedCount} mẫu xe từ đơn hàng ARES!` : 'Không có mẫu mới cần nhập từ đơn hàng.')
  } catch (e) { toast(errMsg(e), 'error') } finally { importing.value = false }
}
async function saveProfile() {
  savingProf.value = true
  try {
    const { data } = await api.put('/account/garage/profile', profileForm)
    profile.value = data
    toast('Đã lưu thiết lập Showroom công khai!')
  } catch (e) { toast(errMsg(e), 'error') } finally { savingProf.value = false }
}
async function copyShare() {
  const url = `${window.location.origin}/garage/${profileForm.slug}`
  await navigator.clipboard?.writeText(url)
  toast('Đã sao chép liên kết Showroom!')
}
onMounted(load)
</script>

<style scoped>
.ghead { display: flex; justify-content: space-between; align-items: center; gap: 16px; flex-wrap: wrap; padding: 20px; margin-bottom: 16px; }
.eyebrow { letter-spacing: .12em; color: var(--primary); font-weight: 700; display: block; margin-bottom: 4px; }
.ghead-acts { display: flex; gap: 8px; flex-wrap: wrap; }
.gstats { margin-bottom: 16px; }
.stat { padding: 14px 16px; } .stat span { display: block; font-size: .8rem; color: var(--muted); } .stat b { font-size: 1.35rem; } .stat b.hi { color: var(--primary); }
.gpanels { margin-bottom: 18px; }
.swrow { display: flex; align-items: center; gap: 8px; cursor: pointer; font-size: .9rem; }
.setrow { margin-top: 10px; }
.sbar { height: 7px; border-radius: 99px; background: var(--bg-2); overflow: hidden; margin-top: 4px; }
.sbar i { display: block; height: 100%; background: var(--primary); transition: width .35s ease; }
.gshelves { display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 14px; }
.gcard { padding: 0; overflow: hidden; display: flex; flex-direction: column; }
.gthumb { position: relative; aspect-ratio: 4/3; background: var(--tile); }
.gthumb img { width: 100%; height: 100%; object-fit: cover; display: block; }
.gscale { position: absolute; left: 8px; top: 8px; background: rgba(15,15,20,.78); color: #fff; padding: 2px 8px; border-radius: 99px; font-size: .74rem; font-weight: 700; }
.gtrade { position: absolute; right: 8px; top: 8px; background: #16a34a; color: #fff; padding: 2px 8px; border-radius: 99px; font-size: .72rem; font-weight: 700; }
.gbody { padding: 12px; display: flex; flex-direction: column; gap: 6px; flex: 1; }
.gbody h3 { margin: 0; font-size: .98rem; line-height: 1.3; }
.gmeta { display: flex; gap: 8px; align-items: center; flex-wrap: wrap; }
.gvals { display: flex; justify-content: space-between; align-items: baseline; margin-top: auto; padding-top: 8px; border-top: 1px solid var(--border); }
.gacts { display: flex; gap: 6px; margin-top: 6px; }
.modal-bg { position: fixed; inset: 0; z-index: 320; background: rgba(0,0,0,.55); display: grid; place-items: center; padding: 16px; }
.modal { width: min(640px, 100%); max-height: 90vh; overflow-y: auto; padding: 20px; }
</style>
