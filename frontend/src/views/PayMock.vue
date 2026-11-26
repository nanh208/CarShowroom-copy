<template>
  <div class="pay-redirect-wrap">
    <div class="pay-redirect-card">
      <svg v-if="!err" class="spin-icon" viewBox="0 0 24 24" width="32" height="32" fill="none" stroke="currentColor" stroke-width="2.5">
        <circle cx="12" cy="12" r="10" stroke-opacity="0.25" />
        <path d="M12 2a10 10 0 0 1 10 10" />
      </svg>
      <p v-if="!err">Đang chuyển hướng sang cổng thanh toán chính thức…</p>
      <template v-else>
        <p class="err-txt">{{ err }}</p>
        <div class="actions">
          <button type="button" class="btn" @click="startGateway">Thử mở cổng thanh toán lại</button>
          <router-link :to="`/orders/${route.params.code}`" class="btn btn-outline">Về chi tiết đơn hàng</router-link>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import api, { errMsg } from '../api'

const route = useRoute()
const router = useRouter()
const err = ref('')

const GATEWAY_ENDPOINT = {
  ZALOPAY: '/payment/zalopay/create-url',
  ONEPAY: '/payment/onepay/create-url',
  VNPAY: '/payment/vnpay/create-url',
  MOMO: '/payment/momo/create-url'
}

async function startGateway() {
  err.value = ''
  const code = String(route.params.code || '').trim()
  if (!code) return router.replace('/account?tab=orders')
  try {
    const { data } = await api.get(`/orders/${encodeURIComponent(code)}`)
    const order = data.order
    if (!order || order.paymentStatus === 'PAID' || order.status === 'CANCELLED' || order.paymentMethod === 'COD') {
      return router.replace(`/orders/${encodeURIComponent(code)}`)
    }
    const endpoint = GATEWAY_ENDPOINT[order.paymentMethod]
    if (!endpoint) {
      return router.replace(`/orders/${encodeURIComponent(code)}`)
    }
    const res = await api.post(endpoint, { orderCode: order.code, returnOrigin: window.location.origin })
    const url = res.data?.paymentUrl || res.data?.payUrl
    if (!url) throw new Error('Cổng thanh toán chưa trả về đường dẫn hợp lệ')
    window.location.href = url
  } catch (e) {
    err.value = errMsg(e)
  }
}

onMounted(() => {
  const code = String(route.params.code || '').trim()
  if (route.query.result || route.query.gw) {
    router.replace({
      path: `/orders/${encodeURIComponent(code)}`,
      query: { gw: route.query.gw, pay_status: route.query.result }
    })
    return
  }
  startGateway()
})
</script>

<style scoped>
.pay-redirect-wrap {
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: 24px;
  background: var(--bg, #f3efe6);
}
.pay-redirect-card {
  width: min(460px, 100%);
  background: var(--surface, #fff);
  border: 1px solid var(--border, #ddd);
  border-radius: 10px;
  padding: 32px 24px;
  text-align: center;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 14px;
}
.spin-icon { animation: spin 0.8s linear infinite; color: var(--accent, #f05a1a); }
@keyframes spin { from { transform: rotate(0deg); } to { transform: rotate(360deg); } }
.err-txt { color: var(--danger, #dc2626); font-weight: 600; margin: 0; }
.actions { display: flex; gap: 10px; flex-wrap: wrap; justify-content: center; }
</style>
