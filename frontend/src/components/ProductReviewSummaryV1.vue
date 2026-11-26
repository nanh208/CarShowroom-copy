<template>
 <div class="journal-review-summary" :data-review-count="count">
  <div><strong>{{average.toFixed(1)}}</strong><span>/5</span><Stars :value="average" size="19px"/><small>{{count?'Dựa trên '+count+' đánh giá':'Chưa có đánh giá'}}</small></div>
  <div class="journal-rating-bars"><div v-for="star in [5,4,3,2,1]" :key="star"><span>{{star}} sao</span><i><b :style="{width:percent(star)+'%'}"/></i><small>{{percent(star)}}%</small></div></div>
 </div>
</template>
<script setup>
import {computed} from 'vue'
import Stars from './Stars.vue'
const props=defineProps({review:{type:Object,required:true}})
const count=computed(()=>Math.max(0,Number(props.review.count)||0))
const average=computed(()=>count.value?Math.max(0,Math.min(5,Number(props.review.avg)||0)):0)
function percent(star){
 if(!count.value)return 0
 const distribution=props.review.dist
 const n=Array.isArray(distribution)&&distribution.length===5 ? Number(distribution[star-1])||0 : (props.review.items||[]).filter(item=>item.rating===star).length
 return Math.min(100,Math.max(0,Math.round(n*100/count.value)))
}
</script>
