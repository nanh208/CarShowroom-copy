<template>
 <div :class="['flash-countdown-v1',{compact}]" :data-phase="phase.status">
  <span class="flash-countdown-label">{{phase.label}}</span>
  <div class="flash-countdown-digits" role="timer" aria-label="Đếm ngược Flash sale">
   <template v-for="(part,index) in parts" :key="part.label"><i v-if="index" aria-hidden="true">:</i><div><b>{{part.value}}</b><small>{{part.label}}</small></div></template>
  </div>
  <router-link v-if="auth.isStaff" class="schedule-link" to="/admin/flash-sales?create=1">Đặt lịch Flash Sale</router-link>
 </div>
</template>
<script setup>
import { useAuth } from '../stores/auth'
const auth = useAuth()
import {ref,computed,onMounted,onUnmounted} from 'vue'
import {flashPhase,countdownParts} from '../flash-countdown'
const props=defineProps({entries:{type:Array,default:()=>[]},compact:Boolean})
const now=ref(Date.now()),phase=computed(()=>flashPhase(props.entries,now.value)),parts=computed(()=>countdownParts(phase.value.target,now.value))
let interval
onMounted(()=>{interval=setInterval(()=>{now.value=Date.now()},1000)})
onUnmounted(()=>clearInterval(interval))
</script>
<style scoped>
.schedule-link{display:inline-block;color:inherit;font-weight:600;text-decoration:underline;text-underline-offset:3px;margin-top:6px}
.flash-countdown-v1{color:#fff;font-family:Arial,sans-serif;min-width:0}.flash-countdown-label{display:block;font-size:14px;line-height:1.4;margin-bottom:13px;color:#d6d6d6}.flash-countdown-digits{display:flex;align-items:flex-start;gap:7px;font-variant-numeric:tabular-nums}.flash-countdown-digits>div{min-width:49px;text-align:center}.flash-countdown-digits b{display:block;border:1px solid #ffffff60;border-radius:5px;background:linear-gradient(#ffffff18,#ffffff05);padding:7px 5px;font-size:27px;font-weight:600;line-height:1.1;box-shadow:inset 0 1px 0 #ffffff15}.flash-countdown-digits small{display:block;margin-top:7px;font-size:11px;font-weight:400;color:#ccc}.flash-countdown-digits>i{font-style:normal;line-height:42px;font-size:23px;color:#ddd}.compact .flash-countdown-label{font-size:10px;margin-bottom:8px}.compact .flash-countdown-digits{gap:4px}.compact .flash-countdown-digits>div{min-width:31px}.compact .flash-countdown-digits b{font-size:17px;padding:4px}.compact .flash-countdown-digits small{font-size:9px;margin-top:4px}.compact .flash-countdown-digits>i{font-size:15px;line-height:27px}@media(max-width:650px){.flash-countdown-label{font-size:12px}.flash-countdown-digits>div{min-width:40px}.flash-countdown-digits b{font-size:23px}}
</style>
