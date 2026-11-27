<template>
<div v-if="theme === 'v1'" class="journal-auth"><AppHeader/><div class="journal-auth-layout"><aside class="journal-auth-story"><img src="/images/catalog-v1/auth-garage.jpg" data-media-key="shared:auth" alt="Porsche GT3 RS và xe RC trong studio ARES"/><HolidayCardFrame variant="hero"/><router-link to="/" :class="['journal-auth-wordmark', { 'v1-brand-crest': effectiveHoliday !== 'kitty' }]"><template v-if="effectiveHoliday === 'kitty'">ARES <span>/ TOYS</span><i/></template><template v-else><img class="v1-brand-mark auth-mark" src="/images/logo-mark.png" alt="Ares Toys" /><span class="v1-brand-name on-dark"><b>Ares</b> <em>Toys</em></span></template></router-link><h1>Trở lại với đam mê<br/>của bạn.</h1></aside><section class="journal-auth-panel"><slot/><router-link class="journal-auth-back" to="/">← Về trang chủ</router-link></section></div></div>
  <div v-else class="auth-bg">
    <router-link to="/" class="brand">
      <img loading="lazy" decoding="async" src="/images/logo.png" alt="ARES Toys" @error="e => e.target.style.display = 'none'" />
      <span>ARES <b>TOYS</b></span>
    </router-link>
    <div class="auth-card">
      <HolidayCardFrame variant="banner" />
      <slot />
    </div>
    <router-link to="/" class="back">← Về trang chủ</router-link>
  </div>
</template>
<script setup>
import AppHeader from './AppHeader.vue'
import HolidayCardFrame from './HolidayCardFrame.vue'
import { theme, effectiveHoliday } from '../stores/theme'
</script>

<style scoped>
/* Giữ nguyên phong cách trang đăng nhập chuẩn của ARES Toys */
.auth-bg {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 24px 16px;
  background: var(--bg, #f3efe6);
  position: relative;
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  color: var(--text, #111111);
  font-size: 1.55rem;
  font-family: var(--head, 'Oswald', 'Be Vietnam Pro', sans-serif);
  font-weight: 700;
  margin-bottom: 22px;
  text-decoration: none;
  letter-spacing: .04em;
  text-transform: uppercase;
}

.brand img {
  height: 48px;
  filter: drop-shadow(0 2px 8px rgba(0, 0, 0, 0.12));
}

.brand b {
  color: var(--accent, #f05a1a);
}

.auth-card {
  position: relative;
  overflow: hidden;
  width: 100%;
  max-width: 440px;
  background: var(--card, #ffffff);
  border: 1px solid var(--border, #ddd5c6);
  border-radius: var(--radius, 4px);
  box-shadow: 0 12px 32px rgba(0, 0, 0, 0.08);
  padding: 34px 30px;
  color: var(--text, #111111);
}

.back {
  margin-top: 20px;
  color: var(--muted, #6b665d);
  font-size: .88rem;
  text-decoration: none;
  transition: color .2s;
}

.back:hover {
  color: var(--primary, #f05a1a);
}
</style>
