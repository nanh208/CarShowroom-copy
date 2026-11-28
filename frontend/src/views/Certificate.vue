<template>
  <div class="container page cert-page">
    <div v-if="err" class="card"><h2>{{ err }}</h2><router-link to="/workshop" class="btn btn-outline">← Quay lại Xưởng &amp; Tra cứu</router-link></div>
    <div v-else-if="c" class="card cert-card">
      <div class="cert-border">
        <header class="cert-head">
          <div>
            <span class="cert-kick">ARES TOYS · DIGITAL AUTHENTICITY SEAL</span>
            <h1>Chứng Nhận Chính Hãng &amp; Bảo Hành Điện Tử</h1>
            <p class="muted">Mã chứng nhận: <b>{{ c.certificateId }}</b> · Mã đơn: <b>{{ c.orderCode }}</b></p>
          </div>
          <img :src="qrUrl" alt="QR Xác thực chứng nhận" class="cert-qr" />
        </header>

        <div :class="['cert-status', c.eligible ? 'ok' : 'wait']">
          {{ c.eligible ? '✓ ' : '⏳ ' }}{{ c.statusLabel }}
        </div>

        <div class="cert-meta">
          <div><small>Chủ sở hữu</small><b>{{ c.ownerName }}</b></div>
          <div><small>Ngày cấp</small><b>{{ c.issuedDate }}</b></div>
          <div><small>Giá trị đơn</small><b>{{ vnd(c.totalValue) }}</b></div>
          <div><small>Mã băm xác thực (SHA-256)</small><code>{{ c.sealHash }}</code></div>
        </div>

        <h3>Danh mục sản phẩm được bảo chứng</h3>
        <div class="cert-items">
          <div v-for="it in c.items" :key="it.productName + it.variantName" class="cert-item">
            <img :src="it.image" :alt="it.productName" />
            <div style="flex:1">
              <b>{{ it.productName }}</b>
              <div class="small muted">Hãng: {{ it.brandName }} · SL: {{ it.quantity }} <template v-if="it.variantName">· {{ it.variantName }}</template></div>
            </div>
            <div style="text-align:right">
              <span class="badge">BH {{ it.warrantyMonths }} tháng</span>
              <div class="small muted">Hết hạn: {{ it.warrantyUntil }}</div>
            </div>
          </div>
        </div>

        <footer class="cert-foot">
          <small class="muted">Chứng chỉ điện tử ARES Toys có giá trị tra cứu trực tuyến tại hệ thống cửa hàng ARES.</small>
          <button class="btn no-print" @click="printCert">In / Lưu PDF</button>
        </footer>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import api, { errMsg } from '../api'
import { vnd } from '../format'

const route = useRoute(), c = ref(null), err = ref('')
const qrUrl = computed(() => {
  const target = `${window.location.origin}/certificate/${route.params.code}`
  return `https://api.qrserver.com/v1/create-qr-code/?size=140x140&data=${encodeURIComponent(target)}`
})
const printCert = () => window.print()
onMounted(async () => {
  try { c.value = (await api.get('/public/certificate/' + route.params.code)).data }
  catch (e) { err.value = errMsg(e) }
})
</script>

<style scoped>
.cert-card { max-width: 860px; margin: 0 auto; padding: 14px; }
.cert-border { border: 2px solid var(--primary); padding: clamp(16px, 3vw, 32px); border-radius: 10px; }
.cert-head { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px; flex-wrap: wrap; }
.cert-kick { font-size: .72rem; font-weight: 800; letter-spacing: .16em; color: var(--primary); }
.cert-qr { width: 112px; height: 112px; border: 1px solid var(--border); padding: 4px; background: #fff; border-radius: 8px; }
.cert-status { margin: 14px 0; padding: 10px 14px; border-radius: 8px; font-weight: 800; letter-spacing: .04em; }
.cert-status.ok { background: rgba(22,163,74,.14); color: #16a34a; border: 1px solid rgba(22,163,74,.35); }
.cert-status.wait { background: rgba(234,179,8,.14); color: #ca8a04; border: 1px solid rgba(234,179,8,.35); }
.cert-meta { display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); gap: 12px; padding: 14px; background: var(--bg-2); border-radius: 8px; margin-bottom: 16px; }
.cert-meta small { display: block; font-size: .72rem; color: var(--muted); }
.cert-items { display: flex; flex-direction: column; gap: 10px; margin: 10px 0 18px; }
.cert-item { display: flex; align-items: center; gap: 12px; padding: 10px; border: 1px solid var(--border); border-radius: 8px; }
.cert-item img { width: 58px; height: 44px; object-fit: cover; border-radius: 6px; }
.cert-foot { display: flex; justify-content: space-between; align-items: center; gap: 12px; padding-top: 14px; border-top: 1px solid var(--border); }
@media print { .no-print { display: none; } }
</style>
