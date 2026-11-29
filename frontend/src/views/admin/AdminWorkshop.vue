<template>
  <div class="adm-workshop">
    <div class="row between" style="margin-bottom:16px">
      <h1>Quản lý Xưởng Dịch Vụ RC</h1>
      <select v-model="filterStatus" class="input" style="max-width:220px">
        <option value="ALL">Tất cả lịch hẹn</option>
        <option value="BOOKED">Đã đặt (BOOKED)</option>
        <option value="INSPECTING">Đang kiểm tra</option>
        <option value="REPAIRING">Đang thực hiện</option>
        <option value="READY">Chờ khách nhận</option>
        <option value="COMPLETED">Hoàn tất</option>
      </select>
    </div>

    <AdminLoader v-if="loading && !items.length" label="Đang tải danh sách phiếu dịch vụ RC…" />
    <div v-else class="card" style="overflow-x:auto">
      <table class="table">
        <thead><tr><th>Mã phiếu</th><th>Khách hàng</th><th>Mẫu xe &amp; Dịch vụ</th><th>Lịch hẹn</th><th>Chi phí</th><th>Trạng thái</th><th>Cập nhật</th></tr></thead>
        <tbody>
          <tr v-for="b in filtered" :key="b.id">
            <td><b>{{ b.code }}</b></td>
            <td>{{ b.customerName }}<div class="small muted">{{ b.phone }}</div></td>
            <td><b>{{ b.modelName }}</b><div class="small muted">{{ b.serviceType }}</div></td>
            <td>{{ b.preferredDate }}<div class="small muted">{{ b.preferredSlot }}</div></td>
            <td class="price">{{ vnd(b.finalCost || b.estimatedCost) }}</td>
            <td><span class="badge">{{ b.status }}</span></td>
            <td><button class="btn btn-sm" @click="openUpdate(b)">Xử lý</button></td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-if="editing" class="modal-bg" @click.self="editing = null">
      <div class="card modal-box">
        <h3>Cập nhật phiếu {{ editing.code }} ({{ editing.modelName }})</h3>
        <form class="adm-form" @submit.prevent="saveUpdate">
          <label>Trạng thái
            <select v-model="uForm.status" class="input">
              <option value="BOOKED">Đã đặt (BOOKED)</option>
              <option value="INSPECTING">Đang kiểm tra (INSPECTING)</option>
              <option value="REPAIRING">Đang độ / sửa (REPAIRING)</option>
              <option value="READY">Chờ giao xe (READY)</option>
              <option value="COMPLETED">Hoàn tất (COMPLETED)</option>
              <option value="CANCELLED">Huỷ (CANCELLED)</option>
            </select>
          </label>
          <label>Chi phí thực tế (đ)<input v-model.number="uForm.finalCost" type="number" min="0" class="input" /></label>
          <label>Ghi chú kỹ thuật viên<textarea v-model="uForm.technicianNote" rows="3" class="input" /></label>
          <div class="row gap">
            <button class="btn">Lưu tiến độ</button>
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
const uForm = ref({ status: 'BOOKED', finalCost: 0, technicianNote: '' })
const filtered = computed(() => filterStatus.value === 'ALL' ? items.value : items.value.filter(x => x.status === filterStatus.value))

async function load() { loading.value = true; try { items.value = (await api.get('/admin/workshop')).data } finally { loading.value = false } }
function openUpdate(b) {
  editing.value = b
  uForm.value = { status: b.status, finalCost: b.finalCost || b.estimatedCost, technicianNote: b.technicianNote || '' }
}
async function saveUpdate() {
  await api.patch(`/admin/workshop/${editing.value.id}`, uForm.value)
  toast('Đã cập nhật phiếu xưởng!')
  editing.value = null
  await load()
}
onMounted(load)
</script>

<style scoped>
.adm-form { display: flex; flex-direction: column; gap: 12px; margin-top: 12px; }
.adm-form label { display: flex; flex-direction: column; gap: 4px; font-weight: 600; font-size: .85rem; }
.modal-bg { position: fixed; inset: 0; background: rgba(0,0,0,.6); z-index: 200; display: grid; place-items: center; padding: 16px; }
.modal-box { width: min(460px, 100%); }
</style>
