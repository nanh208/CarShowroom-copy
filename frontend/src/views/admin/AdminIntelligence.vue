<template>
  <div class="adm-intel">
    <div class="row between" style="margin-bottom:16px">
      <h1>Dự Báo Nhập Hàng &amp; Chống Rủi Ro COD</h1>
      <div class="row gap">
        <button :class="['tab-btn', { on: tab === 'forecast' }]" @click="tab = 'forecast'">Dự báo nhu cầu</button>
        <button :class="['tab-btn', { on: tab === 'fraud' }]" @click="tab = 'fraud'">Kiểm soát rủi ro COD</button>
      </div>
    </div>

    <AdminLoader v-if="loading && !forecast.summary" variant="dashboard" label="Đang phân tích nhu cầu kho & chấm điểm rủi ro COD…" />
    <div v-else-if="loadErr && !forecast.summary" class="card row between" style="border-left:4px solid var(--danger);gap:12px" role="alert">
      <div><b>Không tải được dữ liệu dự báo &amp; rủi ro</b><div class="small muted">{{ loadErr }}</div></div>
      <button class="btn btn-sm btn-primary" @click="load">Thử lại</button>
    </div>
    <transition v-else name="adm-page" mode="out-in">
    <div v-if="tab === 'forecast'" key="forecast">
      <div class="intel-kpis" v-if="forecast.summary">
        <div class="card"><small class="muted">Tổng SKU đang bán</small><h2>{{ forecast.summary.totalSkus }}</h2></div>
        <div class="card"><small class="muted">Cần nhập gấp (CRITICAL)</small><h2 style="color:#dc2626">{{ forecast.summary.criticalSkus }}</h2></div>
        <div class="card"><small class="muted">Sắp chạm ngưỡng (LOW)</small><h2 style="color:#ca8a04">{{ forecast.summary.lowSkus }}</h2></div>
        <div class="card"><small class="muted">Ngân sách nhập đề xuất</small><h2 class="price">{{ vnd(forecast.summary.estimatedReorderBudget) }}</h2></div>
      </div>

      <div class="card" style="overflow-x:auto">
        <table class="table">
          <thead><tr><th>Sản phẩm</th><th>Tồn kho</th><th>Bán 30 ngày</th><th>Tốc độ/ngày</th><th>Còn trụ được</th><th>Mức độ</th><th>Đề xuất nhập</th></tr></thead>
          <tbody>
            <tr v-for="r in forecast.items" :key="r.productId">
              <td><b>{{ r.name }}</b><div class="small muted">{{ r.sku }} · {{ r.type }}</div></td>
              <td><b>{{ r.stock }}</b></td>
              <td>{{ r.sold30d }}</td>
              <td>{{ r.dailyVelocity }}</td>
              <td>
                <div>{{ r.daysOfCover }} ngày</div>
                <div class="adm-meter"><i :class="['adm-meter-fill', r.urgency]" :style="{ width: Math.min(100, Math.round(r.daysOfCover * 100 / 30)) + '%' }" /></div>
              </td>
              <td><span :class="['urg', r.urgency]">{{ r.urgency }}</span></td>
              <td><b>{{ r.recommendedReorderQty > 0 ? `+${r.recommendedReorderQty} cái` : 'Đủ hàng' }}</b></td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <div v-else key="fraud">
      <div class="intel-kpis" v-if="fraud.summary">
        <div class="card"><small class="muted">Đơn đã quét</small><h2>{{ fraud.summary.scanned }}</h2></div>
        <div class="card"><small class="muted">Rủi ro cao (HIGH)</small><h2 style="color:#dc2626">{{ fraud.summary.highRisk }}</h2></div>
        <div class="card"><small class="muted">Rủi ro trung bình</small><h2 style="color:#ca8a04">{{ fraud.summary.mediumRisk }}</h2></div>
        <div class="card"><small class="muted">Đang tạm giữ (HOLD)</small><h2>{{ fraud.summary.onHold }}</h2></div>
      </div>

      <div class="card" style="overflow-x:auto">
        <table class="table">
          <thead><tr><th>Mã đơn</th><th>Khách hàng</th><th>Giá trị &amp; Kênh</th><th>Điểm rủi ro</th><th>Lý do cảnh báo</th><th>Quyết định</th><th>Hành động</th></tr></thead>
          <tbody>
            <tr v-for="o in fraud.items" :key="o.orderId">
              <td><router-link :to="`/admin/orders/${o.orderId}`"><b>{{ o.orderCode }}</b></router-link></td>
              <td>{{ o.buyerName }}<div class="small muted">{{ o.phone }}</div></td>
              <td><b>{{ vnd(o.total) }}</b><div class="small muted">{{ o.paymentMethod }} · {{ o.paymentStatus }}</div></td>
              <td>
                <div :class="['risk-pill', o.riskLevel]">{{ o.riskScore }}/100 · {{ o.riskLevel }}</div>
                <div class="adm-meter"><i :class="['adm-meter-fill', 'risk-' + o.riskLevel]" :style="{ width: Math.min(100, o.riskScore) + '%' }" /></div>
              </td>
              <td>
                <ul class="rlist"><li v-for="(rs, idx) in o.reasons" :key="idx">{{ rs }}</li></ul>
              </td>
              <td><span class="badge">{{ o.decision }}</span></td>
              <td>
                <div class="row gap">
                  <button class="btn btn-sm" :disabled="busyId === o.orderId" @click="decide(o.orderId, 'APPROVED')">{{ busyId === o.orderId ? '…' : 'An toàn' }}</button>
                  <button class="btn btn-sm btn-outline" :disabled="busyId === o.orderId" @click="decide(o.orderId, 'HOLD')">Tạm giữ</button>
                  <button class="btn btn-sm btn-outline" :disabled="busyId === o.orderId" @click="decide(o.orderId, 'REJECTED')">Chặn</button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
    </transition>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import api, { errMsg } from '../../api'
import AdminLoader from '../../components/admin/AdminLoader.vue'
import { toast } from '../../stores/prefs'
import { vnd } from '../../format'

const tab = ref('forecast'), loading = ref(true), loadErr = ref(''), busyId = ref(null), forecast = ref({ summary: null, items: [] }), fraud = ref({ summary: null, items: [] })

async function load() {
  loading.value = true
  loadErr.value = ''
  try {
    const [f1, f2] = await Promise.all([api.get('/admin/intelligence/forecast'), api.get('/admin/intelligence/fraud')])
    forecast.value = f1.data
    fraud.value = f2.data
  } catch (e) { loadErr.value = errMsg(e, 'Không kết nối được máy chủ phân tích') } finally { loading.value = false }
}
async function decide(orderId, decision) {
  busyId.value = orderId
  try {
    await api.patch(`/admin/intelligence/fraud/${orderId}`, { decision, reviewNote: `Đánh dấu ${decision} từ màn hình Risk Guard` })
    toast(`Đã cập nhật kiểm soát đơn #${orderId} -> ${decision}`)
    await load()
  } finally { busyId.value = null }
}
onMounted(load)
</script>

<style scoped>
.tab-btn { padding: 8px 14px; border: 1px solid var(--border); background: var(--surface); color: var(--text); border-radius: 8px; font-weight: 600; cursor: pointer; }
.tab-btn.on { background: var(--primary); border-color: var(--primary); color: #fff; }
.intel-kpis { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 12px; margin-bottom: 16px; }
.intel-kpis h2 { margin: 4px 0 0; }
.urg, .risk-pill { display: inline-block; padding: 3px 8px; border-radius: 6px; font-size: .74rem; font-weight: 800; }
.urg.CRITICAL, .risk-pill.HIGH { background: rgba(220,38,38,.16); color: #dc2626; }
.urg.LOW, .risk-pill.MEDIUM { background: rgba(234,179,8,.18); color: #ca8a04; }
.urg.HEALTHY, .risk-pill.LOW { background: rgba(22,163,74,.16); color: #16a34a; }
.urg.OVERSTOCK { background: var(--bg-2); color: var(--muted); }
.adm-meter { width: 100%; min-width: 82px; height: 5px; border-radius: 999px; background: var(--bg-2); margin-top: 6px; overflow: hidden; }
.adm-meter-fill { display: block; height: 100%; border-radius: 999px; }
.adm-meter-fill.CRITICAL, .adm-meter-fill.risk-HIGH { background: #dc2626; }
.adm-meter-fill.LOW, .adm-meter-fill.risk-MEDIUM { background: #eab308; }
.adm-meter-fill.HEALTHY, .adm-meter-fill.OVERSTOCK, .adm-meter-fill.risk-LOW { background: #16a34a; }
.rlist { margin: 0; padding-left: 16px; font-size: .78rem; }
</style>
