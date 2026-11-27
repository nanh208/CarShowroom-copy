<template>
  <div class="container page">
    <HolidayPageHero
      badge="Phiên đấu giá đặc biệt"
      cta-text="Xem ưu đãi khác"
      cta-to="/promotions"
      ai-prompt="Đấu giá hiện tại có mẫu xe hiếm nào đang mở?"
    />
    <h1>Đấu giá hàng hiếm</h1>
    <p class="muted">Mô hình phiên bản giới hạn, bản gốc vintage và kit tuyệt bản đã được ARES thẩm định. Người trả giá cao nhất khi hết giờ sẽ nhận đơn thanh toán tự động.</p>
    <div class="tabs">
      <button v-for="(v, k) in filters" :key="k" :class="{ active: filter === k }" @click="filter = k">{{ v }}</button>
    </div>
    <div v-if="loading" class="spinner" />
    <div v-else-if="!shown.length" class="empty card">Chưa có phiên đấu giá.</div>
    <div v-else class="grid agrid">
      <router-link v-for="a in shown" :key="a.id" :to="`/auctions/${a.id}`" class="acard">
        <div class="img"><img loading="lazy" decoding="async" :src="a.images?.[0] || '/images/toys/hw-r34-0.jpg'" :alt="a.title" />
          <HolidayCardFrame variant="card" />
          <span :class="['badge', 'st-' + a.status]">{{ AUCTION_STATUS[a.status] }}</span></div>
        <div class="body">
          <b class="name">{{ a.title }}</b>
          <div class="muted small">{{ a.brandName }} · {{ a.mileage }}</div>
          <div class="row between">
            <div><div class="muted small">{{ a.bidCount ? 'Giá hiện tại' : 'Giá khởi điểm' }}</div><div class="price">{{ ty(a.currentPrice) }}</div></div>
            <div style="text-align:right"><div class="muted small">{{ a.status === 'SCHEDULED' ? 'Bắt đầu sau' : a.status === 'LIVE' ? 'Còn lại' : 'Kết thúc' }}</div>
              <Countdown v-if="a.status !== 'ENDED'" :to="a.status === 'SCHEDULED' ? a.startTime : a.endTime" /><span v-else>{{ dt(a.endTime) }}</span></div>
          </div>
          <div class="small muted">{{ a.bidCount }} lượt đặt giá</div>
        </div>
      </router-link>
    </div>
  </div>
</template>
<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import api from '../api'
import { dt, ty, AUCTION_STATUS } from '../format'
import Countdown from '../components/Countdown.vue'
import HolidayPageHero from '../components/HolidayPageHero.vue'
import HolidayCardFrame from '../components/HolidayCardFrame.vue'
const list = ref([]), loading = ref(true), filter = ref('ALL')
const filters = { ALL: 'Tất cả', LIVE: 'Đang đấu giá', SCHEDULED: 'Sắp diễn ra', ENDED: 'Đã kết thúc' }
const shown = computed(() => list.value.filter(a => filter.value === 'ALL' || a.status === filter.value))
let t
const load = async () => { list.value = (await api.get('/auctions')).data; loading.value = false }
onMounted(() => { load(); t = setInterval(load, 10000) })
onUnmounted(() => clearInterval(t))
</script>
<style scoped>
.acard { background: var(--card); border: 1px solid var(--border); border-radius: var(--radius); overflow: hidden; color: var(--text); transition: .25s; display: flex; flex-direction: column; }
.acard:hover { border-color: rgba(168,122,60,.35); color: var(--text); }
.img { position: relative; } .img img { width: 100%; aspect-ratio: 16/10; object-fit: cover; }
.img .badge { position: absolute; top: 10px; left: 10px; z-index: 5; }
.st-LIVE { background: var(--danger); color: #fff; } .st-SCHEDULED { background: var(--primary); color: #fff; } .st-ENDED { background: #475569; color: #fff; }
.body { padding: 14px 16px; display: flex; flex-direction: column; gap: 8px; }
.name { font-size: 1.02rem; }
.agrid { grid-template-columns: repeat(auto-fill, minmax(340px, 1fr)); }
.acard { border-radius: var(--radius) !important; transition: border-color .15s ease-out; }

.acard .img { aspect-ratio: 16/10; overflow: hidden; } .acard .img img { width: 100%; height: 100%; object-fit: cover; }

.acard .body { padding: 24px !important; gap: 12px !important; }
.acard .name { font-size: 1.2rem; }
.acard .price { font-size: 1.3rem; }
</style>
