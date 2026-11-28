<template>
  <div :class="['journal-home', { 'has-holiday-art': showcase, 'kitty-home': kittyTheme }]">
    <svg v-if="fabricMotion" width="0" height="0" aria-hidden="true" class="jh-motion-filter">
      <defs>
        <filter id="jh-fabric-wave" x="-5%" y="-8%" width="110%" height="116%" color-interpolation-filters="sRGB">
          <feTurbulence type="fractalNoise" baseFrequency=".009 .019" numOctaves="1" seed="8" result="folds">
            <animate attributeName="baseFrequency" values=".009 .019;.013 .015;.009 .019" dur="7s" repeatCount="indefinite"/>
          </feTurbulence>
          <feDisplacementMap in="SourceGraphic" in2="folds" scale="8" xChannelSelector="R" yChannelSelector="G"/>
        </filter>
      </defs>
    </svg>
    <section v-if="visible('hero')" class="jh-hero" @mouseenter="hovered = true" @mouseleave="hovered = false">
      <router-link to="/products?type=MODEL,DISPLAY" v-if="!kittyTheme" class="jh-side"><img v-if="showcase" class="jh-side-art" :src="showcase.replace('-showcase.jpg', '-left-banner.jpg')" alt="" /><img class="jh-side-original" src="/images/catalog-v1/hero-rear-detail.jpg" data-media-key="v1:hero:left" alt="Chi tiết xe mô hình" fetchpriority="high" /><img v-if="fabricMotion" class="jh-fabric-layer jh-fabric-side" :src="showcase.replace('-showcase.jpg', '-left-banner.jpg')" alt="" aria-hidden="true" /><HolidayCardFrame v-if="!showcase" variant="side-left" /><span>Chi tiết sưu tầm.<br />Tỉ lệ thu nhỏ, giá trị lâu dài.<u>Khám phá xe model →</u></span></router-link>
      <div v-if="kittyTheme" class="jh-center kitty-showcase">
        <Transition name="journal-slide">
          <picture v-if="slide === 0" key="kitty-racing" class="kitty-campaign-art">
            <source media="(min-width: 961px)" srcset="/images/holidays/kitty-desktop-reference.jpg" />
            <img class="kitty-hero-img-0" :src="hMeta.heroImage" alt="" fetchpriority="high" />
          </picture>
          <img v-else :key="slide" class="kitty-hero-img-other" :src="slides[slide].image" :alt="slides[slide].name" fetchpriority="high" />
        </Transition>
        <div v-if="slide === 0" class="kitty-hero-copy">
          <span class="kitty-hero-badge">Hello Kitty Racing</span>
          <h1>Đam mê<br />xe mô hình</h1>
          <div class="kitty-hero-rule" aria-hidden="true"><i /><img src="/images/holidays/kitty-bow.svg" alt="" /><i /></div>
          <router-link to="/products?type=RC" class="kitty-hero-cta">Khám phá xe RC <span aria-hidden="true">›</span></router-link>
        </div>
        <div v-else class="jh-headline is-light-text"><small>{{ String(slide + 1).padStart(2, '0') }} / {{ slides[slide].label }}</small><h1>Đam mê,<br />ở một đẳng cấp khác.</h1></div>
        <router-link v-if="slide !== 0" :to="slides[slide].to" class="jh-hero-cta">{{ slide === 1 ? 'Khám phá xe mô hình' : 'Khám phá xe RC' }} ↗</router-link>
        <button type="button" class="kitty-nav-btn prev" aria-label="Ảnh trước" @click="step(-1)">‹</button>
        <button type="button" class="kitty-nav-btn next" aria-label="Ảnh sau" @click="step(1)">›</button>
        <div class="kitty-hero-dots" aria-label="Chọn ảnh banner">
          <button v-for="(item, index) in slides" :key="item.key" type="button" :class="{ on: slide === index }" :aria-label="'Ảnh ' + (index + 1) + ' — ' + item.name" :aria-current="slide === index ? 'true' : undefined" @click="slide = index" />
        </div>
      </div>
      <div v-else :class="['jh-center', { 'has-holiday-showcase': activeShowcase }]"><Transition name="journal-slide"><img :key="activeShowcase || (slide + '-' + effectiveHoliday)" :src="activeShowcase || slides[slide].image" :data-media-key="activeShowcase ? undefined : 'v1:hero:' + slides[slide].key" :alt="activeShowcase ? '' : slides[slide].name" fetchpriority="high" /></Transition><img v-if="activeShowcase && fabricMotion" class="jh-fabric-layer jh-fabric-center" :src="activeShowcase" alt="" aria-hidden="true" /><div v-if="!activeShowcase && holidayActive && slide === 0 && hMeta.heroBackdrop" class="jh-hero-fx-bg" :style="{ backgroundImage: `url('${hMeta.heroBackdrop}')` }" aria-hidden="true" /><HolidayCardFrame v-if="!activeShowcase" variant="hero" /><FestivalScene v-if="activeShowcase && ['halloween', 'midautumn'].includes(effectiveHoliday)" /><div :class="['jh-headline', { 'jh-headline-accessible': activeShowcase && effectiveHoliday !== 'christmas', 'is-light-text': holidayActive && !hMeta.heroDarkText, 'is-holiday': holidayActive, [`h-${effectiveHoliday}`]: holidayActive }]"><small>{{ String(slide + 1).padStart(2, '0') }} / {{ slide === 0 && holidayActive ? hMeta.heroEyebrow : slides[slide].label }}</small><div v-if="holidayActive && slide === 0 && hMeta.heroScript" class="jh-script-line"><span class="jh-script-txt">{{ hMeta.heroScript }}</span><svg v-if="effectiveHoliday === 'christmas'" class="jh-script-hat" viewBox="0 0 40 36" aria-hidden="true"><path d="M8,24 C10,8 22,2 34,7 C28,12 26,18 29,24 Z" fill="#dc2626" stroke="#7f1d1d" stroke-width="1"/><rect x="6" y="22" width="25" height="6" rx="3" fill="#fff"/><circle cx="34" cy="8" r="4" fill="#fff"/></svg><span v-else-if="effectiveHoliday === 'tet'" class="jh-tet-seal">Tết</span></div><h1 v-if="!(holidayActive && slide === 0 && !hMeta.heroTitle)">{{ holidayActive && slide === 0 && hMeta.heroTitle ? hMeta.heroTitle : 'Đam mê,\nở một đẳng cấp khác.' }}</h1><p v-if="holidayActive && slide === 0 && hMeta.heroSubtitle" class="jh-hero-sub">{{ hMeta.heroSubtitle }}</p></div><router-link :to="slide === 0 && holidayActive && ['christmas', 'blackfriday'].includes(effectiveHoliday) ? '/promotions' : slides[slide].to" class="jh-hero-cta">{{ slide === 1 ? 'Khám phá xe mô hình' : (holidayActive && slide === 0 ? hMeta.heroCta : 'Khám phá xe RC') }} ↗</router-link><div class="jh-slider"><button aria-label="Ảnh trước" @click="step(-1)">‹</button><button :aria-pressed="paused" :aria-label="paused ? 'Tiếp tục trình chiếu' : 'Tạm dừng trình chiếu'" @click="paused = !paused">{{ paused ? '▶' : 'Ⅱ' }}</button><button aria-label="Ảnh sau" @click="step(1)">›</button></div></div>
      <router-link to="/products?grp=ACCESSORY" v-if="!kittyTheme" class="jh-side"><img v-if="showcase" class="jh-side-art" :src="showcase.replace('-showcase.jpg', '-right-banner.jpg')" alt="" /><img class="jh-side-original" src="/images/v1/hero-right-clean.jpg" data-media-key="v1:hero:right" alt="Chi tiết cơ khí RC" /><img v-if="fabricMotion" class="jh-fabric-layer jh-fabric-side" :src="showcase.replace('-showcase.jpg', '-right-banner.jpg')" alt="" aria-hidden="true" /><HolidayCardFrame v-if="!showcase" variant="side-right" /><span>Hiệu năng chính xác<br />trong từng chi tiết cơ khí.<u>Khám phá phụ kiện ↗</u></span></router-link>
    </section>
    <div class="jh-category-strip">
    <HolidayArtwork v-if="!kittyTheme" placement="content" />
    <nav class="jh-categories" aria-label="Danh mục"><div ref="rail" class="jh-category-rail"><i class="jh-category-marker" :style="marker" aria-hidden="true" /><button v-for="(c, i) in categories" :key="c.code" :ref="el => catRefs[i] = el" type="button" :aria-pressed="activeCategory === i" @click="chooseCategory(c, i)" @keydown.right.prevent="focusCategory(i + 1)" @keydown.left.prevent="focusCategory(i - 1)"><svg v-if="kittyTheme && c.code === 'DISPLAY'" class="jh-cat-svg kitty-mica-svg" viewBox="0 0 72 46" aria-hidden="true" fill="none"><polygon points="6,36 16,30 66,30 56,36" fill="#f7d6e0" stroke="#7c1d3d" stroke-width="1.3" stroke-linejoin="round"/><polygon points="6,36 56,36 56,41 6,41" fill="#9e2a4b" stroke="#5b0f2a" stroke-width="1.2" stroke-linejoin="round"/><polygon points="56,36 66,30 66,35 56,41" fill="#7c1d3d" stroke="#5b0f2a" stroke-width="1.2" stroke-linejoin="round"/><polygon points="8,12 18,6 64,6 54,12" fill="#fff8fa" fill-opacity=".55" stroke="#c96b86" stroke-width="1.2" stroke-linejoin="round"/><rect x="8" y="12" width="46" height="24" rx="1" fill="#fff8fa" fill-opacity=".35" stroke="#c96b86" stroke-width="1.3"/><polygon points="54,12 64,6 64,30 54,36" fill="#fdebf2" fill-opacity=".45" stroke="#c96b86" stroke-width="1.2" stroke-linejoin="round"/><path d="M13 15l7 16M19 14l4 9" stroke="#ffffff" stroke-width="1.6" stroke-linecap="round" opacity=".8"/><path d="M15 30c1.2-4.6 5.2-7.5 11.2-7.5h10.2c4.8 0 8.8 2.6 10.6 7.5H15z" fill="#e11d48" stroke="#5b0f2a" stroke-width="1.2" stroke-linejoin="round"/><path d="M22 22.8l3.5-3.3h9.5l3.8 3.3" fill="#ffe4e6" stroke="#5b0f2a" stroke-width="1"/><circle cx="22.5" cy="30.8" r="3.4" fill="#4a152b" stroke="#fff" stroke-width="1.1"/><circle cx="40.5" cy="30.8" r="3.4" fill="#4a152b" stroke="#fff" stroke-width="1.1"/></svg><img v-else-if="!c.icon" :src="c.image" alt="" /><svg v-else-if="c.icon === 'wheel'" class="jh-cat-svg" viewBox="0 0 64 40" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="2"><circle cx="32" cy="20" r="17"/><circle cx="32" cy="20" r="10"/><circle cx="32" cy="20" r="3"/><path d="m32 4 0 13m0 6v13M16 20h13m6 0h13M21 9l9 9m4 4 9 9M21 31l9-9m4-4 9-9"/></svg><svg v-else class="jh-cat-svg" viewBox="0 0 64 40" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="2"><path d="m29 4 6 0 2 5 5 2 5-1 4 5-3 4v5l3 4-4 5-5-1-5 2-2 5h-6l-2-5-5-2-5 1-4-5 3-4v-5l-3-4 4-5 5 1 5-2z"/><circle cx="32" cy="21" r="8"/></svg><span>{{ c.name }}</span></button></div></nav>
    <div class="jh-assurances"><span><svg viewBox="0 0 24 24" width="23" height="23" fill="none" stroke="currentColor" stroke-width="1.3" aria-hidden="true"><path d="M3 5h11v12H3zM14 9h4l3 4v4h-7M6 17a2 2 0 1 0 0 4 2 2 0 0 0 0-4m12 0a2 2 0 1 0 0 4 2 2 0 0 0 0-4"/></svg>Freeship từ {{ vnd(catalog.options.freeShipFrom) }}</span><span><svg viewBox="0 0 24 24" width="23" height="23" fill="none" stroke="currentColor" stroke-width="1.3" aria-hidden="true"><path d="m3 7 9-4 9 4v11l-9 4-9-4zM3 7l9 4 9-4M12 11v11M7 5l10 4"/></svg>{{ totalProducts ? totalProducts + " mẫu xe & phụ kiện" : "Mẫu xe & phụ kiện" }}</span><span><svg viewBox="0 0 24 24" width="23" height="23" fill="none" stroke="currentColor" stroke-width="1.3" aria-hidden="true"><path d="M4 9a8 8 0 1 1 0 6M4 3v6h6"/></svg>Đổi trả 7 ngày</span><span><svg viewBox="0 0 24 24" width="23" height="23" fill="none" stroke="currentColor" stroke-width="1.3" aria-hidden="true"><rect x="2" y="5" width="20" height="14" rx="1"/><path d="M2 9h20M5 15h4"/></svg>Trả góp từ {{ vnd(catalog.options.installmentMin) }}</span></div>
    </div>
    <div class="jh-content">
      <section v-if="visible('flash')" class="jh-flash" v-reveal><HolidayCardFrame v-if="!kittyTheme" variant="banner" /><img v-if="kittyTheme" class="kitty-flash-bow" src="/images/holidays/kitty-bow.svg" alt="" aria-hidden="true" /><div class="jh-flash-title"><img v-if="kittyTheme" class="kitty-flash-mascot" src="/images/holidays/kitty-peek.png" alt="" /><FestivalScene v-else /><h2><svg viewBox="0 0 24 24" width="25" height="28" fill="currentColor" aria-hidden="true"><path d="M13 2 3 14h7l-1 8L21 9h-8z"/></svg>Flash sale</h2><small>{{ flash.length ? 'Ưu đãi giới hạn — Số lượng có hạn' : 'Theo dõi các chương trình ưu đãi mới' }}</small></div><div class="jh-flash-time"><FlashCountdownV1 :entries="flashSchedule" compact/><router-link to="/promotions">Xem ưu đãi ↗</router-link></div><router-link v-for="x in flashItems" :key="x.product.id" :to="`/products/${x.product.id}`" class="jh-flash-product"><span v-if="flashDiscount(x)" class="jh-flash-off">-{{ flashDiscount(x) }}%</span><img :src="x.product.images?.[0] || '/images/logo-mark.png'" :alt="x.product.name" loading="lazy" /><div><span>{{ x.product.name }}</span><b>{{ vnd(x.flash?.salePrice || x.product.price) }}</b><s v-if="x.flash?.salePrice">{{ vnd(x.product.price) }}</s></div></router-link></section>
      <section v-if="visible('bundles') && bundles.length" class="jh-section" v-reveal><header><h2>Combo ưu đãi</h2><img v-if="kittyTheme" class="kitty-combo-ribbon" src="/images/holidays/kitty-combo-ribbon.svg" alt="" aria-hidden="true" /><router-link to="/bundles">Xem tất cả combo ↗</router-link></header><div class="jh-combos"><article v-for="(b, i) in bundles.slice(0, 3)" :key="b.bundle.id" class="jh-combo"><img class="jh-combo-photo" :src="comboPhotos[i % comboPhotos.length]" :data-media-key="'v1:combo:' + i" alt="Combo xe và phụ kiện" loading="lazy" /><HolidayCardFrame v-if="!kittyTheme" variant="banner" /><img v-if="kittyTheme && i < 2" class="kitty-combo-top-bow" src="/images/holidays/kitty-bow.svg" alt="" aria-hidden="true" /><img v-if="kittyTheme" class="kitty-decal kitty-combo-decal" :src="'/images/holidays/kitty-' + ['flag', 'helmet', 'peek'][i] + '.png'" alt="" loading="lazy" /><div class="jh-combo-copy"><h3>{{ b.bundle.title }}</h3><p>{{ comboDescription(b.bundle) }}</p><b v-if="b.bundle.kind === 'FIXED'">{{ vnd(b.bundle.bundlePrice) }}</b></div><router-link to="/bundles" class="jh-small-cta">Xem ngay ↗</router-link></article></div></section>
      <div v-if="catalogError" class="home-load-error" role="status">
        <span>Chưa tải được danh mục sản phẩm.</span>
        <button class="btn btn-outline" @click="$emit('retry-catalog')">Thử lại</button>
      </div>
      <div v-else-if="catalogLoading && visible('featured')" aria-label="Đang tải sản phẩm">
        <Skeleton :count="6" :cols="3" />
      </div>
      <div v-if="visible('featured')" class="jh-paired-sections"><section v-for="group in groups" :key="group.key" :data-group="group.key" class="jh-section" v-reveal><header><h2>{{ group.title }}</h2><router-link :to="group.to">Xem tất cả ↗</router-link></header><div :class="['jh-products', { three: group.key === 'best' || group.key === 'parts' }]"><ProductCard v-for="(p, i) in group.items" :key="p.id" :p="p" :kitty-sticker="kittyTheme ? kittyStickerOf(group.key, i) : ''" :kitty-corner="kittyTheme ? kittyCornerOf(group.key, i) : ''" :flash="flashOf(p.id)" /></div></section><section v-if="visible('auctions') && auctions.length" class="jh-section" v-reveal><header><h2>Đấu giá hàng hiếm</h2><router-link to="/auctions">Xem tất cả ↗</router-link></header><div class="jh-auctions"><router-link v-for="(a, i) in auctionItems" :key="a.id" :to="`/auctions/${a.id}`"><div class="jh-auction-image"><img class="jh-auction-photo" :src="a.images?.[0]" :alt="a.title" loading="lazy" /><img v-if="kittyTheme" class="kitty-corner-bow" src="/images/holidays/kitty-bow.svg" alt="" aria-hidden="true" /><img v-if="kittyTheme" class="kitty-decal" :src="i === 1 ? '/images/holidays/kitty-helmet.png' : '/images/holidays/kitty-trophy.png'" alt="" loading="lazy" /></div><h3>{{ a.title }}</h3><small>Giá hiện tại: <b>{{ vnd(a.currentPrice) }}</b></small><small v-if="a.status === 'LIVE' || a.status === 'SCHEDULED'">{{ AUCTION_STATUS[a.status] }} · <Countdown :to="a.status === 'LIVE' ? a.endTime : a.startTime" /></small><small v-else>{{ AUCTION_STATUS[a.status] }}</small><span class="jh-auction-cta">Xem phiên đấu giá ↗</span></router-link></div></section></div>
      <details v-if="apparel.length" class="jh-apparel-disclosure"><summary><span>Trang phục đua xe ARES</span><span>Khám phá bộ sưu tập <i>+</i></span></summary><div class="jh-products"><ProductCard v-for="p in apparel" :key="p.id" :p="p" :flash="flashOf(p.id)"/></div></details>
      <section v-if="visible('recent') && prefs.recent.length" class="jh-recent jh-section" v-reveal><header><h2>Bạn đã xem gần đây</h2></header><div><router-link v-for="p in prefs.recent.slice(0, 5)" :key="p.id" :to="`/products/${p.id}`"><img :src="p.images?.[0]" :alt="p.name" loading="lazy" /><span>{{ p.name }}<b>{{ vnd(p.price) }}</b></span></router-link></div></section>
      <section v-if="visible('reviews') && reviews.length" class="jh-section jh-reviews" v-reveal><header><h2>Đánh giá của khách hàng</h2></header><div><router-link v-for="(r, i) in reviews.slice(0, 3)" :key="r.id" :to="`/products/${r.productId}`"><div class="jh-review-person"><span>{{ (r.author || r.authorName || 'A').charAt(0) }}</span><b>{{ r.author || r.authorName }}<small>★ {{ r.rating }}</small></b></div><img v-if="productImage(r.productId)" :src="productImage(r.productId)" alt="" loading="lazy" /><p>“{{ r.comment }}”</p><small>{{ r.productName }}</small><img v-if="kittyTheme" class="kitty-review-decal" :src="'/images/holidays/kitty-' + ['helmet', 'flag', 'trophy'][i] + '.png'" alt="" loading="lazy" /></router-link></div></section>
    </div>
  </div>
</template>
<script setup>
import FestivalScene from './FestivalScene.vue'
import HolidayArtwork from './HolidayArtwork.vue'
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { catalog, vnd, AUCTION_STATUS } from '../format'
import { usePrefs } from '../stores/prefs'
import { reduced } from '../motion'
import ProductCard from './ProductCard.vue'
import Countdown from './Countdown.vue'
import Skeleton from './Skeleton.vue'
import FlashCountdownV1 from './FlashCountdownV1.vue'
import HolidayCardFrame from './HolidayCardFrame.vue'
import { homeSections } from '../home-sections'
import { effectiveHoliday, holidayDecor, holidayEffect, mode, visitorEffectsPaused } from '../stores/theme'
import { getHolidayMeta, getHolidayShowcase } from '../holidays'
defineEmits(['retry-catalog'])
const props = defineProps({ catalogLoading: Boolean, catalogError: Boolean, flashSchedule: { type: Array, default: () => [] }, products: { type: Array, default: () => [] }, flash: { type: Array, default: () => [] }, auctions: { type: Array, default: () => [] }, reviews: { type: Array, default: () => [] }, bundles: { type: Array, default: () => [] }, layout: { type: Array, default: () => [] }, totalProducts: { type: Number, default: 0 } })
const prefs = usePrefs(), router = useRouter(), slide = ref(0), paused = ref(true), hovered = ref(false), rail = ref(null), catRefs = [], activeCategory = ref(-1), marker = ref({ opacity: 0 })
const holidayActive = computed(() => effectiveHoliday.value !== 'none' && holidayDecor.value && !visitorEffectsPaused.value)
const hMeta = computed(() => getHolidayMeta(effectiveHoliday.value))
const showcase = computed(() => holidayActive.value ? getHolidayShowcase(effectiveHoliday.value, mode.value) : '')
const fabricMotion = computed(() => showcase.value && holidayEffect.value && ['national', 'valentine', 'tet'].includes(effectiveHoliday.value))
const kittyTheme = computed(() => holidayActive.value && effectiveHoliday.value === 'kitty')
const KITTY_STICKERS = {
  best: ['flag', 'track', 'spark'],
  rc: ['helmet', 'track'],
  model: ['helmet', 'flag'],
  kit: ['tools', 'tools'],
  parts: ['tools', 'tools', 'tools']
}
const KITTY_CORNERS = {
  best: ['bow', 'bow', 'check'],
  rc: ['bow', 'bow'],
  model: ['bow', 'check'],
  kit: ['bow', 'bow'],
  parts: ['bow', 'check', 'bow']
}
const kittyStickerOf = (groupKey, i) => KITTY_STICKERS[groupKey]?.[i] || 'track'
const kittyCornerOf = (groupKey, i) => KITTY_CORNERS[groupKey]?.[i] || 'bow'
const activeShowcase = computed(() => slide.value === 0 ? showcase.value : '')
let timer, resize
const visible = key => props.layout.find(x => x.key === key)?.visible !== false
const comboDescription = bundle => {
 if(bundle.kind !== 'FIXED') return 'Chọn 3 xe 1:64 bất kỳ, tặng xe rẻ nhất.'
 if(/crawler/i.test(bundle.title)) return 'Xe RC + pin + sạc — mở hộp là chạy.'
 if(/trưng bày/i.test(bundle.title)) return 'Xe 1:64 + hộp trưng bày acrylic.'
 return bundle.description
}
const find = sku => props.products.find(p => p.sku === sku)
const slides = computed(() => [
  { key: 'drift', name: 'RC Drift Series', image: holidayActive.value && hMeta.value.heroImage ? hMeta.value.heroImage : '/images/catalog-v1/hero-reference-v1.jpg', label: 'DRIFT SERIES', to: find('AR-V1-HPI-RS4') ? '/products/' + find('AR-V1-HPI-RS4').id : '/products?type=RC' },
  { key: 'collector', name: 'Collector Series', image: '/images/catalog-v1/porsche-gt3rs.jpg', label: 'COLLECTOR SERIES', to: '/products?type=MODEL,DISPLAY' },
  { key: 'offroad', name: 'Off-road Series', image: '/images/catalog-v1/traxxas-xmaxx.jpg', label: 'OFF-ROAD SERIES', to: '/products?type=RC' }
])
const flashDiscount = x => {
  const sale = x?.flash?.salePrice || x?.product?.price
  const base = x?.flash?.salePrice ? x?.product?.price : x?.product?.oldPrice
  if (!base || !sale || sale >= base) return 0
  return Math.min(99, Math.max(1, Math.round(100 - (sale * 100) / base)))
}
const step = n => { slide.value = (slide.value + n + slides.value.length) % slides.value.length }
const categories = [
  { code: 'MODEL', name: 'Xe Model', image: '/images/v1/cat-icon-3.png' },
  { code: 'RC', name: 'Xe RC', image: '/images/v1/cat-icon-2.png' },
  { code: 'DISPLAY', name: 'Xe Trưng Bày', image: '/images/v1/cat-icon-4.png' },
  { code: 'KIT', name: 'Lắp ráp & Kit', image: '/images/catalog-v1/tamiya-mini4wd.jpg' },
  { code: 'BATTERY', name: 'Pin & Sạc', image: '/images/catalog-v1/lipo-2s.jpg' },
  { code: 'REMOTE', name: 'Khiển RC', image: '/images/catalog-v1/flysky.jpg' },
  { code: 'WHEEL', name: 'Bánh xe RC', icon: 'wheel', image: '/images/toys/wheels-drift-0.jpg' },
  { code: 'PART', name: 'Linh kiện', icon: 'gear', image: '/images/toys/brushless-0.jpg' }
]
function positionMarker() { const el = catRefs[activeCategory.value]; if (el) marker.value = { opacity: 1, width: el.offsetWidth + 'px', transform: `translateX(${el.offsetLeft}px)` } }
let categorySelection = 0

async function chooseCategory(category, index) {
  const selection = ++categorySelection
  const direction = index >= activeCategory.value ? 1 : -1
  activeCategory.value = index
  await nextTick()
  positionMarker()

  const icon = catRefs[index]?.querySelector('img,svg')
  if (icon && !reduced()) {
    icon.getAnimations().forEach(animation => animation.cancel())
    const movement = icon.animate([
      { transform: 'translateX(0)' },
      { transform: `translateX(${direction * 11}px)`, offset: 0.6 },
      { transform: 'translateX(0)' }
    ], { duration: 195, easing: 'cubic-bezier(.22,1,.36,1)' })
    await movement.finished.catch(() => {})
  }
  if (selection === categorySelection) router.push({ path: '/products', query: { type: category.code } })
}
function focusCategory(i) { catRefs[(i + categories.length) % categories.length]?.focus() }
const comboPhotos = ['/images/catalog-v1/combo-164.jpg', '/images/catalog-v1/combo-crawler.jpg', '/images/catalog-v1/combo-display.jpg']
const groups = computed(() => homeSections(props.products).filter(group => group.key !== 'apparel'))
const apparel = computed(() => props.products.filter(p => p.type === 'APPAREL').slice(0, 4))
const flashItems = computed(() => {
  const live = props.flash.slice(0, 3)
  if (live.length >= 3) return live
  const seen = new Set(live.map(x => x.product?.id).filter(Boolean))
  const pool = [
    ...props.products.filter(p => p.oldPrice && p.oldPrice > p.price),
    ...(groups.value[0]?.items || []),
    ...props.products
  ]
  for (const p of pool) {
    if (live.length >= 3) break
    if (p && !seen.has(p.id)) {
      seen.add(p.id)
      live.push({ product: p })
    }
  }
  return live
})
const flashOf = id => props.flash.find(x => x.product?.id === id && x.live !== false)?.flash
const auctionItems = computed(() => [...props.auctions].sort((a, b) => Number(b.status === 'LIVE') - Number(a.status === 'LIVE')).slice(0, 3))
const productImage = id => props.products.find(p => p.id === id)?.images?.[0]
onMounted(() => { timer = setInterval(() => { if (!hovered.value && !paused.value && !document.hidden && !reduced()) step(1) }, 6500); resize = new ResizeObserver(positionMarker); if (rail.value) resize.observe(rail.value) })
onUnmounted(() => { categorySelection++; clearInterval(timer); resize?.disconnect() })
</script>
<style scoped>
.journal-home{color:var(--text);background:var(--bg);width:100%}.jh-hero{display:grid;grid-template-columns:24% 52% 24%;gap:4px;height:clamp(300px,26.5vw,400px);overflow:hidden}.jh-side,.jh-center{position:relative;min-width:0;overflow:hidden;background:#dad8d6}.jh-side>img,.jh-center>img{width:100%;height:100%;object-fit:cover;display:block}.jh-side>img{transition:transform 1s cubic-bezier(.22,1,.36,1)}.jh-side:hover>img{transform:scale(1.04)}.jh-side>span{position:absolute;bottom:0;left:0;right:0;padding:40px 22px 20px;color:#fff;font-size:12px;line-height:1.55;background:linear-gradient(transparent,#0009)}.jh-side u{display:block;text-underline-offset:4px;margin-top:7px;font-size:11px}.jh-center>img{position:absolute;inset:0}.jh-headline{position:absolute;top:24px;left:32px;color:#19191b;pointer-events:none;z-index:4;max-width:68%}.jh-headline small{font-size:10px;letter-spacing:.18em;color:#7b1124;display:block;font-weight:700}.jh-headline h1{font:400 clamp(24px,2.5vw,37px)/1.15 'Playfair Display',Georgia,'Times New Roman',serif;letter-spacing:-.015em;margin:8px 0 0;white-space:pre-line}.jh-headline.is-light-text{color:#fff;text-shadow:0 2px 14px rgba(0,0,0,.65)}.jh-headline.is-light-text small{color:#fde68a}.jh-headline.is-light-text h1{color:#fff}.jh-script-line{display:flex;align-items:center;gap:8px;margin-top:6px}.jh-script-txt{font-family:Georgia,'Times New Roman',serif;font-style:italic;font-weight:700;font-size:clamp(28px,3.1vw,46px);line-height:1.05;letter-spacing:-.02em;color:var(--primary)}.jh-headline.is-light-text .jh-script-txt{color:#fef3c7;text-shadow:0 3px 16px rgba(0,0,0,.6)}.jh-script-hat{width:34px;height:30px;flex-shrink:0;transform:rotate(12deg)}.jh-tet-seal{display:inline-flex;align-items:center;justify-content:center;padding:2px 8px;border-radius:6px;background:#dc2626;color:#fef08a;border:1.5px solid #facc15;font-size:11px;font-weight:800;font-style:normal;letter-spacing:.04em}.jh-hero-sub{margin:8px 0 0;font-size:12px;line-height:1.4;opacity:.92;max-width:300px}.jh-hero-fx-bg{position:absolute;inset:0;background-size:cover;background-position:center;pointer-events:none;z-index:1;opacity:.62;-webkit-mask-image:radial-gradient(ellipse 48% 58% at 52% 58%, transparent 32%, rgba(0,0,0,.85) 75%, #000 100%);mask-image:radial-gradient(ellipse 48% 58% at 52% 58%, transparent 32%, rgba(0,0,0,.85) 75%, #000 100%)}.jh-flash-product{position:relative}.jh-flash-off{position:absolute;top:-6px;left:6px;z-index:2;background:#dc2626;color:#fff;font-size:9px;font-weight:800;padding:2px 6px;border-radius:99px;border:1px solid rgba(255,255,255,.55);box-shadow:0 2px 6px rgba(0,0,0,.25)}.jh-hero-cta{position:absolute;bottom:23px;left:50%;transform:translateX(-50%);background:#7b1124;color:white;border:1px solid #ffffff50;padding:9px 22px;font-size:11px;white-space:nowrap}.jh-hero-cta:hover{background:#5d0b1b;color:white}.jh-slider{position:absolute;right:12px;bottom:20px;display:flex;gap:5px}.jh-slider button{width:25px;height:27px;color:white;border:0;background:#17171b55;font:inherit;font-size:15px;cursor:pointer}.jh-categories{border-bottom:1px solid var(--border)}.jh-category-rail{display:grid;grid-template-columns:repeat(8,minmax(0,1fr));max-width:1440px;margin:auto;position:relative;isolation:isolate}.jh-category-rail>button{position:relative;min-width:0;padding:14px 8px 12px;background:none;border:0;font:inherit;font-size:11px;color:var(--text);cursor:pointer}.jh-category-rail>button:after{content:'';position:absolute;right:0;top:22px;bottom:18px;width:1px;background:var(--border)}.jh-category-rail>button:last-child:after{display:none}.jh-category-rail img{width:75px;height:40px;object-fit:contain;margin:0 auto 5px;mix-blend-mode:multiply;transition:transform .5s cubic-bezier(.2,1.4,.3,1)}.jh-category-rail>button:hover img{transform:translateX(6px) translateY(-1px)}.jh-category-rail>button>span{display:block;white-space:nowrap}.jh-category-marker{position:absolute;top:0;bottom:0;left:0;pointer-events:none;background:#7b112409;border-bottom:2px solid var(--primary);z-index:-1;transition:transform .58s cubic-bezier(.22,1,.36,1),width .58s cubic-bezier(.22,1,.36,1)}.jh-assurances{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));max-width:1440px;padding:17px 28px;margin:auto;border-bottom:1px solid var(--border)}.jh-assurances>span{display:flex;align-items:center;justify-content:center;gap:14px;font-size:11px;border-right:1px solid var(--border)}.jh-assurances>span:last-child{border:0}.jh-assurances i{font-style:normal}.jh-content{max-width:1440px;padding:16px 28px 0;margin:auto}.jh-flash{display:grid;grid-template-columns:1.2fr .7fr repeat(3,minmax(0,1fr));align-items:center;gap:18px;padding:19px 24px;min-height:120px;background:linear-gradient(120deg,#1b1b1d,#303032);color:white;margin-bottom:23px}.jh-flash-title h2{font-size:28px;font-style:italic;letter-spacing:-.04em;color:white;margin:0 0 8px}.jh-flash-title small,.jh-flash-time small{font-size:10px;color:#d2d2d6}.jh-flash-time{border-left:1px solid #ffffff35;padding-left:18px;display:flex;flex-direction:column;gap:9px}.jh-flash-time>a{font-size:12px;color:white}.jh-flash-time :deep(.countdown){font-size:19px}.jh-flash-product{display:flex;gap:10px;align-items:center;color:white;min-width:0}.jh-flash-product>img{width:85px;height:68px;object-fit:cover;border-radius:2px}.jh-flash-product>div{min-width:0}.jh-flash-product span{display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden;font-size:10px;line-height:1.4}.jh-flash-product b{font-size:14px;display:block;margin-top:5px}.jh-flash-product s{font-size:10px;opacity:.6}.jh-section{margin:0 0 23px;min-width:0}.jh-section>header{display:flex;justify-content:space-between;align-items:center;gap:12px;padding-bottom:9px;margin-bottom:13px;border-bottom:1px solid var(--border)}.jh-section>header h2{position:relative;font-size:19px;font-weight:600;letter-spacing:-.04em;margin:0;color:var(--text)}.jh-section>header h2:after{content:'';position:absolute;bottom:-10px;left:0;width:34px;height:2px;background:var(--primary)}.jh-section>header>a{font-size:10px;color:var(--text);text-decoration:underline;text-underline-offset:4px;white-space:nowrap}.jh-combos{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:16px}.jh-combo{height:clamp(170px,15vw,220px);position:relative;overflow:hidden;background:var(--tile)}.jh-combo:before{content:'';position:absolute;inset:0;z-index:1;pointer-events:none;background:linear-gradient(96deg,color-mix(in srgb,var(--surface) 92%,transparent) 0%,color-mix(in srgb,var(--surface) 74%,transparent) 52%,transparent 86%)}.jh-combo>img.jh-combo-photo{position:absolute;inset:0;width:100%;height:100%;object-fit:cover;transition:transform .8s cubic-bezier(.22,1,.36,1)}.jh-combo:hover>img.jh-combo-photo{transform:scale(1.035)}.jh-combo-copy{position:absolute;top:20px;left:20px;z-index:2;max-width:59%;color:var(--text);pointer-events:none}.jh-combo-copy h3{font-size:18px;font-weight:600;letter-spacing:-.02em;margin:0 0 7px;line-height:1.15;color:var(--text)}.jh-combo-copy p{font-size:10px;line-height:1.45;max-width:210px;color:var(--text-2)}.jh-combo-copy>b{display:block;color:var(--primary);font-size:21px;margin-top:24px}.jh-small-cta{position:absolute;right:14px;bottom:14px;z-index:2;font-size:10px;background:var(--primary);color:white;padding:7px 12px}.jh-paired-sections{display:grid;grid-template-columns:1fr 1fr;gap:0 24px}.jh-products{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:14px}.jh-products.three{grid-template-columns:repeat(3,minmax(0,1fr))}.jh-auctions{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:14px}.jh-auctions>a{display:flex;flex-direction:column;color:var(--text);min-width:0}.jh-auction-image{aspect-ratio:2;background:var(--tile);overflow:hidden}.jh-auction-image>img.jh-auction-photo{width:100%;height:100%;object-fit:cover;transition:transform .75s cubic-bezier(.22,1,.36,1)}.jh-auctions>a:hover .jh-auction-photo{transform:scale(1.05)}.jh-auctions h3{font-size:10px;font-weight:600;line-height:1.4;margin:7px 0 4px;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden;min-height:28px}.jh-auctions small{font-size:9px;line-height:1.5}.jh-auctions small>b{color:var(--primary);font-size:11px}.jh-auction-cta{display:block;background:var(--primary);color:white;text-align:center;font-size:10px;padding:5px;margin-top:6px}.jh-recent{display:flex;align-items:center;gap:16px;border-top:1px solid var(--border);border-bottom:1px solid var(--border);padding:10px 0;margin-bottom:18px}.jh-recent>header{margin:0;border:0;flex:0 0 180px;padding:0}.jh-recent>header h2{font-size:15px}.jh-recent>header h2:after{display:none}.jh-recent>div{display:grid;grid-template-columns:repeat(5,minmax(0,1fr));gap:12px;flex:1;min-width:0}.jh-recent a{display:flex;align-items:center;gap:8px;color:var(--text);min-width:0}.jh-recent img{width:55px;height:37px;object-fit:cover}.jh-recent a>span{font-size:9px;line-height:1.4;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden}.jh-recent b{display:block;font-size:10px}.jh-reviews>div{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:16px}.jh-reviews>div>a{padding:15px;border:1px solid var(--border);color:var(--text);font-size:10px;position:relative;min-height:125px}.jh-review-person{display:flex;align-items:center;gap:9px;margin-bottom:10px}.jh-review-person>span{width:27px;height:27px;background:var(--bg-2);border-radius:50%;display:grid;place-items:center;font-size:12px}.jh-review-person b{font-size:11px;font-weight:500}.jh-review-person small{color:var(--primary);display:block}.jh-reviews p{font-size:10px;line-height:1.6;min-height:32px;padding-right:57px;margin-bottom:7px}.jh-reviews>div>a>img:not(.kitty-review-decal){position:absolute;right:12px;bottom:30px;width:60px;height:45px;object-fit:cover}.jh-reviews>div>a>small{color:var(--muted);font-size:9px}.journal-slide-enter-active,.journal-slide-leave-active{transition:opacity .6s,transform .8s cubic-bezier(.22,1,.36,1)}.journal-slide-enter-from{opacity:0;transform:translateX(5%) scale(1.03)}.journal-slide-leave-to{opacity:0;transform:translateX(-4%)}
@media(max-width:1000px){.jh-content{padding-inline:20px}.jh-flash{gap:12px;padding:16px;grid-template-columns:1fr .7fr repeat(3,minmax(0,1fr))}.jh-flash-product{flex-direction:column;align-items:flex-start}.jh-flash-product>img{height:52px;width:70px}.jh-flash-title h2{font-size:23px}.jh-flash-product span{font-size:9px}.jh-flash-product b{font-size:12px}.jh-combo-copy{top:15px;left:15px}.jh-combo-copy h3{font-size:15px}.jh-combo-copy>b{margin-top:12px;font-size:17px}.jh-recent>header{flex-basis:140px}.jh-recent>div{grid-template-columns:repeat(3,minmax(0,1fr))}.jh-recent a:nth-child(n+4){display:none}.jh-headline{left:25px;top:23px}}
@media(max-width:650px){.jh-hero{height:auto;grid-template-columns:1fr 1fr;gap:3px}.jh-center{grid-column:1/-1;grid-row:1;height:310px}.jh-side{height:145px}.jh-headline h1{font-size:28px}.jh-side>span{padding:30px 13px 13px;font-size:10px}.jh-side u{font-size:9px}.jh-hero-cta{bottom:22px;padding:8px 16px;font-size:10px}.jh-category-rail{grid-template-columns:repeat(4,minmax(0,1fr))}.jh-category-rail>button{padding:10px 4px;font-size:10px}.jh-category-rail img{width:55px;height:32px}.jh-category-marker{display:none}.jh-category-rail>button[aria-pressed=true]{background:var(--bronze-soft);color:var(--primary)}.jh-category-rail>button:after{top:15px;bottom:15px}.jh-assurances{grid-template-columns:1fr 1fr;padding:13px 12px;gap:12px 8px}.jh-assurances>span{font-size:9px;gap:6px;border:0;justify-content:flex-start}.jh-content{padding:14px 14px 0}.jh-flash{grid-template-columns:1fr 1fr;gap:14px}.jh-flash-title{grid-column:1}.jh-flash-time{grid-column:2}.jh-flash-product{flex-direction:row}.jh-flash-product:last-child{display:none}.jh-flash-product>img{width:55px;height:48px}.jh-flash-product span{font-size:9px}.jh-flash-title h2{font-size:23px}.jh-combos{grid-template-columns:1fr;gap:12px}.jh-combo{height:180px}.jh-combo-copy{max-width:55%;top:18px;left:18px}.jh-combo-copy h3{font-size:18px}.jh-combo-copy p{font-size:10px;max-width:170px}.jh-combo-copy>b{margin-top:20px}.jh-paired-sections{grid-template-columns:1fr;gap:0}.jh-section>header h2{font-size:17px}.jh-section{margin-bottom:23px}.jh-recent{display:block}.jh-recent>header{margin-bottom:12px}.jh-recent>div{grid-template-columns:1fr 1fr}.jh-recent a:nth-child(n+3){display:none}.jh-reviews>div{grid-template-columns:1fr}.jh-reviews>div>a{min-height:110px}.jh-slider{bottom:19px;right:8px;gap:2px}.jh-slider button{width:22px}}
@media(prefers-reduced-motion:reduce){*,*:before,*:after{transition:none!important;animation:none!important;scroll-behavior:auto!important}}
</style>
