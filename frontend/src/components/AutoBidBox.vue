<template>
  <div v-if="auction?.status === 'LIVE' && auth.loggedIn" class="abwrap">
    <div class="abhead">
      <b>Đặt giá trần tự động (Proxy Bid)</b>
      <span v-if="myMaxBid" class="badge abon">Đang giữ tới {{ vnd(myMaxBid) }}</span>
    </div>
    <p class="small muted">Nhập mức tối đa sẵn sàng trả — hệ thống tự động nâng đúng 1 bước giá khi có người vượt, giúp bạn không phải canh màn hình.</p>
    <form class="abform" @submit.prevent="save">
      <input v-model.number="ceiling" type="number" :min="minAllowed" :step="auction.minIncrement" class="input grow" aria-label="Giá trần tự động" />
      <button class="btn btn-sm" :disabled="busy">{{ myMaxBid ? 'Cập nhật trần' : 'Bật tự động' }}</button>
      <button v-if="myMaxBid" type="button" class="btn btn-sm btn-outline" :disabled="busy" @click="cancel">Tắt</button>
    </form>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import api, { errMsg } from '../api'
import { useAuth } from '../stores/auth'
import { vnd } from '../format'
import { toast } from '../stores/prefs'

const props = defineProps({ auction: Object, myMaxBid: Number, leading: Boolean })
const emit = defineEmits(['updated'])
const auth = useAuth()
const busy = ref(false)
const minAllowed = computed(() => !props.auction ? 0 : (props.leading ? props.auction.currentPrice + props.auction.minIncrement : props.auction.nextMinBid))
const ceiling = ref(0)

watch([() => props.myMaxBid, minAllowed], ([m, min]) => {
  ceiling.value = Math.max(m || 0, min || 0)
}, { immediate: true })

async function save() {
  busy.value = true
  try {
    await api.post(`/auctions/${props.auction.id}/auto-bid`, { amount: ceiling.value })
    toast('Đã kích hoạt đặt giá trần tự động!')
    emit('updated')
  } catch (e) {
    toast(errMsg(e), 'error')
  } finally {
    busy.value = false
  }
}

async function cancel() {
  busy.value = true
  try {
    await api.delete(`/auctions/${props.auction.id}/auto-bid`)
    toast('Đã tắt đặt giá trần tự động', 'info')
    emit('updated')
  } catch (e) {
    toast(errMsg(e), 'error')
  } finally {
    busy.value = false
  }
}
</script>

<style scoped>
.abwrap { margin-top: 14px; padding: 12px; border: 1px dashed var(--primary); border-radius: 10px; background: var(--bronze-soft); }
.abhead { display: flex; justify-content: space-between; align-items: center; gap: 8px; margin-bottom: 4px; flex-wrap: wrap; }
.abon { background: #16a34a; color: #fff; font-size: .74rem; padding: 2px 8px; border-radius: 4px; }
.abform { display: flex; gap: 8px; margin-top: 8px; flex-wrap: nowrap; align-items: center; }
</style>
