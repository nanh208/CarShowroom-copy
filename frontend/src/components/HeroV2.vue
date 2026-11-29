<template>
  <div class="v2home">
    <section class="v2hero">
      <HolidayCardFrame variant="hero" />
      <div class="hpanel" aria-hidden="true"><i class="hstripe" /><FestivalScene /><span class="series">Collector series<b>{{ year }}</b></span></div>
      <div class="v2wrap grid">
        <div class="copy">
          <span class="kick">Ares Toys</span>
          <h1><span>Nhỏ tỉ lệ.</span><span class="or">Lớn đam mê.</span></h1>
          <p>Thế giới xe mô hình và RC chính hãng dành cho những người thật sự đam mê.</p>
          <div class="cta">
            <router-link to="/products" class="btn v2-black">Khám phá bộ sưu tập <b aria-hidden="true">›</b></router-link>
            <router-link :to="{ path: '/products', query: { sort: 'newest' } }" class="btn btn-outline">Xem xe mới về <b aria-hidden="true">›</b></router-link>
          </div>
          <dl class="stats">
            <div><dt><CountUp :value="statProducts" />+</dt><dd>mẫu chính hãng</dd></div>
            <div><dt><CountUp :value="statBrands" /></dt><dd>thương hiệu</dd></div>
            <div><dt>{{ statRating }}★</dt><dd>đánh giá trung bình</dd></div>
          </dl>
        </div>
        <div class="stage">
          <i class="speed" aria-hidden="true"><b /><b /><b /><b /></i>
          <span class="tag-top" aria-hidden="true">Diecast cars<br />RC models<br />for collectors</span>
          <div class="big" aria-hidden="true">{{ hero.scale }}</div>
          <router-link :to="hero.link" class="car" :aria-label="hero.name"><img data-media-key="v2:hero" src="/images/toys/cut/hw-racer.webp" width="1600" height="990" alt="" fetchpriority="high" /></router-link>
          <router-link :to="hero.link" class="note"><b>{{ hero.name }}</b><span>{{ hero.scale }} scale · {{ hero.brand }}</span><span class="pr money">{{ hero.price ? vnd(hero.price) : 'Liên hệ' }}</span></router-link>
          <div class="script" aria-hidden="true">Small scale · Big passion</div>
        </div>
      </div>
    </section>

    <div class="ticker">
      <div class="v2wrap tk">
        <span class="flow">Diecast · RC · Limited edition · Ares Toys</span><i class="checker sm" aria-hidden="true" />
        <ul class="badges">
          <li v-for="b in badges" :key="b[1]"><svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true" v-html="b[0]" />{{ b[1] }}</li>
        </ul>
      </div>
    </div>

    <section class="v2wrap pick">
      <div class="pick-copy">
        <span class="kick">Bộ sưu tập nổi bật</span>
        <h2><span>Chọn gu.</span><span class="or">Chọn xe.</span></h2>
        <p>Từ những huyền thoại thu nhỏ đến mẫu RC mạnh mẽ và phụ kiện cao cấp — tất cả dành cho nhà sưu tầm như bạn.</p>
        <i class="checker" aria-hidden="true" />
      </div>
      <div class="cards" v-stagger>
        <router-link v-for="(c, i) in cards" :key="c.title" :to="c.to" class="ccard">
          <img :src="c.img" alt="" loading="lazy" decoding="async" />
          <HolidayCardFrame variant="banner" />
          <b class="num">0{{ i + 1 }}</b><span class="arr" aria-hidden="true">→</span>
          <div class="cc-bot"><h3>{{ c.title }}</h3><small class="sub">{{ c.sub }}</small><small v-if="c.name" class="nm">{{ c.name }}</small><b v-if="c.price" class="money">{{ vnd(c.price) }}</b></div>
        </router-link>
        <router-link to="/promotions" class="deal">
          <b>Deal</b><strong>-{{ deal }}%</strong><small>Phụ kiện chính hãng</small><span class="arr" aria-hidden="true">→</span>
        </router-link>
      </div>
    </section>

    <section v-if="collections.length" class="v2wrap cols">
      <div class="row between ch"><div><span class="kick">Tuyển chọn theo chủ đề</span><h2><span>Bộ sưu tập</span></h2></div><router-link to="/collections" class="btn btn-outline">Tất cả <b aria-hidden="true">›</b></router-link></div>
      <div class="crow" v-stagger>
        <router-link v-for="c in collections" :key="c.id" :to="`/collections/${c.slug}`" class="col" :style="{ '--ac': c.accent || 'var(--v2-orange)' }">
          <img :src="c.cover" :data-media-key="'collection:' + c.slug" alt="" loading="lazy" decoding="async" /><div><small>{{ c.subtitle }}</small><b>{{ c.title }}</b><em>{{ c.count }} mẫu →</em></div></router-link>
      </div>
    </section>

    <section v-if="upcoming.length" class="v2wrap upc" v-reveal>
      <div class="up-in">
        <div class="up-copy"><span class="kick">Sắp ra mắt · đặt trước</span><h2><span>{{ upcoming[0].name }}</span></h2>
          <p>Phát hành dự kiến {{ d(upcoming[0].releaseDate) }} — giữ suất ngay, chỉ cọc khi hàng về.</p>
          <div class="cdn"><div><b>{{ daysTo }}</b><small>ngày</small></div><div><b>{{ upcoming.length }}</b><small>mẫu mở đặt trước</small></div></div>
          <router-link to="/upcoming" class="btn v2-black">Đặt trước <b aria-hidden="true">›</b></router-link></div>
        <img :src="upcoming[0].images?.[0]" alt="" loading="lazy" decoding="async" />
      </div>
    </section>
  </div>
</template>
<script setup>
import FestivalScene from './FestivalScene.vue'
import { computed, ref, onMounted } from 'vue'
import { vnd, d } from '../format'
import api from '../api'
import CountUp from './CountUp.vue'
import HolidayCardFrame from './HolidayCardFrame.vue'
const props = defineProps({ products: { type: Array, default: () => [] } })
const year = new Date().getFullYear()
const collections = ref([]), upcoming = ref([]), total = ref(0)
const statProducts = computed(() => Math.max(total.value, props.products.length))
const statBrands = computed(() => new Set(props.products.map(p => p.brand?.id).filter(Boolean)).size || 12)
const statRating = computed(() => { const r = props.products.filter(p => p.reviewCount); return r.length ? (r.reduce((a, p) => a + p.rating, 0) / r.length).toFixed(1) : '4.8' })
const daysTo = computed(() => { const x = upcoming.value[0]?.releaseDate; return x ? Math.max(0, Math.ceil((new Date(x) - Date.now()) / 864e5)) : '—' })
onMounted(() => {
  api.get('/public/collections').then(r => { collections.value = r.data.slice(0, 4) }).catch(() => {})
  api.get('/public/upcoming').then(r => { upcoming.value = r.data }).catch(() => {})
  api.get('/products', { params: { size: 1 } }).then(r => { total.value = r.data.totalElements }).catch(() => {})
})
const find = re => props.products.find(p => re.test(p.images?.[0] || ''))
const hero = computed(() => {
  const p = find(/hw-r34-0/) || props.products.find(x => x.price > 0)
  return { link: p ? `/products/${p.id}` : '/products', name: p?.name || 'Hot Wheels Premium', scale: p?.scale || '1:64', brand: p?.brand?.name || 'Hot Wheels', price: p?.price || 0, ghost: (p?.brand?.name || 'Hot Wheels').toUpperCase() }
})
const card = (re, title, sub, to, img) => { const p = find(re); return { title, sub, to, img, name: p?.name, price: p?.price } }
const cards = computed(() => [
  card(/bburago-sf90-0/, 'Xe mô hình', 'Diecast · 1:64 · 1:18 · Limited', { path: '/products', query: { type: 'MODEL,DISPLAY' } }, '/images/toys/bburago-sf90-card.jpg'),
  card(/traxxas-xmaxx-0/, 'Xe RC', 'Off-road · On-road · Drift · RTR', { path: '/products', query: { type: 'RC' } }, '/images/toys/traxxas-xmaxx-0.jpg'),
  card(/charger-[01]/, 'Phụ kiện', 'Pin & sạc · Khiển RC · Bánh xe', { path: '/products', query: { grp: 'ACCESSORY' } }, '/images/toys/charger-1.jpg')])
const deal = computed(() => {
  const acc = props.products.filter(p => p.grp === 'ACCESSORY' && p.oldPrice)
  return acc.length ? Math.max(...acc.map(p => Math.round(100 - p.price * 100 / p.oldPrice))) : 25
})
const badges = [
  ['<path d="M3 7h11v9H3zM14 10h4l3 3v3h-7"/><circle cx="7" cy="17" r="2"/><circle cx="17" cy="17" r="2"/>', 'Freeship từ 500K'],
  ['<path d="M12 3 4 6v6c0 5 3.5 8 8 9 4.5-1 8-4 8-9V6z"/><path d="m9 12 2 2 4-4"/>', 'Hàng chính hãng'],
  ['<path d="M3 12a9 9 0 1 0 3-6.7L3 8"/><path d="M3 3v5h5"/>', 'Đổi trả 7 ngày'],
  ['<rect x="3" y="6" width="18" height="12" rx="2"/><path d="M3 10h18"/>', 'Trả góp 0%']]
</script>
<style scoped>
/* v12: thống kê, vệt tốc độ, bộ sưu tập, sắp ra mắt */
.stats { display: flex; gap: clamp(16px, 3vw, 36px); margin: 30px 0 0; padding-top: 18px; border-top: 2px solid var(--border, #111); flex-wrap: wrap; }
.stats div { margin: 0; } .stats dt { font: italic 700 clamp(1.7rem, 3vw, 2.3rem)/1 'Oswald', 'Be Vietnam Pro', sans-serif; color: var(--text, #111); } .stats dd { margin: 4px 0 0; font: 600 .7rem 'Oswald', sans-serif; letter-spacing: .12em; text-transform: uppercase; color: var(--muted, #555); }
.speed { position: absolute; z-index: 1; left: 0; right: 30%; bottom: 140px; height: 120px; pointer-events: none; }
.speed b { position: absolute; left: 0; height: 3px; background: linear-gradient(90deg, transparent, #111); opacity: 0; }
.speed b:nth-child(1) { top: 10px; width: 46%; } .speed b:nth-child(2) { top: 44px; width: 70%; background: linear-gradient(90deg, transparent, var(--v2-orange)); } .speed b:nth-child(3) { top: 78px; width: 38%; } .speed b:nth-child(4) { top: 108px; width: 58%; }
.cols { padding-top: 56px; } .ch { gap: 12px; flex-wrap: wrap; align-items: flex-end; margin-bottom: 20px; } .ch h2 { margin: 6px 0 0; }
.crow { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 14px; }
.col { position: relative; aspect-ratio: 3/4; overflow: hidden; background: #111; color: #fff; display: block; }
.col img { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; opacity: .72; }
.col div { position: absolute; inset: auto 0 0 0; padding: 16px; background: linear-gradient(180deg, transparent, rgba(0,0,0,.88)); border-bottom: 5px solid var(--ac); display: flex; flex-direction: column; gap: 2px; }
.col small { font: 600 .66rem 'Oswald', sans-serif; letter-spacing: .12em; text-transform: uppercase; color: #ccc; } .col b { font: italic 700 1.6rem/1.05 'Oswald', 'Be Vietnam Pro', sans-serif; text-transform: uppercase; } .col em { font-style: normal; font-weight: 700; font-size: .8rem; color: var(--ac); filter: brightness(1.35); }
.upc { padding: 56px 0 8px; }
.up-in { display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1.1fr); background: #111; color: #fff; overflow: hidden; position: relative; }
.up-in::before { content: ''; position: absolute; left: 0; top: 0; bottom: 0; width: 10px; background: repeating-linear-gradient(0deg, #fff 0 10px, #111 10px 20px); }
.up-copy { padding: clamp(24px, 4vw, 48px) clamp(24px, 4vw, 48px) clamp(24px, 4vw, 48px) clamp(34px, 5vw, 60px); display: flex; flex-direction: column; gap: 12px; align-items: flex-start; }
.up-copy .kick { color: var(--v2-orange); margin-bottom: 4px; }
.up-copy h2, .up-copy h2 span { color: #ffffff !important; font-size: clamp(1.6rem, 3.4vw, 2.6rem); margin: 0; } .up-copy p { color: #e2e4ea; margin: 0; max-width: 420px; }
.cdn { display: flex; gap: 22px; } .cdn b { display: block; font: italic 700 2.4rem/1 'Oswald', 'Be Vietnam Pro', sans-serif; color: var(--v2-orange); } .cdn small { font: 600 .68rem 'Oswald', sans-serif; letter-spacing: .12em; text-transform: uppercase; color: #aaa; }
.up-in img { width: 100%; height: 100%; min-height: 280px; object-fit: cover; }
@media (max-width: 1000px) { .crow { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
@media (max-width: 700px) { .up-in { grid-template-columns: 1fr; } .up-in img { min-height: 0; aspect-ratio: 16/10; order: -1; } .col { aspect-ratio: 4/5; } .speed { display: none; } }

/* Chuyển động vào trang: nhẹ, nhanh, 1 lần — tắt khi reduced-motion */
@media (prefers-reduced-motion: no-preference) {
  .kick, .copy p, .cta, .stats { animation: rise .5s cubic-bezier(.2,.8,.2,1) both; }
  .copy p { animation-delay: .22s; } .cta { animation-delay: .3s; } .stats { animation-delay: .38s; }
  .copy h1 > span { display: block; animation: rise .55s cubic-bezier(.2,.8,.2,1) both; } .copy h1 > span:nth-child(1) { animation-delay: .06s; } .copy h1 > span:nth-child(2) { animation-delay: .14s; }
  .car { animation: drive .9s cubic-bezier(.16,.84,.24,1) .15s both; }
  .big { animation: zoomin .8s cubic-bezier(.2,.8,.2,1) both; }
  .note, .tag-top, .script { animation: fadein .5s ease-out .8s both; }
  .speed b { animation: streak .7s ease-out both; } .speed b:nth-child(1) { animation-delay: .2s; } .speed b:nth-child(2) { animation-delay: .28s; } .speed b:nth-child(3) { animation-delay: .34s; } .speed b:nth-child(4) { animation-delay: .4s; }
  .hstripe { animation: wipe .7s cubic-bezier(.2,.8,.2,1) both; }
}
@keyframes rise { from { opacity: 0; transform: translateY(18px); } }
@keyframes fadein { from { opacity: 0; } }
@keyframes drive { from { opacity: 0; transform: translateX(28%) skewX(-6deg); filter: blur(3px); } 60% { filter: blur(0); } }
@keyframes zoomin { from { opacity: 0; transform: scale(.9) translateX(6%); } }
@keyframes streak { 0% { opacity: 0; transform: translateX(60%) scaleX(.3); } 35% { opacity: .9; } 100% { opacity: 0; transform: translateX(-20%) scaleX(1); } }
@keyframes wipe { from { clip-path: inset(0 0 0 100%); } }

.v2wrap { max-width: 1240px; margin: 0 auto; padding: 0 32px; }
.kick { display: block; font: 600 .72rem/1 'Oswald', sans-serif; letter-spacing: .38em; text-transform: uppercase; color: #222; margin-bottom: 18px; }
h1, h2 { font-family: 'Oswald', 'Be Vietnam Pro', sans-serif; font-style: italic; font-weight: 700; text-transform: uppercase; letter-spacing: .01em; color: #111; margin: 0; }
h1 span, h2 span { display: block; line-height: 1.04; padding-top: .1em; } /* chừa chỗ cho dấu tiếng Việt chồng (Ỏ, Ệ, Ố) */
h1 { font-size: clamp(3.4rem, 6vw, 5.4rem); } h2 { font-size: clamp(2.6rem, 3.8vw, 3.6rem); }
.or { color: var(--v2-orange); }
.copy p, .pick-copy p { max-width: 400px; margin: 20px 0 26px; color: #2b2b2b; font-size: 1rem; line-height: 1.6; }

/* HERO */
.v2hero { position: relative; padding-top: 0; background: var(--v2-cream); overflow: hidden; }
.hpanel { position: absolute; z-index: 0; top: 0; bottom: 0; right: 0; width: max(38%, calc(50% - 620px + 470px)); background: var(--v2-orange); clip-path: polygon(34% 0, 100% 0, 100% 100%, 0 100%); }
.hstripe { position: absolute; top: 0; bottom: 0; left: 21%; width: 30px; background: #111; transform: skewX(-21deg); }
.series { position: absolute; right: 32px; top: 26px; color: #fff; font: 600 .66rem/1.4 'Oswald', sans-serif; letter-spacing: .26em; text-transform: uppercase; text-align: right; }
.series b { display: block; font: italic 700 2rem/1.1 'Oswald', 'Be Vietnam Pro', sans-serif; letter-spacing: .02em; }
.ghost { position: absolute; right: 30px; top: 104px; font: italic 700 2.2rem/1 'Oswald', 'Be Vietnam Pro', sans-serif; color: transparent; -webkit-text-stroke: 1.2px rgba(255,255,255,.7); letter-spacing: .04em; white-space: nowrap; }
.grid { position: relative; z-index: 1; display: grid; grid-template-columns: 5fr 7fr; align-items: center; min-height: 540px; }
.copy { position: relative; z-index: 3; padding: 48px 0 56px; }
.cta { display: flex; gap: 14px; flex-wrap: wrap; } .cta .btn { height: 48px; padding: 0 22px; } .cta .btn b { margin-left: 10px; font-size: 1.1rem; }
.stage { position: relative; height: 540px; }
.tag-top { position: absolute; left: 0; top: 40px; z-index: 1; font: 600 .62rem/1.6 'Oswald', sans-serif; letter-spacing: .24em; text-transform: uppercase; color: var(--muted, #333); }
.big { position: absolute; left: 21%; top: 6px; z-index: 0; font: italic 700 clamp(8.5rem, 12.5vw, 13.5rem)/1 'Oswald', 'Be Vietnam Pro', sans-serif; color: transparent; -webkit-text-stroke: 2px var(--v2-ink, rgba(17,17,17,.85)); opacity: .28; letter-spacing: -.01em; white-space: nowrap; pointer-events: none; }
.car { position: absolute; z-index: 2; left: 12%; right: -2%; bottom: 92px; }
.car img { display: block; width: 100%; height: auto; filter: drop-shadow(0 18px 14px rgba(0,0,0,.30)) drop-shadow(0 4px 4px rgba(0,0,0,.25)); }
.car::after { content: ''; position: absolute; z-index: -1; left: 8%; right: 6%; bottom: -14px; height: 40px; background: radial-gradient(closest-side, rgba(0,0,0,.42), transparent); }
.note { position: absolute; z-index: 3; left: 0; bottom: 24px; display: flex; flex-direction: column; gap: 2px; padding: 8px 12px 8px 14px; background: var(--surface, #fff); border-left: 4px solid var(--v2-orange); color: var(--text, #111); max-width: 250px; box-shadow: 0 6px 18px rgba(0,0,0,.08); }
.note b { font: 600 .82rem/1.3 'Oswald', sans-serif; text-transform: uppercase; letter-spacing: .04em; }
.note span { font-size: .72rem; color: var(--muted, #555); letter-spacing: .06em; text-transform: uppercase; } .note .pr { font: italic 700 1.2rem/1.1 'Oswald', 'Be Vietnam Pro', sans-serif; color: var(--v2-orange); letter-spacing: 0; text-transform: none; }
.note:hover { color: var(--text, #111); } .note:hover b { color: var(--v2-orange); }
.script { position: absolute; z-index: 3; right: 0; bottom: 30px; font: italic 600 1.15rem/1 Georgia, 'Times New Roman', serif; color: #fff; white-space: nowrap; }
.checker { display: block; width: 52px; height: 18px; background: conic-gradient(var(--text, #111) 25%, transparent 0 50%, var(--text, #111) 0 75%, transparent 0) 0 0/9px 9px; transform: skewX(-20deg); }

/* TICKER */
.ticker { background: #111; color: #eee; }
.tk { display: flex; align-items: center; gap: 24px; height: 54px; }
.flow { font: 500 .68rem 'Oswald', sans-serif; letter-spacing: .42em; text-transform: uppercase; color: #9a9a9a; white-space: nowrap; }
.checker.sm { width: 38px; height: 13px; flex-shrink: 0; background: conic-gradient(#fff 25%, transparent 0 50%, #fff 0 75%, transparent 0) 0 0/6.5px 6.5px; }
.badges { list-style: none; display: flex; gap: 36px; margin-left: auto; }
.badges li { display: flex; align-items: center; gap: 9px; font-size: .84rem; font-weight: 500; white-space: nowrap; }
.badges svg { color: var(--v2-orange); }

/* CHỌN GU */
.pick { display: grid; grid-template-columns: 270px 1fr; gap: 28px; padding-top: 48px; padding-bottom: 24px; align-items: stretch; }
.pick-copy { align-self: center; } .pick-copy p { font-size: .95rem; }
.cards { display: grid; grid-template-columns: 1fr 1fr 1fr 168px; gap: 0; height: 420px; }
.ccard { position: relative; margin-right: -26px; overflow: hidden; color: #fff; background: #1a1a1a; display: flex; flex-direction: column; justify-content: space-between;
  clip-path: polygon(26px 0, 100% 0, calc(100% - 26px) 100%, 0 100%); }
.ccard + .ccard, .deal { margin-left: 8px; }
.ccard img { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; transition: transform .25s ease-out; }
.ccard::after { content: ''; position: absolute; inset: 0; background: linear-gradient(180deg, transparent 0%, transparent 42%, rgba(0,0,0,.55) 64%, rgba(0,0,0,.9) 100%); }
.num, .arr, .cc-bot { position: relative; z-index: 1; }
.num { position: absolute; top: 18px; left: 40px; font: italic 700 1.5rem/1 'Oswald', 'Be Vietnam Pro', sans-serif; color: #fff; background: var(--v2-orange); padding: 6px 10px 4px; transform: skewX(-12deg); }
.ccard > .arr { position: absolute; top: 18px; right: 40px; width: 34px; height: 34px; display: grid; place-items: center; background: #111; color: #fff; font-size: 1.1rem; }
.ccard:hover > .arr { background: var(--v2-orange); }
.cc-bot { margin-top: auto; padding: 0 44px 24px 26px; }
.cc-bot h3 { font: italic 600 1.5rem/1.2 'Oswald', sans-serif; color: #fff; margin: 0; white-space: nowrap; }
.cc-bot .sub { display: block; font: 500 .66rem/1.5 'Oswald', sans-serif; letter-spacing: .14em; text-transform: uppercase; color: #ddd; margin: 4px 0 12px; }
.cc-bot .nm { display: block; font: 500 .78rem/1.35 'Be Vietnam Pro', sans-serif; color: #f2f2f2; margin-bottom: 4px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.cc-bot b { font: italic 700 1.8rem/1.05 'Oswald', 'Be Vietnam Pro', sans-serif; color: var(--v2-orange); }
.ccard:hover, .deal:hover { color: #fff; }
.deal { position: relative; background: var(--v2-orange); color: #fff; display: flex; flex-direction: column; gap: 6px; padding: 26px 18px 22px 30px;
  clip-path: polygon(26px 0, 100% 0, 100% 100%, 0 100%); transition: background-color .15s ease-out; }
.deal:hover { background: #d94a0e; }
.deal b { font: italic 700 2.2rem/1 'Oswald', 'Be Vietnam Pro', sans-serif; text-transform: uppercase; padding-top: .05em; }
.deal strong { font: italic 700 2.6rem/1 'Oswald', 'Be Vietnam Pro', sans-serif; }
.deal small { font: 600 .7rem/1.5 'Oswald', sans-serif; letter-spacing: .14em; text-transform: uppercase; }
.deal .arr { margin: auto 0 0; }
@media (max-width: 1365px) { .script { display: none; } }
@media (max-width: 1000px) { .pick { grid-template-columns: 1fr; } .pick-copy p { max-width: 640px; } }
@media (max-width: 1200px) { .pick { grid-template-columns: 220px 1fr; gap: 20px; } .cards { grid-template-columns: 1fr 1fr 1fr 144px; } .cc-bot h3 { font-size: 1.25rem; } .cc-bot b { font-size: 1.5rem; } .num { left: 34px; } .ccard > .arr { right: 34px; } .cc-bot .sub { display: none; } .deal { padding: 22px 12px 18px 28px; } .deal b { font-size: 1.5rem; } .deal strong { font-size: 1.85rem; } .deal small { font-size: .62rem; letter-spacing: .08em; } .tag-top { display: none; } .big { left: 4%; } .ghost { display: none; } }
@media (max-width: 1100px) { .grid { grid-template-columns: 1fr 1fr; } .car { left: 0; right: 2%; bottom: 110px; } .badges { gap: 20px; } .badges li:nth-child(4) { display: none; } }
@media (max-width: 860px) {
  .grid { grid-template-columns: 1fr; } .hpanel { width: 60%; top: auto; height: 420px; } .stage { height: 420px; } .car { bottom: 96px; }
  .cards { grid-template-columns: 1fr 1fr; gap: 10px; } .ccard { min-height: 300px; margin: 0 !important; clip-path: none; } .deal { margin: 0; clip-path: none; }
  .badges { display: none; }
  .pick { grid-template-columns: 1fr; } .cards { height: auto; }
}
@media (max-width: 1000px) { .pick { grid-template-columns: 1fr; } }
@media (max-width: 599px) {
  .flow { white-space: normal; letter-spacing: .24em; min-width: 0; }
  .cards { grid-template-columns: 1fr; } .ccard { min-height: 220px; } .deal { min-height: 140px; }
}

</style>

<style>
html[data-mode="dark"] .v2home .stats { border-top-color: rgba(255, 255, 255, 0.22); }
html[data-mode="dark"] .v2home .stats dt { color: #f5f5f7; }
html[data-mode="dark"] .v2home .stats dd { color: #a1a1aa; }
html[data-mode="dark"] .v2home .tag-top { color: #cbd5e1; }
html[data-mode="dark"] .v2home .big { -webkit-text-stroke: 2px rgba(255, 255, 255, 0.25); }
html[data-mode="dark"] .v2home .checker { background: conic-gradient(#f5f5f7 25%, transparent 0 50%, #f5f5f7 0 75%, transparent 0) 0 0/9px 9px; }
html[data-mode="dark"] .v2home .note { background: #1e1e24; color: #f5f5f7; }
html[data-mode="dark"] .v2home .note span { color: #a1a1aa; }
</style>
