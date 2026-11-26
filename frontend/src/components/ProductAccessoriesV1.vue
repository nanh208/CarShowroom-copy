<template>
 <section v-if="items.length===3" class="journal-accessories"><header><h2>MUA KÈM TIẾT KIỆM HƠN</h2><p>Xe và phụ kiện trong danh mục ARES. Giá và tồn kho được cập nhật khi thêm vào giỏ.</p></header><div class="journal-accessories-row"><template v-for="(item,index) in items" :key="item.id"><span v-if="index" class="journal-accessories-plus">+</span><router-link :to="`/products/${item.id}`"><img :src="item.image" :alt="item.name"/><b>{{item.name}}</b><span>{{vnd(item.price)}}</span></router-link></template><div class="journal-accessories-total"><small>Giá bộ sản phẩm</small><b>{{vnd(total)}}</b><button class="btn" :disabled="busy||items.some(item=>item.stock<=0)" @click="addAll">{{busy?'Đang thêm…':'Thêm bộ vào giỏ'}}</button></div></div></section>
</template>
<script setup>
import {computed,onMounted,ref} from 'vue'
import api from '../api'
import {vnd} from '../format'
import {addById} from '../cartAdd'
import {toast} from '../stores/prefs'
const props=defineProps({product:Object,variant:Object,unitPrice:Number})
const catalog=ref([]),busy=ref(false)
const items=computed(()=>[{...props.product,price:props.unitPrice,image:props.variant?.image||props.product.images?.[0],stock:props.variant?.stock??props.product.stock},...['AR-LIPO-3S','AR-CHARGER'].map(sku=>catalog.value.find(p=>p.sku===sku)).filter(Boolean).map(p=>({...p,image:p.images?.[0]}))])
const total=computed(()=>items.value.reduce((sum,item)=>sum+item.price,0))
onMounted(async()=>{catalog.value=(await api.get('/products',{params:{size:60}})).data.content})
async function addAll(){busy.value=true;let added=0;try{for(const item of items.value)if(await addById(item.id,1,item.id===props.product.id?props.variant?.id:null))added++;toast(added===3?'Đã thêm xe và phụ kiện vào giỏ':`Đã thêm ${added}/3 sản phẩm còn hàng`)}catch{toast('Chưa thêm được đầy đủ sản phẩm. Vui lòng kiểm tra giỏ hàng.','error')}finally{busy.value=false}}
</script>
