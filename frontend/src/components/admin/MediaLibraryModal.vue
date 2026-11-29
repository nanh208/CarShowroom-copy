<template>
  <div v-if="modelValue" class="media-modal-backdrop" @click.self="close">
    <div class="media-modal">
      <div class="media-modal-header">
        <div class="header-left">
          <h3>{{ title || 'Thư viện hình ảnh' }}</h3>
          <span class="file-count">({{ filteredFiles.length }} ảnh)</span>
        </div>
        <button type="button" class="btn-close" @click="close" title="Đóng">×</button>
      </div>

      <div class="media-modal-toolbar">
        <div class="search-box">
          <input
            v-model.trim="searchTerm"
            type="text"
            class="input input-sm"
            placeholder="Tìm theo tên xe, SKU hoặc tên file (VD: porsche, r34, sl300)..."
          />
          <button v-if="searchTerm" class="btn-clear-search" @click="searchTerm = ''">×</button>
        </div>

        <div class="source-tabs" role="tablist">
          <button type="button" :class="['stab', { on: sourceFilter === 'ALL' }]" @click="sourceFilter = 'ALL'">Tất cả</button>
          <button type="button" :class="['stab', { on: sourceFilter === 'UPLOAD' }]" @click="sourceFilter = 'UPLOAD'">Kho tải lên</button>
          <button type="button" :class="['stab', { on: sourceFilter === 'PRODUCT' }]" @click="sourceFilter = 'PRODUCT'">Ảnh sản phẩm</button>
        </div>

        <div class="toolbar-actions">
          <label class="btn btn-sm btn-primary upload-btn" :class="{ disabled: uploading }">
            <input
              type="file"
              accept="image/*"
              multiple
              style="display: none"
              :disabled="uploading"
              @change="handleFileUpload"
            />
            <span>{{ uploading ? 'Đang tải (' + uploadProgress + ')...' : '+ Tải ảnh lên' }}</span>
          </label>
          <button type="button" class="btn btn-sm btn-outline" :disabled="loading" @click="fetchFiles">
            Làm mới
          </button>
        </div>
      </div>

      <!-- Kéo thả + Dán Ctrl+V -->
      <div
        class="dropzone"
        :class="{ active: isDragging }"
        @dragover.prevent="isDragging = true"
        @dragleave.prevent="isDragging = false"
        @drop.prevent="handleDrop"
      >
        <div class="dropzone-hint">
          <span>Kéo thả nhiều ảnh vào đây, bấm <b>+ Tải ảnh lên</b>, hoặc nhấn <kbd>Ctrl + V</kbd> dán ảnh trực tiếp từ clipboard — ảnh mới tự được chọn sẵn!</span>
        </div>
      </div>

      <!-- Danh sách ảnh -->
      <div class="media-modal-body">
        <div v-if="loading" class="media-loading">
          <div class="spinner" />
          <span>Đang tải kho hình ảnh sản phẩm...</span>
        </div>

        <div v-else-if="filteredFiles.length === 0" class="media-empty">
          <p v-if="searchTerm">Không tìm thấy ảnh nào khớp “{{ searchTerm }}”.</p>
          <p v-else>Kho ảnh chưa có tệp nào phù hợp. Hãy tải lên hoặc dán ảnh bằng Ctrl + V.</p>
        </div>

        <div v-else class="media-grid">
          <div
            v-for="item in filteredFiles"
            :key="item.url"
            class="media-card"
            :class="{ selected: isSelected(item.url) }"
            @click="toggleSelect(item)"
          >
            <div class="thumb-wrap">
              <img :src="item.url" :alt="item.label || item.name" loading="lazy" />
              <div class="card-badges">
                <span v-if="isSelected(item.url)" class="check-badge">{{ selectionIndex(item.url) }}</span>
                <span v-else-if="item.source === 'PRODUCT'" class="src-badge">{{ item.category || 'SP' }}</span>
              </div>
              <div class="card-overlay" @click.stop>
                <button type="button" class="action-btn" title="Xem phóng to" @click="previewUrl = item.url">Xem</button>
                <button type="button" class="action-btn" title="Sao chép URL" @click="copyLink(item.url)">Link</button>
                <button v-if="item.deletable" type="button" class="action-btn danger" title="Xoá khỏi thư mục upload" @click="deleteItem(item)">Xoá</button>
              </div>
            </div>
            <div class="file-meta">
              <span class="file-name" :title="item.label || item.name">{{ item.label || item.name }}</span>
              <span class="file-size">{{ item.sku || (item.size ? formatSize(item.size) : item.source) }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- Footer Modal -->
      <div class="media-modal-footer">
        <div class="selected-summary">
          <span v-if="selectedUrls.length">
            Đã chọn: <b>{{ selectedUrls.length }}</b> ảnh
          </span>
          <span v-else class="muted">Chạm vào ảnh để chọn (chọn được nhiều ảnh cùng lúc).</span>
        </div>
        <div class="footer-actions">
          <button type="button" class="btn btn-outline" @click="close">Hủy</button>
          <button
            type="button"
            class="btn btn-primary"
            :disabled="selectedUrls.length === 0"
            @click="confirmSelection"
          >
            Chèn vào sản phẩm {{ selectedUrls.length > 0 ? '(' + selectedUrls.length + ')' : '' }}
          </button>
        </div>
      </div>
    </div>

    <!-- Xem trước ảnh lớn (Lightbox) -->
    <div v-if="previewUrl" class="lightbox-backdrop" @click.self="previewUrl = null">
      <div class="lightbox-content">
        <img :src="previewUrl" alt="Preview" />
        <button type="button" class="lightbox-close" @click="previewUrl = null">×</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onUnmounted } from 'vue'
import api, { errMsg } from '../../api'
import { toast } from '../../stores/prefs'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  multiple: { type: Boolean, default: false },
  title: { type: String, default: 'Thư viện hình ảnh' }
})

const emit = defineEmits(['update:modelValue', 'select', 'close'])

const files = ref([])
const loading = ref(false)
const uploading = ref(false)
const uploadProgress = ref('')
const searchTerm = ref('')
const sourceFilter = ref('ALL')
const isDragging = ref(false)
const selectedUrls = ref([])
const previewUrl = ref(null)

const filteredFiles = computed(() => {
  const kw = searchTerm.value.toLowerCase()
  return files.value.filter(f => {
    if (sourceFilter.value !== 'ALL' && f.source !== sourceFilter.value) return false
    if (!kw) return true
    const hay = `${f.name || ''} ${f.label || ''} ${f.sku || ''} ${f.category || ''}`.toLowerCase()
    return hay.includes(kw)
  })
})

function onPaste(e) {
  if (!props.modelValue) return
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
    uploadFiles(pasted)
  }
}

watch(() => props.modelValue, (val) => {
  if (val) {
    selectedUrls.value = []
    searchTerm.value = ''
    fetchFiles()
    window.addEventListener('paste', onPaste)
  } else {
    window.removeEventListener('paste', onPaste)
  }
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
      toast('Không tải được danh sách ảnh: ' + errMsg(e), 'error')
    }
  } finally {
    loading.value = false
  }
}

function isSelected(url) {
  return selectedUrls.value.includes(url)
}

function selectionIndex(url) {
  const idx = selectedUrls.value.indexOf(url)
  return props.multiple && idx >= 0 ? idx + 1 : '✓'
}

function toggleSelect(item) {
  if (!props.multiple) {
    selectedUrls.value = selectedUrls.value.includes(item.url) ? [] : [item.url]
  } else {
    const idx = selectedUrls.value.indexOf(item.url)
    if (idx >= 0) selectedUrls.value.splice(idx, 1)
    else selectedUrls.value.push(item.url)
  }
}

function confirmSelection() {
  if (selectedUrls.value.length === 0) return
  emit('select', props.multiple ? [...selectedUrls.value] : selectedUrls.value[0])
  close()
}

function close() {
  emit('update:modelValue', false)
  emit('close')
}

function copyLink(url) {
  const full = url.startsWith('http') ? url : (window.location.origin + url)
  navigator.clipboard?.writeText(full)
  toast('Đã sao chép liên kết ảnh')
}

async function deleteItem(item) {
  if (!confirm(`Bạn có chắc muốn xoá ảnh "${item.name}"?`)) return
  try {
    await api.delete(`/uploads/${encodeURIComponent(item.name)}`)
    files.value = files.value.filter(f => f.name !== item.name)
    selectedUrls.value = selectedUrls.value.filter(u => u !== item.url)
    toast('Đã xoá ảnh')
  } catch (e) {
    toast('Không thể xoá ảnh: ' + errMsg(e), 'error')
  }
}

async function handleFileUpload(event) {
  const fileList = event.target?.files
  if (!fileList || fileList.length === 0) return
  await uploadFiles(Array.from(fileList))
  event.target.value = ''
}

async function handleDrop(event) {
  isDragging.value = false
  const dropped = event.dataTransfer?.files
  if (!dropped || dropped.length === 0) return
  await uploadFiles(Array.from(dropped))
}

async function uploadFiles(fileArray) {
  const validFiles = fileArray.filter(f => f.type.startsWith('image/'))
  if (validFiles.length === 0) {
    toast('Vui lòng chọn tệp hình ảnh (JPG, PNG, WEBP, GIF)', 'warn')
    return
  }

  uploading.value = true
  uploadProgress.value = `0/${validFiles.length}`
  try {
    if (validFiles.length === 1) {
      const fd = new FormData()
      fd.append('file', validFiles[0])
      const { data } = await api.post('/uploads', fd)
      toast('Tải ảnh lên kho thành công')
      await fetchFiles()
      if (data?.url) {
        if (!props.multiple) selectedUrls.value = [data.url]
        else if (!selectedUrls.value.includes(data.url)) selectedUrls.value.push(data.url)
      }
    } else {
      const fd = new FormData()
      validFiles.forEach(f => fd.append('files', f))
      const { data } = await api.post('/uploads/batch', fd)
      toast(`Đã tải lên ${Array.isArray(data) ? data.length : 0} ảnh`)
      await fetchFiles()
      if (Array.isArray(data)) {
        const urls = data.map(d => d.url).filter(Boolean)
        if (!props.multiple && urls.length > 0) selectedUrls.value = [urls[0]]
        else if (props.multiple) urls.forEach(u => { if (!selectedUrls.value.includes(u)) selectedUrls.value.push(u) })
      }
    }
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
</script>

<style scoped>
.media-modal-backdrop { position: fixed; inset: 0; background: rgba(0, 0, 0, 0.7); backdrop-filter: blur(4px); z-index: 9999; display: flex; align-items: center; justify-content: center; padding: 20px; }
.media-modal { background: var(--surface, #fff); border: 1px solid var(--border, #e5e5e7); border-radius: 12px; width: 100%; max-width: 1020px; height: 86vh; max-height: 780px; display: flex; flex-direction: column; box-shadow: 0 20px 48px rgba(0, 0, 0, 0.45); overflow: hidden; }
.media-modal-header { padding: 14px 18px; border-bottom: 1px solid var(--border); display: flex; justify-content: space-between; align-items: center; }
.header-left { display: flex; align-items: baseline; gap: 8px; }
.header-left h3 { margin: 0; font-size: 1.1rem; }
.file-count { font-size: .82rem; color: var(--muted); }
.btn-close { background: none; border: none; font-size: 1.4rem; color: var(--text); cursor: pointer; width: 32px; height: 32px; }
.media-modal-toolbar { padding: 10px 18px; border-bottom: 1px solid var(--border); display: flex; flex-wrap: wrap; gap: 10px; align-items: center; }
.search-box { position: relative; flex: 1; min-width: 200px; }
.search-box input { width: 100%; padding-right: 26px; }
.btn-clear-search { position: absolute; right: 6px; top: 50%; transform: translateY(-50%); background: none; border: none; color: var(--muted); cursor: pointer; font-size: 1.1rem; }
.source-tabs { display: inline-flex; background: var(--bg-2); border: 1px solid var(--border); border-radius: 8px; padding: 2px; gap: 2px; }
.stab { border: none; background: transparent; color: var(--muted); padding: 5px 10px; border-radius: 6px; font: 600 .76rem inherit; cursor: pointer; }
.stab.on { background: var(--primary); color: #fff; }
.toolbar-actions { display: flex; gap: 6px; }
.dropzone { margin: 10px 18px 0; border: 1.5px dashed var(--border); border-radius: 8px; padding: 8px 12px; text-align: center; font-size: .78rem; color: var(--muted); background: var(--bg-2); transition: .15s; }
.dropzone.active { border-color: var(--primary); background: var(--bronze-soft); color: var(--text); }
.dropzone kbd { font: 700 .72rem ui-monospace, monospace; padding: 1px 5px; border: 1px solid var(--border); border-radius: 4px; background: var(--surface); }
.media-modal-body { flex: 1; overflow-y: auto; padding: 14px 18px; }
.media-loading, .media-empty { display: flex; flex-direction: column; align-items: center; justify-content: center; height: 220px; gap: 10px; color: var(--muted); }
.spinner { width: 26px; height: 26px; border: 3px solid var(--border); border-top-color: var(--primary); border-radius: 50%; animation: mspin .7s linear infinite; }
@keyframes mspin { to { transform: rotate(360deg); } }
.media-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(150px, 1fr)); gap: 12px; }
.media-card { border: 2px solid var(--border); border-radius: 9px; overflow: hidden; cursor: pointer; background: var(--bg-2); transition: transform .15s, border-color .15s; display: flex; flex-direction: column; }
.media-card:hover { transform: translateY(-2px); border-color: var(--primary); }
.media-card.selected { border-color: var(--primary); box-shadow: 0 0 0 2px color-mix(in srgb, var(--primary) 30%, transparent); }
.thumb-wrap { position: relative; aspect-ratio: 4/3; background: #111; overflow: hidden; }
.thumb-wrap img { width: 100%; height: 100%; object-fit: cover; display: block; }
.card-badges { position: absolute; top: 6px; left: 6px; display: flex; gap: 4px; }
.check-badge { width: 22px; height: 22px; border-radius: 50%; background: var(--primary); color: #fff; font-size: .74rem; font-weight: 800; display: grid; place-items: center; box-shadow: 0 2px 6px rgba(0,0,0,.35); }
.src-badge { background: rgba(15,23,42,.82); color: #fff; font-size: .64rem; font-weight: 700; padding: 2px 6px; border-radius: 4px; }
.card-overlay { position: absolute; inset: auto 0 0 0; display: flex; justify-content: center; gap: 4px; padding: 6px; background: linear-gradient(transparent, rgba(0,0,0,.78)); opacity: 0; transition: opacity .15s; }
.media-card:hover .card-overlay { opacity: 1; }
.action-btn { border: none; background: rgba(255,255,255,.92); color: #111; font-size: .68rem; font-weight: 700; padding: 3px 7px; border-radius: 4px; cursor: pointer; }
.action-btn.danger { background: #dc2626; color: #fff; }
.file-meta { padding: 7px 8px; display: flex; flex-direction: column; gap: 2px; }
.file-name { font-size: .74rem; font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; color: var(--text); }
.file-size { font-size: .66rem; color: var(--muted); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.media-modal-footer { padding: 12px 18px; border-top: 1px solid var(--border); display: flex; justify-content: space-between; align-items: center; gap: 10px; background: var(--bg-2); }
.footer-actions { display: flex; gap: 8px; }
.lightbox-backdrop { position: fixed; inset: 0; background: rgba(0, 0, 0, 0.85); z-index: 10000; display: flex; align-items: center; justify-content: center; padding: 24px; }
.lightbox-content { position: relative; max-width: 90vw; max-height: 90vh; }
.lightbox-content img { max-width: 100%; max-height: 90vh; object-fit: contain; border-radius: 8px; box-shadow: 0 10px 32px rgba(0, 0, 0, 0.6); }
.lightbox-close { position: absolute; top: -14px; right: -14px; background: #111; color: #fff; border: 2px solid #fff; border-radius: 50%; width: 32px; height: 32px; font-size: 1.2rem; display: flex; align-items: center; justify-content: center; cursor: pointer; }
</style>
