<template>
  <div class="admin-page">
    <div class="page-head">
      <div>
        <h2>Thư viện ảnh &amp; Gắn nhanh Sản phẩm</h2>
        <p class="muted">Lưu sẵn ảnh xe vào kho, tìm theo tên/SKU, dán ảnh bằng Ctrl+V hoặc chọn nhiều ảnh để gắn thẳng vào sản phẩm.</p>
      </div>

      <div class="head-actions">
        <input v-model.trim="uploadLabel" class="input" style="max-width:210px" placeholder="Tên gợi nhớ (VD: GT3 RS)" />
        <label class="btn btn-primary" :class="{ disabled: uploading }">
          <input
            type="file"
            accept="image/*"
            multiple
            style="display: none"
            :disabled="uploading"
            @change="handleFileUpload"
          />
          <span>{{ uploading ? 'Đang tải (' + uploadProgress + ')...' : '+ Tải ảnh vào kho' }}</span>
        </label>
        <button type="button" class="btn btn-outline" :disabled="loading" @click="fetchFiles">Làm mới</button>
      </div>
    </div>

    <!-- Hộp thống kê nhanh -->
    <div class="stats-row">
      <div class="stat-card">
        <span class="stat-lbl">Tổng ảnh trong kho</span>
        <b class="stat-val">{{ files.length }}</b>
      </div>
      <div class="stat-card">
        <span class="stat-lbl">Ảnh đã tải lên</span>
        <b class="stat-val">{{ uploadCount }}</b>
      </div>
      <div class="stat-card">
        <span class="stat-lbl">Dung lượng kho upload</span>
        <b class="stat-val">{{ formatSize(totalBytes) }}</b>
      </div>
      <div class="stat-card">
        <span class="stat-lbl">Đang hiển thị</span>
        <b class="stat-val">{{ filteredFiles.length }}</b>
      </div>
    </div>

    <!-- Thanh tìm kiếm, lọc nguồn & gắn nhanh vào sản phẩm -->
    <div class="card filter-bar">
      <div class="search-input-wrap">
        <input
          v-model.trim="searchTerm"
          type="text"
          class="input"
          placeholder="Tìm theo tên xe, SKU, danh mục hoặc tên file..."
        />
        <button v-if="searchTerm" class="btn-clear" @click="searchTerm = ''">×</button>
      </div>

      <div class="src-tabs" role="tablist">
        <button type="button" :class="['stab', { on: sourceFilter === 'ALL' }]" @click="sourceFilter = 'ALL'">Tất cả</button>
        <button type="button" :class="['stab', { on: sourceFilter === 'UPLOAD' }]" @click="sourceFilter = 'UPLOAD'">Kho tải lên</button>
        <button type="button" :class="['stab', { on: sourceFilter === 'PRODUCT' }]" @click="sourceFilter = 'PRODUCT'">Ảnh sản phẩm</button>
      </div>

      <div class="filter-actions">
        <button
          v-if="selectedUrls.length > 0"
          type="button"
          class="btn btn-sm btn-primary"
          @click="openAssignModal"
        >
          ⚡ Gắn {{ selectedUrls.length }} ảnh vào Sản phẩm
        </button>
        <button
          v-if="selectedDeletableNames.length > 0"
          type="button"
          class="btn btn-sm btn-danger"
          @click="deleteSelected"
        >
          Xoá {{ selectedDeletableNames.length }} ảnh upload
        </button>
        <button
          type="button"
          class="btn btn-sm btn-outline"
          @click="toggleSelectAll"
        >
          {{ selectedUrls.length === filteredFiles.length && filteredFiles.length > 0 ? 'Bỏ chọn tất cả' : 'Chọn tất cả' }}
        </button>
      </div>
    </div>

    <!-- Drag & Drop + Ctrl+V Zone -->
    <div
      class="upload-dropzone"
      :class="{ dragging: isDragging }"
      @dragover.prevent="isDragging = true"
      @dragleave.prevent="isDragging = false"
      @drop.prevent="handleDrop"
    >
      <p>Kéo thả nhiều ảnh vào đây hoặc nhấn <b>Ctrl + V</b> để dán ảnh trực tiếp từ clipboard (JPG, PNG, WEBP, GIF tối đa 10MB/tệp)</p>
    </div>

    <!-- Grid danh sách ảnh -->
    <div v-if="loading" class="loading-state">
      <div class="spinner" />
      <span>Đang tải kho hình ảnh...</span>
    </div>

    <div v-else-if="filteredFiles.length === 0" class="empty-state card">
      <p v-if="searchTerm">Không tìm thấy ảnh nào khớp với từ khóa “{{ searchTerm }}”.</p>
      <p v-else>Kho ảnh chưa có tệp phù hợp.</p>
    </div>

    <div v-else class="media-container card">
      <div class="media-gallery">
        <div
          v-for="item in filteredFiles"
          :key="item.url"
          class="gallery-item"
          :class="{ selected: selectedUrls.includes(item.url) }"
        >
          <div class="select-checkbox" @click.stop="toggleItemSelect(item.url)">
            <input type="checkbox" :checked="selectedUrls.includes(item.url)" />
          </div>

          <div class="preview-box" @click="toggleItemSelect(item.url)">
            <img :src="item.url" :alt="item.label || item.name" loading="lazy" />
            <span v-if="item.source === 'PRODUCT'" class="tag-src">{{ item.category || 'SP' }}</span>
            <div class="hover-actions" @click.stop>
              <button type="button" class="btn btn-xs btn-primary" @click="quickAssignSingle(item)">+ Gắn SP</button>
              <button type="button" class="btn btn-xs btn-outline" @click="previewUrl = item.url">Xem</button>
              <button type="button" class="btn btn-xs btn-outline" @click="copyLink(item.url)">URL</button>
              <button v-if="item.deletable" type="button" class="btn btn-xs btn-danger" @click="deleteItem(item)">Xoá</button>
            </div>
          </div>

          <div class="meta-box">
            <span class="name" :title="item.label || item.name">{{ item.label || item.name }}</span>
            <div class="details">
              <span>{{ item.sku || (item.size ? formatSize(item.size) : item.source) }}</span>
              <span>{{ item.updatedAt ? formatDate(item.updatedAt) : '' }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- Modal Gắn nhanh vào Sản phẩm -->
    <div v-if="assignOpen" class="lightbox-modal" @click.self="assignOpen = false">
      <div class="assign-modal card">
        <div class="row between">
          <h3>Gắn {{ assignUrls.length }} ảnh vào Sản phẩm</h3>
          <button type="button" class="btn btn-sm btn-outline" @click="assignOpen = false">Đóng</button>
        </div>
        <div class="assign-thumbs">
          <img v-for="u in assignUrls.slice(0, 6)" :key="u" :src="u" alt="" />
        </div>
        <input v-model.trim="prodSearch" class="input" placeholder="Tìm sản phẩm theo tên hoặc SKU..." />
        <label class="row small" style="gap:8px;cursor:pointer">
          <input v-model="assignPrimary" type="checkbox" />
          <span>Đặt làm ảnh đại diện đầu tiên của sản phẩm</span>
        </label>
        <div class="assign-list">
          <button
            v-for="p in matchedProducts"
            :key="p.id"
            type="button"
            class="assign-row"
            :disabled="assignBusy"
            @click="confirmAssign(p)"
          >
            <img :src="p.images?.[0] || '/images/logo-mark.png'" alt="" />
            <div>
              <b>{{ p.name }}</b>
              <small>{{ p.sku }} · {{ (p.images || []).length }} ảnh hiện có</small>
            </div>
            <span class="btn btn-xs btn-primary">Gắn ngay →</span>
          </button>
        </div>
      </div>
    </div>

    <!-- Lightbox Xem ảnh phóng to -->
    <div v-if="previewUrl" class="lightbox-modal" @click.self="previewUrl = null">
      <div class="lightbox-body">
        <img :src="previewUrl" alt="Large preview" />
        <div class="lightbox-bar">
          <a :href="previewUrl" target="_blank" class="btn btn-sm btn-outline">Mở tab mới</a>
          <button type="button" class="btn btn-sm btn-primary" @click="copyLink(previewUrl)">Sao chép URL</button>
          <button type="button" class="btn btn-sm btn-outline" @click="previewUrl = null">Đóng</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import api, { errMsg } from '../../api'
import { toast } from '../../stores/prefs'

const files = ref([])
const loading = ref(false)
const uploading = ref(false)
const uploadProgress = ref('')
const uploadLabel = ref('')
const searchTerm = ref('')
const sourceFilter = ref('ALL')
const isDragging = ref(false)
const selectedUrls = ref([])
const previewUrl = ref(null)

const assignOpen = ref(false)
const assignUrls = ref([])
const assignPrimary = ref(false)
const assignBusy = ref(false)
const prodSearch = ref('')
const products = ref([])

const filteredFiles = computed(() => {
  const kw = searchTerm.value.toLowerCase()
  return files.value.filter(f => {
    if (sourceFilter.value !== 'ALL' && f.source !== sourceFilter.value) return false
    if (!kw) return true
    const hay = `${f.name || ''} ${f.label || ''} ${f.sku || ''} ${f.category || ''}`.toLowerCase()
    return hay.includes(kw)
  })
})

const uploadCount = computed(() => files.value.filter(f => f.source === 'UPLOAD').length)
const totalBytes = computed(() => files.value.reduce((acc, f) => acc + (f.size || 0), 0))
const selectedDeletableNames = computed(() => files.value.filter(f => f.deletable && selectedUrls.value.includes(f.url)).map(f => f.name))

const matchedProducts = computed(() => {
  const kw = prodSearch.value.toLowerCase()
  return products.value.filter(p => !kw || `${p.name || ''} ${p.sku || ''}`.toLowerCase().includes(kw)).slice(0, 20)
})

function onPaste(e) {
  const items = e.clipboardData?.items || []
  const pasted = []
  for (const it of items) {
    if (it.type && it.type.startsWith('image/')) {
      const f = it.getAsFile()
      if (f) pasted.push(f)
    }
  }
  if (pasted.length) {
    e.preventDefault()
    uploadBatch(pasted)
  }
}

onMounted(() => {
  fetchFiles()
  window.addEventListener('paste', onPaste)
})
onUnmounted(() => window.removeEventListener('paste', onPaste))

async function fetchFiles() {
  loading.value = true
  try {
    const { data } = await api.get('/uploads/library')
    files.value = Array.isArray(data) ? data : []
  } catch {
    try {
      const { data } = await api.get('/uploads')
      files.value = Array.isArray(data) ? data.map(x => ({ ...x, source: 'UPLOAD', deletable: true })) : []
    } catch (e) {
      toast('Lỗi khi tải danh sách ảnh: ' + errMsg(e), 'error')
    }
  } finally {
    loading.value = false
  }
}

function toggleItemSelect(url) {
  const idx = selectedUrls.value.indexOf(url)
  if (idx >= 0) selectedUrls.value.splice(idx, 1)
  else selectedUrls.value.push(url)
}

function toggleSelectAll() {
  if (selectedUrls.value.length === filteredFiles.value.length && filteredFiles.value.length > 0) {
    selectedUrls.value = []
  } else {
    selectedUrls.value = filteredFiles.value.map(f => f.url)
  }
}

function copyLink(url) {
  const full = url.startsWith('http') ? url : (window.location.origin + url)
  navigator.clipboard?.writeText(full)
  toast('Đã sao chép liên kết ảnh vào bộ nhớ tạm')
}

async function ensureProductsLoaded() {
  if (products.value.length) return
  try {
    const { data } = await api.get('/admin/products', { params: { size: 300 } })
    products.value = data.content || []
  } catch (e) {
    toast(errMsg(e), 'error')
  }
}

async function openAssignModal() {
  assignUrls.value = [...selectedUrls.value]
  assignOpen.value = true
  await ensureProductsLoaded()
}

async function quickAssignSingle(item) {
  assignUrls.value = [item.url]
  assignOpen.value = true
  await ensureProductsLoaded()
}

async function confirmAssign(p) {
  assignBusy.value = true
  try {
    const { data } = await api.post('/uploads/assign-product', {
      productId: p.id,
      urls: assignUrls.value,
      asPrimary: assignPrimary.value
    })
    p.images = data.images || p.images
    toast(`Đã gắn ${assignUrls.value.length} ảnh vào “${p.name}”`)
    assignOpen.value = false
    selectedUrls.value = []
    fetchFiles()
  } catch (e) {
    toast(errMsg(e), 'error')
  } finally {
    assignBusy.value = false
  }
}

async function deleteItem(item) {
  if (!confirm(`Bạn có chắc muốn xoá vĩnh viễn tệp "${item.name}"?`)) return
  try {
    await api.delete(`/uploads/${encodeURIComponent(item.name)}`)
    files.value = files.value.filter(f => f.name !== item.name)
    selectedUrls.value = selectedUrls.value.filter(u => u !== item.url)
    toast('Đã xoá ảnh thành công')
  } catch (e) {
    toast('Không thể xoá: ' + errMsg(e), 'error')
  }
}

async function deleteSelected() {
  const targets = [...selectedDeletableNames.value]
  if (!confirm(`Bạn có chắc muốn xoá ${targets.length} ảnh upload đã chọn?`)) return
  let deleted = 0
  for (const name of targets) {
    try {
      await api.delete(`/uploads/${encodeURIComponent(name)}`)
      files.value = files.value.filter(f => f.name !== name)
      deleted++
    } catch {}
  }
  selectedUrls.value = []
  toast(`Đã xoá thành công ${deleted}/${targets.length} ảnh`)
}

async function handleFileUpload(event) {
  const fileList = event.target?.files
  if (!fileList || fileList.length === 0) return
  await uploadBatch(Array.from(fileList))
  event.target.value = ''
}

async function handleDrop(event) {
  isDragging.value = false
  const dropped = event.dataTransfer?.files
  if (!dropped || dropped.length === 0) return
  await uploadBatch(Array.from(dropped))
}

async function uploadBatch(fileArray) {
  const validFiles = fileArray.filter(f => f.type.startsWith('image/'))
  if (validFiles.length === 0) {
    toast('Vui lòng chỉ chọn tệp hình ảnh (JPG, PNG, WEBP, GIF)', 'warn')
    return
  }

  uploading.value = true
  uploadProgress.value = `0/${validFiles.length}`
  try {
    if (validFiles.length === 1) {
      const fd = new FormData()
      fd.append('file', validFiles[0])
      if (uploadLabel.value) fd.append('label', uploadLabel.value)
      await api.post('/uploads', fd)
      toast('Tải ảnh vào kho thành công')
    } else {
      const fd = new FormData()
      validFiles.forEach(f => fd.append('files', f))
      if (uploadLabel.value) fd.append('label', uploadLabel.value)
      const { data } = await api.post('/uploads/batch', fd)
      toast(`Đã tải lên thành công ${Array.isArray(data) ? data.length : 0} ảnh`)
    }
    await fetchFiles()
  } catch (e) {
    toast('Lỗi khi tải ảnh: ' + errMsg(e), 'error')
  } finally {
    uploading.value = false
    uploadProgress.value = ''
  }
}

function formatSize(bytes) {
  if (!bytes || bytes <= 0) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return parseFloat((bytes / Math.pow(k, i)).toFixed(1)) + ' ' + sizes[i]
}

function formatDate(isoStr) {
  if (!isoStr) return ''
  try {
    const d = new Date(isoStr)
    return `${d.getDate()}/${d.getMonth() + 1}/${d.getFullYear()}`
  } catch {
    return ''
  }
}
</script>

<style scoped>
.admin-page { display: flex; flex-direction: column; gap: 16px; }
.page-head { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; }
.page-head h2 { margin: 0; font-size: 1.45rem; font-weight: 700; }
.head-actions { display: flex; gap: 8px; flex-wrap: wrap; align-items: center; }
.stats-row { display: grid; grid-template-columns: repeat(4, 1fr); gap: 12px; }
@media (max-width: 720px) { .stats-row { grid-template-columns: repeat(2, 1fr); } }
.stat-card { background: var(--surface); border: 1px solid var(--border); border-radius: 10px; padding: 12px 16px; display: flex; flex-direction: column; gap: 2px; }
.stat-lbl { font-size: .78rem; color: var(--muted); }
.stat-val { font-size: 1.25rem; font-weight: 800; }
.filter-bar { display: flex; gap: 12px; flex-wrap: wrap; align-items: center; }
.search-input-wrap { position: relative; flex: 1; min-width: 220px; }
.btn-clear { position: absolute; right: 8px; top: 50%; transform: translateY(-50%); background: none; border: none; color: var(--muted); cursor: pointer; font-size: 1.2rem; }
.src-tabs { display: inline-flex; background: var(--bg-2); border: 1px solid var(--border); border-radius: 8px; padding: 2px; }
.stab { border: none; background: transparent; color: var(--muted); padding: 6px 12px; border-radius: 6px; font: 600 .8rem inherit; cursor: pointer; }
.stab.on { background: var(--primary); color: #fff; }
.filter-actions { display: flex; gap: 8px; flex-wrap: wrap; }
.upload-dropzone { border: 2px dashed var(--border); border-radius: 10px; padding: 14px; text-align: center; background: var(--bg-2); color: var(--muted); font-size: .88rem; transition: .15s; }
.upload-dropzone.dragging { border-color: var(--primary); background: var(--bronze-soft); color: var(--text); }
.loading-state { display: flex; align-items: center; justify-content: center; gap: 10px; padding: 40px; color: var(--muted); }
.spinner { width: 24px; height: 24px; border: 3px solid var(--border); border-top-color: var(--primary); border-radius: 50%; animation: sp .7s linear infinite; }
@keyframes sp { to { transform: rotate(360deg); } }
.media-gallery { display: grid; grid-template-columns: repeat(auto-fill, minmax(170px, 1fr)); gap: 14px; }
.gallery-item { position: relative; border: 2px solid var(--border); border-radius: 10px; overflow: hidden; background: var(--bg-2); transition: .15s; }
.gallery-item:hover { transform: translateY(-2px); border-color: var(--primary); }
.gallery-item.selected { border-color: var(--primary); box-shadow: 0 0 0 2px color-mix(in srgb, var(--primary) 28%, transparent); }
.select-checkbox { position: absolute; top: 8px; left: 8px; z-index: 4; background: rgba(255,255,255,.9); padding: 2px 4px; border-radius: 4px; cursor: pointer; }
.preview-box { position: relative; aspect-ratio: 4/3; background: #111; cursor: pointer; overflow: hidden; }
.preview-box img { width: 100%; height: 100%; object-fit: cover; display: block; }
.tag-src { position: absolute; top: 8px; right: 8px; background: rgba(15,23,42,.82); color: #fff; font-size: .65rem; font-weight: 700; padding: 2px 6px; border-radius: 4px; }
.hover-actions { position: absolute; inset: auto 0 0 0; display: flex; justify-content: center; flex-wrap: wrap; gap: 4px; padding: 6px; background: linear-gradient(transparent, rgba(0,0,0,.8)); opacity: 0; transition: opacity .15s; }
.gallery-item:hover .hover-actions { opacity: 1; }
.btn-xs { padding: 3px 7px; font-size: .7rem; border-radius: 4px; }
.btn-danger { background: #dc2626; color: #fff; border: none; }
.meta-box { padding: 8px 10px; display: flex; flex-direction: column; gap: 3px; }
.name { font-size: .78rem; font-weight: 700; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.details { display: flex; justify-content: space-between; font-size: .68rem; color: var(--muted); }
.lightbox-modal { position: fixed; inset: 0; background: rgba(0, 0, 0, 0.78); z-index: 9999; display: flex; align-items: center; justify-content: center; padding: 20px; }
.assign-modal { width: min(560px, 100%); max-height: 85vh; display: flex; flex-direction: column; gap: 12px; background: var(--surface); border-radius: 12px; }
.assign-thumbs { display: flex; gap: 6px; overflow-x: auto; }
.assign-thumbs img { width: 54px; height: 42px; object-fit: cover; border-radius: 6px; border: 1px solid var(--border); }
.assign-list { overflow-y: auto; max-height: 320px; display: flex; flex-direction: column; gap: 6px; }
.assign-row { display: flex; align-items: center; gap: 10px; padding: 8px 10px; border: 1px solid var(--border); border-radius: 8px; background: var(--bg); color: var(--text); text-align: left; cursor: pointer; }
.assign-row:hover { border-color: var(--primary); background: var(--bronze-soft); }
.assign-row img { width: 44px; height: 34px; object-fit: cover; border-radius: 4px; flex-shrink: 0; }
.assign-row > div { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.assign-row b { font-size: .84rem; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.assign-row small { font-size: .72rem; color: var(--muted); }
.lightbox-body { position: relative; max-width: 90vw; max-height: 90vh; display: flex; flex-direction: column; align-items: center; gap: 12px; }
.lightbox-body img { max-width: 100%; max-height: 80vh; object-fit: contain; border-radius: 8px; }
.lightbox-bar { display: flex; gap: 10px; }
</style>
