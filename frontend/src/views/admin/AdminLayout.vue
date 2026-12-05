<template>
  <div :class="['admin', { mini: collapsed }]">
    <div v-if="navigating || apiPending > 0" class="admin-top-loader" aria-hidden="true" />
    <transition name="adm-fade"><div v-if="drawer" class="scrim" @click="drawer = false" /></transition>
    <aside :class="['side', { open: drawer }]" aria-label="Menu quản trị">
      <div class="side-top">
        <router-link to="/" class="logo brand-crest-admin"><img src="/images/logo-mark.png" alt="Ares Toys" /><span class="lbl"><b>Ares</b> <em>Toys</em></span></router-link>
        <button class="collapse" :aria-label="collapsed ? 'Mở rộng menu' : 'Thu gọn menu'" :title="collapsed ? 'Mở rộng' : 'Thu gọn'" @click="collapsed = !collapsed">{{ collapsed ? '»' : '«' }}</button>
      </div>
      <nav>
        <router-link v-for="m in menu" :key="m.to" :to="m.to" :exact-active-class="m.exact ? 'on' : ''" :active-class="m.exact ? '' : 'on'" :title="collapsed ? m.label : null"><svg viewBox="0 0 24 24" aria-hidden="true"><path :d="m.d"/></svg><span class="lbl">{{ m.label }}</span></router-link>
      </nav>
      <div class="foot">
        <div class="admin-user-row lbl">
          <div class="admin-avatar">
            <img v-if="auth.user?.avatarUrl" :src="auth.user.avatarUrl" alt="" />
            <span v-else>{{ (auth.user?.fullName || '?').split(' ').pop()[0] }}</span>
          </div>
          <div class="admin-user-info">
            <b>{{ auth.user?.fullName }}</b>
            <small class="muted">{{ auth.user?.role }}</small>
          </div>
        </div>
        <router-link v-if="auth.isAdmin" to="/admin/appearance" class="small lbl">Giao diện toàn site</router-link>
        <router-link to="/about" class="small lbl">Trang giới thiệu ↗</router-link>
        <router-link to="/" class="small lbl">← Về cửa hàng</router-link>
        <a href="#" class="small lbl" @click.prevent="logout">Đăng xuất</a>
      </div>
    </aside>
    <div class="main">
      <header class="topbar">
        <button class="burger" aria-label="Mở menu" @click="drawer = true"><i /><i /><i /></button>
        <button class="kbtn" @click="pal?.toggle()"><svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.2" aria-hidden="true"><circle cx="11" cy="11" r="7"/><path d="m20 20-3.5-3.5"/></svg><span>Tìm nhanh…</span><kbd>Ctrl K</kbd></button>
        <div v-if="apiPending > 0" class="adm-sync-pill" role="status" aria-live="polite">
          <i class="adm-sync-dot" aria-hidden="true" />
          <span class="adm-eq" aria-hidden="true"><i /><i /><i /></span>
          <span>Đang đồng bộ…</span>
        </div>
        <div v-else class="adm-live-pill" title="Kết nối trực tiếp tới máy chủ ARES & SQL Server">
          <i class="adm-live-led" aria-hidden="true" />
          <span>Trực tuyến</span>
          <time class="adm-clock">{{ clockStr }}</time>
        </div>
        <div v-if="hrLoaded" class="shiftwrap">
          <button type="button" :class="['adm-shift-pill', { active: !!hrState.activeShift, done: hrState.checkedInToday && !hrState.activeShift }]" @click="shiftPop = !shiftPop">
            <i class="adm-shift-dot" aria-hidden="true" />
            <span v-if="hrState.activeShift">Đang trực · {{ elapsedShiftStr }}</span>
            <span v-else-if="hrState.checkedInToday">Đã chốt ca hôm nay</span>
            <span v-else>Chưa chấm công</span>
          </button>
          <transition name="adm-pop">
            <div v-if="shiftPop" class="shift-pop card">
              <div class="row between" style="margin-bottom:8px">
                <b>Trạng thái ca làm việc</b>
                <span class="small muted">{{ hrState.today }}</span>
              </div>
              <div v-if="hrState.activeShift" class="shift-pop-info">
                <p class="small">Ca: <b>{{ shiftLabel(hrState.activeShift.shiftType) }}</b> · {{ hrState.activeShift.workMode }}</p>
                <p class="small">Giờ vào: <b>{{ fmtTime(hrState.activeShift.checkInAt) }}</b> · Thời lượng: <b>{{ elapsedShiftStr }}</b></p>
                <p v-if="hrState.activeShift.lateMinutes > 0" class="small" style="color:var(--danger)">Đi trễ: {{ hrState.activeShift.lateMinutes }} phút</p>
                <p class="small muted" style="margin-top:4px">Thực lĩnh dự kiến tháng này: <b style="color:var(--accent)">{{ fmtMoney(hrState.monthSummary?.netSalary) }}</b></p>
                <div class="row" style="gap:8px;margin-top:10px">
                  <button type="button" class="btn btn-sm btn-primary" :disabled="hrBusy" @click="quickCheckOut">
                    {{ hrBusy ? 'Đang chốt ca…' : 'Chấm công ra ca' }}
                  </button>
                  <router-link to="/admin/attendance" class="btn btn-sm btn-outline" @click="shiftPop = false">Bảng công</router-link>
                </div>
              </div>
              <div v-else class="shift-pop-info">
                <p class="small">Bạn đã hoàn thành ca chấm công hôm nay.</p>
                <p class="small muted">Công tích luỹ tháng: <b>{{ hrState.monthSummary?.workedDays || 0 }}/{{ hrState.monthSummary?.standardDays || 26 }}</b> · Thực lĩnh: <b style="color:var(--accent)">{{ fmtMoney(hrState.monthSummary?.netSalary) }}</b></p>
                <div class="row" style="gap:8px;margin-top:10px">
                  <router-link to="/admin/attendance" class="btn btn-sm btn-primary" @click="shiftPop = false">Mở Chấm công &amp; Lương</router-link>
                </div>
              </div>
            </div>
          </transition>
        </div>
        <div class="bellwrap">
          <button :class="['bell', { 'has-unread': unread > 0 }]" :aria-label="`Thông báo (${unread} chưa đọc)`" @click="toggleBell"><svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><path d="M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9M13.7 21a2 2 0 0 1-3.4 0"/></svg><b v-if="unread" class="cnt">{{ unread }}</b></button>
          <transition name="adm-pop">
            <div v-if="bell" class="npanel">
              <div class="nh"><b>Thông báo</b><button v-if="unread" class="lnk" @click="readAll">Đánh dấu đã đọc</button></div>
              <div v-if="!notes.length" class="none">Chưa có thông báo.</div>
              <router-link v-for="n in notes" :key="n.id" :to="n.link || '/admin'" :class="['ni', { unread: !n.read }]" @click="bell = false"><b>{{ n.title }}</b><small>{{ n.body }}</small></router-link>
            </div>
          </transition>
        </div>
      </header>
      <main :class="['content', { 'pos-content-mode': route.path === '/admin/pos' }]">
        <div v-if="denied" class="card"><h1>Không có quyền</h1><p class="muted">Tài khoản nhân viên chưa được cấp quyền truy cập mục này. Liên hệ quản trị viên.</p></div>
        <div v-else-if="!hrLoaded" class="card"><p class="muted small">Đang kiểm tra trạng thái chấm công…</p></div>
        <div v-else-if="!hrState.checkedInToday" class="card"><p class="muted small">Vui lòng xác nhận chấm công đầu ca để mở bảng điều khiển.</p></div>
        <router-view v-else v-slot="{ Component, route: r }">
          <transition name="adm-page" mode="out-in">
            <component :is="Component" :key="r.path" />
          </transition>
        </router-view>
      </main>
    </div>
    <CommandPalette ref="pal" :pages="menu" />

    <!-- CỔNG CHẤM CÔNG BẮT BUỘC KHI VÀO TRANG QUẢN LÝ -->
    <div v-if="hrLoaded && !hrState.checkedInToday" class="hr-gate-backdrop" role="dialog" aria-modal="true" aria-labelledby="hr-gate-title">
      <div class="hr-gate-card card">
        <div class="hr-gate-head">
          <div class="hr-gate-badge">BẮT BUỘC ĐẦU CA</div>
          <time class="hr-gate-clock">{{ clockStr }}</time>
        </div>
        <h2 id="hr-gate-title">Chấm công vào ca để bắt đầu làm việc</h2>
        <p class="muted small">Hệ thống yêu cầu nhân sự &amp; quản lý xác nhận chấm công mỗi ngày trước khi truy cập khu vực quản trị.</p>

        <div class="hr-gate-user">
          <div class="admin-avatar">
            <img v-if="auth.user?.avatarUrl" :src="auth.user.avatarUrl" alt="" />
            <span v-else>{{ (auth.user?.fullName || '?').split(' ').pop()[0] }}</span>
          </div>
          <div>
            <b>{{ auth.user?.fullName }}</b>
            <div class="small muted">{{ auth.user?.staffCode || ('NV-' + auth.user?.id) }} · {{ auth.user?.department || auth.user?.role }} · {{ todayLabel }}</div>
          </div>
        </div>

        <form @submit.prevent="submitMandatoryCheckIn" class="hr-gate-form">
          <div class="hr-gate-grid">
            <label class="hr-field">
              <span>Ca làm việc</span>
              <select v-model="gateForm.shiftType" class="input">
                <option v-for="s in hrState.shiftDefinitions" :key="s.code" :value="s.code">{{ s.label }}</option>
              </select>
            </label>
            <label class="hr-field">
              <span>Khu vực làm việc</span>
              <select v-model="gateForm.workMode" class="input">
                <option value="SHOWROOM">Tại Showroom / Quầy bán</option>
                <option value="WAREHOUSE">Tại Kho hàng &amp; Đóng gói</option>
                <option value="ONLINE_SUPPORT">Trực Online / Điều phối đơn</option>
              </select>
            </label>
          </div>
          <label class="hr-field">
            <span>Ghi chú đầu ca (tuỳ chọn)</span>
            <input v-model.trim="gateForm.note" class="input" placeholder="Ví dụ: Có mặt đúng giờ, kiểm két đầu ca..." />
          </label>
          <p v-if="gateErr" class="alert alert-error small">{{ gateErr }}</p>
          <button type="submit" class="btn btn-primary hr-gate-submit" :disabled="hrBusy">
            {{ hrBusy ? 'Đang ghi nhận chấm công…' : 'Xác nhận Chấm công vào ca' }}
          </button>
        </form>

        <div class="hr-gate-foot">
          <router-link to="/" class="small">← Về trang cửa hàng</router-link>
          <a href="#" class="small" @click.prevent="logout">Đăng xuất tài khoản khác</a>
        </div>
      </div>
    </div>
  </div>
</template>
<script setup>
import { ref, computed, watch, onMounted, onUnmounted } from 'vue'
import CommandPalette from '../../components/CommandPalette.vue'
import { useRouter, useRoute } from 'vue-router'
import { useAuth } from '../../stores/auth'
import api, { apiPending } from '../../api'
const auth = useAuth(), router = useRouter(), route = useRoute()
const navigating = ref(false)
const fmtClock = () => new Date().toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit', second: '2-digit', hour12: false })
const clockStr = ref(fmtClock())
let stopBeforeResolve, stopAfterEach, clockTimer
const ALL = [{to:'/admin/media-layout',label:'Chỉnh ảnh giao diện',d:'M3 3h18v18H3zM3 16l5-5 5 5 4-4 4 4M8 7h.01',admin:true},{to:'/admin',label:'Tổng quan',d:'M3 13h8V3H3zm10 8h8V11h-8zM3 21h8v-6H3zm10-18v6h8V3z',exact:true},{to:'/admin/attendance',label:'Chấm công & Lương thưởng',d:'M8 2v4m8-4v4M3 10h18M5 4h14v18H5zM12 14v4m-2-2h4'},{to:'/admin/pos',key:'pos',label:'Bán tại quầy (POS)',d:'M3 3h18v18H3z M8 12h8M8 8h8M8 16h4'},{to:'/admin/sales-channels',key:'analytics',label:'Sản lượng On & Off',d:'M3 3v18h18M7 16l4-4 4 4 6-7'},{to:'/admin/intelligence',key:'analytics',label:'Dự báo & Rủi ro COD',d:'M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z'},{to:'/admin/products',key:'products',label:'Sản phẩm',d:'M5 17h14l-1.5-6.5A2 2 0 0 0 15.6 9H8.4a2 2 0 0 0-1.9 1.5zM7 17v2m10-2v2'},{to:'/admin/trade',key:'trade',label:'Sàn giao lưu & Ký gửi',d:'M4 7h15l-4-4M20 17H5l4 4'},{to:'/admin/journal',key:'journal',label:'Tạp chí & Blog CMS',d:'M4 4h16v16H4zM8 8h8M8 12h8M8 16h5'},{to:'/admin/workshop',key:'workshop',label:'Xưởng dịch vụ RC',d:'M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z'},{to:'/admin/media',key:'products',label:'Thư viện ảnh',d:'M4 5h16a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zm0 12h16l-4.5-6-3.5 4.5-2.5-3zM8 9a1.5 1.5 0 1 0 0-3 1.5 1.5 0 0 0 0 3z'},{to:'/admin/catalog',key:'catalog',label:'Danh mục & hãng',d:'M4 4h7v7H4zm9 0h7v7h-7zM4 13h7v7H4zm9 0h7v7h-7z'},{to:'/admin/inventory',key:'inventory',label:'Kho hàng',d:'M3 7l9-4 9 4v10l-9 4-9-4zM3 7l9 4 9-4M12 11v10'},{to:'/admin/orders',key:'orders',label:'Đơn hàng',d:'M6 2h12v20l-3-2-3 2-3-2-3 2zM9 7h6M9 11h6M9 15h4'},{to:'/admin/purchasing',key:'purchasing',label:'Nhập hàng & gợi ý',d:'M3 3h2l2.4 11.2a2 2 0 0 0 2 1.6h7.7a2 2 0 0 0 2-1.5L21 8H6M12 3v6m-3-3h6'},{to:'/admin/preorders',key:'preorders',label:'Đặt trước',d:'M8 2v4m8-4v4M3 10h18M5 4h14v18H5zM9 15l2 2 4-4'},{to:'/admin/returns',key:'returns',label:'Đổi trả / hoàn tiền',d:'M3 12a9 9 0 1 0 3-6.7L3 8M3 3v5h5'},{to:'/admin/customers',key:'customers',label:'Khách hàng',d:'M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8'},{to:'/admin/staff',key:'staff',label:'Quản lý nhân viên',d:'M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8M23 21v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75',admin:true},{to:'/admin/staff-debts',key:'staff-debts',label:'Công nợ nhân viên',d:'M17 9V7a2 2 0 0 0-2-2H5a2 2 0 0 0-2 2v6a2 2 0 0 0 2 2h2m2 4h10a2 2 0 0 0 2-2v-6a2 2 0 0 0-2-2H9a2 2 0 0 0-2 2v6a2 2 0 0 0 2 2zm7-5a2 2 0 1 1-4 0 2 2 0 0 1 4 0z'},{to:'/admin/segments',key:'segments',label:'Phân khúc khách',d:'M21 12a9 9 0 1 1-9-9v9z M12 3a9 9 0 0 1 9 9h-9z'},{to:'/admin/carts',key:'carts',label:'Giỏ bị bỏ quên',d:'M3 4h2l2.4 11.2a2 2 0 0 0 2 1.6h7.7a2 2 0 0 0 2-1.5L21 8H6M10 20h.01M17 20h.01M13 11l3-3m0 3-3-3'},{to:'/admin/promotions',key:'promotions',label:'Voucher',d:'M20 12v9H4v-9M2 7h20v5H2zm10 14V7'},{to:'/admin/flash-sales',key:'flash-sales',label:'Flash sale',d:'M13 2 3 14h9l-1 8 10-12h-9z'},{to:'/admin/bundles',key:'bundles',label:'Combo & thẻ quà',d:'M20 12v9H4v-9M2 7h20v5H2zm10 14V7M12 7H7.5a2.5 2.5 0 1 1 0-5C11 2 12 7 12 7zm0 0h4.5a2.5 2.5 0 1 0 0-5C13 2 12 7 12 7z'},{to:'/admin/banners',key:'banners',label:'Banner & lịch',d:'M3 5h18v14H3zM3 15l5-5 4 4 3-3 6 6'},{to:'/admin/collections',key:'collections',label:'Bộ sưu tập',d:'M4 4h16v4H4zM6 8v12h12V8M10 12h4'},{to:'/admin/broadcast',key:'broadcast',label:'Gửi thông báo',d:'M3 11v2a2 2 0 0 0 2 2h1l4 4V5L6 9H5a2 2 0 0 0-2 2zm13-3a5 5 0 0 1 0 8'},{to:'/admin/home-layout',key:'home-layout',label:'Bố cục trang chủ',d:'M3 3h18v6H3zM3 13h8v8H3zM15 13h6v8h-6z'},{to:'/admin/auctions',key:'auctions',label:'Đấu giá hàng hiếm',d:'m14 13-8.5 8.5a2.1 2.1 0 0 1-3-3L11 10m5 6 6-6m-14-2 6-6m-3 3 8 8'},{to:'/admin/reviews',key:'reviews',label:'Đánh giá',d:'m12 2 3.1 6.3 6.9 1-5 4.9 1.2 6.8L12 17.8 5.8 21l1.2-6.8-5-4.9 6.9-1z'},{to:'/admin/questions',key:'questions',label:'Hỏi đáp',d:'M9 9a3 3 0 1 1 4 2.8c-.6.3-1 .9-1 1.6V15m0 3h.01M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20'},{to:'/admin/tickets',key:'tickets',label:'Phiếu hỗ trợ',d:'M4 4h16v12H8l-4 4zM8 9h8M8 12h5'},{to:'/admin/chatbot',key:'chatbot',label:'Trợ lý ảo (chatbot)',d:'M12 2v3M5 8h14v11H5zM9 13h.01M15 13h.01M9 16h6'},{to:'/admin/chat',key:'chat',label:'Live chat',d:'M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z'},{to:'/admin/analytics',key:'analytics',label:'Doanh số theo nhóm',d:'M3 3v18h18M7 15v3m4-7v7m4-10v10m4-6v6'},{to:'/admin/emails',key:'emails',label:'Hộp thư đi',d:'M4 4h16v16H4zM4 6l8 7 8-7'},{to:'/admin/bots',label:'Bot Zalo · Tele · Discord',d:'M12 2a4 4 0 0 1 4 4v2h2a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2h-3l-3 3-3-3H6a2 2 0 0 1-2-2v-6a2 2 0 0 1 2-2h2V6a4 4 0 0 1 4-4z',admin:true},{to:'/admin/reports',label:'Báo cáo CSV',d:'M14 2H6v20h12V6zM14 2v4h4M8 13h8M8 17h8',admin:true},{to:'/admin/audit',label:'Nhật ký thao tác',d:'M12 8v4l3 2M3 12a9 9 0 1 0 18 0 9 9 0 0 0-18 0',admin:true},{to:'/admin/jobs',label:'Tác vụ nền',d:'M12 8v4l3 2M12 2a10 10 0 1 0 10 10',admin:true},{to:'/admin/appearance',label:'Giao diện',d:'M12 3a9 9 0 1 0 0 18c1 0 1.5-.8 1.5-1.6 0-.9-.7-1.4-.7-2.3 0-1 .8-1.6 1.8-1.6H17a4 4 0 0 0 4-4c0-4.6-4-8.5-9-8.5zM7.5 12h.01M10 7.5h.01M15 7.5h.01',admin:true},{to:'/admin/permissions',label:'Phân quyền nhân viên',d:'M12 2 4 5v6c0 5 3.5 9 8 11 4.5-2 8-6 8-11V5zM9 12l2 2 4-4',admin:true}]
const allowed = ref(null)
const menu = computed(() => ALL.filter(m => (!m.admin || auth.isAdmin) && (auth.isAdmin || !m.key || !allowed.value || allowed.value.includes(m.key))))
const denied = computed(() => { if (auth.isAdmin || !allowed.value) return false; const m = ALL.find(x => x.key && route.path.startsWith(x.to)); return !!m && !allowed.value.includes(m.key) })
const collapsed = ref(localStorage.getItem('adminMini') === '1'), drawer = ref(false)
watch(collapsed, v => localStorage.setItem('adminMini', v ? '1' : '0'))
watch(() => route.fullPath, () => { drawer.value = false })
const pal = ref()
// Thông báo cho nhân viên (tồn kho thấp, …)
const bell = ref(false), notes = ref([]), unread = ref(0)
let poll
const loadNotes = async (force = false) => { if (!force && document.hidden) return; try { const r = await api.get('/account/notifications'); notes.value = r.data.items.slice(0, 15); unread.value = r.data.unread } catch {} }
const toggleBell = () => { bell.value = !bell.value; if (bell.value) loadNotes(true) }
const readAll = async () => { await api.post('/account/notifications/read'); notes.value.forEach(n => (n.read = true)); unread.value = 0 }
// Trạng thái chấm công bắt buộc đầu ca
const hrLoaded = ref(false), hrBusy = ref(false), shiftPop = ref(false), gateErr = ref('')
const hrState = ref({ today: '', checkedInToday: true, activeShift: null, todayShifts: [], monthSummary: null, shiftDefinitions: [] })
const gateForm = ref({ shiftType: 'FULL_DAY', workMode: 'SHOWROOM', note: '' })
const nowTick = ref(Date.now())
const todayLabel = computed(() => new Date().toLocaleDateString('vi-VN', { weekday: 'long', day: '2-digit', month: '2-digit', year: 'numeric' }))
const SHIFT_LABELS = { FULL_DAY: 'Ca hành chính', MORNING: 'Ca sáng', AFTERNOON: 'Ca chiều', EVENING: 'Ca tối' }
const shiftLabel = c => SHIFT_LABELS[c] || c || 'Ca hành chính'
const fmtTime = iso => { try { return iso ? new Date(iso).toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit' }) : '--:--' } catch { return '--:--' } }
const fmtMoney = n => Number(n || 0).toLocaleString('vi-VN') + 'đ'
const elapsedShiftStr = computed(() => {
  const act = hrState.value?.activeShift
  if (!act?.checkInAt) return '00:00:00'
  const diff = Math.max(0, Math.floor((nowTick.value - new Date(act.checkInAt).getTime()) / 1000))
  const h = String(Math.floor(diff / 3600)).padStart(2, '0')
  const m = String(Math.floor((diff % 3600) / 60)).padStart(2, '0')
  const s = String(diff % 60).padStart(2, '0')
  return `${h}:${m}:${s}`
})
const loadHrMe = async () => {
  try {
    const { data } = await api.get('/admin/hr/me')
    hrState.value = data
    if (!gateForm.value.shiftType && data.shiftDefinitions?.length) gateForm.value.shiftType = data.shiftDefinitions[0].code
  } catch {}
  hrLoaded.value = true
}
const submitMandatoryCheckIn = async () => {
  hrBusy.value = true
  gateErr.value = ''
  try {
    await api.post('/admin/hr/me/check-in', gateForm.value)
    await loadHrMe()
    window.dispatchEvent(new CustomEvent('ares-attendance-updated'))
  } catch (e) {
    gateErr.value = e.response?.data?.message || e.message || 'Không thể chấm công'
  } finally {
    hrBusy.value = false
  }
}
const quickCheckOut = async () => {
  hrBusy.value = true
  try {
    await api.post('/admin/hr/me/check-out', { checkoutNote: 'Chốt ca trên thanh điều hướng' })
    shiftPop.value = false
    await loadHrMe()
    window.dispatchEvent(new CustomEvent('ares-attendance-updated'))
  } catch (e) {
    gateErr.value = e.response?.data?.message || e.message || 'Không thể chốt ca'
  } finally {
    hrBusy.value = false
  }
}
const outside = e => {
  if (bell.value && !e.target.closest('.bellwrap')) bell.value = false
  if (shiftPop.value && !e.target.closest('.shiftwrap')) shiftPop.value = false
}
onMounted(async () => {
  stopBeforeResolve = router.beforeResolve((to, from) => { if (to.path !== from.path) navigating.value = true })
  stopAfterEach = router.afterEach(() => { navigating.value = false })
  clockTimer = setInterval(() => { clockStr.value = fmtClock(); nowTick.value = Date.now() }, 1000)
  window.addEventListener('ares-attendance-updated', loadHrMe)
  loadHrMe()
  loadNotes(); poll = setInterval(loadNotes, 30000); document.addEventListener('click', outside)
  if (!auth.isAdmin) try { allowed.value = (await api.get('/admin/permissions')).data.staff } catch {}
})
onUnmounted(() => {
  stopBeforeResolve?.(); stopAfterEach?.()
  window.removeEventListener('ares-attendance-updated', loadHrMe)
  clearInterval(clockTimer); clearInterval(poll); document.removeEventListener('click', outside)
})
const logout = () => { auth.logout(); router.push('/login') }
</script>
<style scoped>
.admin { display: flex; min-height: 100vh; background: var(--bg); }
.side { width: 248px; flex-shrink: 0; background: var(--surface); border-right: 1px solid var(--border); padding: 18px 12px; overflow-y: auto; overscroll-behavior: contain; display: flex; flex-direction: column; position: sticky; top: 0; height: 100vh; transition: width .2s ease-out; }
.side-top { display: flex; align-items: center; justify-content: space-between; margin: 0 4px 18px 8px; }
.logo { display: inline-flex; align-items: center; gap: 8px; color: var(--text); font-family: 'Oswald', 'Be Vietnam Pro', sans-serif; font-size: 1.18rem; font-weight: 700; letter-spacing: .01em; white-space: nowrap; overflow: hidden; text-decoration: none; }
.logo img { height: 28px; width: auto; object-fit: contain; flex-shrink: 0; display: block; }
.logo b { color: #f05a1a; font-weight: 700; }
.logo em { font-style: normal; color: var(--text); font-weight: 700; }
.collapse { width: 30px; height: 30px; border: 1px solid var(--border); background: none; color: var(--text); cursor: pointer; flex-shrink: 0; }
nav a { display: flex; align-items: center; gap: 12px; color: var(--text-2); padding: 9px 12px; margin-bottom: 2px; font-size: .92rem; font-weight: 500; position: relative; white-space: nowrap; }
nav svg { width: 20px; height: 20px; flex-shrink: 0; fill: none; stroke: currentColor; stroke-width: 1.8; stroke-linecap: round; stroke-linejoin: round; }
nav a:hover { background: rgba(0,0,0,.05); color: var(--text); }
nav a.on { background: var(--bronze-soft); color: var(--text); } nav a.on svg { color: var(--accent); }
nav a.on::before { content: ''; position: absolute; left: -12px; top: 8px; bottom: 8px; width: 3px; background: var(--accent); }
.foot { margin-top: auto; display: flex; flex-direction: column; gap: 8px; padding: 14px 8px 4px; border-top: 1px solid var(--border); }
.admin-user-row { display: flex; align-items: center; gap: 10px; margin-bottom: 4px; }
.admin-avatar { width: 34px; height: 34px; border-radius: 50%; background: var(--accent); color: #fff; display: flex; align-items: center; justify-content: center; font-weight: 800; overflow: hidden; flex-shrink: 0; border: 1.5px solid var(--border); }
.admin-avatar img { width: 100%; height: 100%; object-fit: cover; }
.admin-user-info { display: flex; flex-direction: column; min-width: 0; line-height: 1.25; }
.admin-user-info b { font-size: .88rem; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.admin-user-info small { font-size: .75rem; }
.foot a { color: var(--muted); } .foot a:hover { color: var(--text); }
.mini .side { width: 68px; } .mini .lbl, .mini .logo span { display: none; } .mini .side-top { flex-direction: column; gap: 10px; margin-left: 4px; } .mini nav a { justify-content: center; padding: 10px 0; }
.main { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.topbar { position: sticky; top: 0; z-index: 30; display: flex; align-items: center; gap: 10px; height: 56px; padding: 0 clamp(14px, 3vw, 40px); background: var(--surface); border-bottom: 1px solid var(--border); }
.burger { display: none; width: 40px; height: 40px; border: none; background: none; flex-direction: column; justify-content: center; align-items: center; gap: 5px; cursor: pointer; color: var(--text); }
.burger i { width: 20px; height: 2px; background: currentColor; }
.kbtn { display: flex; align-items: center; gap: 8px; height: 38px; padding: 0 12px; width: min(420px, 100%); border: 1px solid var(--border); background: var(--bg); color: var(--muted); font: 500 .88rem 'Be Vietnam Pro', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; cursor: pointer; }
.kbtn span { flex: 1; text-align: left; } .kbtn kbd { font: 600 .68rem ui-monospace, monospace; padding: 2px 6px; border: 1px solid var(--border); background: var(--surface); }
.bellwrap { position: relative; margin-left: auto; display: flex; align-items: center; }
.adm-sync-pill, .adm-live-pill { display: inline-flex; align-items: center; gap: 7px; padding: 5px 11px; border-radius: 999px; background: var(--bronze-soft); color: var(--text); font-size: .76rem; font-weight: 600; white-space: nowrap; margin-left: 8px; animation: adm-fade-up .18s ease-out both; }
.adm-live-pill { background: var(--bg-2); border: 1px solid var(--border); color: var(--text-2); }
.adm-live-led { width: 8px; height: 8px; border-radius: 50%; background: #22c55e; animation: adm-led-pulse 2.4s ease-in-out infinite; flex-shrink: 0; }
.adm-clock { font-family: ui-monospace, monospace; font-size: .74rem; color: var(--muted); }
.adm-sync-dot { width: 12px; height: 12px; border-radius: 50%; border: 2px solid var(--border); border-top-color: var(--accent); animation: spin .75s linear infinite; flex-shrink: 0; }
@media (max-width: 640px) { .adm-live-pill { display: none; } }
.bell { position: relative; width: 40px; height: 40px; border: none; background: none; color: var(--text); cursor: pointer; display: grid; place-items: center; }
.cnt { position: absolute; top: 2px; right: 0; min-width: 18px; height: 18px; padding: 0 4px; border-radius: 9px; background: var(--danger); color: #fff; font-size: .66rem; display: grid; place-items: center; }
.npanel { position: absolute; right: 0; top: 46px; width: min(360px, calc(100vw - 24px)); max-height: 440px; overflow-y: auto; background: var(--surface); border: 1px solid var(--border); box-shadow: 0 24px 48px -12px rgba(0,0,0,.3); z-index: 60; }
.nh { display: flex; justify-content: space-between; padding: 12px 14px; border-bottom: 1px solid var(--border); position: sticky; top: 0; background: var(--surface); }
.lnk { background: none; border: none; color: var(--accent); font: 600 .8rem inherit; font-family: inherit; cursor: pointer; }
.ni { display: block; padding: 10px 14px; border-bottom: 1px solid var(--border); color: var(--text); } .ni.unread { background: var(--bronze-soft); } .ni b { display: block; font-size: .86rem; } .ni small { color: var(--muted); }
.none { padding: 16px; color: var(--muted); }
.content { flex: 1; padding: clamp(16px, 3vw, 40px) clamp(14px, 3vw, 44px); min-width: 0; }
.content.pos-content-mode { padding: 0 !important; overflow: hidden; height: calc(100vh - 56px); display: flex; flex-direction: column; }
.scrim { display: none; }
:deep(.card) { padding: clamp(14px, 2vw, 24px); }
:deep(h1) { font-size: clamp(1.5rem, 1.1rem + 1.6vw, 2rem); font-weight: 800; letter-spacing: -.02em; margin-bottom: clamp(16px, 2.5vw, 32px); }
@media (max-width: 899px) {
  .side { position: fixed; z-index: 200; left: 0; top: 0; bottom: 0; width: min(280px, 84vw) !important; transform: translateX(-100%); transition: transform .22s ease-out; box-shadow: 12px 0 40px rgba(0,0,0,.25); }
  .side.open { transform: none; } .mini .lbl, .mini .logo span { display: initial; } .mini nav a { justify-content: flex-start; padding: 9px 12px; }
  .collapse { display: none; } .burger { display: flex; }
  .scrim { display: block; position: fixed; inset: 0; z-index: 190; background: rgba(0,0,0,.4); }
  .kbtn kbd { display: none; }
  :deep(.row.between) { flex-wrap: wrap; gap: 10px; }
  :deep(.row.between > .input) { max-width: 100% !important; width: 100%; }
}
@media (prefers-reduced-motion: reduce) { .side { transition: none; } }
.shiftwrap { position: relative; margin-left: 8px; }
.adm-shift-pill { display: inline-flex; align-items: center; gap: 7px; height: 32px; padding: 0 12px; border-radius: 999px; border: 1px solid var(--border); background: var(--bg-2); color: var(--text); font-size: .78rem; font-weight: 600; cursor: pointer; white-space: nowrap; }
.adm-shift-pill.active { border-color: rgba(34, 197, 94, .45); background: rgba(34, 197, 94, .1); }
.adm-shift-dot { width: 8px; height: 8px; border-radius: 50%; background: var(--muted); }
.adm-shift-pill.active .adm-shift-dot { background: #22c55e; animation: adm-led-pulse 2s infinite; }
.adm-shift-pill.done .adm-shift-dot { background: #3b82f6; }
.shift-pop { position: absolute; right: 0; top: 42px; width: min(330px, calc(100vw - 24px)); background: var(--surface); border: 1px solid var(--border); box-shadow: 0 24px 48px -12px rgba(0,0,0,.35); z-index: 65; }
.hr-gate-backdrop { position: fixed; inset: 0; z-index: 950; background: rgba(10, 12, 18, .76); backdrop-filter: blur(8px); display: flex; align-items: center; justify-content: center; padding: 16px; }
.hr-gate-card { width: min(520px, 100%); background: var(--surface); color: var(--text); border: 1px solid var(--border); box-shadow: 0 28px 70px rgba(0,0,0,.45); display: flex; flex-direction: column; gap: 14px; }
.hr-gate-head { display: flex; align-items: center; justify-content: space-between; }
.hr-gate-badge { padding: 4px 10px; border-radius: 999px; background: var(--bronze-soft); color: var(--accent); font-size: .74rem; font-weight: 800; letter-spacing: .04em; }
.hr-gate-clock { font-family: ui-monospace, monospace; font-size: 1rem; font-weight: 700; color: var(--text); }
.hr-gate-card h2 { margin: 0; font-size: 1.35rem; font-weight: 800; }
.hr-gate-user { display: flex; align-items: center; gap: 12px; padding: 10px 12px; border-radius: 10px; background: var(--bg-2); border: 1px solid var(--border); }
.hr-gate-form { display: flex; flex-direction: column; gap: 12px; }
.hr-gate-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(190px, 1fr)); gap: 10px; }
.hr-field { display: flex; flex-direction: column; gap: 5px; font-size: .85rem; font-weight: 600; }
.hr-gate-submit { width: 100%; padding: 11px 16px; font-size: .95rem; font-weight: 700; }
.hr-gate-foot { display: flex; justify-content: space-between; padding-top: 8px; border-top: 1px solid var(--border); }
.hr-gate-foot a { color: var(--muted); }
.hr-gate-foot a:hover { color: var(--text); }
</style>
