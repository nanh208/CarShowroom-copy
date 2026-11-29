<template>
  <div class="v1-home">
    <!-- 1. SUBHEADER METADATA STRIP -->
    <div class="v1-meta-strip">
      <div class="v1-meta-inner">
        <span class="v1-meta-left">ARES SELECT / VOL. 01</span>
        <span class="v1-meta-center">RC &amp; COLLECTIBLE OBJECTS</span>
        <router-link to="/collections" class="v1-meta-right">Khám phá bộ sưu tập ↗</router-link>
      </div>
    </div>

    <!-- 2. MAIN FIRST FOLD: EDITORIAL TRIPTYCH MERCHANDISING -->
    <section v-if="homeVisible('hero')" class="v1-triptych" aria-label="Editorial Showcase">
      <div class="v1-triptych-inner">
        <!-- LEFT PANEL: DIE-CAST CLOSEUP -->
        <router-link :to="{ path: '/products', query: { type: 'MODEL,DISPLAY' } }" class="v1-panel v1-panel-left">
          <img src="/images/v1/hero-left-clean.jpg" alt="01 / DIE-CAST" class="v1-panel-img" />
          <div class="v1-panel-shade" />
          <div class="v1-panel-caption">
            <span class="v1-panel-kicker">01 / DIE-CAST</span>
            <h3 class="v1-panel-title">Tỉ lệ nhỏ. Giá trị lớn.</h3>
            <span class="v1-panel-link">Xem mô hình ↗</span>
          </div>
        </router-link>

        <!-- CENTER PANEL: STUDIO DRIFT COUPE -->
        <div class="v1-panel v1-panel-center" @mouseenter="heroPaused = true" @mouseleave="heroPaused = false" @focusin="heroPaused = true" @focusout="heroPaused = false">
          <img :key="slideIdx" :src="heroSlides[slideIdx].image" :alt="heroSlides[slideIdx].name" class="v1-panel-img v1-center-img" />
          
          <div class="v1-center-header">
            <h2 class="v1-center-slogan">{{ heroSlides[slideIdx].headline }}</h2>
          </div>

          <!-- Floating product info strip anchored at bottom inside panel -->
          <div class="v1-product-strip">
            <div class="v1-strip-meta">
              <span class="v1-strip-name">{{ heroSlides[slideIdx].name }}</span>
              <span class="v1-strip-sub">{{ heroSlides[slideIdx].specs }}</span>
            </div>
            <div v-if="heroSlides[slideIdx].price != null" class="v1-strip-price">{{ vnd(heroSlides[slideIdx].price) }}</div>
            <router-link :to="heroSlides[slideIdx].link" class="v1-strip-btn">
              Khám phá xe ↗
            </router-link>
          </div>

          <!-- Slider Index 01 — 03 -->
          <div class="v1-slider-index"><button class="v1-slide-dot" type="button" :aria-pressed="heroPaused" :aria-label="heroPaused ? 'Tiếp tục trình chiếu' : 'Tạm dừng trình chiếu'" @click="heroPaused = !heroPaused">{{ heroPaused ? '▶' : 'Ⅱ' }}</button>
            <button
              v-for="(s, idx) in heroSlides"
              :key="idx"
              :class="['v1-slide-dot', { on: idx === slideIdx }]"
              :aria-label="`Slide ${idx + 1}`"
              @click.stop="slideIdx = idx"
            >
              0{{ idx + 1 }}
            </button>
            <span class="v1-slide-sep">—</span>
            <span class="v1-slide-total">0{{ heroSlides.length }}</span>
          </div>
        </div>

        <!-- RIGHT PANEL: PERFORMANCE MACRO -->
        <router-link :to="{ path: '/products', query: { type: 'RC' } }" class="v1-panel v1-panel-right">
          <img src="/images/v1/hero-right-clean.jpg" alt="02 / PERFORMANCE" class="v1-panel-img" />
          <div class="v1-panel-shade" />
          <div class="v1-panel-caption">
            <span class="v1-panel-kicker">02 / PERFORMANCE</span>
            <h3 class="v1-panel-title">Bên trong mỗi chuyển động.</h3>
            <span class="v1-panel-link">Khám phá RC ↗</span>
          </div>
        </router-link>
      </div>
    </section>

    <!-- 3. SLIM CATEGORY NAVIGATION WITH DETAILED MINIATURE VEHICLE CUTOUTS -->
    <nav class="v1-catnav" aria-label="Danh mục nổi bật">
      <div class="v1-catnav-inner" ref="catNavInnerRef" @scroll.passive="updateIndicator">
        <!-- Nền chọn xám pha đỏ rất nhạt cùng gạch chân đỏ rượu trượt từ mục cũ sang mục mới -->
        <div
          class="v1-cat-indicator"
          :style="indicatorStyle"
          aria-hidden="true"
        >
          <div class="v1-cat-indicator-bg" />
          <div class="v1-cat-indicator-line" />
        </div>

        <button
          v-for="(cat, idx) in categories"
          :key="cat.num"
          :ref="el => setCatItemRef(el, idx)"
          type="button"
          :class="[
            'v1-cat-item',
            {
              'is-active': activeCatIndex === idx,
              'is-launch-right': activeCatIndex === idx && launchDir === 'right' && isLaunching,
              'is-launch-left': activeCatIndex === idx && launchDir === 'left' && isLaunching,
              'is-launching': activeCatIndex === idx && isLaunching
            }
          ]"
          :tabindex="0"
          @click="onCatSelect(idx, cat, $event)"
          @focus="onCatFocus(idx)"
        >
          <span
            class="v1-cat-num"
            :key="`num-${idx}-${activeCatIndex === idx ? animKey : 0}`"
          >
            {{ cat.num }}
          </span>

          <div
            class="v1-cat-vehicle-box"
            :key="`veh-${idx}-${activeCatIndex === idx ? animKey : 0}`"
          >
            <img
              :src="cat.img"
              :alt="cat.name"
              class="v1-cat-img"
              loading="eager"
            />
            <!-- Vệt gạch mảnh lướt dưới xe rồi tan đi -->
            <span class="v1-cat-skid-line" aria-hidden="true" />
          </div>

          <span
            class="v1-cat-name"
            :key="`name-${idx}-${activeCatIndex === idx ? animKey : 0}`"
          >
            {{ cat.name }}
          </span>

          <!-- Đường phân cách cơ khí co nhẹ khi hover / focus -->
          <span
            v-if="idx < categories.length - 1"
            class="v1-cat-divider"
            aria-hidden="true"
          />
        </button>
      </div>
    </nav>

    <div class="v1-container">
      <!-- 4. LOWER HALF: MEANINGFUL BEAUTIFUL PRODUCT SHOPPING GRID -->
      <section v-if="homeVisible('featured')" class="v1-shop-section">
        <div class="v1-shop-header">
          <div class="v1-shop-title-wrap">
            <h2 class="v1-shop-title">ĐƯỢC GIỚI SƯU TẦM LỰA CHỌN</h2>
            <div class="v1-shop-filters">
              <button
                v-for="tab in filterTabs"
                :key="tab.key"
                :class="['v1-filter-tab', { active: activeFilter === tab.key }]"
                @click="activeFilter = tab.key"
              >
                {{ tab.label }}
              </button>
            </div>
          </div>
          <router-link to="/products" class="v1-shop-all">Xem tất cả ↗</router-link>
        </div>

        <!-- 4-COLUMN CONSISTENT PRODUCT GRID -->
        <TransitionGroup name="v1-grid" tag="div" class="v1-product-grid">
          <div
            v-for="(prod, i) in filteredProducts"
            :key="prod.id || i"
            class="v1-card"
          >
            <!-- Top Tag & Wishlist -->
            <div class="v1-card-top">
              <span v-if="prod.tag" class="v1-card-tag">{{ prod.tag }}</span>
              <button
                type="button"
                :class="['v1-card-wish', { active: prefs.isWished(prod.id) }]"
                :title="prefs.isWished(prod.id) ? 'Bỏ yêu thích' : 'Yêu thích'"
                @click.stop="toggleWish(prod)"
              >
                <svg viewBox="0 0 24 24" width="18" height="18" :fill="prefs.isWished(prod.id) ? '#6e1c24' : 'none'" stroke="currentColor" stroke-width="1.8">
                  <path d="M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z"/>
                </svg>
              </button>
            </div>

            <!-- Vehicle Photo on Seamless Pale-Gray Background -->
            <router-link :to="`/products/${prod.id}`" class="v1-card-image-wrap">
              <img
                :ref="el => setCardImgRef(el, prod.id)"
                :src="prod.image"
                :alt="prod.name"
                class="v1-card-img"
                loading="lazy"
              />
            </router-link>

            <!-- Card Information Footer -->
            <div class="v1-card-body">
              <router-link :to="`/products/${prod.id}`" class="v1-card-name">{{ prod.name }}</router-link>
              <div class="v1-card-sub">{{ prod.scaleType }}</div>
              
              <div class="v1-card-rating">
                <span class="v1-stars">
                  <svg v-for="s in 5" :key="s" viewBox="0 0 24 24" width="12" height="12" fill="currentColor">
                    <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/>
                  </svg>
                </span>
                <span class="v1-rate-text">{{ prod.reviews ? prod.rating + ' (' + prod.reviews + ' đánh giá)' : 'Chưa có đánh giá' }}</span>
              </div>

              <div class="v1-card-bottom-row">
                <div class="v1-card-price">{{ vnd(prod.price) }}</div>
                
                <div class="v1-card-actions">
                  <label class="v1-card-compare" title="So sánh mẫu xe này">
                    <input
                      type="checkbox"
                      :checked="prefs.inCompare(prod.id)"
                      @change="prefs.toggleCompare(prod)"
                    />
                    <span>So sánh</span>
                  </label>

                  <!-- Deep Oxblood Square Shopping Bag Button -->
                  <button
                    type="button"
                    class="v1-card-buy-btn"
                    :title="prod.stock > 0 ? `Thêm ${prod.name} vào giỏ` : 'Xem sản phẩm'"
                    :disabled="busyProduct === prod.id"
                    @click.stop="addToCart(prod, $event)"
                  >
                    <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2">
                      <path d="M6 2L3 6v14a2 2 0 002 2h14a2 2 0 002-2V6l-3-4H6z"/><line x1="3" y1="6" x2="21" y2="6"/><path d="M16 10a4 4 0 01-8 0"/>
                    </svg>
                  </button>
                </div>
              </div>
            </div>
          </div>
        </TransitionGroup>

        <!-- EXACT NARROW TRUST BAR DIRECTLY BELOW PRODUCT GRID (FROM IMAGE #4) -->
        <div class="v1-trust-bar">
          <div class="v1-trust-inner">
            <div class="v1-trust-item">
              <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8">
                <path d="M12 2L3 6v6c0 5.5 3.8 10.7 9 12 5.2-1.3 9-6.5 9-12V6l-9-4z"/><polyline points="9 12 11 14 15 10"/>
              </svg>
              <span>Chính hãng</span>
            </div>
            <div class="v1-trust-sep" />
            <div class="v1-trust-item">
              <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8">
                <path d="M21.5 2v6h-6M2.5 22v-6h6"/><path d="M20 11.5A8.5 8.5 0 005.1 7.1L2.5 10M4 12.5A8.5 8.5 0 0018.9 16.9l2.6-2.9"/>
              </svg>
              <span>Đổi trả 7 ngày</span>
            </div>
            <div class="v1-trust-sep" />
            <div class="v1-trust-item">
              <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8">
                <path d="M14.7 6.3a4 4 0 00-5.4 5.4L3 18l3 3 6.3-6.3a4 4 0 005.4-5.4l-2.5 2.5-2.5-.5-.5-2.5 2.5-2.5z"/><path d="M18 3l3 3-2 2-3-3 2-2z"/>
              </svg>
              <span>Hỗ trợ kỹ thuật</span>
            </div>
            <div class="v1-trust-sep" />
            <div class="v1-trust-item">
              <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8">
                <path d="M21 16V8a2 2 0 00-1-1.73l-7-4a2 2 0 00-2 0l-7 4A2 2 0 003 8v8a2 2 0 001 1.73l7 4a2 2 0 002 0l7-4A2 2 0 0021 16z"/><polyline points="3.27 6.96 12 12.01 20.73 6.96"/><line x1="12" y1="22.08" x2="12" y2="12"/>
              </svg>
              <span>Đóng gói bảo vệ</span>
            </div>
          </div>
        </div>
      </section>

      <V1HomeSections :products="products" :flash="flash" :bundles="bundles" :auctions="auctions" :reviews="reviews" :layout="layout" />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick, watch } from 'vue'
import { vnd } from '../format'
import V1HomeSections from './V1HomeSections.vue'
import { addById } from '../cartAdd'
import { useRouter } from 'vue-router'
import { useCart } from '../stores/cart'
import { usePrefs, toast } from '../stores/prefs'
import { flyToCart } from '../motion'
import ProductCard from './ProductCard.vue'

const props = defineProps({
  products: { type: Array, default: () => [] },
  flash: { type: Array, default: () => [] },
  auctions: { type: Array, default: () => [] },
  reviews: { type: Array, default: () => [] },
  bundles: { type: Array, default: () => [] },
  layout: { type: Array, default: () => [] }
})

const router = useRouter()
const cart = useCart()
const prefs = usePrefs()
const homeVisible = key => props.layout.find(x => x.key === key)?.visible !== false
const cardImgRefs = {}
const setCardImgRef = (el, id) => { if (el) cardImgRefs[id] = el }
const email = ref('')

// Triptych center slider slides
const slideIdx = ref(0)
const heroSlides = computed(() => [
  { sku: 'AR-V1-HPI-RS4', term: 'drift', image: '/images/v1/hero-center-clean.jpg', headline: 'Đam mê, ở một đẳng cấp khác.', specs: '1:10 / 4WD / Drift' },
  { sku: 'AR-V1-PORSCHE-GT3RS', term: 'porsche', image: '/images/v1/prod-2-clean.jpg', headline: 'Tỉ lệ nhỏ. Giá trị lớn.', specs: '1:18 / Collector Series' },
  { sku: 'AR-TRAXXAS-XMAXX', term: 'x-maxx', image: '/images/v1/prod-1-clean.jpg', headline: 'Uy lực trên mọi địa hình.', specs: '1:5 / RC / Off-road' }
].map(s => {
  const p = props.products.find(p => p.sku === s.sku) || props.products.find(p => p.name?.toLowerCase().includes(s.term))
  return { ...s, name: p?.name || 'Khám phá bộ sưu tập', price: p?.price, link: p ? '/products/' + p.id : '/products', specs: p ? [p.scale, p.type].filter(Boolean).join(' / ') : s.specs }
}))
const heroPaused = ref(false)
let heroTimer
onMounted(() => { heroTimer = setInterval(() => { if (!heroPaused.value && !document.hidden && !window.matchMedia('(prefers-reduced-motion: reduce)').matches) slideIdx.value = (slideIdx.value + 1) % heroSlides.value.length }, 6500) })
onUnmounted(() => clearInterval(heroTimer))

// 6 Categories with exact realistic vehicle cutouts from Image #4
const categories = [
  {
    num: '01',
    name: 'Xe Drift',
    filterKey: 'rc',
    img: '/images/v1/cat-icon-1.png',
    to: { path: '/products', query: { type: 'RC', q: 'drift' } }
  },
  {
    num: '02',
    name: 'Xe địa hình',
    filterKey: 'rc',
    img: '/images/v1/cat-icon-2.png',
    to: { path: '/products', query: { type: 'RC' } }
  },
  {
    num: '03',
    name: 'Mô hình 1:64',
    filterKey: 'model',
    img: '/images/v1/cat-icon-3.png',
    to: { path: '/products', query: { scale: '1:64' } }
  },
  {
    num: '04',
    name: 'Mô hình 1:18',
    filterKey: 'model',
    img: '/images/v1/cat-icon-4.png',
    to: { path: '/products', query: { scale: '1:18' } }
  },
  {
    num: '05',
    name: 'Điều khiển',
    filterKey: 'all',
    img: '/images/v1/cat-icon-5.png',
    to: { path: '/products', query: { type: 'REMOTE' } }
  },
  {
    num: '06',
    name: 'Pin & Linh kiện',
    filterKey: 'all',
    img: '/images/v1/cat-icon-6.png',
    to: { path: '/products', query: { grp: 'ACCESSORY' } }
  }
]

// --- 3. CATEGORY NAVIGATION MECHANICAL ANIMATION STATE ---
const catNavInnerRef = ref(null)
const catItemRefs = ref([])
const setCatItemRef = (el, idx) => {
  if (el) {
    catItemRefs.value[idx] = el.$el || el
  }
}

const activeCatIndex = ref(0)
const launchDir = ref('right')
const isLaunching = ref(false)
const animKey = ref(0)
let launchTimer = null

const indicatorStyle = ref({
  transform: 'translate3d(0, 0, 0)',
  width: '16.666%',
  opacity: 1
})

const updateIndicator = () => {
  const el = catItemRefs.value[activeCatIndex.value]
  if (el && catNavInnerRef.value) {
    const parentRect = catNavInnerRef.value.getBoundingClientRect()
    const itemRect = el.getBoundingClientRect()
    const left = itemRect.left - parentRect.left + (catNavInnerRef.value.scrollLeft || 0)
    indicatorStyle.value = {
      transform: `translate3d(${left}px, 0, 0)`,
      width: `${itemRect.width}px`,
      opacity: 1
    }
  }
}

const onCatSelect = (idx, cat, e) => {
  if (idx !== activeCatIndex.value) {
    launchDir.value = idx > activeCatIndex.value ? 'right' : 'left'
    activeCatIndex.value = idx
  } else {
    launchDir.value = 'right'
  }
  
  if (cat?.filterKey) {
    activeFilter.value = cat.filterKey
  }
  
  if (launchTimer) clearTimeout(launchTimer)
  isLaunching.value = false
  animKey.value++
  nextTick(() => {
    isLaunching.value = true
    updateIndicator()
    launchTimer = setTimeout(() => {
      isLaunching.value = false
    }, 850)
  })
}

const onCatFocus = (idx) => {
  if (idx !== activeCatIndex.value) {
    launchDir.value = idx > activeCatIndex.value ? 'right' : 'left'
    activeCatIndex.value = idx
    isLaunching.value = false
    animKey.value++
    nextTick(() => {
      isLaunching.value = true
      updateIndicator()
      if (launchTimer) clearTimeout(launchTimer)
      launchTimer = setTimeout(() => {
        isLaunching.value = false
      }, 850)
    })
  }
}

let resizeObserver = null
onMounted(() => {
  nextTick(() => {
    updateIndicator()
  })
  window.addEventListener('resize', updateIndicator)
  if (typeof ResizeObserver !== 'undefined' && catNavInnerRef.value) {
    resizeObserver = new ResizeObserver(() => {
      updateIndicator()
    })
    resizeObserver.observe(catNavInnerRef.value)
  }
})

onUnmounted(() => {
  window.removeEventListener('resize', updateIndicator)
  if (resizeObserver) resizeObserver.disconnect()
  if (launchTimer) clearTimeout(launchTimer)
})

// Shopping Grid filter tabs
const activeFilter = ref('all')
const filterTabs = [
  { key: 'all', label: 'Tất cả' },
  { key: 'rc', label: 'Xe RC' },
  { key: 'model', label: 'Mô hình' },
  { key: 'under5m', label: 'Dưới 5 triệu' }
]

// Products retain the live database identity, prices, variants and inventory.
const curatedProducts = computed(() => {
  const preferred = ['AR-TRAXXAS-XMAXX', 'AR-V1-PORSCHE-GT3RS', 'AR-TRAXXAS-TRX4', 'AR-V1-SKYLINE-R34']
  let list = props.products.filter(p => p.active !== false)
  if (activeFilter.value === 'all') list = [...preferred.map(sku => list.find(p => p.sku === sku)).filter(Boolean), ...list.filter(p => !preferred.includes(p.sku))]
  return list.map(p => ({ ...p, tag: p.isNew ? 'Mới về' : p.sold > 0 ? 'Bán chạy' : '', scaleType: [p.scale, p.type === 'RC' ? 'Xe RC' : 'Mô hình'].filter(Boolean).join(' / '), rating: p.rating || 0, reviews: p.reviewCount || 0, image: p.images?.[0], category: p.type === 'RC' ? 'rc' : ['MODEL', 'DISPLAY'].includes(p.type) ? 'model' : 'accessory' }))
})

const filteredProducts = computed(() => {
  const items = curatedProducts.value
  if (activeFilter.value === 'rc') return items.filter(p => p.category === 'rc').slice(0, 4)
  if (activeFilter.value === 'model') return items.filter(p => p.category === 'model').slice(0, 4)
  if (activeFilter.value === 'under5m') return items.filter(p => p.price < 5000000).slice(0, 4)
  return items.slice(0, 4)
})

const toggleWish = prod => {
  prefs.toggleWish({ id: prod.id, name: prod.name, price: prod.price, images: [prod.image] })
}

const busyProduct = ref(null)
const addToCart = async (prod, e) => {
  if (busyProduct.value != null) return
  if (prod.stock <= 0) return router.push('/products/' + prod.id)
  busyProduct.value = prod.id
  const origin = cardImgRefs[prod.id] || e.currentTarget
  try {
    if (await addById(prod.id)) { flyToCart(prod.image, origin); toast('Đã thêm “' + prod.name + '” vào giỏ hàng') }
    else router.push('/products/' + prod.id)
  } catch { router.push('/products/' + prod.id) }
  finally { busyProduct.value = null }
}
</script>

<style scoped>
.v1-home {
  background: var(--bg, #ffffff);
  color: var(--text, #111111);
  font-family: 'Be Vietnam Pro', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
  padding-bottom: 24px;
}

/* 1. SUBHEADER METADATA STRIP */
.v1-meta-strip {
  border-bottom: 1px solid var(--border, #e5e5e7);
  background: var(--surface, #ffffff);
  height: 38px;
  display: flex;
  align-items: center;
}
.v1-meta-inner {
  width: 100%;
  max-width: 1480px;
  margin: 0 auto;
  padding: 0 32px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 0.72rem;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: var(--muted, #737373);
  font-weight: 600;
}
.v1-meta-right {
  color: var(--text, #111111);
  text-decoration: none;
  transition: color 0.15s ease;
}
.v1-meta-right:hover {
  color: var(--primary, #6e1c24);
}

/* 2. MAIN FIRST FOLD: EDITORIAL TRIPTYCH */
.v1-triptych {
  width: 100%;
  border-bottom: 1px solid var(--border, #e5e5e7);
  background: #000000;
}
.v1-triptych-inner {
  display: grid;
  grid-template-columns: 24% 52% 24%;
  height: 440px;
  width: 100%;
}
.v1-panel {
  position: relative;
  overflow: hidden;
  display: block;
  text-decoration: none;
  background: #111111;
}
.v1-panel-img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}
.v1-panel:hover .v1-panel-img {
  transform: scale(1.03);
}
.v1-panel-shade {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(0,0,0,0.05) 0%, rgba(0,0,0,0.3) 50%, rgba(0,0,0,0.85) 100%);
}
.v1-panel-caption {
  position: absolute;
  left: 24px;
  right: 24px;
  bottom: 24px;
  z-index: 2;
  color: #ffffff;
}
.v1-panel-kicker {
  display: block;
  font-size: 0.72rem;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  font-weight: 700;
  opacity: 0.85;
  margin-bottom: 4px;
}
.v1-panel-title {
  font-size: 1.15rem;
  font-weight: 600;
  line-height: 1.25;
  margin: 0 0 8px;
  color: #ffffff;
}
.v1-panel-link {
  font-size: 0.8rem;
  font-weight: 500;
  color: #e5e5e7;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  transition: color 0.15s ease;
}
.v1-panel:hover .v1-panel-link {
  color: #ffffff;
  text-decoration: underline;
}

/* CENTER PANEL */
.v1-panel-center {
  position: relative;
  overflow: hidden;
  border-left: 1px solid rgba(255,255,255,0.15);
  border-right: 1px solid rgba(255,255,255,0.15);
}
.v1-center-header {
  position: absolute;
  top: 36px;
  left: 36px;
  z-index: 2;
  max-width: 440px;
}
.v1-center-slogan {
  font-size: 1.85rem;
  font-weight: 500;
  line-height: 1.2;
  color: #111111;
  letter-spacing: -0.02em;
  margin: 0;
}

/* FLOATING PRODUCT STRIP IN CENTER PANEL */
.v1-product-strip {
  position: absolute;
  left: 20px;
  right: 110px;
  bottom: 20px;
  z-index: 3;
  background: color-mix(in srgb, var(--surface, #ffffff) 96%, transparent);
  border: 1px solid var(--border, #e5e5e7);
  padding: 10px 18px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}
.v1-strip-meta {
  display: flex;
  flex-direction: column;
}
.v1-strip-name {
  font-weight: 700;
  font-size: 0.95rem;
  color: var(--text, #111111);
  letter-spacing: 0.02em;
}
.v1-strip-sub {
  font-size: 0.76rem;
  color: var(--muted, #737373);
}
.v1-strip-price {
  font-weight: 700;
  font-size: 1.05rem;
  color: var(--text, #111111);
  white-space: nowrap;
}
.v1-strip-btn {
  background: var(--primary, #6e1c24);
  color: #ffffff;
  text-decoration: none;
  font-size: 0.82rem;
  font-weight: 600;
  padding: 9px 18px;
  white-space: nowrap;
  transition: background 0.15s ease;
}
.v1-strip-btn:hover {
  background: var(--primary-hover, #56141a);
  color: #ffffff;
}

/* SLIDER INDEX */
.v1-slider-index {
  position: absolute;
  right: 20px;
  bottom: 25px;
  z-index: 3;
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 0.78rem;
  font-weight: 600;
  color: var(--muted, #737373);
}
.v1-slide-dot {
  background: none;
  border: none;
  color: var(--muted, #8c8c8c);
  font: inherit;
  font-weight: 600;
  cursor: pointer;
  padding: 2px 4px;
  transition: color 0.15s ease;
}
.v1-slide-dot.on {
  color: var(--text, #111111);
  font-weight: 800;
}
.v1-slide-sep {
  opacity: 0.5;
}
.v1-slide-total {
  color: #8c8c8c;
}

/* 3. CATEGORY NAVIGATION WITH MINI SILHOUETTES & MECHANICAL DYNAMICS */
.v1-catnav {
  background: var(--surface, #ffffff);
  border-bottom: 1px solid var(--border, #e5e5e7);
  position: relative;
  user-select: none;
}
.v1-catnav-inner {
  max-width: 1480px;
  margin: 0 auto;
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  grid-template-rows: 56px;
  grid-auto-flow: column;
  height: 56px;
  position: relative;
  overflow: hidden;
}

/* Seamless Sliding Active Indicator */
.v1-cat-indicator {
  position: absolute;
  top: 0;
  bottom: 0;
  left: 0;
  height: 100%;
  pointer-events: none;
  z-index: 1;
  transition: transform 580ms cubic-bezier(0.22, 1, 0.36, 1), width 580ms cubic-bezier(0.22, 1, 0.36, 1);
  will-change: transform, width;
}
.v1-cat-indicator-bg {
  position: absolute;
  inset: 0;
  background: color-mix(in srgb, var(--primary, #6e1c24) 7%, transparent);
}
.v1-cat-indicator-line {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  height: 2.5px;
  background: var(--primary, #6e1c24);
}

/* Category Item Button */
.v1-cat-item {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 0 6px;
  background: none;
  border: none;
  color: var(--text, #111111);
  font: inherit;
  z-index: 2;
  outline: none;
  cursor: pointer;
  white-space: nowrap;
  -webkit-tap-highlight-color: transparent;
  transition: color 220ms ease;
}
.v1-cat-item:first-child::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 1px;
  height: 26px;
  background: var(--border, #ebebeb);
  pointer-events: none;
}
.v1-cat-item:focus-visible {
  outline: 2px solid var(--primary, #6e1c24);
  outline-offset: -2px;
}

/* Mechanical Responding Divider */
.v1-cat-divider {
  position: absolute;
  right: 0;
  top: 50%;
  transform: translateY(-50%) scaleY(1);
  width: 1px;
  height: 26px;
  background: var(--border, #ebebeb);
  transition: transform 260ms cubic-bezier(0.22, 1, 0.36, 1), opacity 260ms ease, background-color 200ms ease;
  pointer-events: none;
}
.v1-cat-item:hover .v1-cat-divider,
.v1-cat-item:focus-visible .v1-cat-divider,
.v1-cat-item:active .v1-cat-divider,
.v1-cat-item:has(+ .v1-cat-item:hover) .v1-cat-divider,
.v1-cat-item:has(+ .v1-cat-item:focus-visible) .v1-cat-divider {
  transform: translateY(-50%) scaleY(0.55);
  opacity: 0.45;
  background: var(--primary, #6e1c24);
}

/* Number Index */
.v1-cat-num {
  font-size: 0.72rem;
  color: var(--muted, #999999);
  font-weight: 600;
  letter-spacing: 0.05em;
  transition: color 220ms ease;
  display: inline-block;
  will-change: transform, opacity;
}
.v1-cat-item.is-active .v1-cat-num {
  color: var(--primary, #6e1c24);
}

/* Vehicle Box & Cutout Image */
.v1-cat-vehicle-box {
  position: relative;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 26px;
  min-width: 48px;
}
.v1-cat-img {
  height: 20px;
  width: auto;
  max-width: 58px;
  object-fit: contain;
  display: block;
  transition: transform 260ms cubic-bezier(0.22, 1, 0.36, 1), filter 220ms ease;
  will-change: transform;
}
:global(html[data-mode="dark"]) .v1-cat-img {
  filter: invert(1) brightness(1.18);
}
.v1-cat-icon {
  display: inline-flex;
  align-items: center;
  color: var(--text, #222222);
  transition: transform 260ms cubic-bezier(0.22, 1, 0.36, 1), color 220ms ease;
  will-change: transform;
}
.v1-cat-item.is-active .v1-cat-icon {
  color: var(--primary, #6e1c24);
}

/* Ground Streak / Skid Mark Under Vehicle */
.v1-cat-skid-line {
  position: absolute;
  bottom: 0px;
  left: 2px;
  right: 2px;
  height: 1.5px;
  background: var(--text, #333333);
  opacity: 0;
  pointer-events: none;
  border-radius: 1px;
}

/* Category Label Name */
.v1-cat-name {
  font-size: 0.84rem;
  font-weight: 600;
  white-space: nowrap;
  transition: color 220ms ease;
  display: inline-block;
  will-change: transform, opacity;
}
.v1-cat-item.is-active .v1-cat-name {
  color: var(--primary, #6e1c24);
  font-weight: 700;
}

/* 1. HOVER, FOCUS & MOBILE TOUCH REACTION */
.v1-cat-item:hover .v1-cat-icon,
.v1-cat-item:focus-visible .v1-cat-icon,
.v1-cat-item:active .v1-cat-icon,
.v1-cat-item:hover .v1-cat-img,
.v1-cat-item:focus-visible .v1-cat-img,
.v1-cat-item:active .v1-cat-img {
  transform: translate3d(7px, -2px, 0);
  color: var(--primary, #6e1c24);
}
.v1-cat-item:hover .v1-cat-name,
.v1-cat-item:focus-visible .v1-cat-name,
.v1-cat-item:active .v1-cat-name {
  color: var(--primary, #6e1c24);
}

/* 2. CLICK SELECTION MECHANICAL KEYFRAME ANIMATIONS */
/* Car Launch Rightwards */
@keyframes v1-car-launch-right {
  0% {
    transform: translate3d(0, 0, 0);
  }
  16% {
    /* Lấy đà lùi khoảng 5px, nhún nhẹ đuôi xe */
    transform: translate3d(-5px, 1.2px, 0);
  }
  48% {
    /* Tiến lên 24px, đầu xe ngóc nhẹ */
    transform: translate3d(24px, -1.5px, 0);
  }
  72% {
    /* Hồi vị qua lố nhẹ 2px */
    transform: translate3d(-2px, 0.6px, 0);
  }
  88% {
    /* Độ nảy nhẹ như hệ thống treo dập dao động */
    transform: translate3d(1px, -0.2px, 0);
  }
  100% {
    transform: translate3d(0, 0, 0);
  }
}

/* Car Launch Leftwards */
@keyframes v1-car-launch-left {
  0% {
    transform: translate3d(0, 0, 0);
  }
  16% {
    /* Lấy đà lùi theo hướng đối diện */
    transform: translate3d(5px, 1.2px, 0);
  }
  48% {
    /* Tiến mạnh sang trái 24px */
    transform: translate3d(-24px, -1.5px, 0);
  }
  72% {
    /* Hồi vị qua lố */
    transform: translate3d(2px, 0.6px, 0);
  }
  88% {
    /* Độ nảy nhẹ hệ thống treo */
    transform: translate3d(-1px, -0.2px, 0);
  }
  100% {
    transform: translate3d(0, 0, 0);
  }
}

/* Skid Line Rightwards */
@keyframes v1-skid-right {
  0% {
    transform: scaleX(0);
    transform-origin: left center;
    opacity: 0.85;
  }
  30% {
    transform: scaleX(1);
    transform-origin: left center;
    opacity: 0.75;
  }
  100% {
    transform: scaleX(1.4) translate3d(16px, 0, 0);
    transform-origin: left center;
    opacity: 0;
  }
}

/* Skid Line Leftwards */
@keyframes v1-skid-left {
  0% {
    transform: scaleX(0);
    transform-origin: right center;
    opacity: 0.85;
  }
  30% {
    transform: scaleX(1);
    transform-origin: right center;
    opacity: 0.75;
  }
  100% {
    transform: scaleX(1.4) translate3d(-16px, 0, 0);
    transform-origin: right center;
    opacity: 0;
  }
}

/* Category Name: Trượt lên nhẹ rồi trở lại từ dưới (380ms) */
@keyframes v1-text-shift {
  0% {
    transform: translate3d(0, 0, 0);
    opacity: 1;
  }
  30% {
    transform: translate3d(0, -6px, 0);
    opacity: 0.25;
  }
  40% {
    transform: translate3d(0, 6px, 0);
    opacity: 0.25;
  }
  100% {
    transform: translate3d(0, 0, 0);
    opacity: 1;
  }
}

/* Index Number: Xuất hiện trễ khoảng 80-100ms (320ms, delay 90ms) */
@keyframes v1-num-stagger {
  0% {
    transform: translate3d(0, 0, 0);
    opacity: 0.6;
  }
  35% {
    transform: translate3d(0, -4px, 0);
    opacity: 0.25;
  }
  55% {
    transform: translate3d(0, 4px, 0);
    opacity: 0.35;
  }
  100% {
    transform: translate3d(0, 0, 0);
    opacity: 0.95;
  }
}

/* Animation trigger classes */
.v1-cat-item.is-launch-right .v1-cat-icon,
.v1-cat-item.is-launch-right .v1-cat-img {
  animation: v1-car-launch-right 780ms cubic-bezier(0.22, 1, 0.36, 1) forwards;
}
.v1-cat-item.is-launch-left .v1-cat-icon,
.v1-cat-item.is-launch-left .v1-cat-img {
  animation: v1-car-launch-left 780ms cubic-bezier(0.22, 1, 0.36, 1) forwards;
}
.v1-cat-item.is-launch-right .v1-cat-skid-line {
  animation: v1-skid-right 620ms cubic-bezier(0.22, 1, 0.36, 1) forwards;
}
.v1-cat-item.is-launch-left .v1-cat-skid-line {
  animation: v1-skid-left 620ms cubic-bezier(0.22, 1, 0.36, 1) forwards;
}
.v1-cat-item.is-launching .v1-cat-name {
  animation: v1-text-shift 380ms cubic-bezier(0.22, 1, 0.36, 1) forwards;
}
.v1-cat-item.is-launching .v1-cat-num {
  animation: v1-num-stagger 320ms cubic-bezier(0.22, 1, 0.36, 1) 90ms forwards;
}

/* Responsive & Reduced Motion */
@media (max-width: 1180px) {
  .v1-catnav-inner {
    overflow-x: auto;
    scrollbar-width: none;
    -webkit-overflow-scrolling: touch;
    grid-template-columns: repeat(6, minmax(170px, 1fr));
  }
  .v1-catnav-inner::-webkit-scrollbar {
    display: none;
  }
  .v1-cat-item {
    min-width: 170px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .v1-cat-indicator,
  .v1-cat-icon,
  .v1-cat-name,
  .v1-cat-num,
  .v1-cat-skid-line,
  .v1-cat-divider {
    transition: none !important;
    animation: none !important;
  }
}

/* CONTAINER */
.v1-container {
  max-width: 1480px;
  margin: 0 auto;
  padding: 0 32px;
}

/* 4. PRODUCT SHOPPING GRID SECTION */
.v1-shop-section {
  padding: 40px 0 24px;
}
.v1-shop-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-bottom: 16px;
  border-bottom: 1px solid #e5e5e7;
  margin-bottom: 24px;
  flex-wrap: wrap;
  gap: 16px;
}
.v1-shop-title-wrap {
  display: flex;
  align-items: center;
  gap: 32px;
  flex-wrap: wrap;
}
.v1-shop-title {
  font-size: 1.2rem;
  font-weight: 700;
  letter-spacing: 0.04em;
  margin: 0;
  color: var(--text, #111111);
  text-transform: uppercase;
}
.v1-shop-filters {
  display: flex;
  gap: 20px;
}
.v1-filter-tab {
  background: none;
  border: none;
  padding: 6px 0;
  font-size: 0.92rem;
  font-weight: 500;
  color: var(--muted, #737373);
  cursor: pointer;
  position: relative;
  transition: color 0.15s ease;
}
.v1-filter-tab:hover {
  color: var(--text, #111111);
}
.v1-filter-tab.active {
  color: var(--text, #111111);
  font-weight: 700;
}
.v1-filter-tab.active::after {
  content: '';
  position: absolute;
  bottom: -17px;
  left: 0;
  right: 0;
  height: 2px;
  background: var(--primary, #6e1c24);
}
.v1-shop-all {
  font-size: 0.88rem;
  font-weight: 600;
  color: var(--text, #111111);
  text-decoration: none;
  transition: color 0.15s ease;
}
.v1-shop-all:hover {
  color: var(--primary, #6e1c24);
}

/* 4-COLUMN CONSISTENT PRODUCT GRID */
.v1-product-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 24px;
}
.v1-card {
  display: flex;
  flex-direction: column;
  position: relative;
  background: var(--surface, #ffffff);
  padding: 10px;
  border: 1px solid var(--border, #e5e5e7);
  border-radius: 6px;
}
.v1-card-top {
  position: absolute;
  top: 10px;
  left: 10px;
  right: 10px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  z-index: 5;
  pointer-events: none;
}
.v1-card-tag {
  border: 1px solid var(--primary, #6e1c24);
  color: var(--primary, #6e1c24);
  font-size: 0.72rem;
  font-weight: 700;
  padding: 2px 7px;
  background: color-mix(in srgb, var(--surface, #ffffff) 92%, transparent);
  letter-spacing: 0.02em;
}
.v1-card-wish {
  pointer-events: auto;
  background: none;
  border: none;
  color: #888888;
  cursor: pointer;
  padding: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: color 0.15s ease, transform 0.15s ease;
}
.v1-card-wish:hover, .v1-card-wish.active {
  color: #6e1c24;
  transform: scale(1.1);
}
.v1-card-image-wrap {
  display: block;
  aspect-ratio: 16/10;
  background: var(--tile, #f4f4f6);
  overflow: hidden;
  position: relative;
}
.v1-card-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.35s ease;
}
.v1-card:hover .v1-card-img {
  transform: scale(1.03);
}

.v1-card-body {
  padding: 14px 2px 4px;
  display: flex;
  flex-direction: column;
  flex: 1;
}
.v1-card-name {
  font-weight: 700;
  font-size: 0.95rem;
  color: var(--text, #111111);
  text-decoration: none;
  margin-bottom: 2px;
  line-height: 1.3;
  transition: color 0.15s ease;
}
.v1-card-name:hover {
  color: var(--primary, #6e1c24);
}
.v1-card-sub {
  font-size: 0.78rem;
  color: var(--muted, #737373);
  margin-bottom: 6px;
}
.v1-card-rating {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 12px;
}
.v1-stars {
  display: flex;
  color: var(--text, #111111);
}
.v1-rate-text {
  font-size: 0.74rem;
  color: var(--muted, #737373);
}
.v1-card-bottom-row {
  margin-top: auto;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.v1-card-price {
  font-size: 1.08rem;
  font-weight: 800;
  color: var(--text, #111111);
  font-feature-settings: 'tnum';
}
.v1-card-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}
.v1-card-compare {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 0.76rem;
  color: var(--muted, #737373);
  cursor: pointer;
  user-select: none;
}
.v1-card-compare input {
  accent-color: var(--primary, #6e1c24);
  cursor: pointer;
}
.v1-card-buy-btn {
  width: 34px;
  height: 34px;
  background: var(--primary, #6e1c24);
  color: #ffffff;
  border: none;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: background-color 0.15s ease, transform 0.15s ease;
}
.v1-card-buy-btn:hover {
  background: var(--primary-hover, #56141a);
  transform: scale(1.05);
}

/* 5. BENTO EDITORIAL SPOTLIGHT */
.v1-bento-section {
  margin: 48px 0;
  border-top: 1px solid var(--border, #e5e5e7);
  padding-top: 32px;
}
.v1-eyebrow {
  display: block;
  font-size: 0.72rem;
  font-weight: 700;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: var(--primary, #6e1c24);
  margin-bottom: 4px;
}
.v1-section-title {
  font-size: 1.15rem;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.04em;
  margin: 0;
  color: var(--text, #111111);
}
.v1-bento-grid {
  display: grid;
  grid-template-columns: 1.4fr 1fr;
  grid-template-rows: 220px 220px;
  gap: 20px;
  margin-top: 20px;
}
.v1-bento-card {
  position: relative;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  padding: 24px;
  text-decoration: none;
  color: #ffffff;
  background: #111111;
}
.v1-bento-main {
  grid-row: span 2;
  padding: 36px;
}
.v1-bento-bg {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.4s ease;
}
.v1-bento-card:hover .v1-bento-bg {
  transform: scale(1.03);
}
.v1-bento-overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(0,0,0,0.1) 0%, rgba(0,0,0,0.45) 50%, rgba(0,0,0,0.9) 100%);
}
.v1-bento-content {
  position: relative;
  z-index: 2;
}
.v1-bento-tag {
  display: inline-block;
  font-size: 0.7rem;
  font-weight: 700;
  letter-spacing: 0.1em;
  color: #ffffff;
  background: #6e1c24;
  padding: 3px 8px;
  margin-bottom: 10px;
}
.v1-bento-content h4 {
  font-size: 1.25rem;
  font-weight: 700;
  color: #ffffff;
  margin: 0 0 8px;
  line-height: 1.3;
}
.v1-bento-content p {
  font-size: 0.85rem;
  color: #d1d1d6;
  line-height: 1.5;
  margin: 0 0 14px;
  max-width: 480px;
}
.v1-bento-btn {
  display: inline-block;
  background: #ffffff;
  color: #111111;
  font-size: 0.82rem;
  font-weight: 700;
  padding: 8px 18px;
  transition: background 0.15s ease, color 0.15s ease;
}
.v1-bento-card:hover .v1-bento-btn {
  background: #6e1c24;
  color: #ffffff;
}
.v1-bento-link {
  font-size: 0.82rem;
  font-weight: 600;
  color: #ffffff;
  text-decoration: underline;
}

/* 6. LIVE AUCTIONS */
.v1-section {
  margin: 48px 0;
  border-top: 1px solid var(--border, #e5e5e7);
  padding-top: 32px;
}
.v1-sub-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  margin-bottom: 20px;
}
.v1-view-more {
  font-size: 0.85rem;
  font-weight: 600;
  color: var(--text, #111111);
  text-decoration: none;
  transition: color 0.15s ease;
}
.v1-view-more:hover {
  color: var(--primary, #6e1c24);
}
.v1-auction-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
}
.v1-auction-card {
  display: flex;
  flex-direction: column;
  background: var(--surface, #ffffff);
  border: 1px solid var(--border, #e5e5e7);
  text-decoration: none;
  color: var(--text, #111111);
  transition: border-color 0.2s ease;
}
.v1-auction-card:hover {
  border-color: var(--primary, #111111);
}
.v1-auc-img {
  position: relative;
  aspect-ratio: 16/10;
  overflow: hidden;
  background: #1a1a1a;
}
.v1-auc-img img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.35s ease;
}
.v1-auction-card:hover .v1-auc-img img {
  transform: scale(1.04);
}
.v1-auc-badge {
  position: absolute;
  top: 12px;
  left: 12px;
  font-size: 0.72rem;
  font-weight: 700;
  color: #ffffff;
  background: #111111;
  padding: 3px 8px;
  letter-spacing: 0.04em;
}
.v1-auc-badge.LIVE {
  background: #6e1c24;
}
.v1-auc-info {
  padding: 18px;
  display: flex;
  flex-direction: column;
  flex: 1;
}
.v1-auc-info h4 {
  font-size: 1rem;
  font-weight: 700;
  margin: 0 0 10px;
  line-height: 1.35;
}
.v1-auc-row {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  margin-bottom: 14px;
}
.v1-auc-label {
  font-size: 0.8rem;
  color: var(--muted, #737373);
}
.v1-auc-val {
  font-size: 1.15rem;
  font-weight: 800;
  color: var(--primary, #6e1c24);
  font-feature-settings: 'tnum';
}
.v1-auc-foot {
  margin-top: auto;
  padding-top: 12px;
  border-top: 1px solid var(--border, #f0f0f2);
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.v1-auc-timer {
  font-size: 0.78rem;
  color: var(--muted, #737373);
}
.v1-auc-btn {
  font-size: 0.84rem;
  font-weight: 700;
  color: var(--text, #111111);
  transition: color 0.15s ease;
}
.v1-auction-card:hover .v1-auc-btn {
  color: var(--primary, #6e1c24);
}

/* 7. GRID 4 */
.v1-grid-4 {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
}

/* 8. MANIFESTO & PHILOSOPHY */
.v1-manifesto-section {
  margin: 56px 0;
  background: var(--bg-2, #fafafa);
  border: 1px solid var(--border, #e5e5e7);
  padding: 48px 40px;
}
.v1-manifesto-header {
  margin-bottom: 36px;
  text-align: center;
}
.v1-manifesto-title {
  font-size: 1.3rem;
  font-weight: 700;
  letter-spacing: 0.05em;
  margin: 6px 0 0;
  color: var(--text, #111111);
  text-transform: uppercase;
}
.v1-manifesto-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 40px;
}
.v1-manifesto-col {
  display: flex;
  flex-direction: column;
}
.v1-manifesto-num {
  font-size: 1.6rem;
  font-weight: 800;
  color: var(--primary, #6e1c24);
  letter-spacing: -0.02em;
  margin-bottom: 8px;
}
.v1-manifesto-col h4 {
  font-size: 1rem;
  font-weight: 700;
  margin: 0 0 10px;
  letter-spacing: 0.02em;
  color: var(--text, #111111);
}
.v1-manifesto-col p {
  font-size: 0.88rem;
  color: var(--text-2, #555555);
  line-height: 1.6;
  margin: 0;
}

/* 9. REVIEWS */
.v1-reviews-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 24px;
}
.v1-review-card {
  background: var(--surface, #ffffff);
  border: 1px solid var(--border, #e5e5e7);
  padding: 24px;
  display: flex;
  flex-direction: column;
}
.v1-rev-stars {
  color: var(--text, #111111);
  font-size: 0.9rem;
  letter-spacing: 2px;
  margin-bottom: 12px;
}
.v1-rev-quote {
  font-size: 0.9rem;
  color: var(--text-2, #333333);
  line-height: 1.6;
  margin: 0 0 20px;
  flex: 1;
}
.v1-rev-author b {
  display: block;
  font-size: 0.92rem;
  color: var(--text, #111111);
}
.v1-rev-author small {
  font-size: 0.78rem;
  color: var(--muted, #737373);
}

/* 10. TRUST BAR */
.v1-trust-bar {
  border-top: 1px solid var(--border, #e5e5e7);
  border-bottom: 1px solid var(--border, #e5e5e7);
  background: var(--surface, #ffffff);
  margin-top: 48px;
}
.v1-trust-inner {
  max-width: 1480px;
  margin: 0 auto;
  padding: 0 32px;
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: space-around;
}
.v1-trust-item {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 0.88rem;
  font-weight: 600;
  color: var(--text, #222222);
}
.v1-trust-sep {
  width: 1px;
  height: 24px;
  background: var(--border, #e5e5e7);
}

/* 11. VIP CLUB NEWSLETTER */
.v1-club-section {
  background: #111111;
  color: #ffffff;
  padding: 48px 0;
  margin-top: 36px;
}
.v1-club-inner {
  max-width: 1480px;
  margin: 0 auto;
  padding: 0 32px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 40px;
  flex-wrap: wrap;
}
.v1-club-content h3 {
  font-size: 1.4rem;
  font-weight: 700;
  margin: 6px 0 8px;
  letter-spacing: 0.02em;
}
.v1-club-content p {
  font-size: 0.88rem;
  color: #a1a1aa;
  margin: 0;
  max-width: 580px;
}
.v1-club-form {
  display: flex;
  gap: 10px;
  flex: 0 1 480px;
}
.v1-club-form input {
  flex: 1;
  height: 44px;
  padding: 0 16px;
  background: #1e1e1e;
  border: 1px solid #333333;
  color: #ffffff;
  outline: none;
  font-size: 0.9rem;
  font-family: inherit;
}
.v1-club-form input:focus {
  border-color: #6e1c24;
}
.v1-club-btn {
  background: #6e1c24;
  color: #ffffff;
  border: none;
  padding: 0 24px;
  font-size: 0.88rem;
  font-weight: 700;
  cursor: pointer;
  white-space: nowrap;
  transition: background 0.15s ease;
}
.v1-club-btn:hover {
  background: #56141a;
}

/* 11. LUXURY COLLECTOR EDITORIAL FOOTER */
.v1-footer {
  background: #0d0d0e;
  color: #a1a1aa;
  border-top: 1px solid #222222;
  margin-top: 48px;
}
.v1-footer-inner {
  max-width: 1480px;
  margin: 0 auto;
  padding: 64px 32px 48px;
  display: grid;
  grid-template-columns: 2fr 1.2fr 1.2fr 1.4fr;
  gap: 48px;
}
.v1-footer-brand {
  max-width: 360px;
}
.v1-footer-logo {
  font-family: var(--head, 'Oswald', sans-serif);
  font-size: 1.6rem;
  font-weight: 700;
  letter-spacing: 0.12em;
  color: #ffffff;
  margin-bottom: 16px;
}
.v1-footer-logo span {
  color: #6e1c24;
  margin: 0 4px;
}
.v1-footer-desc {
  font-size: 0.86rem;
  line-height: 1.6;
  color: #8c8c94;
  margin-bottom: 20px;
}
.v1-footer-contact div {
  font-size: 0.85rem;
  margin-bottom: 6px;
  color: #cccccc;
}
.v1-footer-contact b {
  color: #ffffff;
}
.v1-footer-col h4 {
  font-size: 0.82rem;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  font-weight: 700;
  color: #ffffff;
  margin: 0 0 20px;
}
.v1-footer-col ul {
  list-style: none;
  padding: 0;
  margin: 0;
}
.v1-footer-col li {
  margin-bottom: 12px;
}
.v1-footer-col a {
  color: #8c8c94;
  text-decoration: none;
  font-size: 0.86rem;
  transition: color 0.15s ease;
}
.v1-footer-col a:hover {
  color: #ffffff;
}
.v1-footer-showroom {
  margin-bottom: 16px;
  font-size: 0.85rem;
  line-height: 1.5;
}
.v1-footer-showroom b {
  display: block;
  color: #ffffff;
  margin-bottom: 2px;
}
.v1-footer-meta-badge {
  display: inline-block;
  font-size: 0.68rem;
  letter-spacing: 0.14em;
  font-weight: 700;
  padding: 6px 12px;
  border: 1px solid #333333;
  color: #e5e5e7;
  margin-top: 12px;
}
.v1-footer-bottom {
  border-top: 1px solid #1a1a1c;
  padding: 24px 32px;
  background: #09090a;
}
.v1-footer-bottom-inner {
  max-width: 1480px;
  margin: 0 auto;
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 0.76rem;
  letter-spacing: 0.04em;
  color: #66666e;
  flex-wrap: wrap;
  gap: 12px;
}
.v1-footer-legal {
  display: flex;
  align-items: center;
  gap: 12px;
}
.v1-footer-legal a {
  color: #888892;
  text-decoration: none;
}
.v1-footer-legal a:hover {
  color: #ffffff;
}

/* RESPONSIVE */
@media (max-width: 1200px) {
  .v1-triptych-inner {
    grid-template-columns: 1fr;
    height: auto;
  }
  .v1-panel-left, .v1-panel-right {
    height: 240px;
  }
  .v1-panel-center {
    height: 380px;
    border-left: none;
    border-right: none;
    border-top: 1px solid rgba(255,255,255,0.15);
    border-bottom: 1px solid rgba(255,255,255,0.15);
  }
  .v1-product-grid, .v1-grid-4 {
    grid-template-columns: repeat(2, 1fr);
  }
  .v1-bento-grid {
    grid-template-columns: 1fr;
    grid-template-rows: auto;
  }
  .v1-manifesto-grid, .v1-reviews-grid, .v1-auction-grid {
    grid-template-columns: 1fr;
    gap: 24px;
  }
  .v1-footer-inner {
    grid-template-columns: repeat(2, 1fr);
    gap: 32px;
  }
}
@media (max-width: 768px) {
  .v1-product-grid, .v1-grid-4 {
    grid-template-columns: 1fr;
  }
  .v1-trust-inner {
    flex-wrap: wrap;
    height: auto;
    padding: 16px;
    gap: 16px;
  }
  .v1-trust-sep {
    display: none;
  }
  .v1-club-form {
    flex-direction: column;
    width: 100%;
  }
  .v1-footer-inner {
    grid-template-columns: 1fr;
  }
}
</style>
