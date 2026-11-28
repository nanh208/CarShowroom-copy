<template>
  <div class="container page cm-page">
    <div class="card cm-hero">
      <div>
        <span class="cm-kick">ARES COLLECTOR CLUB</span>
        <h1>Nhiệm Vụ, Bảng Xếp Hạng &amp; Trung Tâm Giới Thiệu</h1>
        <p class="muted">Hoàn thành nhiệm vụ sưu tầm để nhận điểm thưởng, mở khoá huy hiệu VIP và leo top BXH nhà sưu tầm toàn quốc.</p>
      </div>
      <div class="cm-tabs">
        <button :class="['tab-btn', { on: tab === 'missions' }]" @click="tab = 'missions'">Nhiệm vụ &amp; Giới thiệu</button>
        <button :class="['tab-btn', { on: tab === 'board' }]" @click="tab = 'board'">Bảng Xếp Hạng ({{ board.length }})</button>
      </div>
    </div>

    <template v-if="tab === 'missions'">
      <div v-if="!auth.loggedIn" class="card">
        <h3>Đăng nhập để theo dõi nhiệm vụ &amp; lấy mã giới thiệu cá nhân</h3>
        <p class="muted">Mỗi đơn hàng, đánh giá hoặc tin giao lưu đều cộng điểm vào hạng thành viên của bạn.</p>
        <router-link to="/login?redirect=/community" class="btn">Đăng nhập ngay</router-link>
      </div>
      <template v-else-if="hub">
        <div class="cm-stats">
          <div class="card"><small class="muted">Hạng hiện tại</small><h2>{{ hub.user.tier }}</h2></div>
          <div class="card"><small class="muted">Điểm tích luỹ</small><h2 class="price">{{ hub.user.points }} điểm</h2></div>
          <div class="card"><small class="muted">Huy hiệu đã đạt</small><h2>{{ hub.user.badgesEarned.length }} / {{ hub.missions.length }}</h2></div>
          <div class="card"><small class="muted">Bạn bè đã giới thiệu</small><h2>{{ hub.referral.usesCount }} người</h2></div>
        </div>

        <section class="card">
          <h2>Nhiệm vụ Nhà Sưu Tầm</h2>
          <div class="cm-missions">
            <div v-for="m in hub.missions" :key="m.code" class="cm-mcard">
              <div class="row between">
                <b>{{ m.title }}</b>
                <span class="badge">+{{ m.rewardPoints }} điểm</span>
              </div>
              <p class="small muted">{{ m.description }}</p>
              <div class="cm-bar"><i :style="{ width: Math.min(100, (m.progress / m.target) * 100) + '%' }" /></div>
              <div class="row between">
                <small>Tiến độ: {{ m.progress }}/{{ m.target }} · Huy hiệu: <b>{{ m.badgeTitle }}</b></small>
                <span v-if="m.claimed" class="badge ok">✓ Đã nhận</span>
                <button v-else-if="m.completed" class="btn btn-sm" @click="claim(m.code)">Nhận thưởng</button>
                <span v-else class="small muted">Đang thực hiện</span>
              </div>
            </div>
          </div>
        </section>

        <div class="g2">
          <section class="card">
            <h3>Mã giới thiệu bạn bè</h3>
            <p class="small muted">Chia sẻ mã dưới đây để bạn bè nhận ưu đãi đơn đầu và bạn được cộng điểm VIP.</p>
            <div class="cm-ref-box">
              <code>{{ hub.referral.code }}</code>
              <button class="btn btn-sm" @click="copyRef">Sao chép mã</button>
            </div>
            <p class="small" style="margin-top:10px">Tổng điểm thưởng giới thiệu: <b>{{ hub.referral.rewardedPoints }} điểm</b> · Tín dụng ví: <b>{{ vnd(hub.referral.storeCredit) }}</b></p>
          </section>
          <section class="card">
            <h3>Quyền lợi các hạng thành viên</h3>
            <div v-for="tb in hub.tierBenefits" :key="tb.tier" class="cm-tier-row">
              <b>{{ tb.tier }} ({{ tb.minPoints }}+)</b>
              <small class="muted">{{ tb.perk }}</small>
            </div>
          </section>
        </div>
      </template>
    </template>

    <template v-else>
      <section class="card">
        <h2>Top Nhà Sưu Tầm ARES Toys</h2>
        <div class="cm-table-wrap">
          <table class="table">
            <thead>
              <tr><th>Hạng</th><th>Nhà sưu tầm</th><th>Cấp VIP</th><th>Garage</th><th>Đơn hàng</th><th>Huy hiệu</th><th>Điểm tổng</th></tr>
            </thead>
            <tbody>
              <tr v-for="(u, i) in board" :key="u.userId">
                <td><b>#{{ i + 1 }}</b></td>
                <td>
                  <b>{{ u.fullName }}</b>
                  <router-link v-if="u.garageSlug" :to="`/garage/${u.garageSlug}`" class="small" style="margin-left:8px;color:var(--primary)">Showroom ↗</router-link>
                </td>
                <td><span class="badge">{{ u.tier }}</span></td>
                <td>{{ u.garageCount }} xe</td>
                <td>{{ u.ordersCount }}</td>
                <td>{{ u.badgesCount }}</td>
                <td class="price"><b>{{ u.collectorScore }}</b></td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>
    </template>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import api, { errMsg } from '../api'
import { useAuth } from '../stores/auth'
import { toast } from '../stores/prefs'
import { vnd } from '../format'

const auth = useAuth()
const tab = ref('missions'), hub = ref(null), board = ref([])

async function load() {
  board.value = (await api.get('/public/community/leaderboard')).data
  if (auth.loggedIn) {
    try { hub.value = (await api.get('/community/hub')).data } catch {}
  }
}
async function claim(code) {
  try {
    const { data } = await api.post(`/community/missions/${code}/claim`)
    toast(`Chúc mừng! +${data.pointsAwarded} điểm & mở khoá huy hiệu "${data.badge}"`)
    await load()
  } catch (e) { toast(errMsg(e), 'error') }
}
function copyRef() {
  navigator.clipboard?.writeText(hub.value.referral.code)
  toast('Đã sao chép mã giới thiệu!')
}
onMounted(load)
</script>

<style scoped>
.cm-page { display: flex; flex-direction: column; gap: 18px; }
.cm-hero { display: flex; flex-wrap: wrap; justify-content: space-between; align-items: flex-end; gap: 14px; }
.cm-kick { font-size: .72rem; font-weight: 800; letter-spacing: .16em; color: var(--primary); }
.cm-tabs { display: flex; gap: 8px; }
.tab-btn { padding: 8px 14px; border: 1px solid var(--border); background: var(--bg); color: var(--text); border-radius: 8px; font-weight: 600; cursor: pointer; }
.tab-btn.on { background: var(--primary); border-color: var(--primary); color: #fff; }
.cm-stats { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 12px; }
.cm-stats h2 { margin: 4px 0 0; }
.cm-missions { display: grid; grid-template-columns: repeat(auto-fill, minmax(300px, 1fr)); gap: 12px; margin-top: 12px; }
.cm-mcard { padding: 14px; border: 1px solid var(--border); border-radius: 10px; background: var(--bg); display: flex; flex-direction: column; gap: 8px; }
.cm-bar { height: 7px; border-radius: 99px; background: var(--bg-2); overflow: hidden; }
.cm-bar i { display: block; height: 100%; background: var(--primary); }
.badge.ok { background: rgba(22,163,74,.16); color: #16a34a; }
.g2 { display: grid; grid-template-columns: repeat(auto-fit, minmax(300px, 1fr)); gap: 16px; }
.cm-ref-box { display: flex; align-items: center; justify-content: space-between; gap: 10px; padding: 10px 14px; background: var(--bg-2); border: 1px dashed var(--primary); border-radius: 8px; margin-top: 8px; }
.cm-ref-box code { font-size: 1.05rem; font-weight: 800; }
.cm-tier-row { display: flex; flex-direction: column; gap: 2px; padding: 8px 0; border-bottom: 1px dashed var(--border); }
.cm-table-wrap { overflow-x: auto; margin-top: 10px; }
</style>
