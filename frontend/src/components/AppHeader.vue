<template>
  <!-- GIAO DIỆN 1.0 (Automotive Design Journal / Collector Studio) -->
  <header v-if="theme !== 'v2'" :class="['v1-hdr', { scrolled }]" @mouseleave="mega = ''">
    <HolidayArtwork v-if="effectiveHoliday !== 'kitty'" placement="header" />
    <div class="v1-hdr-wrap">
      <!-- Mobile burger -->
      <button class="v1-burger" type="button" aria-label="Mở menu" :aria-expanded="navOpen" @click="navOpen = true">
        <i /><i /><i />
      </button>

      <!-- Logo Left: Spartan helmet crest + Ares Toys (except Kitty which keeps its custom bow wordmark) -->
      <router-link to="/" :class="['v1-wordmark', { 'v1-brand-crest': effectiveHoliday !== 'kitty' }]" @mouseenter="mega = ''">
        <template v-if="effectiveHoliday === 'kitty'">
          <span v-if="showKittyLogoBow" class="v1-hemblem" aria-hidden="true">
            <img class="kitty-logo-bow" src="/images/holidays/kitty-bow.svg" alt="" />
          </span>
          <span class="v1-wm-bold">ARES</span>
          <span class="v1-wm-slash">/</span>
          <span class="v1-wm-light">TOYS</span>
        </template>
        <template v-else>
          <img class="v1-brand-mark" src="/images/logo-mark.png" alt="Ares Toys" />
          <span class="v1-brand-name"><b>Ares</b> <em>Toys</em></span>
        </template>
      </router-link>

      <!-- Centered Menu: 'Xe RC', 'Mô hình', 'Phụ kiện', 'Bộ sưu tập' -->
      <nav class="v1-nav">
        <router-link to="/" exact-active-class="on">Trang chủ</router-link>
        <router-link to="/products" :class="{ on: isCars }">Danh mục xe</router-link>
        <router-link :to="{ path: '/products', query: { grp: 'ACCESSORY' } }" :class="{ on: isAcc }">Phụ kiện</router-link>
        <router-link to="/collections" active-class="on">Bộ sưu tập</router-link>
        <router-link to="/auctions" active-class="on">Đấu giá</router-link>
        <router-link to="/journal">Báo ARES</router-link>
        <router-link to="/promotions" active-class="on">Ưu đãi</router-link>
        <router-link to="/about" active-class="on">Giới thiệu</router-link>
        <router-link to="/support" active-class="on">Hỗ trợ</router-link>
      </nav>

      <!-- Right Tools: visible medium search field, wishlist icon, cart 'Giỏ (0)', user -->
      <div class="v1-tools">
        <!-- Visible medium search field 'Tìm mẫu xe, thương hiệu...' -->
        <div class="v1-search">
          <svg class="v1-ico" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.8">
            <circle cx="11" cy="11" r="7"/><path d="m20 20-4.2-4.2" stroke-linecap="round"/>
          </svg>
          <input
            ref="sInput"
            v-model="q"
            placeholder="Tìm xe, hãng…"
            aria-label="Tìm kiếm"
            @input="suggest"
            @focus="sOpen = true"
            @blur="close"
            @keydown.enter.prevent="search"
            @keydown.down.prevent="move(1)"
            @keydown.up.prevent="move(-1)"
            @keydown.esc="sOpen = false"
          />
          <div v-if="sOpen && !q.trim()" class="v1-sugg histpop">
            <div v-if="searchHist.length" class="hist-sec">
              <div class="hist-h"><span>Tìm kiếm gần đây</span><button type="button" @mousedown.prevent="clearHist">Xoá</button></div>
              <div class="hist-tags">
                <span v-for="h in searchHist" :key="h" class="htag"><button type="button" @mousedown.prevent="pickTerm(h)">{{ h }}</button><i @mousedown.prevent="removeHist(h)">×</i></span>
              </div>
            </div>
            <div class="hist-sec">
              <div class="hist-h"><span>Gợi ý sưu tầm</span></div>
              <div class="hist-tags">
                <button v-for="t in QUICK_TAGS" :key="t" type="button" class="qtag" @mousedown.prevent="pickTerm(t)">{{ t }}</button>
              </div>
            </div>
          </div>
          <div v-if="sOpen && q.trim() && (sugg.length || searched)" class="v1-sugg">
            <router-link v-for="(x, i) in sugg" :key="x.id" :to="`/products/${x.id}`" class="v1-si" @mousedown.prevent="go(x)">
              <img loading="lazy" decoding="async" :src="x.image" alt="" />
              <div><b v-html="mark(x.name)" /><small>{{ x.brand }} · {{ vnd(x.price) }}</small></div>
            </router-link>
            <div v-if="!sugg.length" class="v1-none">Không tìm thấy “{{ q }}”</div>
            <button v-else class="v1-all" @mousedown.prevent="search">Xem tất cả kết quả →</button>
          </div>
        </div>

        <!-- Wishlist icon -->
        <router-link to="/wishlist" class="v1-ib" title="Yêu thích">
          <svg class="v1-ico" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8">
            <path d="M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z"/>
          </svg>
          <span v-if="prefs.wish.length" class="v1-cnt">{{ prefs.wish.length }}</span>
        </router-link>

        <router-link to="/compare" class="v1-ib" title="So sánh xe"><svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M4 8h15l-4-4M20 16H5l4 4M20 8v4M4 16v-4"/></svg></router-link>
        <div v-if="auth.loggedIn" class="bellwrap">
          <button class="v1-ib" title="Thông báo" :aria-expanded="bell" @click="toggleBell"><svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9M13.7 21a2 2 0 0 1-3.4 0"/></svg><span v-if="unread" class="v1-cnt">{{ unread }}</span></button>
          <div v-if="bell" class="panel"><div class="ph"><b>Thông báo</b><button v-if="notes.length" class="lnk" @click="readAll">Đánh dấu đã đọc</button></div><div v-if="!notes.length" class="none">Chưa có thông báo nào.</div><router-link v-for="n in notes" :key="n.id" :to="n.link || '/account'" :class="['ni', { unread: !n.read }]" @click="bell = false"><b>{{ n.title }}</b><p>{{ n.body }}</p><small>{{ dt(n.createdAt) }}</small></router-link><router-link to="/notifications" class="all" @click="bell = false">Xem tất cả thông báo →</router-link></div>
        </div>
        <span class="v1-tool-sep" />

        <!-- Cart 'Giỏ (0)' -->
        <router-link id="cart-target" to="/cart" :class="['v1-cart', { bump }]" aria-haspopup="dialog" @click.prevent="openCart">
          <svg class="v1-ico" viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="1.8">
            <path d="M6 2L3 6v14a2 2 0 002 2h14a2 2 0 002-2V6l-3-4H6z"/><line x1="3" y1="6" x2="21" y2="6"/><path d="M16 10a4 4 0 01-8 0"/>
          </svg>
          <span class="v1-cart-label">Giỏ ({{ cart.count }})</span>
        </router-link>

        <!-- Direct Admin Quick Entry (1-click, no awkward hover required) -->
        <router-link v-if="auth.isStaff" to="/admin" class="hdr-admin-pill v1-adm" title="Mở trang Quản trị">
          <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="3" width="7" height="7"/><rect x="14" y="3" width="7" height="7"/><rect x="3" y="14" width="7" height="7"/><rect x="14" y="14" width="7" height="7"/></svg>
          <span>Quản trị</span>
        </router-link>

        <!-- User avatar / profile menu (click to toggle + generous hover bridge) -->
        <div class="userwrap" @mouseenter="openUserMenu" @mouseleave="closeUserMenuSoon">
          <router-link v-if="!auth.loggedIn" to="/login" class="v1-avatar" title="Đăng nhập">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor"><circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0z"/></svg>
          </router-link>
          <button v-else type="button" class="v1-user-btn" :aria-expanded="uOpen" aria-haspopup="menu" @click.stop="toggleUserMenu">
            <span class="v1-avatar">
              <img v-if="auth.user?.avatarUrl" :src="auth.user.avatarUrl" class="avatar-img" alt="" />
              <template v-else>{{ (auth.user?.fullName || '?').split(' ').pop()[0] }}</template>
            </span>
            <span class="v1-uname">{{ shortName }}</span>
            <svg class="v1-caret" :class="{ up: uOpen }" viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2.4"><path d="m6 9 6 6 6-6"/></svg>
          </button>
          <div v-if="auth.loggedIn" :class="['umenu', { open: uOpen }]" role="menu">
            <div class="umenu-head">
              <div class="umenu-avatar">
                <img v-if="auth.user?.avatarUrl" :src="auth.user.avatarUrl" alt="" />
                <span v-else>{{ (auth.user?.fullName || '?').split(' ').pop()[0] }}</span>
              </div>
              <div class="umenu-text">
                <b>{{ auth.user?.fullName }}</b>
                <small>{{ auth.user?.email }}</small>
              </div>
            </div>
            <router-link v-if="auth.isStaff" to="/admin" class="umenu-admin" @click="uOpen = false">🛡 Vào trang Quản trị</router-link>
            <router-link to="/account" @click="uOpen = false">👤 Thông tin tài khoản &amp; Đơn mua</router-link>
            <router-link to="/garage" @click="uOpen = false">🏎 Garage sưu tầm</router-link>
            <router-link to="/shelf-studio" @click="uOpen = false">🗄 Thiết kế Kệ Ảo</router-link>
            <router-link to="/compare" @click="uOpen = false">⚖ So sánh xe ({{ prefs.compare.length }})</router-link>
            <button @click="logout">Đăng xuất</button>
          </div>
        </div>

        <DisplayPopover />
        <!-- Version switcher button (2.0 / 1.0) -->
        <ThemeSwitch class="v1-tsw" />
      </div>
    </div>
  </header>

  <!-- GIAO DIỆN 2.0 (Racing Poster) - GIỮ NGUYÊN HOÀN TOÀN -->
  <header v-else :class="['hdr', { dark: onDark, scrolled }]" @mouseleave="mega = ''">
    <div class="wrap">
      <button class="burger" type="button" aria-label="Mở menu" :aria-expanded="navOpen" @click="navOpen = true"><i /><i /><i /></button>
      <router-link to="/" class="logo" @mouseenter="mega = ''">
        <img loading="lazy" decoding="async" src="/images/logo-mark.png" alt="" /><span><b>Ares</b> Toys</span>
      </router-link>
      <nav class="pill">
        <div class="menu">
          <router-link :to="{ path: '/products', query: { type: 'MODEL,DISPLAY' } }" :class="{ on: isModel }" @mouseenter="mega = 'cars'">Xe mô hình</router-link>
          <router-link :to="{ path: '/products', query: { type: 'RC' } }" :class="{ on: isRC }" @mouseenter="mega = ''">Xe RC</router-link>
          <router-link :to="{ path: '/products', query: { grp: 'ACCESSORY' } }" :class="{ on: isAcc }" @mouseenter="mega = 'acc'">Phụ kiện</router-link>
          <router-link to="/collections" active-class="on" @mouseenter="mega = ''">Bộ sưu tập</router-link>
          <router-link to="/auctions" active-class="on" @mouseenter="mega = ''">Đấu giá</router-link>
          <router-link to="/journal" @mouseenter="mega = ''">Báo ARES</router-link>
          <router-link to="/about" active-class="on" @mouseenter="mega = ''">Giới thiệu</router-link>
          <router-link to="/support" active-class="on" @mouseenter="mega = ''">Hỗ trợ</router-link>
        </div>
        <div class="tools" @mouseenter="mega = ''">
          <div class="search" :class="{ open: sOpen }">
            <button class="ib" title="Tìm kiếm" @click="openSearch"><svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.4"><circle cx="11" cy="11" r="7"/><path d="m20 20-3.5-3.5"/></svg></button>
            <input ref="sInput" v-model="q" placeholder="Tìm xe, hãng… (Ctrl+K)" aria-label="Tìm kiếm" @input="suggest" @focus="sOpen = true" @blur="close" @keydown.enter.prevent="search" @keydown.down.prevent="move(1)" @keydown.up.prevent="move(-1)" @keydown.esc="sOpen = false" />
            <div v-if="sOpen && !q.trim()" class="sugg histpop">
              <div v-if="searchHist.length" class="hist-sec">
                <div class="hist-h"><span>Tìm kiếm gần đây</span><button type="button" @mousedown.prevent="clearHist">Xoá</button></div>
                <div class="hist-tags">
                  <span v-for="h in searchHist" :key="h" class="htag"><button type="button" @mousedown.prevent="pickTerm(h)">{{ h }}</button><i @mousedown.prevent="removeHist(h)">×</i></span>
                </div>
              </div>
              <div class="hist-sec">
                <div class="hist-h"><span>Gợi ý sưu tầm</span></div>
                <div class="hist-tags">
                  <button v-for="t in QUICK_TAGS" :key="t" type="button" class="qtag" @mousedown.prevent="pickTerm(t)">{{ t }}</button>
                </div>
              </div>
            </div>
            <div v-if="sOpen && q.trim() && (sugg.length || searched)" class="sugg">
              <router-link v-for="(x, i) in sugg" :key="x.id" :to="`/products/${x.id}`" :class="['si', { hl: i === hl }]" @mousedown.prevent="go(x)">
                <img loading="lazy" decoding="async" :src="x.image" alt="" /><div><b v-html="mark(x.name)" /><small>{{ x.brand }} · {{ vnd(x.price) }}</small></div></router-link>
              <div v-if="!sugg.length" class="none">Không tìm thấy “{{ q }}”</div>
              <button v-else class="all" @mousedown.prevent="search">Xem tất cả kết quả →</button>
            </div>
          </div>
          <router-link to="/wishlist" class="ib wl" title="Yêu thích">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.7l-1-1.1a5.5 5.5 0 0 0-7.8 7.8l1 1.1L12 21l7.8-7.5 1-1.1a5.5 5.5 0 0 0 0-7.8z"/></svg>
            <span v-if="prefs.wish.length" class="cnt">{{ prefs.wish.length }}</span></router-link>
          <div v-if="auth.loggedIn" class="bellwrap">
            <button class="ib" title="Thông báo" @click="toggleBell"><svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9M13.7 21a2 2 0 0 1-3.4 0"/></svg>
              <span v-if="unread" class="cnt red">{{ unread }}</span></button>
            <div v-if="bell" class="panel">
              <div class="ph"><b>Thông báo</b><button v-if="notes.length" class="lnk" @click="readAll">Đánh dấu đã đọc</button></div>
              <div v-if="!notes.length" class="none">Chưa có thông báo nào.</div>
              <router-link v-for="n in notes" :key="n.id" :to="n.link || '/account'" :class="['ni', { unread: !n.read }]" @click="bell = false">
                <span :class="['kind', n.kind]">{{ n.kind === 'AUCTION' ? 'Đấu giá' : n.kind === 'ORDER' ? 'Đơn hàng' : 'Hệ thống' }}</span>
                <b>{{ n.title }}</b><p>{{ n.body }}</p><small>{{ dt(n.createdAt) }}</small></router-link>
              <router-link to="/notifications" class="all" @click="bell = false">Xem tất cả thông báo →</router-link>
            </div>
          </div>
          <router-link id="cart-target-v2" to="/cart" :class="['cartpill', { bump }]" aria-haspopup="dialog" @click.prevent="openCart">
            <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2.3"><path d="M3 4h2l2.4 11.2a2 2 0 0 0 2 1.6h7.7a2 2 0 0 0 2-1.5L21 8H6"/><circle cx="10" cy="20" r="1.3"/><circle cx="17" cy="20" r="1.3"/></svg>
            <span><b class="cc">{{ cart.count }}</b><em> món</em></span>
          </router-link>
          <router-link v-if="auth.isStaff" to="/admin" class="hdr-admin-pill v2-adm" title="Mở trang Quản trị">Quản trị</router-link>
          <div class="userwrap" @mouseenter="openUserMenu" @mouseleave="closeUserMenuSoon">
            <router-link v-if="!auth.loggedIn" to="/login" class="avatar" title="Đăng nhập">
              <svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor"><circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0z"/></svg>
            </router-link>
            <button v-else type="button" class="v2-user-btn" :aria-expanded="uOpen" aria-haspopup="menu" @click.stop="toggleUserMenu">
              <span class="avatar">
                <img v-if="auth.user?.avatarUrl" :src="auth.user.avatarUrl" class="avatar-img" alt="" />
                <template v-else>{{ (auth.user?.fullName || '?').split(' ').pop()[0] }}</template>
              </span>
              <svg class="v1-caret" :class="{ up: uOpen }" viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2.4"><path d="m6 9 6 6 6-6"/></svg>
            </button>
            <div v-if="auth.loggedIn" :class="['umenu', { open: uOpen }]" role="menu">
              <div class="umenu-head">
                <div class="umenu-avatar">
                  <img v-if="auth.user?.avatarUrl" :src="auth.user.avatarUrl" alt="" />
                  <span v-else>{{ (auth.user?.fullName || '?').split(' ').pop()[0] }}</span>
                </div>
                <div class="umenu-text">
                  <b>{{ auth.user?.fullName }}</b>
                  <small>{{ auth.user?.email }}</small>
                </div>
              </div>
              <router-link v-if="auth.isStaff" to="/admin" class="umenu-admin" @click="uOpen = false">🛡 Vào trang Quản trị</router-link>
              <router-link to="/account" @click="uOpen = false">👤 Thông tin tài khoản &amp; Đơn mua</router-link>
              <router-link to="/garage" @click="uOpen = false">🏎 Garage sưu tầm</router-link>
              <router-link to="/shelf-studio" @click="uOpen = false">🗄 Thiết kế Kệ Ảo</router-link>
              <router-link to="/compare" @click="uOpen = false">⚖ So sánh xe ({{ prefs.compare.length }})</router-link>
              <button @click="logout">Đăng xuất</button>
            </div>
          </div>
          <DisplayPopover />
          <ThemeSwitch class="tsw" />
        </div>
      </nav>
    </div>

    <transition name="mega">
      <div v-if="mega" class="mega" @mouseenter="mega = mega">
        <div class="mega-in">
          <div class="mtitle">{{ megaData[mega].title }}</div>
          <router-link v-for="t in megaData[mega].tiles" :key="t.label" :to="t.to" class="mtile" @click="mega = ''">
            <img loading="lazy" decoding="async" :src="t.img" :alt="t.label" /><span>{{ t.label }}</span>
          </router-link>
          <router-link :to="megaData[mega].all" class="mall" @click="mega = ''">Tất cả<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2.4"><path d="M5 12h14m-6-6 6 6-6 6"/></svg></router-link>
        </div>
      </div>
    </transition>
  </header>
</template>

<script setup>
import HolidayArtwork from './HolidayArtwork.vue'
import { ref, computed, onMounted, onUnmounted, watch, nextTick } from 'vue'
import { navOpen, cartOpen, isMobile } from '../stores/ui'
import { theme, effectiveHoliday, holidayDecor, visitorEffectsPaused } from '../stores/theme'
import { useRouter, useRoute } from 'vue-router'
import api from '../api'
import { useAuth } from '../stores/auth'
import { useCart } from '../stores/cart'
import { usePrefs } from '../stores/prefs'
import { vnd, dt } from '../format'
import ThemeSwitch from './ThemeSwitch.vue'
import DisplayPopover from './DisplayPopover.vue'

const QUICK_TAGS = ['1:64', '1:18', 'Porsche', 'Traxxas', 'Pin LiPo', 'Hot Wheels']
const loadHist = () => { try { return JSON.parse(localStorage.getItem('ares_search_history') || '[]') } catch { return [] } }
const searchHist = ref(loadHist())
const saveHist = term => {
  const clean = (term || '').trim()
  if (!clean) return
  searchHist.value = [clean, ...searchHist.value.filter(x => x.toLowerCase() !== clean.toLowerCase())].slice(0, 6)
  try { localStorage.setItem('ares_search_history', JSON.stringify(searchHist.value)) } catch {}
}
const removeHist = term => {
  searchHist.value = searchHist.value.filter(x => x !== term)
  try { localStorage.setItem('ares_search_history', JSON.stringify(searchHist.value)) } catch {}
}
const clearHist = () => {
  searchHist.value = []
  try { localStorage.removeItem('ares_search_history') } catch {}
}
const pickTerm = term => {
  q.value = term
  saveHist(term)
  sOpen.value = false
  router.push({ path: '/products', query: { q: term } })
  q.value = ''
}

const auth = useAuth(), cart = useCart(), prefs = usePrefs(), router = useRouter(), route = useRoute()
const showKittyLogoBow = computed(() => effectiveHoliday.value === 'kitty' && holidayDecor.value && !visitorEffectsPaused.value)
const bump = ref(false)
const openCart = () => { if (isMobile.value && route.path !== '/cart') router.push('/cart'); else if (route.path !== '/cart') cartOpen.value = true }
watch(() => cart.fly, () => { bump.value = false; requestAnimationFrame(() => { bump.value = true; setTimeout(() => bump.value = false, 250) }) })
const mega = ref(''), scrolled = ref(false), scrollY = ref(0)
const isRC = computed(() => route.path === '/products' && route.query.type === 'RC')
const isModel = computed(() => route.path === '/products' && /MODEL|DISPLAY/.test(route.query.type || ''))
const isAcc = computed(() => route.path === '/products' && route.query.grp === 'ACCESSORY')
const isCars = computed(() => (route.path === '/products' && route.query.grp !== 'ACCESSORY') || route.path.startsWith('/products/'))
const onDark = computed(() => route.meta.darkHero && scrollY.value < 380)
const onScroll = () => { scrollY.value = window.scrollY; scrolled.value = window.scrollY > 8 }

const megaData = {
  apparel: { title: 'Quần áo & Trang phục ARES', all: { path: '/products', query: { type: 'APPAREL' } }, tiles: [
    { label: 'Áo Polo Racing', img: '/images/apparel/polo-black.svg', to: { path: '/products', query: { type: 'APPAREL', q: 'polo' } } },
    { label: 'Áo Khoác Bomber', img: '/images/apparel/jacket-black.svg', to: { path: '/products', query: { type: 'APPAREL', q: 'khoác' } } },
    { label: 'Áo Hoodie Apex', img: '/images/apparel/hoodie-black.svg', to: { path: '/products', query: { type: 'APPAREL', q: 'hoodie' } } },
    { label: 'Nón Snapback', img: '/images/apparel/cap-black.svg', to: { path: '/products', query: { type: 'APPAREL', q: 'nón' } } }] },
  cars: { title: 'Danh mục xe', all: { path: '/products', query: { grp: 'TOY' } }, tiles: [
    { label: 'Xe Model', img: '/images/toys/hw-r34-0.jpg', to: { path: '/products', query: { type: 'MODEL' } } },
    { label: 'Xe RC', img: '/images/toys/traxxas-slash-0.jpg', to: { path: '/products', query: { type: 'RC' } } },
    { label: 'Xe Trưng Bày', img: '/images/toys/kyosho-countach-0.jpg', to: { path: '/products', query: { type: 'DISPLAY' } } }] },
  acc: { title: 'Phụ kiện', all: { path: '/products', query: { grp: 'ACCESSORY' } }, tiles: [
    { label: 'Pin', img: '/images/toys/lipo-2s-0.jpg', to: { path: '/products', query: { type: 'BATTERY' } } },
    { label: 'Khiển RC', img: '/images/toys/futaba-0.jpg', to: { path: '/products', query: { type: 'REMOTE' } } },
    { label: 'Bánh xe RC', img: '/images/toys/wheels-sc-0.jpg', to: { path: '/products', query: { type: 'WHEEL' } } }] }
}

const q = ref(''), sugg = ref([]), sOpen = ref(false), hl = ref(-1), searched = ref(false), sInput = ref(null)
const openSearch = async () => { if (sOpen.value && q.value.trim()) return search(); sOpen.value = !sOpen.value; await nextTick(); sInput.value?.focus() }
let timer
const suggest = () => {
  clearTimeout(timer); hl.value = -1; searched.value = false; const term = q.value.trim(); if (!term) { sugg.value = []; return }
  timer = setTimeout(async () => { const r = await api.get('/products/suggest', { params: { q: term } }); if (q.value.trim() === term) { sugg.value = r.data; searched.value = true } }, 200)
}
const esc = s => s.replace(/[&<>"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]))
const mark = name => {
  const t = q.value.trim(); const i = name.toLowerCase().indexOf(t.toLowerCase())
  return i < 0 ? esc(name) : esc(name.slice(0, i)) + '<mark>' + esc(name.slice(i, i + t.length)) + '</mark>' + esc(name.slice(i + t.length))
}
const move = d => { if (sugg.value.length) hl.value = (hl.value + d + sugg.value.length) % sugg.value.length }
const close = () => setTimeout(() => { if (!q.value.trim()) sOpen.value = false; searched.value = false }, 180)
const go = x => { sOpen.value = false; q.value = ''; sugg.value = []; router.push(`/products/${x.id}`) }
const search = () => { if (hl.value >= 0 && sugg.value[hl.value]) return go(sugg.value[hl.value]); saveHist(q.value); sOpen.value = false; router.push({ path: '/products', query: q.value ? { q: q.value } : {} }); q.value = '' }

const uOpen = ref(false)
const shortName = computed(() => {
  const parts = String(auth.user?.fullName || '').trim().split(/\s+/).filter(Boolean)
  return parts.length ? parts[parts.length - 1] : 'Tài khoản'
})
let uHoverTimer = null
const openUserMenu = () => { clearTimeout(uHoverTimer); if (auth.loggedIn) uOpen.value = true }
const closeUserMenuSoon = () => { clearTimeout(uHoverTimer); uHoverTimer = setTimeout(() => { uOpen.value = false }, 260) }
const toggleUserMenu = () => { clearTimeout(uHoverTimer); uOpen.value = !uOpen.value }

const bell = ref(false), notes = ref([]), unread = ref(0)
let poll
const loadNotes = async (force = false) => { if (!auth.loggedIn) return; if (!force && document.hidden) return; try { const r = await api.get('/account/notifications'); notes.value = r.data.items; unread.value = r.data.unread } catch {} }
const toggleBell = () => { bell.value = !bell.value; if (bell.value) loadNotes(true) }
const readAll = async () => { await api.post('/account/notifications/read'); notes.value.forEach(n => (n.read = true)); unread.value = 0 }

const hotkey = e => {
  if (((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') || (e.key === '/' && !/INPUT|TEXTAREA|SELECT/.test(document.activeElement?.tagName))) {
    e.preventDefault(); sOpen.value = true; nextTick(() => sInput.value?.focus())
  }
  if (e.key === 'Escape') { mega.value = ''; bell.value = false; uOpen.value = false; if (sOpen.value) { sOpen.value = false; q.value = ''; sugg.value = [] } }
}
const outside = e => {
  if (bell.value && !e.target.closest('.bellwrap')) bell.value = false
  if (uOpen.value && !e.target.closest('.userwrap')) uOpen.value = false
}
watch(() => auth.loggedIn, v => { v ? loadNotes(true) : (notes.value = [], unread.value = 0, uOpen.value = false) })
watch(() => route.fullPath, () => { mega.value = ''; bell.value = false; uOpen.value = false })

onMounted(() => {
  window.addEventListener('scroll', onScroll, { passive: true })
  document.addEventListener('keydown', hotkey)
  document.addEventListener('click', outside)
  onScroll()
  loadNotes(true)
  poll = setInterval(() => loadNotes(false), 30000)
})
onUnmounted(() => {
  window.removeEventListener('scroll', onScroll)
  document.removeEventListener('keydown', hotkey)
  document.removeEventListener('click', outside)
  clearInterval(poll)
  clearTimeout(uHoverTimer)
})
const logout = () => { uOpen.value = false; auth.logout(); router.push('/') }
</script>

<style scoped>
/* ===================== GIAO DIỆN 1.0 (PRECISE 74PX WHITE ARCHITECTURAL HEADER) ===================== */
.v1-hdr {
  position: sticky;
  top: 0;
  left: 0;
  right: 0;
  z-index: 90;
  height: 74px;
  background: var(--surface);
  border-bottom: 1px solid var(--border);
  font-family: 'Be Vietnam Pro', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
  transition: box-shadow 0.2s ease;
}
.v1-hdr.scrolled {
  box-shadow: 0 2px 12px rgba(0,0,0,0.08);
}
.v1-hdr-wrap {
  position: relative;
  z-index: 2;
  max-width: 1480px;
  height: 100%;
  margin: 0 auto;
  padding: 0 clamp(14px, 2.2vw, 32px);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: clamp(10px, 1.5vw, 24px);
}

/* Wordmark left */
.v1-wordmark {
  display: flex;
  align-items: center;
  gap: 6px;
  text-decoration: none;
  color: var(--text);
  font-size: 1.35rem;
  letter-spacing: -0.01em;
  flex-shrink: 0;
}
.v1-hemblem {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  margin-right: 2px;
  flex-shrink: 0;
}
.v1-wm-bold {
  font-weight: 800;
  color: var(--text);
}
.v1-wm-slash {
  font-weight: 300;
  color: var(--muted);
  margin: 0 1px;
}
.v1-wm-light {
  font-weight: 400;
  letter-spacing: 0.05em;
  color: var(--text);
}

/* Center Nav */
.v1-nav {
  display: flex;
  align-items: center;
  justify-content: center;
  flex: 1 1 auto;
  gap: clamp(6px, 0.72vw, 15px);
  height: 100%;
  min-width: 0;
  overflow: hidden;
  padding: 0 4px;
}
@media (max-width: 1560px) {
  .v1-nav a:first-child { display: none; }
}
.v1-nav a {
  text-decoration: none;
  font-size: clamp(0.75rem, 0.8vw, 0.86rem);
  font-weight: 500;
  color: var(--text);
  padding: 8px 0;
  position: relative;
  white-space: nowrap;
  flex-shrink: 0;
  transition: color 0.15s ease;
}
.v1-nav a:hover {
  color: var(--primary);
}
.v1-nav a.on {
  font-weight: 700;
  color: var(--text);
}
.v1-nav a.on::after {
  content: '';
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  height: 2px;
  background: var(--primary);
}

/* Right Tools */
.v1-tools {
  display: flex;
  align-items: center;
  flex-shrink: 0;
  gap: clamp(5px, 0.65vw, 11px);
  min-width: 0;
}
.v1-search {
  position: relative;
  display: flex;
  align-items: center;
  background: var(--bg-2);
  border: 1px solid var(--border);
  height: 34px;
  flex: 0 1 clamp(96px, 8.5vw, 148px);
  width: auto;
  min-width: 88px;
  padding: 0 8px;
  transition: border-color 0.15s ease, background 0.15s ease;
}
@media (max-width: 1580px) {
  .v1-uname { display: none; }
}
.v1-search:focus-within {
  border-color: var(--primary);
  background: var(--surface);
}
.v1-search input {
  border: none;
  background: transparent;
  outline: none;
  padding-left: 8px;
  width: 100%;
  min-width: 0;
  font-size: 0.84rem;
  color: var(--text);
  font-family: inherit;
}
.v1-search input::placeholder {
  color: var(--muted);
}
.v1-ib {
  position: relative;
  color: var(--text);
  display: flex;
  align-items: center;
  justify-content: center;
  text-decoration: none;
  transition: color 0.15s ease;
  background: none;
  border: none;
  cursor: pointer;
  padding: 4px;
}
.v1-ib:hover {
  color: var(--primary);
}
.v1-cnt {
  position: absolute;
  top: -4px;
  right: -6px;
  background: var(--primary);
  color: #ffffff;
  font-size: 0.62rem;
  font-weight: 700;
  min-width: 15px;
  height: 15px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0 2px;
}
.v1-tool-sep {
  width: 1px;
  height: 20px;
  background: var(--border);
}
.v1-cart {
  display: flex;
  align-items: center;
  gap: 6px;
  text-decoration: none;
  color: var(--text);
  font-size: 0.92rem;
  font-weight: 500;
  transition: color 0.15s ease;
}
.v1-cart:hover {
  color: var(--primary);
}
.v1-cart.bump {
  animation: bump 0.22s ease-out;
}
.v1-cart-label {
  white-space: nowrap;
}
.v1-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: var(--bg-2);
  border: 1px solid var(--border);
  color: var(--text);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 0.8rem;
  font-weight: 700;
  text-decoration: none;
  overflow: hidden;
}
.v1-avatar:hover {
  border-color: var(--primary);
}

.v1-sugg {
  position: absolute;
  top: 44px;
  right: 0;
  width: 360px;
  background: var(--surface);
  border: 1px solid var(--border);
  box-shadow: 0 16px 36px rgba(0,0,0,0.18);
  padding: 8px;
  z-index: 100;
}
.v1-si {
  display: flex;
  gap: 12px;
  align-items: center;
  padding: 8px;
  text-decoration: none;
  color: var(--text);
}
.v1-si:hover, .v1-si.hl {
  background: var(--bg-2);
}
.v1-si img {
  width: 60px;
  height: 40px;
  object-fit: cover;
}
.v1-si b {
  font-size: 0.88rem;
  display: block;
}
.v1-si small {
  color: var(--muted);
}
.v1-none {
  padding: 12px;
  color: var(--muted);
  font-size: 0.85rem;
}
.v1-all {
  width: 100%;
  padding: 10px;
  background: none;
  border: none;
  border-top: 1px solid var(--border);
  color: var(--primary);
  font-weight: 600;
  cursor: pointer;
  text-align: center;
  font-size: 0.84rem;
}

.v1-burger {
  display: none;
  width: 40px;
  height: 40px;
  background: none;
  border: none;
  cursor: pointer;
  flex-direction: column;
  justify-content: center;
  gap: 5px;
}
.v1-burger i {
  display: block;
  width: 22px;
  height: 2px;
  background: var(--text);
}

@media (max-width: 1380px) {
  .v1-hdr-wrap { padding: 0 14px; gap: 10px; }
  .v1-nav { gap: 8px; }
  .v1-nav a { font-size: 0.77rem; }
  .v1-search { flex: 0 1 112px; min-width: 84px; padding: 0 8px; }
  .v1-tools { gap: 6px; }
  .hdr-admin-pill { padding: 0 8px; font-size: .71rem; height: 28px; }
}

@media (max-width: 1120px) {
  .v1-nav { display: none; }
  .v1-burger { display: flex; }
  .v1-search { width: 170px; }
}

/* ===================== GIAO DIỆN 2.0 (ORIGINAL STYLES) ===================== */
.hdr { position: fixed; top: 0; left: 0; right: 0; z-index: 50; padding: 14px 0 0; pointer-events: none; transition: background .25s; }
.hdr.scrolled:not(.dark) { background: linear-gradient(#fff 70%, rgba(255,255,255,0)); }
.wrap { max-width: 1360px; margin: 0 auto; padding: 0 24px; display: flex; align-items: center; gap: 12px; pointer-events: auto; }
.logo { display: flex; align-items: center; gap: 6px; flex-shrink: 0; color: #4a4a4f; font-family: var(--head); font-size: 1.05rem; transition: color .25s; }
.logo img { height: 34px; } .logo b { color: var(--bronze); font-weight: 700; }
.dark .logo { color: #fff; } .dark .logo b { color: #e0b878; }
.pill { flex: 1; min-width: 0; display: flex; align-items: center; justify-content: space-between; gap: 8px; height: 44px; padding: 0 6px 0 10px; border-radius: 10px; background: var(--bronze); box-shadow: 0 10px 24px -10px rgba(111,79,34,.55); }
.menu { display: flex; align-items: center; flex: 1 1 auto; min-width: 0; height: 100%; overflow-x: auto; scrollbar-width: none; }
.menu::-webkit-scrollbar { display: none; }
.menu a { position: relative; color: #fff; font-weight: 500; font-size: clamp(.78rem, .86vw, .88rem); padding: 0 clamp(7px, .8vw, 12px); height: 100%; display: flex; align-items: center; white-space: nowrap; flex-shrink: 0; opacity: .92; }
.menu a:hover { opacity: 1; background: rgba(0,0,0,.08); color: #fff; }
.menu a.on { opacity: 1; font-weight: 700; }
.menu a.on::after { content: ''; position: absolute; left: 12px; right: 12px; bottom: 6px; height: 2px; border-radius: 2px; background: #f7d9a8; }
.tools { display: flex; align-items: center; gap: 6px; }
.ib { position: relative; width: 32px; height: 32px; border-radius: 7px; border: none; background: rgba(0,0,0,.18); color: #fff; display: flex; align-items: center; justify-content: center; cursor: pointer; }
.ib:hover { background: rgba(0,0,0,.3); color: #fff; }
.cnt { position: absolute; top: -5px; right: -5px; min-width: 16px; height: 16px; border-radius: 8px; background: #fff; color: var(--bronze-3); font-size: .62rem; font-weight: 800; display: flex; align-items: center; justify-content: center; padding: 0 3px; }
.cnt.red { background: var(--danger); color: #fff; }
.search { position: relative; display: flex; align-items: center; }
.search input { width: 0; padding: 0; border: none; outline: none; background: rgba(0,0,0,.18); color: #fff; height: 32px; border-radius: 0 7px 7px 0; font: inherit; font-size: .85rem; transition: width .25s, padding .25s; }
.search input::placeholder { color: rgba(255,255,255,.75); }
.search.open .ib { border-radius: 7px 0 0 7px; } .search.open input { width: 170px; padding: 0 10px 0 2px; }
.cartpill { display: flex; align-items: center; gap: 9px; height: 38px; padding: 0 14px; border-radius: 8px; background: rgba(0,0,0,.32); color: #fff; font-size: .95rem; font-weight: 700; border: 1px solid rgba(255,255,255,.2); box-shadow: 0 2px 8px rgba(0,0,0,.2); transition: background .15s, transform .15s; }
.cartpill .cc { font-size: 1.05rem; font-weight: 900; }
.cartpill:hover { background: rgba(0,0,0,.3); color: #fff; }
.userwrap { position: relative; }
.hdr-admin-pill { display: inline-flex; align-items: center; gap: 4px; height: 28px; padding: 0 9px; border-radius: 99px; font-size: .72rem; font-weight: 700; text-decoration: none; white-space: nowrap; flex-shrink: 0; }
.hdr-admin-pill.v1-adm { background: var(--bronze-soft); color: var(--primary); border: 1px solid var(--primary); }
.hdr-admin-pill.v1-adm:hover { background: var(--primary); color: #fff; }
.hdr-admin-pill.v2-adm { background: rgba(255,255,255,.16); color: #fff; border: 1px solid rgba(255,255,255,.35); }
.hdr-admin-pill.v2-adm:hover { background: #111; color: #fff; }
.v1-user-btn, .v2-user-btn { display: inline-flex; align-items: center; gap: 6px; padding: 2px 6px 2px 2px; border-radius: 99px; border: 1px solid var(--border); background: var(--bg-2); color: var(--text); cursor: pointer; font: 600 .8rem inherit; transition: border-color .15s ease, background .15s ease; }
.v2-user-btn { border-color: rgba(255,255,255,.25); background: rgba(0,0,0,.22); color: #fff; padding: 2px 6px 2px 2px; }
.v2-user-btn .avatar { margin-left: 0; }
.v1-user-btn:hover { border-color: var(--primary); }
.v1-uname { max-width: 82px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.v1-caret { transition: transform .18s ease; opacity: .75; }
.v1-caret.up { transform: rotate(180deg); }
.avatar { width: 32px; height: 32px; border-radius: 50%; background: #f4ebdd; color: var(--bronze-3); display: flex; align-items: center; justify-content: center; font-weight: 800; overflow: hidden; border: 2px solid transparent; transition: border-color .2s; }
.avatar:hover { border-color: var(--accent); }
.avatar-img { width: 100%; height: 100%; object-fit: cover; }
.umenu { display: none; position: absolute; right: 0; top: calc(100% + 6px); width: 256px; background: var(--surface, #fff); border-radius: 12px; box-shadow: 0 20px 40px -12px rgba(0,0,0,.3); padding: 12px; border: 1px solid var(--border); z-index: 120; }
.umenu.open, .userwrap:hover .umenu { display: flex; flex-direction: column; }
.umenu::before { content: ''; position: absolute; top: -14px; left: 0; right: 0; height: 14px; }
.umenu-admin { background: var(--bronze-soft); color: var(--primary) !important; font-weight: 700 !important; border: 1px solid color-mix(in srgb, var(--primary) 40%, transparent); margin-bottom: 4px; }
.umenu-admin:hover { background: var(--primary) !important; color: #fff !important; }
.umenu-head { display: flex; gap: 10px; align-items: center; margin-bottom: 8px; padding-bottom: 8px; border-bottom: 1px solid var(--border); }
.umenu-avatar { width: 38px; height: 38px; border-radius: 50%; background: var(--bronze-soft); color: var(--bronze-3); display: flex; align-items: center; justify-content: center; font-weight: 800; overflow: hidden; flex-shrink: 0; border: 1.5px solid var(--border); }
.umenu-avatar img { width: 100%; height: 100%; object-fit: cover; }
.umenu-text { display: flex; flex-direction: column; min-width: 0; }
.umenu-text b { font-size: .92rem; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; color: var(--text); }
.umenu-text small { color: var(--muted); font-size: .75rem; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.umenu a, .umenu button { padding: 8px; border-radius: 6px; color: var(--text); font: 500 .88rem inherit; font-family: inherit; background: none; border: none; text-align: left; cursor: pointer; }
.umenu a:hover, .umenu button:hover { background: var(--bg-2); }
.mega { pointer-events: auto; max-width: 1180px; margin: 8px auto 0; padding: 0 24px; }
.mega-in { display: grid; grid-template-columns: 1.2fr 1fr 1fr 1fr .45fr; gap: 10px; padding: 10px; border-radius: 12px; background: var(--bronze); box-shadow: 0 24px 48px -16px rgba(0,0,0,.45); }
.mtitle { display: flex; align-items: center; padding-left: 14px; color: #fff; font-family: var(--head); font-size: 1.3rem; }
.mtile { position: relative; border-radius: 8px; overflow: hidden; aspect-ratio: 1.1; background: #eee; }
.mtile img { width: 100%; height: 100%; object-fit: cover; } 
.mtile span { position: absolute; left: 0; right: 0; bottom: 0; padding: 24px 10px 8px; background: linear-gradient(transparent, rgba(0,0,0,.6)); color: #fff; font-family: var(--head); font-weight: 600; }
.mall { border-radius: 8px; background: var(--bronze-3); color: #fff; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 8px; font-family: var(--head); font-weight: 600; }
.mall:hover { background: #5a3f19; color: #fff; }
.sugg, .panel { position: absolute; top: 42px; right: 0; width: 380px; background: var(--surface); color: var(--text); border: 1px solid var(--border); border-radius: 12px; box-shadow: 0 24px 48px -12px rgba(0,0,0,.35); z-index: 70; }
.sugg { padding: 8px; }
.si { display: flex; gap: 12px; align-items: center; padding: 8px; border-radius: 8px; color: var(--text); }
.si:hover, .si.hl { background: var(--bg-2); color: var(--text); }
.si img { width: 72px; height: 45px; object-fit: cover; border-radius: 6px; flex-shrink: 0; }
.si b { display: block; font-size: .9rem; font-weight: 600; } .si small { color: var(--muted); font-size: .8rem; }
.si :deep(mark) { background: none; color: var(--bronze); font-weight: 800; }
.none { padding: 16px; color: var(--muted); font-size: .9rem; }
.all { width: 100%; background: none; border: none; border-top: 1px solid var(--border); color: var(--bronze); padding: 12px; margin-top: 4px; cursor: pointer; font: 600 .85rem inherit; font-family: inherit; }
.bellwrap { position: relative; }
.panel { right: -110px; max-height: 480px; overflow-y: auto; }
.ph { display: flex; justify-content: space-between; align-items: center; padding: 14px 18px; border-bottom: 1px solid var(--border); position: sticky; top: 0; background: var(--surface); color: var(--text); }
.lnk { background: none; border: none; color: var(--bronze); font: 600 .8rem inherit; font-family: inherit; cursor: pointer; }
.ni { display: block; padding: 14px 18px; border-bottom: 1px solid var(--border); color: var(--text); }
.ni:hover { background: var(--bg-2); color: var(--text); } .ni.unread { background: var(--bronze-soft); }
.ni b { display: block; font-size: .9rem; margin: 4px 0 2px; } .ni p { color: var(--text-2); font-size: .84rem; } .ni small { color: var(--muted); font-size: .74rem; }
.kind { font-size: .68rem; font-weight: 700; text-transform: uppercase; letter-spacing: .08em; color: var(--bronze); } .kind.AUCTION { color: #c62828; }
.burger { display: none; width: 44px; height: 44px; margin-left: -10px; border: none; background: none; cursor: pointer; flex-direction: column; justify-content: center; align-items: center; gap: 5px; color: inherit; }
.burger i { display: block; width: 22px; height: 2px; background: currentColor; }
.cartpill em { font-style: normal; }
@media (max-width: 1100px) { .menu a { padding: 0 9px; font-size: .82rem; } }
@media (max-width: 899px) {
  .burger { display: flex; } .hdr .menu, .tsw, .wl, .userwrap { display: none !important; }
  .wrap { padding: 0 14px; gap: 8px; } .pill { justify-content: flex-end; }
  .cartpill { padding: 0 10px; } .cartpill em { display: none; }
  .search.open input { position: fixed; left: 8px; right: 8px; top: 60px; width: auto !important; height: 46px; z-index: 90; border: 1.5px solid currentColor; }
  .sugg { position: fixed; left: 8px; right: 8px; top: 110px; width: auto; max-height: 60vh; overflow-y: auto; }
  .panel { position: fixed; left: 8px; right: 8px; top: 60px; width: auto; }
}
.cartpill.bump { animation: bump .22s ease-out; }
@keyframes bump { 50% { transform: scale(1.08); } }
.panel .all { display: block; text-align: center; padding: 10px; font-weight: 600; font-size: .84rem; border-top: 1px solid var(--border); }
.histpop { padding: 12px; display: flex; flex-direction: column; gap: 10px; color: var(--text); }
.hist-h { display: flex; justify-content: space-between; align-items: center; font-size: .74rem; text-transform: uppercase; letter-spacing: .06em; color: var(--muted); margin-bottom: 6px; }
.hist-h button { border: none; background: none; color: var(--primary); cursor: pointer; font-size: .74rem; }
.hist-tags { display: flex; flex-wrap: wrap; gap: 6px; }
.htag { display: inline-flex; align-items: center; border: 1px solid var(--border); border-radius: 99px; background: var(--bg); overflow: hidden; }
.htag button { border: none; background: none; color: var(--text); padding: 4px 8px 4px 10px; font-size: .78rem; cursor: pointer; }
.htag i { padding: 4px 8px 4px 2px; font-style: normal; font-size: .82rem; color: var(--muted); cursor: pointer; }
.qtag { border: 1px dashed var(--border); background: var(--bronze-soft); color: var(--text); border-radius: 99px; padding: 4px 10px; font-size: .78rem; cursor: pointer; }
.qtag:hover { border-color: var(--primary); }
</style>

