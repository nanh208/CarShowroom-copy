import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'
import './style.css'
import './theme2.css'
import './theme1.css'
import './admin-motion.css'
import './micro-motion.css'
import './v1-polish.css'
import './v1-pages.css'
import './v1-reference.css'
import './holidays.css'
import './holidays-overhaul.css'
import './kitty-racing.css'
import './stores/theme'

import motion from './motion'
import { installV1Motion } from './v1-motion'
import { installMediaLayout } from './media-layout'

createApp(App).use(createPinia()).use(router).use(motion).mount('#app')
const stopV1Motion = installV1Motion(router)
if (import.meta.hot) import.meta.hot.dispose(stopV1Motion)
const stopMediaLayout = installMediaLayout()
if (import.meta.hot) import.meta.hot.dispose(stopMediaLayout)

// Prefetch các trang hay dùng khi trình duyệt rảnh -> chuyển trang tức thì
const idle = window.requestIdleCallback || (cb => setTimeout(cb, 1500))
idle(() => {
  if (navigator.connection?.saveData) return
  ;[() => import('./views/Products.vue'), () => import('./views/ProductDetail.vue'), () => import('./views/Cart.vue'),
    () => import('./views/Checkout.vue'), () => import('./views/Account.vue')].forEach((f, i) => setTimeout(f, i * 150))
})

