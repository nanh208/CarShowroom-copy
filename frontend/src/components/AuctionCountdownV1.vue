<template><div class="auction-countdown" role="timer" aria-label="Thời gian phiên đấu giá"><div v-for="part in parts" :key="part.label"><b>{{part.value}}</b><span>{{part.label}}</span></div></div></template>
<script setup>
import{ref,computed,onMounted,onUnmounted}from'vue'
const props=defineProps({to:[String,Number],offset:{type:Number,default:0}}),now=ref(Date.now());let timer
const parts=computed(()=>{let seconds=Math.max(0,Math.floor((new Date(props.to).getTime()-now.value-props.offset)/1000))||0;const days=Math.floor(seconds/86400);seconds%=86400;return[{label:'Ngày',value:days},{label:'Giờ',value:Math.floor(seconds/3600)},{label:'Phút',value:Math.floor(seconds%3600/60)},{label:'Giây',value:seconds%60}].map(part=>({...part,value:String(part.value).padStart(2,'0')}))})
onMounted(()=>{timer=setInterval(()=>now.value=Date.now(),1000)});onUnmounted(()=>clearInterval(timer))
</script>
<style scoped>.auction-countdown{display:flex;gap:10px;margin-top:12px}.auction-countdown>div{background:var(--bg-2);border:1px solid var(--border);border-radius:5px;padding:9px 8px;text-align:center;min-width:53px}.auction-countdown b{display:block;font-size:27px;font-weight:400;color:var(--primary);font-variant-numeric:tabular-nums;line-height:1.2}.auction-countdown span{font-size:12px;color:var(--muted);display:block;margin-top:7px}@media(max-width:650px){.auction-countdown{gap:6px}.auction-countdown>div{min-width:43px;padding:7px 5px}.auction-countdown b{font-size:22px}}</style>
