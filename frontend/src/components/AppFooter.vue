<template>
  <footer class="ftr" :class="{ 'reference-footer-slim': slimFooter, 'reference-footer-product': theme === 'v1' && /^\/products\/\d+/.test(route.path), 'reference-footer-account': theme === 'v1' && route.path === '/account' }">
    <HolidayArtwork v-if="effectiveHoliday !== 'kitty'" placement="footer" />
    <template v-if="effectiveHoliday === 'kitty' && showHolidayArt">
      <img v-for="side in ['left', 'right']" :key="side" :class="['kitty-ftr-track', 'kitty-ftr-track-' + side]"
        src="/images/holidays/kitty-tire-track.png" alt="" loading="lazy" />
    </template>
    <img v-if="effectiveHoliday === 'kitty' && showHolidayArt" class="kitty-ftr-art kitty-ftr-art-l" src="/images/holidays/kitty-footer-left.svg" alt="" aria-hidden="true" />
    <img v-if="effectiveHoliday === 'kitty' && showHolidayArt" class="kitty-ftr-art kitty-ftr-art-r" src="/images/holidays/kitty-footer-right.svg" alt="" aria-hidden="true" />
    <div v-if="showHolidayArt" class="ftr-holiday-art" :data-h="effectiveHoliday" aria-hidden="true">
      <svg v-if="effectiveHoliday === 'christmas'" class="ftr-art-l" viewBox="0 0 120 110"><ellipse cx="58" cy="102" rx="52" ry="8" fill="#e2e8f0" opacity=".8"/><circle cx="42" cy="84" r="16" fill="#fff" stroke="#cbd5e1"/><circle cx="42" cy="62" r="12" fill="#fff" stroke="#cbd5e1"/><rect x="33" y="45" width="18" height="7" rx="2" fill="#1e293b"/><rect x="30" y="51" width="24" height="3" rx="1" fill="#1e293b"/><circle cx="38" cy="60" r="1.5" fill="#1e293b"/><circle cx="46" cy="60" r="1.5" fill="#1e293b"/><polygon points="42,63 50,65 42,66" fill="#f97316"/><path d="M32,71 Q42,76 52,71" fill="none" stroke="#dc2626" stroke-width="4" stroke-linecap="round"/><polygon points="74,98 92,58 110,98" fill="#15803d"/><polygon points="78,76 92,46 106,76" fill="#16a34a"/><polygon points="92,38 94,43 99,43 95,46 96,51 92,48 88,51 89,46 85,43 90,43" fill="#facc15"/></svg>
      <svg v-else-if="effectiveHoliday === 'tet'" class="ftr-art-l" viewBox="0 0 120 90"><path d="M0,90 Q35,55 88,50" fill="none" stroke="#92400e" stroke-width="3"/><circle cx="32" cy="62" r="7" fill="#facc15"/><circle cx="58" cy="54" r="6" fill="#facc15"/><circle cx="82" cy="50" r="7" fill="#fde047"/><rect x="92" y="64" width="16" height="22" rx="2" fill="#dc2626" stroke="#facc15" stroke-width="1.2"/></svg>
      <svg v-else-if="effectiveHoliday === 'spring'" class="ftr-art-l" viewBox="0 0 120 90"><path d="M0,90 Q42,60 90,54" fill="none" stroke="#831843" stroke-width="2.6"/><circle cx="34" cy="64" r="7" fill="#fbcfe8" stroke="#f472b6"/><circle cx="62" cy="56" r="8" fill="#f9a8d4" stroke="#ec4899"/><circle cx="88" cy="54" r="6" fill="#fbcfe8"/></svg>
      <svg v-else-if="effectiveHoliday === 'valentine'" class="ftr-art-l" viewBox="0 0 120 90"><circle cx="28" cy="72" r="14" fill="#be123c"/><circle cx="48" cy="66" r="12" fill="#e11d48"/><circle cx="38" cy="78" r="10" fill="#fb7185"/><path d="M84,74 C76,66 76,58 82,58 C84,58 84,61 84,61 C84,61 84,58 86,58 C92,58 92,66 84,74 Z" fill="#f43f5e" opacity=".85"/></svg>
      <svg v-else-if="effectiveHoliday === 'midautumn'" class="ftr-art-l" viewBox="0 0 120 90"><path d="M8,76 Q26,56 44,68 Q62,54 80,74 Z" fill="#f59e0b" opacity=".35"/><circle cx="94" cy="68" r="12" fill="#fde047" opacity=".7"/></svg>
      <svg v-else-if="effectiveHoliday === 'halloween'" class="ftr-art-l" viewBox="0 0 120 90"><ellipse cx="38" cy="74" rx="20" ry="15" fill="#ea580c"/><rect x="35" y="54" width="6" height="7" fill="#15803d"/><polygon points="29,71 34,71 31.5,67" fill="#fef08a"/><polygon points="42,71 47,71 44.5,67" fill="#fef08a"/><path d="M29,79 Q38,84 47,79" fill="none" stroke="#fef08a" stroke-width="1.8"/></svg>
      <svg v-else-if="effectiveHoliday === 'national'" class="ftr-art-l" viewBox="0 0 120 90"><path d="M0,84 Q45,56 110,74 L110,90 L0,90 Z" fill="#dc2626" opacity=".25"/><polygon points="40,56 42,62 48,62 43,66 45,72 40,68 35,72 37,66 32,62 38,62" fill="#facc15"/></svg>
    </div>
    <div class="in"><div v-if="slimFooter" class="reference-footer-row"><router-link to="/" :class="['reference-footer-logo', { 'v1-brand-crest': effectiveHoliday !== 'kitty' }]"><template v-if="effectiveHoliday === 'kitty'">ARES <span>/ TOYS</span><i/></template><template v-else><img class="v1-brand-mark ftr-mark" src="/images/logo-mark.png" alt="Ares Toys" /><span class="v1-brand-name"><b>Ares</b> <em>Toys</em></span></template></router-link><nav><router-link to="/about">Về ARES</router-link><router-link to="/support">Hỗ trợ khách hàng</router-link><router-link to="/faq">Chính sách</router-link><router-link to="/about#terms">Điều khoản</router-link><router-link to="/support">Liên hệ</router-link></nav><form @submit.prevent="subscribe"><input v-model="email" type="email" required placeholder="Nhận thông tin sản phẩm và phiên đấu giá mới..." aria-label="Email nhận tin"/><button class="btn" :disabled="busy">Đăng ký</button></form></div>
      <div class="news"><img v-if="effectiveHoliday === 'kitty' && showHolidayArt" class="kitty-news-decal" src="/images/holidays/kitty-peek.png" alt="" loading="lazy" /><span v-if="effectiveHoliday === 'kitty' && showHolidayArt" class="kitty-news-hearts" aria-hidden="true">♥</span><img v-if="effectiveHoliday === 'kitty' && showHolidayArt" class="kitty-news-bow-r" src="/images/holidays/kitty-bow.svg" alt="" aria-hidden="true" /><FestivalScene v-if="effectiveHoliday !== 'kitty'" /><img class="journal-news-photo" src="/images/catalog-v1/newsletter-rear.jpg" data-media-key="shared:newsletter" alt="" loading="lazy" />
        <div><b>Nhận tin hàng mới & ưu đãi</b><span>Mẫu xe vừa về, flash sale, phiên đấu giá hàng hiếm và voucher riêng cho thành viên.</span></div>
        <form @submit.prevent="subscribe"><input v-model="email" type="email" required placeholder="Email của bạn" /><button class="btn btn-sm" :disabled="busy">Đăng ký</button></form>
      </div>
      <div v-if="theme === 'v1'" class="journal-footer-main">
        <div class="journal-footer-brand"><router-link to="/" :class="{ 'v1-brand-crest': effectiveHoliday !== 'kitty' }"><template v-if="effectiveHoliday === 'kitty'">ARES <span>/</span> TOYS<i /></template><template v-else><img class="v1-brand-mark ftr-mark" src="/images/logo-mark.png" alt="Ares Toys" /><span class="v1-brand-name"><b>Ares</b> <em>Toys</em></span></template></router-link><p>Cộng đồng mô hình xe &amp; RC cao cấp.</p></div>
        <div><b>Về chúng tôi</b><router-link to="/about">Về ARES / TOYS</router-link><router-link to="/services">Liên hệ</router-link><router-link to="/about#terms">Điều khoản dịch vụ</router-link></div>
        <div><b>Hỗ trợ</b><router-link to="/faq">FAQ – Câu hỏi thường gặp</router-link><router-link to="/track">Tra cứu đơn hàng</router-link><router-link to="/support">Chính sách đổi trả &amp; bảo hành</router-link></div>
        <div><b>Khám phá</b><router-link to="/collections">Bộ sưu tập</router-link><router-link to="/trade">Sàn giao lưu &amp; Ký gửi</router-link><router-link to="/rc-builder">Lắp ráp RC tuỳ biến</router-link><router-link to="/journal">Tạp chí ARES</router-link><router-link to="/workshop">Xưởng dịch vụ RC</router-link><router-link to="/community">Nhiệm vụ &amp; BXH</router-link><router-link to="/shelf-studio">Thiết kế Kệ Ảo</router-link><router-link to="/upcoming">Sắp ra mắt</router-link><router-link to="/finder">Tìm mẫu phù hợp</router-link><router-link to="/rewards">Điểm thưởng</router-link></div>
        <div><b>Khác</b><router-link to="/gift-cards">Thẻ quà tặng</router-link><router-link to="/bundles">Combo ưu đãi</router-link><router-link to="/about#privacy">Chính sách bảo mật</router-link></div>
        <div v-if="effectiveHoliday === 'kitty'" class="journal-footer-connect kitty-footer-connect"><b>Kết nối với chúng tôi</b><p>Nhận tin về sản phẩm mới và ưu đãi.</p><form class="kitty-footer-form" @submit.prevent="subscribeFooter"><input v-model="footerEmail" type="email" required placeholder="Nhập email..." aria-label="Email nhận tin footer" /><button type="submit" :disabled="busy" aria-label="Đăng ký nhận tin">→</button></form></div>
        <div v-else class="journal-footer-connect"><b>Kết nối &amp; Hỗ trợ</b><p>Hotline {{ HOTLINE }}<br />08:30 – 21:30 hằng ngày</p><router-link to="/support">Gửi yêu cầu hỗ trợ →</router-link></div>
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
          <router-link to="/trade">Sàn giao lưu</router-link>
          <router-link to="/rc-builder">Lắp ráp RC</router-link>
          <router-link to="/journal">Tạp chí ARES</router-link>
          <router-link to="/workshop">Xưởng dịch vụ RC</router-link>
          <router-link to="/community">Cộng đồng &amp; BXH</router-link>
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
import FestivalScene from './FestivalScene.vue'
import HolidayArtwork from './HolidayArtwork.vue'
import { ref, computed } from 'vue'
import { useRoute } from 'vue-router'
import api from '../api'
import { HOTLINE } from '../format'
import { toast } from '../stores/prefs'
import { theme, effectiveHoliday, holidayDecor, visitorEffectsPaused } from '../stores/theme'
const route=useRoute()
const showHolidayArt = computed(() => effectiveHoliday.value !== 'none' && holidayDecor.value && !visitorEffectsPaused.value)
const slimFooter=computed(()=>theme.value==='v1' && (route.path==='/support' || /^\/auctions\/\d+/.test(route.path)))
const email = ref(''), footerEmail = ref(''), busy = ref(false)
async function subscribeFooter() {
  busy.value = true
  try { const r = await api.post('/newsletter', { email: footerEmail.value }); toast(r.data.message); footerEmail.value = '' }
  catch (e) { toast(e.response?.data?.message || 'Không đăng ký được', 'error') } finally { busy.value = false }
}
async function subscribe() {
  busy.value = true
  try { const r = await api.post('/newsletter', { email: email.value }); toast(r.data.message); email.value = '' }
  catch (e) { toast(e.response?.data?.message || 'Không đăng ký được', 'error') } finally { busy.value = false }
}
</script>
<style scoped>
.journal-news-photo { position:absolute; inset:0; width:100%; height:100%; object-fit:cover; z-index:-1; }
.news { position:relative; isolation:isolate; overflow:hidden; }
.ftr { background: #d4d4d4; color: #5a5a5f; margin-top: 48px; position: relative; overflow: hidden; }
.ftr-holiday-art { position: absolute; inset: 0; pointer-events: none; z-index: 0; }
.ftr-art-l { position: absolute; left: 8px; bottom: 0; width: 112px; height: 96px; opacity: .92; }
@media (max-width: 1420px) { .ftr-holiday-art { display: none; } }
.ftr > .in { position: relative; z-index: 1; }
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
