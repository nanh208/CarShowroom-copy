<template>
  <div class="container page ws-page">
    <div class="card ws-hero">
      <span class="ws-kick">ARES TECHNICAL GARAGE</span>
      <h1>Xưởng Bảo Dưỡng, Độ Xe RC &amp; Giám Định Chính Hãng</h1>
      <p class="muted">Đặt lịch hẹn trực tiếp với kỹ thuật viên RC chuyên nghiệp tại Showroom Hải Phòng hoặc gửi xe bảo dưỡng toàn quốc.</p>
    </div>

    <div class="ws-services">
      <div v-for="s in services" :key="s.code" :class="['card ws-svc', { on: form.serviceType === s.code }]" @click="form.serviceType = s.code">
        <div class="row between"><b>{{ s.name }}</b><span class="price">{{ vnd(s.price) }}</span></div>
        <small class="muted">Thời gian dự kiến: {{ s.duration }}</small>
        <p class="small" style="margin:6px 0 0">{{ s.desc }}</p>
      </div>
    </div>

    <div class="ws-grid">
      <section class="card">
        <h2>Đặt lịch xưởng dịch vụ</h2>
        <form class="ws-form" @submit.prevent="submitBooking">
          <label>Dịch vụ chọn
            <select v-model="form.serviceType" class="input">
              <option v-for="s in services" :key="s.code" :value="s.code">{{ s.name }} ({{ vnd(s.price) }})</option>
            </select>
          </label>
          <div class="g2">
            <label>Họ &amp; tên *<input v-model="form.customerName" class="input" required placeholder="Nguyễn Văn A" /></label>
            <label>Số điện thoại *<input v-model="form.phone" class="input" required placeholder="0901xxxxxx" /></label>
          </div>
          <label>Tên mẫu xe cần làm dịch vụ *<input v-model="form.modelName" class="input" required placeholder="VD: Traxxas Slash 4x4 / Kyosho Mini-Z" /></label>
          <div class="g2">
            <label>Ngày hẹn<input v-model="form.preferredDate" type="date" class="input" /></label>
            <label>Khung giờ
              <select v-model="form.preferredSlot" class="input">
                <option value="09:00 - 11:30">09:00 - 11:30</option>
                <option value="14:00 - 16:30">14:00 - 16:30</option>
                <option value="17:00 - 19:30">17:00 - 19:30</option>
              </select>
            </label>
          </div>
          <label>Mô tả tình trạng / yêu cầu độ<textarea v-model="form.notes" rows="3" class="input" placeholder="Ghi rõ lỗi gặp phải hoặc phụ kiện cần nâng cấp..." /></label>
          <button class="btn" :disabled="busy">{{ busy ? 'Đang đặt...' : 'Xác nhận đặt lịch xưởng' }}</button>
        </form>
      </section>

      <section class="card">
        <h2>Tra cứu tiến độ phiếu xưởng &amp; Chứng nhận QR</h2>
        <form class="row gap" @submit.prevent="track">
          <input v-model="trackCode" class="input" placeholder="Nhập mã phiếu (VD: WS-20261127-A101)" />
          <button class="btn btn-outline">Tra cứu</button>
        </form>

        <div v-if="tracked" class="ws-track-card">
          <div class="row between"><b>{{ tracked.code }} · {{ tracked.modelName }}</b><span class="badge">{{ statusLabel(tracked.status) }}</span></div>
          <div class="ws-steps">
            <span v-for="st in STEPS" :key="st[0]" :class="{ on: stepIdx(tracked.status) >= stepIdx(st[0]) }">{{ st[1] }}</span>
          </div>
          <small class="muted">Ngày hẹn: {{ tracked.preferredDate }} ({{ tracked.preferredSlot }}) · Chi phí: <b>{{ vnd(tracked.finalCost || tracked.estimatedCost) }}</b></small>
          <p v-if="tracked.technicianNote" class="small" style="margin:6px 0 0"><b>Kỹ thuật viên:</b> {{ tracked.technicianNote }}</p>
        </div>

        <hr class="ws-sep" />
        <h3>Kiểm tra Chứng Nhận Chính Hãng (QR) theo Mã Đơn</h3>
        <form class="row gap" @submit.prevent="$router.push('/certificate/' + certCode.trim())">
          <input v-model="certCode" class="input" placeholder="Nhập mã đơn hàng ARES..." required />
          <button class="btn">Mở Chứng Nhận</button>
        </form>

        <div v-if="myBookings.length" style="margin-top:16px">
          <h4>Lịch hẹn của bạn</h4>
          <div v-for="b in myBookings" :key="b.id" class="ws-my-row" @click="tracked = b">
            <b>{{ b.code }}</b> · <span>{{ b.modelName }}</span> · <span class="badge">{{ statusLabel(b.status) }}</span>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import api, { errMsg } from '../api'
import { useAuth } from '../stores/auth'
import { toast } from '../stores/prefs'
import { vnd } from '../format'

const auth = useAuth()
const services = ref([]), myBookings = ref([]), tracked = ref(null), busy = ref(false)
const trackCode = ref('WS-20261127-A101'), certCode = ref('')
const form = ref({
  customerName: auth.user?.fullName || '',
  phone: auth.user?.phone || '',
  modelName: '',
  serviceType: 'MAINTENANCE',
  preferredDate: new Date(Date.now() + 864e5).toISOString().slice(0, 10),
  preferredSlot: '09:00 - 11:30',
  notes: ''
})

const STEPS = [['BOOKED', 'Đã đặt'], ['INSPECTING', 'Kiểm tra'], ['REPAIRING', 'Đang làm'], ['READY', 'Sẵn sàng'], ['COMPLETED', 'Hoàn tất']]
const stepIdx = s => STEPS.findIndex(x => x[0] === s)
const statusLabel = s => ({ BOOKED: 'Đã đặt lịch', INSPECTING: 'Đang kiểm tra', REPAIRING: 'Đang thực hiện', READY: 'Chờ nhận xe', COMPLETED: 'Hoàn tất', CANCELLED: 'Đã huỷ' }[s] || s)

async function load() {
  services.value = (await api.get('/public/workshop/services')).data
  if (auth.loggedIn) {
    try { myBookings.value = (await api.get('/workshop/mine')).data } catch {}
  }
  await track()
}
async function submitBooking() {
  busy.value = true
  try {
    const { data } = await api.post('/public/workshop/bookings', form.value)
    toast('Đặt lịch thành công! Mã phiếu: ' + data.code)
    tracked.value = data
    trackCode.value = data.code
    if (auth.loggedIn) myBookings.value = (await api.get('/workshop/mine')).data
  } catch (e) { toast(errMsg(e), 'error') } finally { busy.value = false }
}
async function track() {
  if (!trackCode.value.trim()) return
  try { tracked.value = (await api.get('/public/workshop/track/' + trackCode.value.trim())).data }
  catch (e) { tracked.value = null; toast(errMsg(e), 'error') }
}
onMounted(load)
</script>

<style scoped>
.ws-page { display: flex; flex-direction: column; gap: 18px; }
.ws-kick { font-size: .72rem; font-weight: 800; letter-spacing: .16em; color: var(--primary); }
.ws-services { display: grid; grid-template-columns: repeat(auto-fill, minmax(230px, 1fr)); gap: 12px; }
.ws-svc { cursor: pointer; border: 1.5px solid var(--border); transition: border-color .15s; }
.ws-svc.on { border-color: var(--primary); background: color-mix(in srgb, var(--primary) 8%, var(--surface)); }
.ws-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(320px, 1fr)); gap: 18px; align-items: start; }
.ws-form { display: flex; flex-direction: column; gap: 12px; margin-top: 10px; }
.ws-form label { display: flex; flex-direction: column; gap: 4px; font-weight: 600; font-size: .85rem; }
.g2 { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
.ws-track-card { margin-top: 14px; padding: 14px; background: var(--bg-2); border-radius: 10px; display: flex; flex-direction: column; gap: 8px; }
.ws-steps { display: grid; grid-template-columns: repeat(5, 1fr); gap: 6px; margin: 6px 0; }
.ws-steps span { text-align: center; padding: 6px 4px; border-radius: 6px; font-size: .72rem; font-weight: 700; background: var(--surface); border: 1px solid var(--border); color: var(--muted); }
.ws-steps span.on { background: var(--primary); color: #fff; border-color: var(--primary); }
.ws-sep { border: 0; border-top: 1px solid var(--border); margin: 18px 0; }
.ws-my-row { display: flex; justify-content: space-between; align-items: center; padding: 8px 0; border-bottom: 1px dashed var(--border); cursor: pointer; font-size: .84rem; }
</style>
