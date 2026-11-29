<template>
  <div>
    <div class="mail-heading">
      <div><h1>Hộp thư đi</h1><p class="muted">Theo dõi email hóa đơn, thanh toán, tiến độ đơn hàng gửi tới Gmail khách.</p></div>
      <div class="row" style="gap:8px;align-items:center;flex-wrap:wrap">
        <input v-model.trim="testEmail" class="input" type="email" placeholder="Nhập Gmail nhận thử…" style="width:220px" />
        <button class="btn btn-sm" :disabled="sendingTest || loading" @click="sendTest">{{ sendingTest ? 'Đang gửi…' : 'Gửi email test' }}</button>
        <button class="btn btn-outline" :disabled="loading" @click="load">Làm mới</button>
      </div>
    </div>
    <p v-if="testMsg" :class="['alert', testOk ? 'alert-success' : 'alert-info']" role="status">{{ testMsg }}</p>
    <p v-if="error" class="alert alert-error" role="alert">{{ error }}</p>
    <p v-else-if="loading" class="muted" role="status">Đang tải hộp thư…</p>
    <p v-else class="alert alert-info" role="status">{{ smtp ? 'Đã có cấu hình SMTP. Xem trạng thái gửi ở từng email.' : 'Chưa kết nối SMTP. Email mới được lưu trong hộp thư đi.' }}</p>
    <div class="chips"><button v-for="k in kinds" :key="k" :class="['chip', { on: kind === k }]" @click="selectKind(k)">{{ KIND[k] || 'Tất cả' }} <small>{{ k ? list.filter(m => m.kind === k).length : list.length }}</small></button></div>
    <div class="split">
      <div class="card ml">
        <button v-for="m in shown" :key="m.id" :class="['mi', { on: cur?.id === m.id }]" @click="cur = m">
          <span class="k">{{ KIND[m.kind] || m.kind }}</span><b>{{ m.subject }}</b><small class="muted">{{ m.toAddr }} · {{ ago(m.createdAt) }}</small><span :class="['delivery', m.deliveryStatus?.toLowerCase()]">{{ statusText(m) }}</span></button>
        <p v-if="!loading && !shown.length" class="muted">Không có email.</p>
      </div>
      <div class="card mv">
        <template v-if="cur"><h3>{{ cur.subject }}</h3><p class="small muted">Tới: {{ cur.toAddr }} · {{ dt(cur.createdAt) }}</p><pre>{{ cur.body }}</pre></template>
        <p v-else class="muted">Chọn một email để xem nội dung.</p>
      </div>
    </div>
  </div>
</template>
<script setup>
import { ref, computed, onMounted } from 'vue'
import api, { errMsg } from '../../api'
import { dt, ago } from '../../format'
const KIND = {
  INVOICE: 'Xác nhận đơn',
  PAYMENT_CONFIRMED: 'Đã thanh toán',
  ORDER_STATUS: 'Tiến độ đơn',
  SYSTEM_TEST: 'Kiểm tra SMTP',
  CART_REMINDER: 'Nhắc giỏ hàng',
  LOW_STOCK: 'Tồn kho thấp',
  BACK_IN_STOCK: 'Có hàng lại',
  GIFT_CARD: 'Thẻ quà',
  REFUND: 'Hoàn tiền',
  PASSWORD_RESET: 'Đặt lại MK',
  EMAIL_VERIFY: 'Xác minh email',
  PREORDER: 'Đặt trước'
}
const list = ref([]), kind = ref(''), cur = ref(null)
const kinds = computed(() => ['', ...new Set(list.value.map(m => m.kind))])
const shown = computed(() => list.value.filter(m => !kind.value || m.kind === kind.value))
const smtp = ref(false), loading = ref(true), error = ref('')
const testEmail = ref(''), sendingTest = ref(false), testMsg = ref(''), testOk = ref(false)
const statuses = { SENT: 'SMTP đã nhận', FAILED: 'Gửi thất bại', PENDING: 'Chờ gửi', OUTBOX: 'Lưu hộp thư đi' }
const statusText = message => statuses[message.deliveryStatus] || 'Chưa ghi nhận trạng thái'
function selectKind(value) {
  kind.value = value
  if (!shown.value.some(message => message.id === cur.value?.id)) cur.value = shown.value[0] || null
}
async function sendTest() {
  sendingTest.value = true; testMsg.value = ''; testOk.value = false
  try {
    const { data } = await api.post('/admin/emails/test', { email: testEmail.value })
    testOk.value = data.deliveryStatus === 'SENT'
    testMsg.value = data.deliveryStatus === 'SENT'
      ? `Đã gửi email kiểm tra tới ${data.to} thành công!`
      : data.smtpConfigured
        ? `Gửi email tới ${data.to} bị lỗi (${data.deliveryStatus}). Kiểm tra lại App Password Gmail.`
        : `Chưa cấu hình Gmail SMTP trong .env.integrations nên email được lưu vào hộp thư đi (${data.to}).`
    await load()
  } catch (e) {
    testMsg.value = errMsg(e)
  } finally {
    sendingTest.value = false
  }
}
async function load() {
  loading.value = true
  error.value = ''
  try {
    const [messages, config] = await Promise.all([api.get('/admin/emails'), api.get('/admin/emails/config')])
    list.value = messages.data
    smtp.value = config.data.smtpConfigured
    cur.value = shown.value.find(message => message.id === cur.value?.id) || shown.value[0] || null
  } catch (e) {
    error.value = errMsg(e)
  } finally {
    loading.value = false
  }
}
onMounted(load)
</script>
<style scoped>
.mail-heading { display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:12px; margin-bottom:16px; }
.mail-heading h1 { margin-bottom:5px; }
.mail-heading p { margin:0; }
.delivery { font-size:.76rem; font-weight:600; color:var(--muted); }
.delivery.sent { color:#23663d; }
.delivery.failed { color:#a32535; }
.mv { overflow-wrap:anywhere; }

.chips { display: flex; gap: 6px; flex-wrap: wrap; margin: 12px 0; } .chip { border: 1px solid var(--border); background: var(--surface); padding: 6px 12px; font: 600 .8rem inherit; font-family: inherit; cursor: pointer; color: var(--text); } .chip.on { background: #111; color: #fff; border-color: #111; }
.split { display: grid; grid-template-columns: minmax(260px, 380px) 1fr; gap: 16px; align-items: start; } .split > * { min-width: 0; }
.ml { max-height: 70vh; overflow-y: auto; padding: 6px; } .mi { display: flex; flex-direction: column; gap: 2px; width: 100%; text-align: left; background: none; border: none; border-bottom: 1px solid var(--border); padding: 10px; cursor: pointer; font-family: inherit; color: var(--text); }
.mi.on { background: var(--bronze-soft); } .mi b { font-size: .86rem; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; } .k { font: 600 .65rem 'Oswald', sans-serif; letter-spacing: .1em; text-transform: uppercase; color: var(--accent); }
.mv pre { white-space: pre-wrap; font: .9rem/1.6 inherit; font-family: inherit; background: var(--bg-2); padding: 14px; margin-top: 10px; }
@media (max-width: 899px) { .split { grid-template-columns: 1fr; } .ml { max-height: 40vh; } }
</style>
