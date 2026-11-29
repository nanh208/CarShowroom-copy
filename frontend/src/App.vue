<template>
  <SiteBackground />
  <RoadProgress />
  <template v-if="$route.meta.bare || $route.path.startsWith('/admin')">
    <router-view />
  </template>
  <template v-else>
    <HolidayBanner />
    <HolidayDecorOverlay />
    <HolidayEffects />
    <AppHeader /><div v-if="theme === 'v1' && !['/','/support','/about'].includes($route.path) && !/^\/auctions\/\d+/.test($route.path)" class="journal-masthead"><span>ARES SELECT / VOL. 01</span><span>RC &amp; COLLECTIBLE OBJECTS</span><router-link to="/collections">Khám phá bộ sưu tập ↗</router-link></div>
    <main>
      <router-view v-slot="{ Component, route }">
        <transition name="page" mode="out-in"><component :is="Component" :key="route.path" /></transition>
      </router-view>
    </main>
    <AppFooter />
    <ChatWidget />
    <AgentCursor />
    <CompareBar />
    <TabBar />
    <MobileNav />
    <MiniCart />
    <RecentBuyers />
    <BackToTop />
    <ProductQuickView />
  </template>
  <Toasts />
</template>

<script setup>
import AppHeader from './components/AppHeader.vue'
import SiteBackground from './components/SiteBackground.vue'
import { loadAppearance, theme } from './stores/theme'
loadAppearance()
import AppFooter from './components/AppFooter.vue'
import ChatWidget from './components/ChatWidget.vue'
import AgentCursor from './components/AgentCursor.vue'
import CompareBar from './components/CompareBar.vue'
import Toasts from './components/Toasts.vue'
import RoadProgress from './components/RoadProgress.vue'
import TabBar from './components/TabBar.vue'
import MobileNav from './components/MobileNav.vue'
import MiniCart from './components/MiniCart.vue'
import RecentBuyers from './components/RecentBuyers.vue'
import BackToTop from './components/BackToTop.vue'
import ProductQuickView from './components/ProductQuickView.vue'
import HolidayBanner from './components/HolidayBanner.vue'
import HolidayDecorOverlay from './components/HolidayDecorOverlay.vue'
import HolidayEffects from './components/HolidayEffects.vue'
import { useCart } from './stores/cart'
import { useAuth } from './stores/auth'
import api from './api'
import { watch } from 'vue'
import { loadCatalog } from './format'
loadCatalog()
// Đồng bộ giỏ lên máy chủ (để nhắc giỏ bị bỏ quên) — chỉ khi đăng nhập, debounce 4s
const cart = useCart(), auth = useAuth(); let syncT
import { usePrefs } from './stores/prefs'
const prefsStore = usePrefs()
watch(() => auth.loggedIn && auth.user?.id, v => { if (v) prefsStore.syncFromServer() }, { immediate: true })
watch(() => cart.items.map(i => i.key + ':' + i.quantity).join(), () => {
  if (!auth.loggedIn) return
  clearTimeout(syncT); syncT = setTimeout(() => api.put('/public/cart-sync', { items: cart.items.map(i => ({ productId: i.productId, variantId: i.variantId, name: i.name, image: i.image, quantity: i.quantity, unitPrice: i.unitPrice })), subtotal: cart.subtotal }).catch(() => {}), 4000)
})
</script>
