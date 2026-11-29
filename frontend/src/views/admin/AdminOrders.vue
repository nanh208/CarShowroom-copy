<template>
  <div>
    <div class="row between"><h1>Quản lý đơn hàng</h1><input v-model="q" class="input" style="max-width:280px" placeholder="Tìm mã đơn, tên, SĐT…" @keyup.enter="load" /></div>
    <div class="row between channel-strip" style="margin-bottom:10px;gap:8px;flex-wrap:wrap">
      <div class="seg" role="tablist">
        <button :class="{ on: channel === 'ALL' }" @click="channel = 'ALL'; load()">Tất cả kênh</button>
        <button :class="{ on: channel === 'ONLINE' }" @click="channel = 'ONLINE'; load()">Online Web/App</button>
        <button :class="{ on: channel === 'POS' }" @click="channel = 'POS'; load()">Tại quầy (POS)</button>
      </div>
      <div class="row" style="gap:8px">
        <button class="btn btn-sm btn-outline" :disabled="dispatching" title="Tự động chia đơn cho nhân viên" @click="autoDispatchAll">
          {{ dispatching ? 'Đang chia đơn...' : 'Tự động chia đơn' }}
        </button>
        <router-link to="/admin/sales-channels" class="btn btn-sm btn-outline">Thống kê On/Off</router-link>
        <router-link to="/admin/pos" class="btn btn-sm btn-primary">+ Bán hàng tại quầy (POS)</router-link>
      </div>
    </div>
    <div class="tabs">
      <button :class="{ active: !status }" @click="status = ''; load()">Tất cả</button>
      <button v-for="(v, k) in ORDER_STATUS" :key="k" :class="{ active: status === k }" @click="status = k; load()">{{ v }}</button>
    </div>
    <div v-if="sel.length" class="bulk" role="region" aria-label="Thao tác hàng loạt">
      <b>Đã chọn {{ sel.length }} đơn</b>
      <select v-model="bulkTo" class="input" aria-label="Chuyển trạng thái"><option value="">Chuyển trạng thái…</option><option v-for="(v, k) in LABEL" :key="k" :value="k">{{ v }}</option></select>
      <button class="btn btn-sm" :disabled="!bulkTo || busy" @click="bulk">Áp dụng</button>
      <button class="btn btn-sm btn-outline" @click="labels(sel)">In nhãn vận chuyển</button>
      <button class="btn btn-sm btn-outline" @click="labels(sel, 'packing')">In phiếu đóng gói</button>
      <button class="btn btn-sm btn-outline" @click="sel = []">Bỏ chọn</button>
    </div>
    <AdminLoader v-if="loading && !list.length" label="Đang tải danh sách đơn hàng…" />
    <div v-else-if="loadErr && !list.length" class="card row between" style="border-left:4px solid var(--danger);gap:12px" role="alert">
      <div><b>Không tải được bảng đơn hàng</b><div class="small muted">{{ loadErr }}</div></div>
      <button class="btn btn-sm btn-primary" @click="load">Thử lại</button>
    </div>
    <div v-else class="card table-wrap">
      <div v-if="!list.length" class="empty">Không có đơn hàng.</div>
      <table v-else class="table">
        <thead><tr><th class="ck"><input type="checkbox" :checked="sel.length && sel.length === list.length" :indeterminate.prop="sel.length > 0 && sel.length < list.length" aria-label="Chọn tất cả" @change="sel = $event.target.checked ? list.map(o => o.id) : []" /></th><th>Mã đơn</th><th>Khách hàng</th><th>Ngày</th><th>Tổng</th><th>Thanh toán</th><th>Trạng thái</th><th /></tr></thead>
        <tbody><tr v-for="o in pg.items.value" :key="o.id" :class="{ picked: sel.includes(o.id) }">
          <td class="ck"><input v-model="sel" type="checkbox" :value="o.id" :aria-label="`Chọn đơn ${o.code}`" /></td>
          <td>
            <div class="row" style="gap:4px;align-items:center;margin-bottom:2px">
              <b>{{ o.code }}</b>
              <span v-if="o.channel === 'POS'" class="badge badge-accent">POS Quầy</span>
              <span v-else class="badge">Online</span>
            </div>
            <div v-if="o.staffName" class="small muted">NV: <b>{{ o.staffName }}</b></div>
            <div v-else-if="o.status !== 'CANCELLED'" class="small" style="margin-top:2px">
              <span class="badge" style="background:rgba(239,68,68,0.1);color:#ef4444;border:1px solid rgba(239,68,68,0.25);font-size:0.72rem;padding:0 5px">
                Chưa gán NV
              </span>
              <button class="btn-link-action small" style="margin-left:4px;color:var(--accent);text-decoration:underline;cursor:pointer;background:none;border:none;padding:0;font-weight:600" @click.stop="openAssignModal(o)">
                Gán NV
              </button>
            </div>
            <div v-if="o.giftWrap" class="small gift">Gói quà</div>
            <div class="small"><span v-if="o.guest" class="badge badge-PENDING">Khách lẻ</span> <span v-if="o.shippingMethod === 'EXPRESS'" class="badge badge-CONFIRMED">Giao nhanh</span></div>
          </td><td>{{ o.buyerName }}<div class="small muted">{{ o.phone }}</div></td><td class="small">{{ dt(o.createdAt) }}</td>
          <td class="price">{{ vnd(o.total) }}</td>
          <td class="small">{{ PAY_METHOD[o.paymentMethod] }}<br /><span :class="['badge', 'badge-' + o.paymentStatus]">{{ PAY_STATUS[o.paymentStatus] }}</span> {{ vnd(o.paidAmount) }}<div v-if="o.refundedAmount" class="small" style="color:var(--danger)">Đã hoàn {{ vnd(o.refundedAmount) }}</div></td>
          <td><span :class="['badge', 'badge-' + o.status]">{{ ORDER_STATUS[o.status] }}</span>
            <div class="row flow"><button v-for="n in NEXT[o.status]" :key="n" :class="['btn btn-sm', n === 'CANCELLED' ? 'btn-danger' : '']" @click="setStatus(o, n)">{{ LABEL[n] }}</button></div></td>
          <td><div class="row flow"><router-link :to="`/admin/orders/${o.id}`" class="btn btn-sm btn-outline" style="font-weight:700">Xem</router-link>
            <router-link v-if="o.status !== 'CANCELLED'" :to="`/orders/${o.code}/invoice`" target="_blank" rel="noopener noreferrer" class="btn btn-sm btn-outline">In HĐ</router-link>
            <button v-else class="btn btn-sm btn-outline" style="opacity:.45;cursor:not-allowed" disabled title="Đơn đã huỷ — Hóa đơn đã vô hiệu hóa">HĐ huỷ</button>
            <button class="btn btn-sm btn-outline" @click="labels([o.id])">Nhãn</button>
            <button class="btn btn-sm btn-outline" @click="labels([o.id], 'packing')">Phiếu ĐG</button>
            <button v-if="o.paymentStatus !== 'PAID' && o.paymentStatus !== 'REFUNDED' && !['CANCELLED','RETURNED'].includes(o.status)" class="btn btn-sm btn-outline" @click="markPaid(o)">Đã thu tiền</button></div></td>
        </tr></tbody>
      </table>
      <p v-if="!list.length" class="muted" style="padding:16px">Không có đơn hàng phù hợp.</p>
    </div>
    <div class="row between" style="margin-top:8px;gap:8px;flex-wrap:wrap"><select v-model="pg.sort.value" class="input" style="width:auto" aria-label="Sắp xếp"><option v-for="(v, k) in pg.sorts" :key="k" :value="k">{{ v.label }}</option></select><span class="small muted">{{ list.length }} đơn</span></div>
    <Pager :p="pg" />
    <div v-if="err" class="alert alert-error" style="margin-top:12px">{{ err }}</div>

    <div v-if="view" class="modal-bg" @click.self="view = null">
      <div class="modal">
        <div class="row between"><h3>Đơn {{ view.code }}</h3><span :class="['badge', 'badge-' + view.status]">{{ ORDER_STATUS[view.status] }}</span></div>
        <p><b>{{ view.buyerName }}</b> · {{ view.phone }} · {{ view.email }}</p>
        <p class="muted">{{ view.shippingAddress }}</p><p v-if="view.note" class="small">Ghi chú: {{ view.note }}</p><p v-if="view.giftWrap" class="small"><b>Gói quà</b> (+{{ vnd(view.giftFee) }}){{ view.giftMessage ? ' · Thiệp: “' + view.giftMessage + '”' : '' }}</p>
        <table class="table" style="margin:12px 0"><tbody><tr v-for="i in view.items" :key="i.id">
          <td>{{ i.productName }}<div class="small muted">{{ i.variantName }} {{ i.sku ? '· ' + i.sku : '' }}{{ i.flashSale ? ' · ⚡ flash' : '' }}</div></td><td>× {{ i.quantity }}</td><td>{{ vnd(i.unitPrice * i.quantity) }}</td></tr></tbody></table>
        <p>Tạm tính {{ vnd(view.subtotal) }} · Giảm {{ vnd(view.discount) }} {{ view.promoCode ? '(' + view.promoCode + ')' : '' }} · Ship {{ vnd(view.shippingFee) }}<span v-if="view.pointsUsed"> · Dùng {{ view.pointsUsed }} điểm (−{{ vnd(view.pointsDiscount) }})</span></p>
        <p v-if="view.cancelReason" class="small" style="color:var(--danger)">Lý do huỷ: {{ view.cancelReason }}</p>
        <p><b>Tổng: {{ vnd(view.total) }}</b> — Đã thu {{ vnd(view.paidAmount) }} ({{ PAY_METHOD[view.paymentMethod] }}<span v-if="view.installmentMonths">, {{ view.installmentMonths }} tháng</span>)</p>
        <p class="small">Vận chuyển: <b>{{ view.carrierName || (view.shippingMethod === 'EXPRESS' ? 'Giao nhanh' : 'Tiêu chuẩn') }}</b><span v-if="view.shippingDistanceKm"> · {{ view.shippingDistanceKm }} km</span><span v-if="view.etaFrom"> · Dự kiến {{ d(view.etaFrom) }} – {{ d(view.etaTo) }}</span><span v-if="view.guest"> · Khách vãng lai</span></p>
        <p v-if="view.bundleDiscount || view.creditUsed" class="small">Combo −{{ vnd(view.bundleDiscount || 0) }} · Ví/thẻ quà −{{ vnd(view.creditUsed || 0) }}</p>
        <div class="rf">
          <div class="row between"><b>Hoàn tiền</b><small class="muted">Đã hoàn {{ vnd(view.refundedAmount || 0) }} / {{ vnd(view.paidAmount) }}</small></div>
          <div v-if="view.paidAmount > (view.refundedAmount || 0)" class="row" style="gap:6px;flex-wrap:wrap;margin-top:6px">
            <input v-model.number="rf.amount" type="number" min="1" :max="view.paidAmount - (view.refundedAmount || 0)" class="input" style="width:130px" aria-label="Số tiền hoàn" />
            <input v-model.trim="rf.reason" class="input" style="flex:1;min-width:140px" placeholder="Lý do (bắt buộc)" aria-label="Lý do hoàn" />
            <label v-if="!view.guest" class="small row" style="gap:4px"><input v-model="rf.toCredit" type="checkbox" /> Vào ví tín dụng</label>
            <button class="btn btn-sm btn-danger" :disabled="!rf.amount || !rf.reason" @click="refund">Hoàn tiền</button></div>
          <p v-else class="small muted">Chưa có khoản thu để hoàn.</p>
        </div>
        <div class="nt"><b>Ghi chú nội bộ</b> <small class="muted">(khách không thấy)</small>
          <ul><li v-for="n in notes" :key="n.id"><small class="muted">{{ n.author }} · {{ dt(n.createdAt) }}</small><div>{{ n.text }}</div></li><li v-if="!notes.length" class="muted small">Chưa có ghi chú.</li></ul>
          <div class="row" style="gap:6px"><input v-model.trim="noteText" class="input" style="flex:1" placeholder="Thêm ghi chú…" aria-label="Ghi chú nội bộ" @keyup.enter="addNote" /><button class="btn btn-sm" :disabled="!noteText" @click="addNote">Thêm</button></div>
        </div>
        <div class="row" style="gap:8px;margin-top:12px"><button class="btn btn-outline" @click="view = null">Đóng</button><button class="btn btn-outline" @click="labels([view.id], 'packing')">In phiếu đóng gói</button></div>
      </div>
    </div>
    <!-- Modal Gan nhan vien cho don hang -->
    <div v-if="assignTarget" class="modal-bg" @click.self="assignTarget = null">
      <div class="modal card" style="max-width:440px">
        <div class="row between" style="margin-bottom:12px;border-bottom:1px solid var(--border);padding-bottom:8px">
          <h3 style="margin:0">Phân công đơn {{ assignTarget.code }}</h3>
          <button class="btn-close" style="background:none;border:none;font-size:1.4rem;cursor:pointer" @click="assignTarget = null">&times;</button>
        </div>
        <p class="small muted" style="margin-bottom:12px">
          Khách: <b>{{ assignTarget.buyerName }}</b> &middot; Tổng: <b>{{ vnd(assignTarget.total) }}</b>
        </p>
        <div class="form-group" style="margin-bottom:14px">
          <label style="display:block;margin-bottom:6px;font-weight:600">Chọn nhân viên phụ trách:</label>
          <select v-model="selectedStaffId" class="input" style="width:100%">
            <option value="" disabled>-- Chọn nhân viên --</option>
            <option v-for="s in staffOptions" :key="s.id" :value="s.id">
              {{ s.fullName }} ({{ s.staffCode || ('#' + s.id) }} - {{ s.department || 'Tư vấn' }})
            </option>
          </select>
        </div>
        <div class="row" style="justify-content:flex-end;gap:8px">
          <button class="btn btn-outline" @click="assignTarget = null">Huỷ</button>
          <button class="btn btn-primary" :disabled="!selectedStaffId || assigning" @click="submitManualAssign">
            {{ assigning ? 'Đang gán...' : 'Xác nhận phân công' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>
<script setup>
import { ref, onMounted } from 'vue'
import Pager from '../../components/Pager.vue'
import AdminLoader from '../../components/admin/AdminLoader.vue'
import { usePaged } from '../../composables/usePaged'
import { useRoute, useRouter } from 'vue-router'
import { toast } from '../../stores/prefs'
import api, { errMsg } from '../../api'
import { vnd, dt, d, ORDER_STATUS, PAY_METHOD, PAY_STATUS } from '../../format'
const route = useRoute(), router = useRouter()
const list = ref([]), loading = ref(true), loadErr = ref(''), status = ref(route.query.status || ''), channel = ref('ALL'), view = ref(null), err = ref(''), q = ref(route.query.q || ''), sel = ref([]), bulkTo = ref(''), busy = ref(false)
const pg = usePaged(list, {
  size: 25,
  sorts: {
    priority: {
      label: 'Ưu tiên xử lý (Đơn chờ cũ lên đầu, hoàn tất xuống cuối)',
      fn: (a, b) => {
        const getRank = s => s === 'PENDING' ? 1 : s === 'CONFIRMED' ? 2 : s === 'SHIPPING' ? 3 : s === 'COMPLETED' ? 4 : s === 'RETURNED' ? 5 : 6;
        const ra = getRank(a.status), rb = getRank(b.status);
        const aActive = ra <= 3, bActive = rb <= 3;
        if (aActive && !bActive) return -1;
        if (!aActive && bActive) return 1;
        if (aActive && bActive) {
          return (a.createdAt || '').localeCompare(b.createdAt || '');
        }
        return (b.createdAt || '').localeCompare(a.createdAt || '');
      }
    },
    new: { label: 'Mới nhất', fn: (a, b) => (b.createdAt || '').localeCompare(a.createdAt || '') },
    old: { label: 'Cũ nhất', fn: (a, b) => (a.createdAt || '').localeCompare(b.createdAt || '') },
    big: { label: 'Giá trị cao', fn: (a, b) => (b.total || 0) - (a.total || 0) }
  }
})
const labels = (ids, kind = 'labels') => { const u = router.resolve({ path: '/admin/' + kind, query: { ids: ids.join(','), auto: 1 } }).href; window.open(u, '_blank') }
const rf = ref({ amount: 0, reason: '', toCredit: false }), notes = ref([]), noteText = ref('')
async function open(o) { view.value = o; rf.value = { amount: o.paidAmount - (o.refundedAmount || 0), reason: '', toCredit: false }; notes.value = (await api.get(`/admin/orders/${o.id}/notes`)).data }
async function refund() {
  if (!confirm(`Hoàn ${vnd(rf.value.amount)} cho đơn ${view.value.code}?`)) return
  try { const { data } = await api.post(`/admin/orders/${view.value.id}/refund`, rf.value); toast('Đã hoàn tiền'); await load(); open(list.value.find(o => o.id === data.id) || data) } catch (e) { toast(errMsg(e), 'error') }
}
async function addNote() { try { notes.value.push((await api.post(`/admin/orders/${view.value.id}/notes`, { text: noteText.value })).data); noteText.value = '' } catch (e) { toast(errMsg(e), 'error') } }
async function bulk() {
  if (bulkTo.value === 'CANCELLED' && !confirm(`Huỷ ${sel.value.length} đơn? Hàng sẽ được hoàn kho.`)) return
  busy.value = true; err.value = ''
  try { const { data } = await api.post('/admin/orders/bulk-status', { ids: sel.value, status: bulkTo.value, note: bulkTo.value === 'CANCELLED' ? 'Shop huỷ hàng loạt' : null })
    toast(`Đã cập nhật ${data.updated}/${sel.value.length} đơn`); if (data.errors.length) err.value = 'Không cập nhật được: ' + data.errors.join(' · ')
    sel.value = []; bulkTo.value = ''; await load() } catch (e) { err.value = errMsg(e) } finally { busy.value = false }
}
const NEXT = { PENDING: ['CONFIRMED', 'CANCELLED'], CONFIRMED: ['SHIPPING', 'CANCELLED'], SHIPPING: ['COMPLETED', 'CANCELLED'] }
const LABEL = { CONFIRMED: 'Xác nhận', SHIPPING: 'Giao hàng', COMPLETED: 'Hoàn tất', CANCELLED: 'Huỷ' }
async function load() { loading.value = true; loadErr.value = ''; try { list.value = (await api.get('/admin/orders', { params: { status: status.value || undefined, q: q.value || undefined, channel: channel.value === 'ALL' ? undefined : channel.value } })).data; sel.value = sel.value.filter(id => list.value.some(o => o.id === id)) } catch (e) { loadErr.value = errMsg(e, 'Không kết nối được máy chủ đơn hàng') } finally { loading.value = false } }
async function markPaid(o) { try { await api.post(`/admin/orders/${o.id}/mark-paid`) } catch (e) { err.value = errMsg(e) } load() }
async function setStatus(o, s) {
  err.value = ''
  let note
  if (s === 'CANCELLED') {
    const stage = prompt('Khâu thất bại (1: CSKH, 2: Kho vận, 3: Vận chuyển/Shipper, 4: Khách hàng)?', '4')
    if (stage === null) return
    const stageMap = { '1': 'CSKH & Tiếp nhận', '2': 'Kho vận & Đóng gói', '3': 'Vận chuyển & Giao nhận', '4': 'Khách hàng hủy' }
    const partyMap = { '1': 'Bộ phận CSKH', '2': 'Bộ phận Kho vận ARES', '3': 'Đơn vị vận chuyển / Shipper', '4': 'Khách hàng' }
    const st = stageMap[stage] || 'Khâu khác'
    const pt = partyMap[stage] || 'Bên liên quan'
    const reason = prompt(`Lý do huỷ đơn [Khâu: ${st} - ${pt}]?`, 'Khách yêu cầu hủy đơn')
    if (reason === null) return
    note = `[Khâu: ${st}] [Bên: ${pt}] Lý do: ${reason}`
  }
  try { await api.patch(`/admin/orders/${o.id}/status`, { status: s, note }) } catch (e) { err.value = errMsg(e) }
  load()
}

const dispatching = ref(false)
const assignTarget = ref(null)
const selectedStaffId = ref('')
const assigning = ref(false)
const staffOptions = ref([])

async function loadStaffOptions() {
  try {
    const res = await api.get('/admin/staff')
    staffOptions.value = (res.data || []).filter(s => !s.locked)
  } catch (e) {
    console.error('Lỗi tải danh sách nhân viên:', e)
  }
}

async function autoDispatchAll() {
  if (dispatching.value) return
  dispatching.value = true
  try {
    const res = await api.post('/admin/order-assignment/dispatch-unassigned')
    if (res.data?.success) {
      toast(`Đã tự động phân công ${res.data.dispatchedCount} đơn hàng cho nhân viên!`)
      await load()
    } else {
      toast(res.data?.message || 'Không có đơn nào cần phân công')
    }
  } catch (e) {
    toast(errMsg(e, 'Lỗi tự động chia đơn'), 'error')
  } finally {
    dispatching.value = false
  }
}

function openAssignModal(o) {
  assignTarget.value = o
  selectedStaffId.value = o.staffId || ''
  if (!staffOptions.value.length) loadStaffOptions()
}

async function submitManualAssign() {
  if (!assignTarget.value || !selectedStaffId.value) return
  assigning.value = true
  try {
    await api.post('/admin/order-assignment/assign', {
      orderId: assignTarget.value.id,
      staffId: selectedStaffId.value
    })
    toast(`Đã phân công đơn ${assignTarget.value.code} thành công!`)
    assignTarget.value = null
    await load()
  } catch (e) {
    toast(errMsg(e, 'Lỗi phân công đơn'), 'error')
  } finally {
    assigning.value = false
  }
}

onMounted(async () => { loadStaffOptions();  await load(); if (route.query.labels && list.value.length) { sel.value = list.value.map(o => o.id) } })
</script>
<style scoped>
.bulk { position: sticky; top: 64px; z-index: 5; display: flex; flex-wrap: wrap; align-items: center; gap: 10px; padding: 10px 14px; margin-bottom: 12px; background: #111; color: #fff; }
.bulk .input { width: auto; min-width: 180px; padding: 6px 10px; } .bulk .btn-outline { color: #fff; border-color: #fff; background: transparent; }
.ck { width: 36px; } .ck input { width: 17px; height: 17px; accent-color: var(--accent); } tr.picked { background: var(--bronze-soft); } .gift { color: var(--accent); font-weight: 600; }.flow { gap: 4px; flex-wrap: nowrap; margin-top: 4px; } .modal p { margin-bottom: 6px; } .rf, .nt { border-top: 1px solid var(--border); padding-top: 10px; margin-top: 10px; } .nt ul { list-style: none; padding: 0; margin: 6px 0; max-height: 180px; overflow-y: auto; } .nt li { padding: 6px 0; border-bottom: 1px dashed var(--border); font-size: .88rem; }
.seg { display: flex; border: 1px solid var(--border); border-radius: 4px; overflow: hidden; }
.seg button { border: none; background: none; padding: 6px 12px; font: 600 .8rem inherit; cursor: pointer; color: var(--muted); }
.seg button.on { background: #111; color: #fff; }
.badge-accent { background: rgba(255, 106, 0, 0.12); color: var(--accent); border: 1px solid var(--accent); font-weight: 800; }
</style>
