<template>
 <div class="container page journal-promotions">
  <HolidayPageHero
    badge="Siêu ưu đãi mùa lễ"
    cta-text="Xem Combo ưu đãi"
    cta-to="/bundles"
    ai-prompt="Tư vấn combo và flash sale tốt nhất hôm nay"
  />
  <h1>Ưu đãi &amp; Flash sale</h1><p class="journal-lead">Ưu đãi có thời hạn, giá tốt cho bộ sưu tập của bạn.</p>
  <section class="journal-sale-showcase">
   <div class="journal-sale-story"><HolidayCardFrame variant="banner"/><div class="story-in"><h2>Giá tốt cho<br />đam mê lớn.</h2><i/><FlashCountdownV1 :entries="flash"/></div></div>
   <div class="journal-sale-cards"><ProductCard v-for="entry in showcase" :key="entry.product.id" :p="entry.product" :flash="entry.flash" offer-card/></div>
  </section>
  <header class="journal-voucher-heading"><h2>Mã giảm giá</h2><span>Tiết kiệm hơn với các mã ưu đãi dành riêng cho bạn.</span><small>Nhập mã ở bước thanh toán</small></header>
  <div v-if="vouchers.length" class="journal-ticket-grid">
   <article v-for="voucher in vouchers" :key="voucher.id" class="journal-ticket"><div class="journal-ticket-edge"><JournalIcon name="tag"/></div><div class="journal-ticket-body"><b class="journal-ticket-code">{{voucher.code}}</b><h3 v-if="voucher.kind==='FREESHIP'">Miễn phí vận chuyển</h3><h3 v-else>Giảm <strong>{{voucher.kind==='FIXED'?vnd(voucher.amount):voucher.discountPercent+'%'}}</strong></h3><p v-if="voucher.maxDiscount">Tối đa {{vnd(voucher.maxDiscount)}}</p><small>Đơn từ {{vnd(voucher.minOrder||0)}} · HSD: {{d(voucher.endDate)}}</small><button @click="copy(voucher.code)"><JournalIcon name="copy" :size="14"/>{{copied===voucher.code?'Đã sao chép':'Sao chép mã'}}</button></div></article>
  </div>
  <div v-else class="journal-voucher-empty"><JournalIcon name="tag" :size="32"/><div><b>Chưa có mã giảm giá đang áp dụng</b><p>Ưu đãi mới sẽ được cập nhật tại đây. Bạn vẫn có thể xem các combo hiện có.</p></div><router-link class="btn btn-outline" to="/bundles">Xem combo ưu đãi</router-link></div>
  <footer class="journal-promo-footer"><router-link to="/bundles">Combo ưu đãi <JournalIcon name="arrow" :size="18"/></router-link><b><JournalIcon name="truck"/>Freeship từ {{vnd(catalog.options.freeShipFrom)}}</b></footer>
 </div>
</template>
<script setup>
import {computed,onMounted,ref} from 'vue'
import api from '../api'
import {vnd,d,catalog} from '../format'
import ProductCard from './ProductCard.vue'
import FlashCountdownV1 from './FlashCountdownV1.vue'
import JournalIcon from './JournalIcon.vue'
import HolidayPageHero from './HolidayPageHero.vue'
import HolidayCardFrame from './HolidayCardFrame.vue'
const props=defineProps({vouchers:{type:Array,default:()=>[]},flash:{type:Array,default:()=>[]}})
const products=ref([]),copied=ref('')
const showcase=computed(()=>{
  const live=props.flash.map(entry=>({product:entry.product,flash:entry.flash}))
  if(live.length>=3) return live.slice(0,3)
  const seen=new Set(live.map(x=>x.product?.id).filter(Boolean))
  const candidates=[
    ...['AR-TRAXXAS-XMAXX','AR-V1-PORSCHE-GT3RS','AR-LIPO-2S'].map(sku=>products.value.find(p=>p.sku===sku)).filter(Boolean),
    ...products.value.filter(p=>p.oldPrice && p.oldPrice>p.price),
    ...products.value.filter(p=>p.stock>0 && p.price>0)
  ]
  for(const p of candidates){
    if(live.length>=3) break
    if(p && !seen.has(p.id)){ seen.add(p.id); live.push({product:p}) }
  }
  return live.slice(0,3)
})
async function copy(code){try{await navigator.clipboard.writeText(code);copied.value=code}catch{copied.value='';}}
onMounted(async()=>{products.value=(await api.get('/products',{params:{size:60}})).data.content})
</script>
<style scoped>
.story-in { position: relative; z-index: 4; }
</style>
