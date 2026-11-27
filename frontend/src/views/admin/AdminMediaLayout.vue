<template>
  <div class="media-editor"><h1>Chỉnh ảnh giao diện</h1><p class="muted">Thay ảnh, chọn góc và tỷ lệ hiển thị cho banner, bộ sưu tập và ảnh sản phẩm. Cấu hình dùng chung cho UI 1.0 và UI 2.0.</p>
    <div class="editor-grid"><section class="card"><label for="media-slot">Vị trí ảnh</label><select id="media-slot" v-model="selected" class="input"><option v-for="slot in slots" :key="slot.key" :value="slot.key">{{ slot.label }}</option></select>
      <div class="preview" :style="previewFrame"><img :src="form.src || current.src" alt="Ảnh xem trước" :style="previewImage" /><i aria-hidden="true" /></div>
      <div class="preview-views"><span>Desktop</span><span>Điện thoại: giữ góc đã chọn, khung tự co theo màn hình</span></div>
    </section><form class="card controls" @submit.prevent="save"><h3>Thiết lập hiển thị</h3><label for="media-url">Đường dẫn ảnh mới</label><input id="media-url" v-model.trim="form.src" type="text" class="input" :placeholder="current.src" /><label class="upload-btn">Tải ảnh từ máy<input type="file" accept="image/*" @change="upload" /></label><p v-if="uploading" class="muted small">Đang tải ảnh…</p>
      <label for="media-fit">Cách lấp đầy khung</label><select id="media-fit" v-model="form.fit" class="input"><option value="cover">Phủ kín khung (cover)</option><option value="contain">Hiện trọn ảnh (contain)</option></select>
      <label for="media-x">Góc ngang: {{ form.x }}%</label><input id="media-x" v-model.number="form.x" type="range" min="0" max="100" />
      <label for="media-y">Góc dọc: {{ form.y }}%</label><input id="media-y" v-model.number="form.y" type="range" min="0" max="100" />
      <label for="media-ratio">Tỷ lệ khung</label><select id="media-ratio" v-model="form.ratio" class="input"><option value="original">Giữ tỷ lệ của bố cục</option><option v-for="ratio in ['21/9','16/9','3/2','4/3','1/1']" :key="ratio" :value="ratio">{{ ratio.replace('/', ':') }}</option></select>
      <label for="media-height">Chiều cao tối đa: {{ form.height ? form.height + 'px' : 'Theo bố cục' }}</label><input id="media-height" v-model.number="form.height" type="range" min="0" max="900" step="10" />
      <p v-if="error" class="alert alert-error" role="alert">{{ error }}</p><p v-if="message" class="alert alert-success" role="status">{{ message }}</p><div class="row"><button class="btn" :disabled="saving || uploading">Lưu cấu hình ảnh</button><button class="btn btn-outline" type="button" :disabled="saving" @click="reset">Khôi phục mặc định</button></div>
    </form></div>
  </div>
</template>
<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
import api, { uploadImage, errMsg } from '../../api'
import { mediaLayouts, defaultMediaSlots, loadMediaLayouts } from '../../stores/mediaLayout'
const slots = ref([...defaultMediaSlots]), selected = ref(defaultMediaSlots[0].key), saving = ref(false), uploading = ref(false), error = ref(''), message = ref('')
const form = reactive({ src: '', fit: 'cover', x: 50, y: 50, ratio: 'original', height: 0 })
const current = computed(() => slots.value.find(x => x.key === selected.value) || slots.value[0])
const previewFrame = computed(() => ({ aspectRatio: form.ratio === 'original' ? '16/9' : form.ratio, height: form.height ? Math.min(form.height, 450) + 'px' : undefined }))
const previewImage = computed(() => ({ objectFit: form.fit, objectPosition: `${form.x}% ${form.y}%` }))
function fill() { Object.assign(form, { src: '', fit: 'cover', x: 50, y: 50, ratio: 'original', height: 0 }, mediaLayouts[selected.value] || {}); error.value = ''; message.value = '' }
watch(selected, fill)
async function upload(e) { const file = e.target.files?.[0]; if (!file) return; uploading.value = true; error.value = ''; try { form.src = await uploadImage(file) } catch (err) { error.value = errMsg(err) } finally { uploading.value = false; e.target.value = '' } }
async function save() { saving.value = true; error.value = ''; message.value = ''; try { const { data } = await api.put('/admin/media-layout/' + encodeURIComponent(selected.value), { ...form }); mediaLayouts[selected.value] = data; message.value = 'Đã lưu. Ảnh sẽ dùng cấu hình này trên cả hai giao diện.' } catch (e) { error.value = errMsg(e) } finally { saving.value = false } }
async function reset() { saving.value = true; try { await api.delete('/admin/media-layout/' + encodeURIComponent(selected.value)); delete mediaLayouts[selected.value]; fill(); message.value = 'Đã trở về ảnh và góc hiển thị mặc định.' } catch (e) { error.value = errMsg(e) } finally { saving.value = false } }
onMounted(async () => { await loadMediaLayouts(); fill(); const results = await Promise.allSettled([api.get('/banners'), api.get('/public/collections'), api.get('/products', { params: { size: 100 } })]);
  if (results[0].status === 'fulfilled') slots.value.push(...results[0].value.data.map(b => ({ key: 'banner:' + b.id, label: 'Banner · ' + b.title, src: b.image })));
  if (results[1].status === 'fulfilled') slots.value.push(...results[1].value.data.map(c => ({ key: 'collection:' + c.slug, label: 'Bộ sưu tập · ' + c.title, src: c.cover })));
  if (results[2].status === 'fulfilled') slots.value.push(...results[2].value.data.content.map(p => ({ key: 'product:' + p.id, label: 'Ảnh sản phẩm · ' + p.name, src: p.images?.[0] })));
})
</script>
<style scoped>
.media-editor>p{margin:10px 0 25px;max-width:850px}.editor-grid{display:grid;grid-template-columns:minmax(0,1.3fr) minmax(300px,1fr);gap:24px;align-items:start}.preview{position:relative;margin-top:24px;background:var(--tile);max-height:450px;overflow:hidden}.preview img{width:100%;height:100%;display:block}.preview>i{position:absolute;inset:0;background:linear-gradient(transparent calc(50% - .5px),#ffffff70 calc(50% - .5px),#ffffff70 calc(50% + .5px),transparent calc(50% + .5px)),linear-gradient(90deg,transparent calc(50% - .5px),#ffffff70 calc(50% - .5px),#ffffff70 calc(50% + .5px),transparent calc(50% + .5px));pointer-events:none}.preview-views{display:flex;justify-content:space-between;gap:12px;font-size:11px;color:var(--muted);margin-top:12px}.controls>label{margin-top:19px}.controls input[type=range]{width:100%}.controls h3{margin-bottom:18px}.upload-btn{border:1px dashed var(--border);padding:12px;cursor:pointer;display:flex;align-items:center;gap:10px}.upload-btn input{max-width:100%;font-size:11px}.controls .row{margin-top:24px}.controls .alert{margin-top:16px}@media(max-width:900px){.editor-grid{grid-template-columns:1fr}.preview-views{flex-wrap:wrap}}
</style>
