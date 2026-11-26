<template>
  <div class="container page">
    <div v-if="loading" class="spinner" />
    <div v-else-if="err" class="card empty">
      <h2>Không tìm thấy Showroom</h2>
      <p class="muted">{{ err }}</p>
      <router-link to="/" class="btn">Về trang chủ</router-link>
    </div>
    <template v-else>
      <div class="card pg-hero">
        <small class="eyebrow">ARES COLLECTOR SHOWROOM</small>
        <h1>{{ profile.title }}</h1>
        <p class="muted">Chủ sở hữu: <b>{{ profile.ownerName }}</b><template v-if="profile.bio"> · {{ profile.bio }}</template></p>
        <div class="pg-pills">
          <span class="badge">{{ stats.totalCount }} mẫu xe</span>
          <span v-for="(cnt, sc) in stats.byScale" :key="sc" class="badge">{{ sc }}: {{ cnt }} xe</span>
          <span v-if="stats.forTradeCount" class="badge pg-trade">{{ stats.forTradeCount }} xe sẵn sàng giao lưu</span>
        </div>
      </div>

      <div class="grid grid-4 pg-grid">
        <article v-for="it in items" :key="it.id" class="card pg-card">
          <div class="pg-img">
            <img :src="it.imageUrl || '/images/logo-mark.png'" :alt="it.title" loading="lazy" />
            <span v-if="it.scale" class="pg-sc">{{ it.scale }}</span>
            <span v-if="it.forTrade" class="pg-tr">Giao lưu</span>
          </div>
          <div class="pg-body">
            <small class="muted">{{ it.brandName || 'Sưu tầm' }} · {{ it.shelfName || 'Kệ chính' }}</small>
            <h3>{{ it.title }}</h3>
            <div class="row between small">
              <span>{{ it.editionNumber || 'Bản sưu tầm' }}</span>
              <router-link v-if="it.productId" :to="`/products/${it.productId}`">Xem trên ARES →</router-link>
            </div>
          </div>
        </article>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import api, { errMsg } from '../api'

const route = useRoute()
const loading = ref(true), err = ref(''), profile = ref({}), items = ref([]), stats = ref({})

onMounted(async () => {
  try {
    const { data } = await api.get(`/public/garage/${route.params.slug}`)
    profile.value = data.profile || {}
    items.value = data.items || []
    stats.value = data.stats || {}
  } catch (e) {
    err.value = errMsg(e)
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.pg-hero { padding: 22px; margin-bottom: 18px; }
.eyebrow { letter-spacing: .12em; color: var(--primary); font-weight: 700; display: block; margin-bottom: 4px; }
.pg-pills { display: flex; gap: 8px; flex-wrap: wrap; margin-top: 12px; }
.pg-trade { background: #16a34a; color: #fff; }
.pg-card { padding: 0; overflow: hidden; display: flex; flex-direction: column; }
.pg-img { position: relative; aspect-ratio: 4/3; background: var(--tile); }
.pg-img img { width: 100%; height: 100%; object-fit: cover; display: block; }
.pg-sc { position: absolute; left: 8px; top: 8px; background: rgba(15,15,20,.78); color: #fff; padding: 2px 8px; border-radius: 99px; font-size: .74rem; font-weight: 700; }
.pg-tr { position: absolute; right: 8px; top: 8px; background: #16a34a; color: #fff; padding: 2px 8px; border-radius: 99px; font-size: .72rem; font-weight: 700; }
.pg-body { padding: 12px; display: flex; flex-direction: column; gap: 6px; }
.pg-body h3 { margin: 0; font-size: .98rem; }
</style>
