<template>
  <div class="container page gc">
    <Breadcrumb :items="[{ label: 'Thẻ quà tặng' }]" />

    <div v-if="statusBanner" :class="['alert', statusBanner.kind]" style="margin-bottom:18px">
      {{ statusBanner.text }}
    </div>

    <section class="hero">
      <div><span class="kick">ARES GIFT CARD</span><h1>Tặng đam mê, không lo chọn sai mẫu</h1>
        <p class="muted">Thẻ quà điện tử gửi qua email, dùng cho mọi sản phẩm, hạn 12 tháng. Người nhận nhập mã khi thanh toán hoặc nạp vào ví tín dụng.</p></div>
      <div class="card-art" aria-hidden="true"><b>ARES</b><span>{{ vnd(amount) }}</span><i class="chk" /></div>
    </section>
    <div class="grid2">
      <form class="card" @submit.prevent="buy">
        <h3>Mua thẻ quà</h3>
        <div class="amts" role="radiogroup" aria-label="Mệnh giá"><button v-for="a in AMOUNTS" :key="a" type="button" :class="['amt', { on: amount === a }]" :aria-pressed="amount === a" @click="amount = a">{{ k(a) }}</button></div>
        <div class="field"><label for="gc-to">Email người nhận</label><input id="gc-to" v-model.trim="to" type="email" class="input" :placeholder="auth.user?.email || 'ban@vidu.vn'" /></div>
        <div class="field"><label for="gc-msg">Lời nhắn</label><textarea id="gc-msg" v-model="msg" class="input" rows="2" maxlength="200" placeholder="Chúc mừng sinh nhật!" /></div>
        <div class="field">
          <label>Cổng thanh toán Sandbox</label>
          <div class="gw-pick">
            <label v-if="payCfg.zalopay !== false" :class="['gw-opt', { on: gateway === 'ZALOPAY' }]">
              <input v-model="gateway" type="radio" value="ZALOPAY" />
              <span><b>ZaloPay Sandbox</b><small>QR / ATM / Thẻ / Ví</small></span>
            </label>
            <label v-if="payCfg.onepay !== false" :class="['gw-opt', { on: gateway === 'ONEPAY' }]">
              <input v-model="gateway" type="radio" value="ONEPAY" />
              <span><b>OnePAY Sandbox</b><small>Thẻ ATM / Quốc tế / QR</small></span>
            </label>
          </div>
        </div>
        <p v-if="!auth.loggedIn" class="small muted"><router-link :to="{ path: '/login', query: { redirect: '/gift-cards' } }">Đăng nhập</router-link> để mua thẻ quà.</p>
        <button class="btn btn-block" :disabled="busy || !auth.loggedIn || !hasGateway">
          {{ busy ? 'Đang chuyển sang cổng thanh toán…' : `Thanh toán ${vnd(amount)} qua ${gateway === 'ONEPAY' ? 'OnePAY' : 'ZaloPay'} Sandbox ↗` }}
        </button>
      </form>
      <form class="card" @submit.prevent="check">
        <h3>Kiểm tra số dư</h3>
        <div class="row" style="gap:8px;flex-wrap:nowrap"><input v-model.trim="code" class="input grow" placeholder="GC…" aria-label="Mã thẻ" style="min-width:0" /><button class="btn btn-outline">Kiểm tra</button></div>
        <p v-if="bal" class="bal">Số dư: <b class="price">{{ vnd(bal.balance) }}</b><br /><small class="muted">Hạn dùng {{ bal.expiresAt ? d(bal.expiresAt) : '—' }}</small></p>
        <p v-if="err" class="small err">{{ err }}</p>
        <p class="small muted">Đã có thẻ? Nạp vào ví tại <router-link to="/account?tab=wallet">Tài khoản › Ví & quà tặng</router-link>.</p>
      </form>
    </div>
  </div>
</template>
<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import api, { errMsg } from '../api'
import { vnd, k, d } from '../format'
import { useAuth } from '../stores/auth'
import { toast } from '../stores/prefs'
import Breadcrumb from '../components/Breadcrumb.vue'

const route = useRoute()
const auth = useAuth(), AMOUNTS = [100000, 200000, 500000, 1000000, 2000000]
const amount = ref(500000), to = ref(''), msg = ref(''), busy = ref(false), code = ref(''), bal = ref(null), err = ref('')
const gateway = ref('ZALOPAY')
const payCfg = ref({ zalopay: true, onepay: true })
const hasGateway = computed(() => payCfg.value.zalopay !== false || payCfg.value.onepay !== false)

const statusBanner = computed(() => {
  const st = route.query.gc_status
  const gcCode = route.query.code
  if (!st) return null
  if (st === 'success') return { kind: 'alert-success', text: `Thanh toán thành công! Thẻ quà ${gcCode || ''} đã được kích hoạt và gửi qua email.` }
  if (st === 'pending') return { kind: 'alert-info', text: `Giao dịch thẻ quà ${gcCode || ''} đang được cổng thanh toán xác nhận.` }
  if (st === 'invalid') return { kind: 'alert-error', text: 'Chữ ký trả về từ cổng thanh toán không hợp lệ. Thẻ quà chưa được kích hoạt.' }
  return { kind: 'alert-error', text: 'Thanh toán thẻ quà không thành công hoặc đã huỷ.' }
})

async function buy() {
  busy.value = true
  try {
    const { data } = await api.post('/payment/giftcard/create-url', {
      amount: amount.value,
      recipientEmail: to.value,
      message: msg.value,
      gateway: gateway.value,
      returnOrigin: window.location.origin
    })
    if (data?.paymentUrl) {
      window.location.href = data.paymentUrl
      return
    }
    toast('Không nhận được đường dẫn cổng thanh toán', 'error')
  } catch (e) {
    toast(errMsg(e), 'error')
  } finally {
    busy.value = false
  }
}

async function check() { bal.value = null; err.value = ''; try { bal.value = (await api.get('/public/giftcards/' + encodeURIComponent(code.value))).data } catch (e) { err.value = errMsg(e) } }

onMounted(async () => {
  try {
    const { data } = await api.get('/payment/config')
    payCfg.value = data
    if (!data.zalopay && data.onepay) gateway.value = 'ONEPAY'
  } catch {}
  if (route.query.gc_status === 'success' && route.query.code) {
    code.value = String(route.query.code)
    check()
  }
})
</script>
<style scoped>
.hero { display: grid; grid-template-columns: 1.3fr 1fr; gap: clamp(20px, 4vw, 48px); align-items: center; margin: 12px 0 28px; }
.kick { font: 600 .72rem 'Oswald', sans-serif; letter-spacing: .3em; color: var(--accent); } .hero h1 { font-size: clamp(1.6rem, 1.1rem + 2.2vw, 2.6rem); margin: 6px 0 10px; }
.card-art { aspect-ratio: 1.6; background: linear-gradient(135deg, #111 0 60%, var(--accent) 60%); color: #fff; padding: 22px; display: flex; flex-direction: column; justify-content: space-between; position: relative; overflow: hidden; box-shadow: 0 24px 48px -20px rgba(0,0,0,.5); }
.card-art b { font: 700 1.6rem 'Oswald', sans-serif; letter-spacing: .1em; } .card-art span { font: 700 clamp(1.4rem, 1rem + 2vw, 2.2rem) 'Oswald', sans-serif; }
.chk { position: absolute; right: 18px; top: 18px; width: 54px; height: 20px; background: conic-gradient(#fff 25%, transparent 0 50%, #fff 0 75%, transparent 0) 0 0/10px 10px; transform: skewX(-20deg); }
.grid2 { display: grid; grid-template-columns: 1.3fr 1fr; gap: 20px; align-items: start; } .grid2 > * { min-width: 0; } .card h3 { margin-bottom: 12px; }
.amts { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 14px; }
.amt { border: 1.5px solid var(--border); background: var(--surface); color: var(--text); padding: 8px 14px; font: 700 .9rem inherit; font-family: inherit; cursor: pointer; }
.amt.on { border-color: var(--accent); background: var(--accent); color: #fff; }
.gw-pick { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }
.gw-opt { display: flex; gap: 8px; align-items: flex-start; padding: 10px 12px; border: 1.5px solid var(--border); border-radius: 8px; cursor: pointer; }
.gw-opt.on { border-color: var(--accent); background: var(--bronze-soft); }
.gw-opt small { display: block; color: var(--muted); font-size: .78rem; }
.bal { margin-top: 12px; } .err { color: var(--danger); }
@media (max-width: 860px) { .hero, .grid2, .gw-pick { grid-template-columns: 1fr; } .card-art { max-width: 380px; } }
</style>
