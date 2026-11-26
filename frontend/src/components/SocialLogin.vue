<template>
  <div class="social-login">
    <div class="divider"><span>hoặc</span></div>
    <div class="row">
      <button class="btn btn-social grow" :disabled="loading || !!busy || !providers.google" @click="go('google')"><svg width="18" height="18" viewBox="0 0 48 48"><path fill="#FFC107" d="M43.6 20.5H42V20H24v8h11.3C33.7 32.7 29.2 36 24 36c-6.6 0-12-5.4-12-12s5.4-12 12-12c3.1 0 5.8 1.2 7.9 3.1l5.7-5.7C34 6.1 29.3 4 24 4 12.9 4 4 12.9 4 24s8.9 20 20 20 20-8.9 20-20c0-1.3-.1-2.4-.4-3.5z"/><path fill="#FF3D00" d="M6.3 14.7l6.6 4.8C14.7 15.1 19 12 24 12c3.1 0 5.8 1.2 7.9 3.1l5.7-5.7C34 6.1 29.3 4 24 4 16.3 4 9.7 8.3 6.3 14.7z"/><path fill="#4CAF50" d="M24 44c5.2 0 9.9-2 13.4-5.2l-6.2-5.2C29.2 35.1 26.7 36 24 36c-5.2 0-9.6-3.3-11.3-8l-6.5 5C9.5 39.6 16.2 44 24 44z"/><path fill="#1976D2" d="M43.6 20.5H42V20H24v8h11.3c-.8 2.2-2.2 4.2-4.1 5.6l6.2 5.2C37 39.2 44 34 44 24c0-1.3-.1-2.4-.4-3.5z"/></svg> {{ busy === 'google' ? 'Đang chuyển...' : 'Đăng nhập bằng Google' }}</button>
      <button class="btn btn-fb grow" :disabled="loading || !!busy || !providers.facebook" @click="go('facebook')">
        <svg width="20" height="20" viewBox="0 0 24 24" aria-hidden="true">
          <circle cx="12" cy="12" r="11" fill="#1877F2"/>
          <path fill="#fff" d="M13.6 23v-8.8h2.9l.4-3.4h-3.3V8.6c0-1 .3-1.7 1.7-1.7H17v-3a21 21 0 0 0-2.5-.1c-2.5 0-4.3 1.5-4.3 4.5v2.5H7.4v3.4h2.8V23z"/>
        </svg>
        {{ busy === 'facebook' ? 'Đang chuyển...' : 'Đăng nhập bằng Facebook' }}
      </button>
    </div>
    <p v-if="loading" class="social-status" role="status">Đang kiểm tra phương thức đăng nhập…</p>
    <p v-else-if="unavailable" class="social-status" role="status">{{ unavailable }}</p>
    <div v-if="msg" class="alert alert-info small" style="margin-top:12px">{{ msg }}</div>
  </div>
</template>
<script setup>
// Luồng Authorization Code: backend /start đặt state (cookie HttpOnly) + PKCE rồi chuyển sang Google/Facebook.
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import api, { errMsg } from '../api'
const route = useRoute()
const msg = ref(''), busy = ref(''), loading = ref(true), connectionError = ref(false)
const providers = ref({ google: false, facebook: false })
const unavailable = computed(() => {
  if (connectionError.value) return 'Chưa kiểm tra được đăng nhập nhanh. Bạn có thể dùng email và mật khẩu.'
  if (!providers.value.google && !providers.value.facebook) return 'Đăng nhập Google và Facebook chưa được kết nối.'
  if (!providers.value.google) return 'Đăng nhập Google chưa được kết nối.'
  if (!providers.value.facebook) return 'Đăng nhập Facebook chưa được kết nối.'
  return ''
})
onMounted(async () => {
  try {
    providers.value = (await api.get('/auth/oauth/providers')).data
  } catch {
    connectionError.value = true
  } finally {
    loading.value = false
  }
})

async function go(provider) {
  msg.value = ''; busy.value = provider
  try {
    // /url kiểm tra cấu hình (501 nếu thiếu client id) và trả URL /start của backend
    const { data } = await api.get(`/auth/oauth/${provider}/url`, { params: { frontend: location.origin } })
    sessionStorage.setItem('ares.oauth.return', typeof route.query.redirect === 'string' ? route.query.redirect : '/')
    location.assign(data.url)
  } catch (e) { msg.value = errMsg(e); busy.value = '' }
}
</script>
<style scoped>
.social-status { margin: 10px 0 0; text-align: center; color: var(--muted); font-size: .82rem; line-height: 1.45; }
.social-login button:disabled { opacity: .65; }

.divider { display: flex; align-items: center; gap: 12px; color: var(--muted); font-size: .85rem; margin: 20px 0 14px; }
.divider::before, .divider::after { content: ''; flex: 1; height: 1px; background: var(--border); }
</style>
