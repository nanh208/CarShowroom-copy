<template>
  <footer class="ftr" :class="{ 'reference-footer-slim': slimFooter, 'reference-footer-product': theme === 'v1' && /^\/products\/\d+/.test(route.path), 'reference-footer-account': theme === 'v1' && route.path === '/account' }">
    <div class="in"><div v-if="slimFooter" class="reference-footer-row"><router-link to="/" class="reference-footer-logo">ARES <span>/ TOYS</span><i/></router-link><nav><router-link to="/about">Về ARES</router-link><router-link to="/support">Hỗ trợ khách hàng</router-link><router-link to="/faq">Chính sách</router-link><router-link to="/about#terms">Điều khoản</router-link><router-link to="/support">Liên hệ</router-link></nav><form @submit.prevent="subscribe"><input v-model="email" type="email" required placeholder="Nhận thông tin sản phẩm và phiên đấu giá mới..." aria-label="Email nhận tin"/><button class="btn" :disabled="busy">Đăng ký</button></form></div>
      <div class="news"><img class="journal-news-photo" src="/images/catalog-v1/newsletter-rear.jpg" data-media-key="shared:newsletter" alt="" loading="lazy" />
        <div><b>Nhận tin hàng mới & ưu đãi</b><span>Mẫu xe vừa về, flash sale, phiên đấu giá hàng hiếm và voucher riêng cho thành viên.</span></div>
        <form @submit.prevent="subscribe"><input v-model="email" type="email" required placeholder="Email của bạn" /><button class="btn btn-sm" :disabled="busy">Đăng ký</button></form>
      </div>
      <div v-if="theme === 'v1'" class="journal-footer-main">
        <div class="journal-footer-brand"><router-link to="/">ARES <span>/</span> TOYS<i /></router-link><p>Cộng đồng mô hình xe &amp; RC cao cấp.</p></div>
        <div><b>Về chúng tôi</b><router-link to="/about">Về ARES / TOYS</router-link><router-link to="/services">Liên hệ</router-link><router-link to="/about#terms">Điều khoản dịch vụ</router-link></div>
        <div><b>Hỗ trợ</b><router-link to="/faq">FAQ – Câu hỏi thường gặp</router-link><router-link to="/track">Tra cứu đơn hàng</router-link><router-link to="/support">Chính sách đổi trả &amp; bảo hành</router-link></div>
        <div><b>Khám phá</b><router-link to="/collections">Bộ sưu tập</router-link><router-link to="/shelf-studio">Thiết kế Kệ Ảo</router-link><router-link to="/upcoming">Sắp ra mắt</router-link><router-link to="/finder">Tìm mẫu phù hợp</router-link><router-link to="/rewards">Điểm thưởng</router-link></div>
        <div><b>Khác</b><router-link to="/gift-cards">Thẻ quà tặng</router-link><router-link to="/bundles">Combo ưu đãi</router-link><router-link to="/about#privacy">Chính sách bảo mật</router-link></div>
        <div class="journal-footer-connect"><b>Kết nối với chúng tôi</b><p>Nhận tin về sản phẩm mới và ưu đãi.</p><form @submit.prevent="subscribe"><input v-model="email" type="email" required placeholder="Nhập email..." aria-label="Email nhận tin"/><button class="btn btn-sm" :disabled="busy" aria-label="Đăng ký nhận tin">→</button></form></div>
      </div>
      <div v-else class="main">
        <router-link to="/" class="logo"><img loading="lazy" decoding="async" src="/images/logo-mark.png" alt="" /><span><b>Ares</b> Toys</span></router-link>
        <nav>
          <router-link to="/about">Về chúng tôi</router-link>
          <router-link to="/services">Liên hệ</router-link>
          <router-link to="/faq">Hỗ trợ</router-link>
          <router-link to="/track">Tra cứu đơn hàng</router-link>
          <router-link to="/gift-cards">Thẻ quà tặng</router-link>
          <router-link to="/bundles">Combo ưu đãi</router-link>
          <router-link to="/collections">Bộ sưu tập</router-link>
          <router-link to="/shelf-studio">Thiết kế Kệ Ảo</router-link>
          <router-link to="/upcoming">Sắp ra mắt</router-link>
          <router-link to="/finder">Tìm mẫu phù hợp</router-link>
          <router-link to="/rewards">Điểm danh & phần thưởng</router-link>
          <router-link to="/about#terms">Điều khoản dịch vụ</router-link>
          <router-link to="/about#privacy">Chính sách bảo mật</router-link>
        </nav>
      </div>
      <div class="bottom">
        <span>ARES Toys — xe mô hình, xe RC & phụ kiện chính hãng · Chung cư Hoàng Huy Commerce, Q. Lê Chân, TP. Hải Phòng · Hotline {{ HOTLINE }}</span>
        <span class="tsw-f">© {{ new Date().getFullYear() }} ARES Toys</span>
      </div>
    </div>
  </footer>
</template>
<script setup>
import { ref, computed } from 'vue'
import { useRoute } from 'vue-router'
import api from '../api'
import { HOTLINE } from '../format'
import { toast } from '../stores/prefs'
import { theme } from '../stores/theme'
const route=useRoute()
const slimFooter=computed(()=>theme.value==='v1' && (route.path==='/support' || /^\/auctions\/\d+/.test(route.path)))
const email = ref(''), busy = ref(false)
async function subscribe() {
  busy.value = true
  try { const r = await api.post('/newsletter', { email: email.value }); toast(r.data.message); email.value = '' }
  catch (e) { toast(e.response?.data?.message || 'Không đăng ký được', 'error') } finally { busy.value = false }
}
</script>
<style scoped>
.journal-news-photo { position:absolute; inset:0; width:100%; height:100%; object-fit:cover; z-index:-1; }
.news { position:relative; isolation:isolate; overflow:hidden; }
.ftr { background: #d4d4d4; color: #5a5a5f; margin-top: 48px; }
.in { max-width: 1180px; margin: 0 auto; padding: 0 24px; }
.news { display: flex; justify-content: space-between; align-items: center; gap: 24px; padding: 24px 0; border-bottom: 1px solid #c2c2c2; flex-wrap: wrap; }
.news b { display: block; font-family: var(--head); font-size: 1.05rem; color: #3a3a3f; } .news span { font-size: .85rem; }
.news form { display: flex; gap: 8px; flex: 0 1 420px; }
.news input { flex: 1; height: 36px; padding: 0 14px; border-radius: 8px; border: 1px solid #bdbdbd; background: #ececec; font: inherit; outline: none; }
.news input:focus { border-color: var(--bronze); background: #fff; }
.main { display: flex; align-items: center; justify-content: space-between; gap: 32px; padding: 36px 0 18px; flex-wrap: wrap; }
.logo { display: flex; align-items: center; gap: 8px; font-family: var(--head); font-size: 1.5rem; color: #6f6f74; }
.logo img { height: 52px; } .logo b { color: var(--bronze); }
nav { display: flex; gap: 36px; flex-wrap: wrap; }
nav a { color: #6a6a70; font-family: var(--head); font-size: 1rem; } nav a:hover { color: var(--bronze); }
.bottom { display: flex; justify-content: space-between; gap: 16px; padding: 0 0 24px; font-size: .8rem; color: #85858a; flex-wrap: wrap; }
.tsw-f { display: inline-flex; align-items: center; gap: 8px; }
</style>
