<template>
  <div class="bots-page">
    <div class="mail-heading">
      <div>
        <h1>Bot Đa Kênh (Zalo · Telegram · Discord)</h1>
        <p class="muted">1 hệ thống bot dùng chung cho cả <b>Khách hàng</b> (tra đơn, AI tìm xe, nhận tiến độ) và <b>Admin</b> (nhận đơn mới, bấm duyệt/giao/thu tiền ngay trong chat).</p>
      </div>
      <div class="row" style="gap:8px;flex-wrap:wrap">
        <button class="btn btn-outline btn-sm" :disabled="loading" @click="load">Làm mới</button>
        <button class="btn btn-sm" :disabled="saving" @click="save">{{ saving ? 'Đang lưu…' : 'Lưu cấu hình & Kết nối' }}</button>
      </div>
    </div>

    <p v-if="notice" :class="['alert', noticeOk ? 'alert-success' : 'alert-error']" role="status">{{ notice }}</p>

    <!-- Trạng thái & Cấu hình 3 nền tảng -->
    <div class="grid grid-3" style="margin-bottom:18px">
      <div v-for="p in PLATFORMS" :key="p.key" class="card bot-card">
        <div class="row between" style="align-items:flex-start;margin-bottom:8px">
          <div>
            <h3>{{ p.title }}</h3>
            <small class="muted">{{ p.subtitle }}</small>
          </div>
          <span :class="['badge', statusOf(p.key).running ? 'ok-badge' : '']">
            {{ statusOf(p.key).running ? 'Đang kết nối' : form[p.field].enabled ? 'Chờ kết nối / QR' : 'Đang tắt' }}
          </span>
        </div>

        <p class="small muted" style="margin-bottom:10px">
          Mode: <b>{{ statusOf(p.key).mode || p.defaultMode }}</b>
          <template v-if="statusOf(p.key).botName || form[p.field].botName"> · Tài khoản: <b>{{ statusOf(p.key).botName || form[p.field].botName }}</b></template>
        </p>

        <label class="check field" style="margin-bottom:10px">
          <input v-model="form[p.field].enabled" type="checkbox" /> Bật bot {{ p.short }}
        </label>

        <!-- Riêng Zalo có 2 chế độ: Tài khoản cá nhân QR (mặc định) hoặc Bot Token -->
        <template v-if="p.key === 'ZALO'">
          <div class="field">
            <label>Kiểu kết nối Zalo</label>
            <select v-model="form.zalo.mode" class="input">
              <option value="PERSONAL_QR">Dùng tài khoản Zalo cá nhân (Quét mã QR)</option>
              <option value="BOT_API">Zalo Bot Platform (Dán Token)</option>
            </select>
          </div>

          <div v-if="form.zalo.mode === 'PERSONAL_QR'" class="zalo-qr-box">
            <div v-if="zaloQr.loggedIn" class="zalo-acc-row">
              <img v-if="zaloQr.account?.avatar" :src="zaloQr.account.avatar" alt="Avatar Zalo" class="zalo-ava" />
              <div>
                <b class="ok">✓ Đã đăng nhập: {{ zaloQr.account?.name }}</b>
                <div class="small muted">UID: {{ zaloQr.account?.uid }}</div>
              </div>
            </div>
            <div v-else-if="zaloQr.qrImage" class="zalo-qr-wrap">
              <img :src="zaloQr.qrImage" alt="Mã QR đăng nhập Zalo" class="zalo-qr-img" />
              <p class="small" style="margin:6px 0 0">
                <b v-if="zaloQr.state === 'SCANNED'" class="ok">Đã quét bởi {{ zaloQr.scannedUser?.display_name }} — bấm Xác nhận trên điện thoại!</b>
                <span v-else class="muted">Mở app <b>Zalo</b> trên điện thoại → Quét mã QR này để cho bot dùng chính tài khoản Zalo đó trả lời.</span>
              </p>
            </div>
            <p v-else class="small muted" style="margin:0 0 8px">
              <span v-if="!zaloQr.bridgeOnline" class="err">{{ zaloQr.lastError || 'Zalo QR Bridge (cổng 8787) chưa chạy.' }}</span>
              <span v-else>Bấm nút bên dưới để tạo mã QR đăng nhập bằng tài khoản Zalo của bạn.</span>
            </p>

            <div class="row" style="gap:6px;flex-wrap:wrap;margin-top:8px">
              <button v-if="!zaloQr.loggedIn" type="button" class="btn btn-sm" :disabled="qrBusy" @click="startZaloQr">
                {{ qrBusy ? 'Đang tạo QR…' : (zaloQr.qrImage ? 'Tạo lại mã QR' : 'Tạo mã QR đăng nhập Zalo') }}
              </button>
              <button v-else type="button" class="btn btn-sm btn-outline" :disabled="qrBusy" @click="logoutZaloQr">
                Đăng xuất Zalo QR
              </button>
            </div>
            <p class="small muted" style="margin:8px 0 0">Lưu ý: Zalo cá nhân không có API bot chính thức nên nên dùng <b>tài khoản Zalo phụ của shop</b> để tránh rủi ro giới hạn tin nhắn tự động.</p>
          </div>

          <div v-else class="field">
            <label>
              Zalo Bot Token
              <span v-if="meta.zalo?.hasToken" class="ok small"> (Đã lưu: {{ meta.zalo.tokenPreview }})</span>
            </label>
            <div class="row" style="gap:6px">
              <input v-model.trim="form.zalo.token" type="password" class="input grow" :placeholder="meta.zalo?.hasToken ? 'Để trống để giữ token cũ' : p.tokenHint" autocomplete="off" />
              <button v-if="meta.zalo?.hasToken" type="button" class="btn btn-sm btn-outline" @click="clearToken('zalo')">Xoá</button>
            </div>
          </div>
        </template>

        <!-- Telegram & Discord Token -->
        <div v-else class="field">
          <label>
            Bot Token
            <span v-if="meta[p.field]?.hasToken" class="ok small"> (Đã lưu: {{ meta[p.field].tokenPreview }})</span>
          </label>
          <div class="row" style="gap:6px">
            <input v-model.trim="form[p.field].token" type="password" class="input grow" :placeholder="meta[p.field]?.hasToken ? 'Để trống để giữ token cũ' : p.tokenHint" autocomplete="off" />
            <button v-if="meta[p.field]?.hasToken" type="button" class="btn btn-sm btn-outline" @click="clearToken(p.field)">Xoá</button>
          </div>
        </div>

        <div class="field">
          <label>Admin Chat / Channel ID <small class="muted">(cách nhau bởi dấu phẩy)</small></label>
          <input v-model.trim="form[p.field].adminChatIds" class="input" :placeholder="p.adminHint" />
        </div>

        <div v-if="p.key !== 'ZALO' || form.zalo.mode !== 'PERSONAL_QR'" class="field">
          <label>Webhook Secret <small class="muted">(tuỳ chọn)</small></label>
          <input v-model.trim="form[p.field].webhookSecret" type="password" class="input" :placeholder="meta[p.field]?.hasWebhookSecret ? 'Đã đặt (để trống để giữ)' : 'Tuỳ chọn'" autocomplete="off" />
        </div>

        <p v-if="statusOf(p.key).lastError && (p.key !== 'ZALO' || !zaloQr.qrImage)" class="small err" style="margin:6px 0">{{ statusOf(p.key).lastError }}</p>

        <div class="row" style="gap:6px;flex-wrap:wrap;margin-top:8px">
          <button type="button" class="btn btn-sm btn-outline" :disabled="testing === p.key" @click="testBot(p.key, 'PING')">
            {{ testing === p.key ? 'Đang gửi…' : 'Test chào' }}
          </button>
          <button type="button" class="btn btn-sm" :disabled="testing === p.key" @click="testBot(p.key, 'SAMPLE_ORDER')">
            Gửi thẻ duyệt đơn thử
          </button>
        </div>

        <details class="small" style="margin-top:10px">
          <summary style="cursor:pointer;color:var(--accent)">Hướng dẫn lấy Token &amp; ID {{ p.short }}</summary>
          <p class="muted" style="margin-top:6px;line-height:1.5">{{ p.guide }}</p>
        </details>
      </div>
    </div>

    <!-- Phân quyền & Luồng xử lý chung -->
    <div class="card" style="margin-bottom:18px">
      <div class="row between" style="gap:8px;flex-wrap:wrap">
        <h3 style="margin:0">Quyền &amp; Luồng xử lý chung cả 3 bot</h3>
        <button type="button" class="btn btn-sm btn-outline" :disabled="digestBusy" @click="sendDigestNow">
          {{ digestBusy ? 'Đang gửi…' : 'Gửi báo cáo tổng kết ngay' }}
        </button>
      </div>
      <div class="grid grid-3" style="margin-top:10px">
        <label class="check"><input v-model="form.customerLookupEnabled" type="checkbox" /> Cho phép Khách tra cứu đơn (`/tra TS...`)</label>
        <label class="check"><input v-model="form.customerAiEnabled" type="checkbox" /> Cho phép Khách chat AI tìm xe &amp; voucher</label>
        <label class="check"><input v-model="form.notifyCustomerProgress" type="checkbox" /> Báo tiến độ đơn về bot Khách đã `/link`</label>
        <label class="check"><input v-model="form.notifyCustomerAuction" type="checkbox" /> Báo bị vượt giá / thắng đấu giá cho Khách</label>
        <label class="check"><input v-model="form.notifyCustomerAlerts" type="checkbox" /> Đẩy cảnh báo hàng về / giảm giá cho Khách</label>
        <label class="check"><input v-model="form.adminApprovalEnabled" type="checkbox" /> Cho phép Admin duyệt đơn, đổi trả, ticket, kho</label>
        <label class="check"><input v-model="form.notifyAdminNewOrder" type="checkbox" /> Đẩy đơn mới về kênh Admin khi có khách đặt</label>
        <label class="check"><input v-model="form.notifyAdminPaid" type="checkbox" /> Báo kênh Admin khi thanh toán thành công</label>
        <label class="check"><input v-model="form.notifyAdminLowStock" type="checkbox" /> Cảnh báo tồn kho thấp (≤ 5) cho Admin</label>
        <label class="check"><input v-model="form.notifyAdminReturn" type="checkbox" /> Đẩy yêu cầu đổi trả / hoàn tiền cho Admin</label>
        <label class="check"><input v-model="form.notifyAdminTicket" type="checkbox" /> Báo kênh Admin khi có phiếu hỗ trợ mới</label>
        <label class="check"><input v-model="form.alertZaloSessionDrop" type="checkbox" /> Báo động Telegram/Discord/Mail khi Zalo QR mất phiên</label>
      </div>
      <div class="row" style="gap:10px;margin-top:10px;flex-wrap:wrap;align-items:center">
        <label class="check" style="margin:0"><input v-model="form.dailyDigestEnabled" type="checkbox" /> Tự động gửi báo cáo tổng kết ngày lúc</label>
        <input v-model.number="form.dailyDigestHour" type="number" min="0" max="23" class="input" style="width:84px" />
        <span class="small muted">giờ (0–23h)</span>
      </div>
    </div>

    <!-- Giả lập & Liên kết /link -->
    <div class="grid grid-2" style="margin-bottom:18px">
      <div class="card">
        <h3>Thử nghiệm trực tiếp (Simulator 2 vai trò)</h3>
        <p class="muted small">Kiểm tra luồng Khách tra đơn và Admin bấm duyệt đơn trên cả 3 kênh trước hoặc sau khi kết nối thật.</p>
        <div class="row" style="gap:8px;margin-top:10px;flex-wrap:wrap">
          <select v-model="sim.platform" class="input" style="width:130px">
            <option value="ZALO">Zalo</option>
            <option value="TELEGRAM">Telegram</option>
            <option value="DISCORD">Discord</option>
          </select>
          <label class="check" style="margin:0">
            <input v-model="sim.asAdmin" type="checkbox" /> Vai trò Admin
          </label>
          <button type="button" class="btn btn-sm btn-outline" @click="runSim('/help')">/help</button>
          <button type="button" class="btn btn-sm btn-outline" @click="runSim('/doncho')">/doncho</button>
          <button type="button" class="btn btn-sm btn-outline" @click="runSim('/doitra')">/doitra</button>
          <button type="button" class="btn btn-sm btn-outline" @click="runSim('/ticket')">/ticket</button>
          <button type="button" class="btn btn-sm btn-outline" @click="runSim('/kho')">/kho</button>
          <button type="button" class="btn btn-sm btn-outline" @click="runSim('/stats')">/stats</button>
          <button type="button" class="btn btn-sm btn-outline" @click="runSim('Porsche 1:64 dưới 500k')">Tìm xe AI</button>
        </div>
        <form class="row" style="gap:8px;margin-top:10px" @submit.prevent="runSim()">
          <input v-model.trim="sim.text" class="input grow" placeholder="Nhập lệnh (/tra TS..., /duyet TS..., /doitra, /ticket, /kho, /hotro ...)…" />
          <button class="btn btn-sm" :disabled="simLoading">{{ simLoading ? 'Đang chạy…' : 'Gửi thử' }}</button>
        </form>
        <div v-if="simReply" class="sim-out">
          <div class="row between small muted" style="margin-bottom:6px">
            <span>Phản hồi: <b>{{ simReply.adminResponse ? 'ADMIN' : 'CUSTOMER' }}</b> · {{ simReply.actionTaken }}</span>
          </div>
          <img v-if="simReply.imageUrl" :src="simReply.imageUrl" alt="Ảnh sản phẩm đính kèm" style="max-width:160px;max-height:100px;object-fit:cover;margin-bottom:8px;border:1px solid var(--border)" />
          <pre>{{ simReply.text }}</pre>
          <div v-if="simReply.buttons?.length" class="row" style="gap:6px;flex-wrap:wrap;margin-top:8px">
            <button v-for="b in simReply.buttons" :key="b.actionCode" type="button" class="btn btn-sm" @click="runSimBtn(b.actionCode)">
              {{ b.label }}
            </button>
          </div>
        </div>
      </div>

      <div class="card">
        <div class="row between" style="margin-bottom:8px">
          <div>
            <h3>Tài khoản đã liên kết (`/link`)</h3>
            <p class="muted small">Admin và Khách lấy mã `/link` tại trang Tài khoản → Cài đặt.</p>
          </div>
          <router-link to="/account" class="btn btn-sm btn-outline">Lấy mã /link của tôi ↗</router-link>
        </div>
        <p v-if="!links.length" class="muted small">Chưa có người dùng nào liên kết bot. Mở Tài khoản → Cài đặt để tạo mã 6 ký tự và nhắn `/link MÃ` cho bot.</p>
        <div v-for="l in links" :key="l.id" class="row between link-row">
          <div>
            <span class="badge">{{ l.platform }}</span>
            <b style="margin-left:6px">{{ l.userName || l.externalName }}</b>
            <small class="muted" style="margin-left:6px">{{ l.userRole }} · chat: {{ l.chatId }}</small>
          </div>
          <button type="button" class="btn btn-sm btn-outline" @click="unlink(l.id)">Gỡ</button>
        </div>
      </div>
    </div>

    <!-- Outbox & Retry -->
    <div class="card" style="margin-bottom:18px">
      <div class="row between" style="margin-bottom:10px;gap:8px;flex-wrap:wrap">
        <div>
          <h3 style="margin:0">Hàng đợi gửi tin (Outbox &amp; Retry)</h3>
          <small class="muted">Đang chờ: <b>{{ outboxStats.pending }}</b> · Thành công: <b>{{ outboxStats.sent }}</b> · Lỗi: <b class="err">{{ outboxStats.failed }}</b></small>
        </div>
        <button type="button" class="btn btn-sm btn-outline" @click="loadOutbox">Làm mới hàng đợi</button>
      </div>
      <p v-if="!outboxJobs.length" class="muted small">Chưa có job gửi tin tự động nào trong Outbox.</p>
      <div v-else class="log-list" style="max-height:240px">
        <div v-for="j in outboxJobs.slice(0, 25)" :key="j.id" class="log-item">
          <div class="row between small" style="gap:8px">
            <span>
              <span class="badge">{{ j.platform }}</span>
              <span :class="['badge', j.status === 'SENT' ? 'ok-badge' : '']" style="margin-left:4px">{{ j.status }}</span>
              <b style="margin-left:6px">{{ j.kind }}</b>
              <small class="muted" style="margin-left:6px">chat: {{ j.chatId }} · thử {{ j.attempts }}/{{ j.maxAttempts }}</small>
            </span>
            <div class="row" style="gap:6px;align-items:center">
              <small class="muted">{{ dt(j.createdAt) }}</small>
              <button v-if="j.status !== 'SENT'" type="button" class="btn btn-sm btn-outline" @click="retryOutbox(j.id)">Gửi lại</button>
            </div>
          </div>
          <p v-if="j.lastError" class="small err" style="margin:4px 0 0">{{ j.lastError }}</p>
        </div>
      </div>
    </div>

    <!-- Nhật ký hội thoại 3 kênh -->
    <div class="card">
      <div class="row between" style="margin-bottom:10px;gap:8px;flex-wrap:wrap">
        <h3 style="margin:0">Nhật ký tin nhắn &amp; phê duyệt 3 kênh (100 gần nhất)</h3>
        <div class="row" style="gap:6px;flex-wrap:wrap">
          <select v-model="logFilter.platform" class="input" style="width:120px" @change="loadLogs">
            <option value="">Tất cả kênh</option>
            <option value="ZALO">Zalo</option>
            <option value="TELEGRAM">Telegram</option>
            <option value="DISCORD">Discord</option>
          </select>
          <select v-model="logFilter.role" class="input" style="width:130px" @change="loadLogs">
            <option value="">Tất cả vai trò</option>
            <option value="ADMIN">ADMIN</option>
            <option value="CUSTOMER">CUSTOMER</option>
          </select>
          <input v-model.trim="logFilter.q" class="input" style="width:170px" placeholder="Tìm mã / nội dung…" @keyup.enter="loadLogs" />
          <button type="button" class="btn btn-sm btn-outline" @click="loadLogs">Lọc log</button>
        </div>
      </div>
      <p v-if="!logs.length" class="muted small">Chưa có tin nhắn bot nào.</p>
      <div v-else class="log-list">
        <div v-for="m in logs" :key="m.id" class="log-item">
          <div class="row between small">
            <span>
              <span class="badge">{{ m.platform }}</span>
              <span class="badge" style="margin-left:4px">{{ m.direction }}</span>
              <span class="badge" style="margin-left:4px">{{ m.actorRole }}</span>
              <b style="margin-left:6px">{{ m.senderName || m.chatId }}</b>
              <small v-if="m.actionTaken" class="muted" style="margin-left:6px">({{ m.actionTaken }})</small>
            </span>
            <small class="muted">{{ dt(m.createdAt) }}</small>
          </div>
          <pre class="log-pre">{{ m.messageText }}</pre>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted } from 'vue'
import api, { errMsg } from '../../api'
import { dt } from '../../format'

const PLATFORMS = [
  {
    key: 'TELEGRAM', field: 'telegram', short: 'Telegram',
    title: 'Telegram Bot', subtitle: 'Admin Inline Buttons + Khách tra đơn & AI',
    defaultMode: 'Long-Polling',
    tokenHint: '123456789:AAH...', adminHint: 'VD: 987654321 hoặc -100...',
    guide: '1) Mở @BotFather trên Telegram -> /newbot để lấy Bot Token. 2) Nhắn /id cho bot vừa tạo (hoặc vào nhóm quản trị rồi nhắn /id) để lấy Chat ID dán vào ô Admin Chat ID. Chạy ngay trên localhost.'
  },
  {
    key: 'DISCORD', field: 'discord', short: 'Discord',
    title: 'Discord Bot', subtitle: 'Gateway WebSocket + Nút duyệt đơn Interactive',
    defaultMode: 'Gateway WebSocket',
    tokenHint: 'MTI3...', adminHint: 'VD: Channel ID #duyet-don',
    guide: '1) Vào Discord Developer Portal -> New Application -> Bot -> Copy Token và bật Message Content Intent. 2) Mời bot vào server (bot scope), chuột phải kênh #duyet-don -> Copy Channel ID dán vào đây.'
  },
  {
    key: 'ZALO', field: 'zalo', short: 'Zalo',
    title: 'Zalo (Tài khoản QR)', subtitle: 'Dùng chính tài khoản Zalo của bạn để nghe & trả lời',
    defaultMode: 'Tài khoản cá nhân (QR)',
    tokenHint: 'Token từ Zalo Bot Creator...', adminHint: 'VD: Zalo UID hoặc Chat ID nhóm quản trị',
    guide: 'Cách 1 (Khuyên dùng theo yêu cầu của bạn): Chọn Tài khoản cá nhân (Quét mã QR) -> bấm Tạo mã QR -> mở app Zalo trên điện thoại quét để đăng nhập tài khoản bot. Khi khách nhắn tin cho tài khoản Zalo đó, hệ thống tự trả lời; còn admin nhắn /id để lấy ID nhận thông báo đơn mới & gõ /duyet TS... để duyệt đơn. Cách 2: Dán Bot Token nếu dùng Zalo Bot Creator.'
  }
]

const blankPlat = (mode = '') => ({ enabled: false, mode, token: '', adminChatIds: '', webhookSecret: '', clearToken: false, clearSecret: false, botName: '' })
const form = reactive({
  telegram: blankPlat(),
  discord: blankPlat(),
  zalo: blankPlat('PERSONAL_QR'),
  customerLookupEnabled: true,
  customerAiEnabled: true,
  adminApprovalEnabled: true,
  notifyAdminNewOrder: true,
  notifyAdminPaid: true,
  notifyAdminLowStock: true,
  notifyAdminReturn: true,
  notifyAdminTicket: true,
  notifyCustomerProgress: true,
  notifyCustomerAuction: true,
  notifyCustomerAlerts: true,
  dailyDigestEnabled: false,
  dailyDigestHour: 21,
  alertZaloSessionDrop: true
})
const meta = reactive({ telegram: {}, discord: {}, zalo: {} })
const statuses = ref([])
const zaloQr = ref({})
const qrBusy = ref(false)
const links = ref([])
const logs = ref([])
const outboxJobs = ref([])
const outboxStats = reactive({ pending: 0, sent: 0, failed: 0 })
const logFilter = reactive({ platform: '', role: '', q: '' })
const digestBusy = ref(false)
const loading = ref(true)
const saving = ref(false)
const testing = ref('')
const notice = ref('')
const noticeOk = ref(true)
let qrPollTimer = null

const sim = reactive({ platform: 'ZALO', asAdmin: true, text: '/doncho' })
const simLoading = ref(false)
const simReply = ref(null)

const statusOf = key => statuses.value.find(s => s.platform === key) || {}

function stopQrPoll() {
  if (qrPollTimer) {
    clearInterval(qrPollTimer)
    qrPollTimer = null
  }
}

function startQrPoll() {
  stopQrPoll()
  qrPollTimer = setInterval(async () => {
    try {
      const { data } = await api.get('/admin/bots/zalo/qr/status')
      zaloQr.value = data
      if (data.loggedIn) {
        stopQrPoll()
        noticeOk.value = true
        notice.value = `Đã đăng nhập tài khoản Zalo "${data.account?.name}" thành công! Bot đã sẵn sàng nghe & trả lời.`
        await load()
      } else if (data.state === 'EXPIRED' || data.state === 'DECLINED' || data.state === 'ERROR') {
        stopQrPoll()
      }
    } catch {}
  }, 2000)
}

async function startZaloQr() {
  qrBusy.value = true
  notice.value = ''
  try {
    form.zalo.enabled = true
    form.zalo.mode = 'PERSONAL_QR'
    const { data } = await api.post('/admin/bots/zalo/qr/start')
    zaloQr.value = data
    if (data.qrImage || data.state === 'WAITING_QR' || data.state === 'SCANNED') {
      startQrPoll()
    } else if (data.lastError) {
      noticeOk.value = false
      notice.value = data.lastError
    }
  } catch (e) {
    noticeOk.value = false
    notice.value = errMsg(e)
  } finally {
    qrBusy.value = false
  }
}

async function logoutZaloQr() {
  qrBusy.value = true
  try {
    stopQrPoll()
    const { data } = await api.post('/admin/bots/zalo/qr/logout')
    zaloQr.value = data
    await load()
  } catch (e) {
    noticeOk.value = false
    notice.value = errMsg(e)
  } finally {
    qrBusy.value = false
  }
}

async function loadOutbox() {
  try {
    const { data } = await api.get('/admin/bots/outbox')
    outboxJobs.value = data.jobs || []
    outboxStats.pending = data.pending || 0
    outboxStats.sent = data.sent || 0
    outboxStats.failed = data.failed || 0
  } catch {}
}

async function retryOutbox(id) {
  try {
    const { data } = await api.post(`/admin/bots/outbox/${id}/retry`)
    noticeOk.value = !!data.ok
    notice.value = data.ok ? `Đã gửi lại job #${id} thành công!` : `Gửi lại job #${id} thất bại.`
    await Promise.all([loadOutbox(), loadLogs()])
  } catch (e) {
    noticeOk.value = false
    notice.value = errMsg(e)
  }
}

async function sendDigestNow() {
  digestBusy.value = true
  try {
    const { data } = await api.post('/admin/bots/digest/send')
    noticeOk.value = !!data.ok
    notice.value = `Đã gửi báo cáo tổng kết ngày tới ${data.delivered || 0} kênh Admin!`
    await Promise.all([loadOutbox(), loadLogs()])
  } catch (e) {
    noticeOk.value = false
    notice.value = errMsg(e)
  } finally {
    digestBusy.value = false
  }
}

async function loadLogs() {
  try {
    const params = {}
    if (logFilter.platform) params.platform = logFilter.platform
    if (logFilter.role) params.role = logFilter.role
    if (logFilter.q) params.q = logFilter.q
    logs.value = (await api.get('/admin/bots/logs', { params })).data
  } catch {}
}

async function load() {
  loading.value = true
  try {
    const [cfgRes, stRes, qrRes, linkRes, logRes, outRes] = await Promise.all([
      api.get('/admin/bots/config'),
      api.get('/admin/bots/status'),
      api.get('/admin/bots/zalo/qr/status'),
      api.get('/admin/bots/links'),
      api.get('/admin/bots/logs', { params: { platform: logFilter.platform || undefined, role: logFilter.role || undefined, q: logFilter.q || undefined } }),
      api.get('/admin/bots/outbox')
    ])
    const c = cfgRes.data
    for (const k of ['telegram', 'discord', 'zalo']) {
      meta[k] = c[k] || {}
      form[k].enabled = !!c[k]?.enabled
      form[k].mode = c[k]?.mode || (k === 'zalo' ? 'PERSONAL_QR' : '')
      form[k].adminChatIds = c[k]?.adminChatIds || ''
      form[k].botName = c[k]?.botName || ''
      form[k].token = ''
      form[k].webhookSecret = ''
      form[k].clearToken = false
      form[k].clearSecret = false
    }
    form.customerLookupEnabled = c.customerLookupEnabled !== false
    form.customerAiEnabled = c.customerAiEnabled !== false
    form.adminApprovalEnabled = c.adminApprovalEnabled !== false
    form.notifyAdminNewOrder = c.notifyAdminNewOrder !== false
    form.notifyAdminPaid = c.notifyAdminPaid !== false
    form.notifyAdminLowStock = c.notifyAdminLowStock !== false
    form.notifyAdminReturn = c.notifyAdminReturn !== false
    form.notifyAdminTicket = c.notifyAdminTicket !== false
    form.notifyCustomerProgress = c.notifyCustomerProgress !== false
    form.notifyCustomerAuction = c.notifyCustomerAuction !== false
    form.notifyCustomerAlerts = c.notifyCustomerAlerts !== false
    form.dailyDigestEnabled = !!c.dailyDigestEnabled
    form.dailyDigestHour = Number.isFinite(Number(c.dailyDigestHour)) ? Number(c.dailyDigestHour) : 21
    form.alertZaloSessionDrop = c.alertZaloSessionDrop !== false

    statuses.value = stRes.data
    zaloQr.value = qrRes.data
    links.value = linkRes.data
    logs.value = logRes.data
    outboxJobs.value = outRes.data?.jobs || []
    outboxStats.pending = outRes.data?.pending || 0
    outboxStats.sent = outRes.data?.sent || 0
    outboxStats.failed = outRes.data?.failed || 0
    if (zaloQr.value?.qrImage && !zaloQr.value?.loggedIn) startQrPoll()
  } catch (e) {
    noticeOk.value = false
    notice.value = errMsg(e)
  } finally {
    loading.value = false
  }
}

async function save() {
  saving.value = true
  notice.value = ''
  try {
    await api.put('/admin/bots/config', form)
    noticeOk.value = true
    notice.value = 'Đã lưu cấu hình Bot Đa Kênh và khởi động lại kết nối!'
    await load()
  } catch (e) {
    noticeOk.value = false
    notice.value = errMsg(e)
  } finally {
    saving.value = false
  }
}

async function clearToken(field) {
  form[field].token = ''
  form[field].clearToken = true
  await save()
}

async function testBot(platform, mode) {
  testing.value = platform
  notice.value = ''
  try {
    await api.put('/admin/bots/config', form)
    const field = platform.toLowerCase()
    const chatId = (form[field].adminChatIds || '').split(',')[0].trim()
    const { data } = await api.post('/admin/bots/test', { platform, chatId, mode })
    noticeOk.value = !!data.ok
    notice.value = data.ok
      ? `Đã gửi tin thử (${mode}) qua ${platform} tới ${data.chatId}!`
      : `${platform} lỗi: ${data.error || 'Không gửi được tin'}`
    await load()
  } catch (e) {
    noticeOk.value = false
    notice.value = errMsg(e)
  } finally {
    testing.value = ''
  }
}

async function runSim(presetText) {
  if (typeof presetText === 'string') sim.text = presetText
  if (!sim.text) return
  simLoading.value = true
  try {
    const { data } = await api.post('/admin/bots/simulate', {
      platform: sim.platform,
      chatId: 'sim-' + sim.platform.toLowerCase(),
      asAdmin: sim.asAdmin,
      text: sim.text
    })
    simReply.value = data
    logs.value = (await api.get('/admin/bots/logs')).data
  } catch (e) {
    noticeOk.value = false
    notice.value = errMsg(e)
  } finally {
    simLoading.value = false
  }
}

async function runSimBtn(actionCode) {
  simLoading.value = true
  try {
    const { data } = await api.post('/admin/bots/simulate', {
      platform: sim.platform,
      chatId: 'sim-' + sim.platform.toLowerCase(),
      asAdmin: sim.asAdmin,
      callbackData: actionCode
    })
    simReply.value = data
    logs.value = (await api.get('/admin/bots/logs')).data
  } catch (e) {
    noticeOk.value = false
    notice.value = errMsg(e)
  } finally {
    simLoading.value = false
  }
}

async function unlink(id) {
  await api.delete(`/admin/bots/links/${id}`)
  links.value = links.value.filter(l => l.id !== id)
}

onMounted(load)
onUnmounted(stopQrPoll)
</script>

<style scoped>
.mail-heading { display: flex; justify-content: space-between; align-items: flex-end; gap: 16px; flex-wrap: wrap; margin-bottom: 16px; }
.bot-card h3 { margin: 0; }
.ok-badge { background: rgba(22, 163, 74, .16); color: #16a34a; border-color: rgba(22, 163, 74, .35); }
.ok { color: #16a34a; }
.err { color: var(--danger); }
.zalo-qr-box { padding: 10px; border: 1px dashed var(--border); background: var(--bg-2); margin-bottom: 12px; }
.zalo-acc-row { display: flex; align-items: center; gap: 10px; }
.zalo-ava { width: 40px; height: 40px; border-radius: 50%; object-fit: cover; border: 1px solid var(--border); }
.zalo-qr-wrap { text-align: center; }
.zalo-qr-img { width: 190px; height: 190px; background: #fff; padding: 6px; border: 1px solid var(--border); object-fit: contain; }
.sim-out { margin-top: 12px; padding: 12px; background: var(--bg-2); border: 1px solid var(--border); }
.sim-out pre, .log-pre { white-space: pre-wrap; font: .84rem/1.55 inherit; font-family: inherit; margin: 0; }
.link-row { padding: 8px 0; border-bottom: 1px solid var(--border); gap: 8px; }
.log-list { display: flex; flex-direction: column; gap: 10px; max-height: 440px; overflow-y: auto; }
.log-item { padding: 10px; border: 1px solid var(--border); background: var(--bg-2); }
.log-pre { margin-top: 6px; font-size: .82rem; }
</style>
