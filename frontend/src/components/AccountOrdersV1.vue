<template>
 <section class="journal-account-orders">
  <div class="journal-member-ribbon"><b>Hạng {{points.tier || 'Đồng'}}</b><span>Điểm thưởng hiện có: <strong>{{Number(points.points||0).toLocaleString('vi-VN')}} điểm</strong></span><router-link to="/rewards">Điểm danh &amp; phần thưởng ↗</router-link></div>
  <header class="journal-orders-heading"><h1>Đơn hàng của tôi</h1><select v-model="filter" class="input" aria-label="Lọc trạng thái đơn hàng"><option value="">Tất cả đơn hàng</option><option v-for="(label,status) in ORDER_STATUS" :key="status" :value="status">{{label}}</option></select></header>
  <div v-if="!filtered.length" class="empty card">Chưa có đơn hàng phù hợp. <router-link to="/products">Khám phá bộ sưu tập →</router-link></div>
  <article v-for="order in visibleOrders" :key="order.id" :class="['journal-order-card',{open:expanded===order.id}]">
   <button class="journal-order-heading" :aria-expanded="expanded===order.id" @click="expanded=expanded===order.id?null:order.id"><b>#{{order.code}}</b><span>Đặt hàng: {{d(order.createdAt)}}</span><span>Số lượng: {{order.items.reduce((n,item)=>n+item.quantity,0)}} sản phẩm</span><span>Thanh toán: <strong>{{PAY_STATUS[order.paymentStatus]}}</strong></span><i :class="['badge','badge-'+order.status]">{{ORDER_STATUS[order.status]}}</i><b v-if="expanded!==order.id" class="reference-order-collapsed-total">{{vnd(order.total)}}</b><small>{{expanded===order.id?'⌃':'⌄'}}</small></button>
   <div v-if="expanded===order.id" class="journal-order-content"><div v-for="item in order.items" :key="item.id" class="journal-order-item"><img :src="photo(item)" :alt="item.productName"/><div><h3>{{item.productName}}</h3><p v-if="item.variantName">{{item.variantName}}</p><b>{{vnd(item.unitPrice)}}</b></div><span>× {{item.quantity}}</span></div>
    <div v-if="!['CANCELLED','RETURNED'].includes(order.status)" class="journal-order-timeline"><b>Trạng thái giao hàng</b><ol><li v-for="(step,index) in steps" :key="step.key" :class="{done:stage(order.status)>=index,current:stage(order.status)===index}"><i><JournalIcon v-if="stage(order.status)>index" name="check" :size="13"/></i><b>{{step.label}}</b><small v-if="order.timeline?.[step.key]">{{dt(order.timeline[step.key])}}</small></li></ol></div>
    <footer><div>Tổng tiền:<b>{{vnd(order.total)}}</b></div><button class="btn" :disabled="busy" @click="reorder(order)"><JournalIcon name="cart" :size="18"/>Mua lại</button><router-link class="btn btn-outline" :to="`/orders/${order.code}/invoice`"><JournalIcon name="receipt" :size="18"/>Hoá đơn</router-link><router-link class="btn btn-outline" :to="`/orders/${order.code}`">Chi tiết &amp; đổi trả →</router-link></footer>
   </div>
  </article>
  <nav v-if="pageCount>1" class="journal-orders-pagination" aria-label="Trang lịch sử đơn hàng"><button class="btn btn-outline" :disabled="pageNumber<=1" @click="pageNumber--">← Trang trước</button><span>Trang {{pageNumber}} / {{pageCount}}</span><button class="btn btn-outline" :disabled="pageNumber>=pageCount" @click="pageNumber++">Trang sau →</button></nav>
 </section>
</template>
<script setup>
import {computed,ref,watch} from 'vue'
import {useRouter} from 'vue-router'
import {vnd,d,dt,ORDER_STATUS,PAY_STATUS} from '../format'
import {addById} from '../cartAdd'
import {toast} from '../stores/prefs'
import api from '../api'
import JournalIcon from './JournalIcon.vue'
const props=defineProps({orders:{type:Array,default:()=>[]},points:{type:Object,default:()=>({})}})
const router=useRouter(),filter=ref(''),expanded=ref(null),busy=ref(false),details=ref({})
const filtered=computed(()=>props.orders.filter(order=>!filter.value||order.status===filter.value))
const pageNumber=ref(1),pageCount=computed(()=>Math.max(1,Math.ceil(filtered.value.length/5)))
const visibleOrders=computed(()=>filtered.value.slice((pageNumber.value-1)*5,pageNumber.value*5))
watch(filter,()=>{pageNumber.value=1})
watch(visibleOrders,rows=>{expanded.value=rows[0]?.id},{immediate:true})
const steps=[{key:'PENDING',label:'Đặt hàng'},{key:'CONFIRMED',label:'Xác nhận'},{key:'SHIPPING',label:'Đang giao'},{key:'COMPLETED',label:'Đã giao'}]
const stage=status=>Math.max(0,steps.findIndex(step=>step.key===status))
const photo=item=>details.value[item.productId]?.variants?.find(v=>v.id===item.variantId)?.image||details.value[item.productId]?.product?.images?.[0]||item.image
watch(()=>props.orders,async orders=>{if(!expanded.value)expanded.value=orders[0]?.id;for(const id of new Set(orders.flatMap(o=>o.items.map(i=>i.productId)).filter(Boolean))){if(details.value[id])continue;try{details.value[id]=(await api.get('/products/'+id)).data}catch{}}},{immediate:true})
async function reorder(order){busy.value=true;let added=0;try{for(const item of order.items)if(item.productId&&await addById(item.productId,item.quantity,item.variantId))added++;if(added){toast('Đã thêm sản phẩm còn hàng vào giỏ');router.push('/cart')}else toast('Các sản phẩm trong đơn hiện không còn hàng','error')}catch{toast('Chưa thể mua lại đơn này, vui lòng thử lại','error')}finally{busy.value=false}}
</script>
