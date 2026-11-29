<template>
  <div class="adm-journal">
    <div class="row between" style="margin-bottom:16px">
      <h1>Biên tập Báo ARES</h1>
      <router-link to="/journal" class="btn btn-outline">Mở Báo ARES ↗</router-link>
      <button class="btn" @click="openNew">+ Viết bài mới</button>
    </div>

    <AdminLoader v-if="loading && !items.length" label="Đang tải danh sách bài viết Báo ARES…" />
    <div v-else class="card" style="overflow-x:auto">
      <table class="table">
        <thead><tr><th>ID</th><th>Tiêu đề</th><th>Chuyên mục</th><th>Lượt xem</th><th>Yêu thích</th><th>Hiển thị</th><th>Thao tác</th></tr></thead>
        <tbody>
          <tr v-for="a in items" :key="a.id">
            <td>#{{ a.id }}</td>
            <td><b>{{ a.title }}</b><div class="small muted">/{{ a.slug }}</div></td>
            <td><span class="badge">{{ journalCategories[a.category] || a.category }}</span><div v-if="a.issueNumber">Số {{ a.issueNumber }}</div></td>
            <td>{{ a.viewsCount }}</td>
            <td>{{ a.likesCount }}</td>
            <td>{{ a.published ? 'Công khai' : 'Nháp' }} <template v-if="a.featured">· ★ Nổi bật</template></td>
            <td>
              <div class="row gap">
                <button class="btn btn-sm btn-outline" @click="openEdit(a)">Sửa</button>
                <button class="btn btn-sm btn-outline" @click="del(a.id)">Xoá</button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-if="modal" class="modal-bg" @click.self="modal = false">
      <div class="card modal-box">
        <h3>{{ form.id ? 'Sửa bài viết #' + form.id : 'Đăng bài Tạp chí mới' }}</h3>
        <form class="adm-form" @submit.prevent="save">
          <label>Tiêu đề *<input v-model.trim="form.title" class="input" maxlength="220" required /></label>
          <div class="g2">
            <label>Slug (tuỳ chọn)<input v-model="form.slug" class="input" placeholder="tu-dong-neu-trong" /></label>
            <label>Chuyên mục
              <select v-model="form.category" class="input">
                <option v-for="(label, key) in journalCategories" :key="key" :value="key">{{ label }}</option>
              </select>
            </label>
          </div>
          <div class="g2">
            <label>Ảnh bìa (URL hoặc đường dẫn từ Thư viện ảnh)<input v-model.trim="form.coverImage" class="input" maxlength="500" /></label>
            <label>Tác giả<input v-model.trim="form.authorName" class="input" maxlength="120" /></label>
          </div>
          <label>{{ uploading ? 'Đang tải ảnh bìa…' : 'Tải ảnh bìa' }}<input type="file" accept="image/jpeg,image/png,image/webp,image/gif" :disabled="uploading || busy" @change="uploadCover" /></label>
          <div class="g2">
            <label>Số báo (tuỳ chọn)<input v-model.number="form.issueNumber" type="number" min="1" max="2147483647" step="1" class="input" placeholder="Ví dụ 3" /></label>
            <label>Video tham khảo (tuỳ chọn)<input v-model.trim="form.videoUrl" type="url" class="input" maxlength="500" /></label>
          </div>
          <label>Tóm tắt ngắn<textarea v-model="form.excerpt" rows="2" class="input" maxlength="1000" /></label>
          <label>Nội dung bài báo<textarea v-model="form.content" rows="8" class="input" :required="form.published" /></label>
          <details class="editor-preview"><summary>Xem trước bài viết</summary>
            <h2>{{ form.title || 'Tiêu đề bài viết' }}</h2>
            <p>{{ form.excerpt }}</p>
            <img v-if="form.coverImage" :src="form.coverImage" alt="Bìa xem trước" @error="repairJournalCover">
            <p class="editor-body" v-text="form.content" />
          </details>
          <div class="row gap">
            <label class="row gap" style="flex-direction:row;align-items:center"><input v-model="form.published" type="checkbox" /> Công khai ngay</label>
            <label class="row gap" style="flex-direction:row;align-items:center"><input v-model="form.featured" type="checkbox" /> Đánh dấu Nổi bật</label>
          </div>
          <div class="row gap">
            <button class="btn" :disabled="busy || uploading">{{ busy ? 'Đang lưu...' : 'Lưu bài viết' }}</button>
            <button type="button" class="btn btn-outline" @click="modal = false">Đóng</button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import api, { errMsg, uploadImage } from '../../api'
import AdminLoader from '../../components/admin/AdminLoader.vue'
import { toast } from '../../stores/prefs'
import { journalCategories, repairJournalCover } from '../../journal'

const items = ref([]), loading = ref(true), modal = ref(false), busy = ref(false)
const uploading = ref(false)
const emptyForm = () => ({ id: null, slug: '', title: '', category: 'CAR_STORIES', coverImage: '', excerpt: '', content: '', videoUrl: '', authorName: 'Ban biên tập ARES', taggedProductIds: '', issueNumber: '', published: false, featured: false })
const form = ref(emptyForm())

async function load() {
  loading.value = true
  try { items.value = (await api.get('/admin/journal')).data }
  catch (e) { toast(errMsg(e), 'error') }
  finally { loading.value = false }
}
function openNew() { form.value = emptyForm(); modal.value = true }
async function openEdit(a) {
  try {
    const { data } = await api.get(`/admin/journal/${a.id}`)
    form.value = { ...emptyForm(), ...data }
    modal.value = true
  } catch (e) { toast(errMsg(e), 'error') }
}
async function save() {
  if (uploading.value || busy.value) return
  busy.value = true
  try {
    const payload = { ...form.value, issueNumber: form.value.issueNumber || null }
    if (form.value.id) await api.put(`/admin/journal/${form.value.id}`, payload)
    else await api.post('/admin/journal', payload)
    toast('Đã lưu bài viết!')
    modal.value = false
    await load()
  } catch (e) { toast(errMsg(e), 'error') } finally { busy.value = false }
}
async function uploadCover(event) {
  const input = event.currentTarget
  const file = input.files?.[0]
  if (!file) return
  const current = form.value
  uploading.value = true
  try {
    const url = await uploadImage(file)
    if (form.value === current) current.coverImage = url
  } catch (e) { toast(errMsg(e), 'error') }
  finally {
    uploading.value = false
    input.value = ''
  }
}
async function del(id) {
  if (!window.confirm('Xóa bài báo và các bình luận của bài này?')) return
  try {
    await api.delete(`/admin/journal/${id}`)
    toast('Đã xoá bài viết')
    await load()
  } catch (e) { toast(errMsg(e), 'error') }
}
onMounted(load)
</script>

<style scoped>
.adm-form { display: flex; flex-direction: column; gap: 10px; margin-top: 12px; }
.adm-form label { display: flex; flex-direction: column; gap: 4px; font-weight: 600; font-size: .85rem; }
.g2 { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
.modal-bg { position: fixed; inset: 0; background: rgba(0,0,0,.6); z-index: 200; display: grid; place-items: center; padding: 16px; }
.modal-box { width: min(680px, 100%); max-height: 92vh; overflow-y: auto; }
.editor-preview { border: 1px solid var(--border); padding: 12px; }
.editor-preview summary { cursor: pointer; }
.editor-preview img { width: 100%; max-height: 240px; object-fit: cover; }
.editor-body { white-space: pre-wrap; overflow-wrap: anywhere; }
@media (max-width: 550px) { .g2 { grid-template-columns: 1fr; } }
</style>
