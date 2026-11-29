<template>
  <div class="adm-trade">
    <div class="row between" style="margin-bottom:16px">
      <h1>Quản lý &amp; Kiểm định Sàn Giao Lưu</h1>
      <select v-model="filterStatus" class="input" style="max-width:220px">
        <option value="ALL">Tất cả trạng thái</option>
        <option value="PENDING_REVIEW">Chờ kiểm định</option>
        <option value="APPROVED">Đang hiển thị</option>
        <option value="TRADED">Đã trao đổi</option>
        <option value="SOLD">Đã bán</option>
        <option value="REJECTED">Từ chối</option>
      </select>
    </div>

    <AdminLoader v-if="loading && !items.length" label="Đang tải tin sàn giao lưu & ký gửi…" />
    <div v-else class="card" style="overflow-x:auto">
      <table class="table">
        <thead>
          <tr><th>ID</th><th>Mẫu xe</th><th>Người đăng</th><th>Hình thức</th><th>Giá tham chiếu</th><th>Kiểm định</th><th>Trạng thái</th><th>Thao tác</th></tr>
        </thead>
        <tbody>
          <tr v-for="l in filtered" :key="l.id">
            <td>#{{ l.id }}</td>
            <td>
              <div class="row gap" style="align-items:center">
                <img :src="l.imageUrl" alt="" style="width:50px;height:36px;object-fit:cover;border-radius:4px" />
                <div><b>{{ l.title }}</b><div class="small muted">{{ l.brandName }} · {{ l.scale }} · {{ l.conditionGrade }}</div></div>
              </div>
            </td>
            <td>{{ l.sellerName }}</td>
            <td>{{ l.listingType }}</td>
            <td>{{ vnd(l.askingPrice) }}</td>
            <td><span v-if="l.verifiedGrade" class="badge">{{ l.verifiedGrade }}</span><span v-else class="muted small">Chưa gắn</span></td>
            <td><span class="badge">{{ l.status }}</span></td>
            <td>
              <div class="row gap">
                <button class="btn btn-sm" @click="openReview(l)">Duyệt / Kiểm định</button>
                <button class="btn btn-sm btn-outline" @click="del(l.id)">Xoá</button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-if="editing" class="modal-bg" @click.self="editing = null">
      <div class="card modal-box">
        <h3>Kiểm định tin #{{ editing.id }}: {{ editing.title }}</h3>
        <form class="adm-form" @submit.prevent="saveReview">
          <label>Trạng thái
            <select v-model="revForm.status" class="input">
              <option value="APPROVED">Duyệt hiển thị (APPROVED)</option>
              <option value="PENDING_REVIEW">Chờ kiểm định (PENDING_REVIEW)</option>
              <option value="TRADED">Đã đổi (TRADED)</option>
              <option value="SOLD">Đã bán (SOLD)</option>
              <option value="REJECTED">Từ chối (REJECTED)</option>
            </select>
          </label>
          <label>Nhãn kiểm định ARES Certified<input v-model="revForm.verifiedGrade" class="input" placeholder="VD: ARES Certified 9.5/10" /></label>
          <label>Ghi chú Admin<textarea v-model="revForm.adminNote" rows="2" class="input" /></label>
          <div class="row gap">
            <button class="btn">Lưu kiểm định</button>
            <button type="button" class="btn btn-outline" @click="editing = null">Đóng</button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import api from '../../api'
import AdminLoader from '../../components/admin/AdminLoader.vue'
import { toast } from '../../stores/prefs'
import { vnd } from '../../format'

const items = ref([]), loading = ref(true), filterStatus = ref('ALL'), editing = ref(null)
const revForm = ref({ status: 'APPROVED', verifiedGrade: '', adminNote: '' })
const filtered = computed(() => filterStatus.value === 'ALL' ? items.value : items.value.filter(x => x.status === filterStatus.value))

async function load() { loading.value = true; try { items.value = (await api.get('/admin/trade')).data } finally { loading.value = false } }
function openReview(l) {
  editing.value = l
  revForm.value = { status: l.status, verifiedGrade: l.verifiedGrade || 'ARES Certified 9.5/10', adminNote: l.adminNote || '' }
}
async function saveReview() {
  await api.patch(`/admin/trade/${editing.value.id}/review`, revForm.value)
  toast('Đã cập nhật kiểm định!')
  editing.value = null
  await load()
}
async function del(id) {
  await api.delete(`/trade/${id}`)
  toast('Đã xoá tin')
  await load()
}
onMounted(load)
</script>

<style scoped>
.adm-form { display: flex; flex-direction: column; gap: 12px; margin-top: 12px; }
.adm-form label { display: flex; flex-direction: column; gap: 4px; font-weight: 600; font-size: .86rem; }
.modal-bg { position: fixed; inset: 0; background: rgba(0,0,0,.6); z-index: 200; display: grid; place-items: center; padding: 16px; }
.modal-box { width: min(460px, 100%); }
</style>
