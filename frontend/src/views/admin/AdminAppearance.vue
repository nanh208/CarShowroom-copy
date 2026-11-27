<template>
  <div>
    <div class="row between hd"><div><h1>Giao diện</h1><p class="muted small">Áp dụng cho <b>mọi khách truy cập</b>. Thay đổi được xem trước ngay trong khung bên phải; bấm “Lưu” để áp dụng toàn site.</p></div>
      <div class="row" style="gap:8px"><span v-if="dirty" class="badge badge-PENDING">Chưa lưu</span><button class="btn btn-outline" :disabled="!dirty || busy" @click="revert">Hoàn tác</button><button class="btn" :disabled="!dirty || busy" @click="save">{{ busy ? 'Đang lưu…' : 'Lưu & áp dụng' }}</button></div></div>
    <div v-if="!f" class="sk" style="height:320px" />
    <div v-else class="g">
      <div class="col">
        <section class="card">
          <div class="row between">
            <h3>Giao diện Ngày Lễ &amp; Hiệu Ứng Đặc Trưng</h3>
            <span v-if="previewHoliday !== 'none'" class="badge">{{ activeHolidayMeta.icon }} {{ activeHolidayMeta.name }}</span>
          </div>
          <p class="small muted" style="margin:4px 0 12px">Mỗi chủ đề lễ hội sẽ đổi bảng màu đặc trưng toàn trang và bật hiệu ứng Canvas riêng (tuyết rơi Noel, hoa mai &amp; pháo hoa Tết, trái tim Valentine, đèn hoa đăng Trung Thu...).</p>
          <div class="hgrid">
            <button
              v-for="h in HOLIDAYS"
              :key="h.key"
              type="button"
              :class="['hcard', { on: (f.holiday || 'none') === h.key }]"
              @click="selectHoliday(h.key)"
            >
              <div class="hcard-top">
                <span class="hico">{{ h.icon }}</span>
                <span class="hswatches">
                  <i v-for="c in h.colors" :key="c" :style="{ background: c }" />
                </span>
              </div>
              <b>{{ h.name }}</b>
              <small>{{ h.effectDesc }}</small>
            </button>
          </div>
          <label class="fr"><span>Bật hiệu ứng đặc trưng toàn trang</span><input v-model="f.holidayEffect" type="checkbox" class="tg" /></label>
          <label class="fr"><span>Trang trí khung banner, thẻ ảnh sản phẩm &amp; góc trang</span><input v-model="f.holidayDecor" type="checkbox" class="tg" /></label>
          <label class="fr"><span>Hiệu ứng tia sáng theo con trỏ chuột</span><input v-model="f.holidayCursor" type="checkbox" class="tg" /></label>
          <label class="fr"><span>Bật Trợ lý Quýt Nhỏ tương tác đi dạo trên web</span><input v-model="f.assistant3d" type="checkbox" class="tg" /></label>
          <div class="fr"><span>Cường độ hiệu ứng</span>
            <div class="seg">
              <button v-for="(l, k) in { low: 'Nhẹ', medium: 'Vừa', high: 'Rực rỡ' }" :key="k" type="button" :class="{ on: (f.holidayIntensity || 'medium') === k }" @click="f.holidayIntensity = k">{{ l }}</button>
            </div>
          </div>
          <label class="fr"><span>Tự động theo lịch ngày lễ (khi chọn Mặc định)</span><input v-model="f.holidayAuto" type="checkbox" class="tg" /></label>
          <div class="fr col1">
            <span>Thông điệp thanh banner lễ hội (tuỳ chọn, tối đa 180 ký tự)</span>
            <input v-model="f.holidayBanner" maxlength="180" class="input" style="width:100%" :placeholder="activeHolidayMeta.defaultBanner || 'Để trống để dùng câu chào mặc định của ngày lễ...'" />
          </div>
        </section>

        <section class="card">
          <h3>Chủ đề &amp; hiển thị</h3>
          <div class="fr"><span>Phiên bản giao diện</span><div class="seg"><button v-for="(l, k) in { v2: '2.0 Racing poster', v1: '1.0 Cổ điển' }" :key="k" :class="{ on: f.theme === k }" @click="f.theme = k">{{ l }}</button></div></div>
          <div class="fr"><span>Chế độ</span><div class="seg"><button :class="{ on: f.mode === 'light' }" @click="f.mode = 'light'">☀ Sáng</button><button :class="{ on: f.mode === 'dark' }" @click="f.mode = 'dark'">☾ Tối</button></div></div>
          <div class="fr"><span>Cỡ chữ</span><div class="seg"><button v-for="(s, i) in FONT_STEPS" :key="s" :class="{ on: f.fontScale === s }" :style="{ fontSize: (0.78 + i * 0.1) + 'rem' }" :aria-label="`Cỡ chữ ${Math.round(s * 100)}%`" @click="f.fontScale = s">A</button></div></div>
          <label class="fr"><span>Tương phản cao</span><input v-model="f.contrast" type="checkbox" class="tg" /></label>
          <label class="fr"><span>Hiển thị gọn (compact)</span><input type="checkbox" class="tg" :checked="f.density === 'compact'" @change="f.density = $event.target.checked ? 'compact' : 'comfy'" /></label>
        </section>
        <section class="card">
          <div class="row between"><h3>Ảnh nền site</h3><button v-if="f.bgImage" class="btn btn-sm btn-outline" @click="Object.assign(f, BG_DEFAULT)">Bỏ ảnh nền</button></div>
          <div class="fr col1"><span>Ảnh (tải lên hoặc dán URL https)</span>
            <div class="row" style="gap:8px;width:100%"><input v-model.trim="f.bgImage" class="input" style="flex:1;min-width:0" placeholder="https://… hoặc /uploads/…" aria-label="URL ảnh nền" />
              <label class="btn btn-sm btn-outline">{{ upBusy ? 'Đang tải…' : 'Tải ảnh lên' }}<input type="file" accept="image/*" hidden @change="up" /></label></div>
            <div class="sugg"><button v-for="s in SAMPLES" :key="s" type="button" :style="{ backgroundImage: `url(${s})` }" :aria-label="'Dùng ảnh mẫu ' + s" @click="f.bgImage = s" /></div>
            <small v-if="urlErr" class="err">{{ urlErr }}</small></div>
          <template v-if="f.bgImage">
            <div class="fr"><span>Lớp phủ (độ đọc chữ) <b>{{ Math.round(f.bgOverlay * 100) }}%</b></span><input v-model.number="f.bgOverlay" type="range" min="0.3" max="0.95" step="0.05" aria-label="Độ phủ" /></div>
            <div class="fr"><span>Làm mờ <b>{{ f.bgBlur }}px</b></span><input v-model.number="f.bgBlur" type="range" min="0" max="20" step="1" aria-label="Làm mờ" /></div>
            <div class="fr"><span>Cách hiển thị</span><div class="seg"><button v-for="(l, k) in { cover: 'Phủ kín', contain: 'Vừa khung', repeat: 'Lặp lại' }" :key="k" :class="{ on: f.bgFit === k }" @click="f.bgFit = k">{{ l }}</button></div></div>
            <div class="fr"><span>Khi cuộn trang</span><div class="seg"><button :class="{ on: f.bgAttach === 'fixed' }" @click="f.bgAttach = 'fixed'">Cố định</button><button :class="{ on: f.bgAttach === 'scroll' }" @click="f.bgAttach = 'scroll'">Cuộn theo</button></div></div>
            <div class="fr"><span>Áp dụng cho</span><div class="seg"><button :class="{ on: f.bgPages === 'all' }" @click="f.bgPages = 'all'">Mọi trang</button><button :class="{ on: f.bgPages === 'home' }" @click="f.bgPages = 'home'">Chỉ trang chủ</button></div></div>
            <p v-if="f.bgOverlay < 0.55" class="warn small">⚠ Lớp phủ dưới 55% có thể khiến chữ khó đọc trên ảnh nhiều chi tiết.</p>
          </template>
        </section>
        <section class="card danger">
          <h3>Khôi phục mặc định</h3><p class="small muted">Giao diện 2.0, chế độ sáng, cỡ chữ 100%, không ảnh nền.</p>
          <button class="btn btn-sm btn-danger" :disabled="busy" @click="resetAll">Khôi phục mặc định</button>
        </section>
      </div>
      <div class="col">
        <section class="card pvw">
          <div class="row between"><h3>Xem trước</h3><a href="/" target="_blank" class="small">Mở trang chủ ↗</a></div>
          <div :class="['frame', 'admin-preview-frame', f.mode]" :data-preview-holiday="previewHoliday" :style="previewVars">
            <div v-if="f.bgImage" class="pbg" :style="{ backgroundImage: `url(&quot;${f.bgImage}&quot;)`, backgroundSize: f.bgFit === 'repeat' ? 'auto' : f.bgFit, backgroundRepeat: f.bgFit === 'repeat' ? 'repeat' : 'no-repeat', filter: `blur(${f.bgBlur / 2}px)` }" />
            <div class="pov" :style="{ opacity: f.bgImage ? f.bgOverlay : 1 }" />
            <HolidayArtwork v-if="previewShowcase" placement="preview" :preview-showcase="previewShowcase" />
            <HolidayDecorOverlay v-else-if="f.holidayDecor && previewHoliday !== 'none'" :preview-holiday="previewHoliday" />
            <HolidayEffects v-if="f.holidayEffect && previewHoliday !== 'none'" :preview-holiday="previewHoliday" :preview-intensity="f.holidayIntensity || 'medium'" />
            <div v-if="previewHoliday !== 'none'" class="p-hbar" :style="{ backgroundImage: `linear-gradient(90deg, rgba(15,15,20,.68), rgba(15,15,20,.4), rgba(15,15,20,.68)), url('/images/holidays/${previewHoliday}-banner.jpg')` }">
              <span>{{ activeHolidayMeta.icon }} {{ (f.holidayBanner || '').trim() || activeHolidayMeta.defaultBanner }}</span>
            </div>
            <div class="pin">
              <div class="phd"><b :class="f.theme">ARES</b><span>Sản phẩm · Bộ sưu tập · Hỗ trợ</span></div>
              <div class="p-hero" :style="!previewShowcase && previewHoliday !== 'none' ? { backgroundImage: `linear-gradient(120deg, rgba(16,18,24,.72), rgba(16,18,24,.42)), url('${activeHolidayMeta.heroImage || `/images/holidays/${previewHoliday}-banner.jpg`}')` } : {}">
                <HolidayCardFrame v-if="f.holidayDecor" :holiday="previewHoliday" variant="hero" />
                <img v-if="previewShowcase" class="p-showcase" :src="previewShowcase" :alt="activeHolidayMeta.name" />
                <div v-else class="p-hero-in">
                  <h2 :class="[f.theme, { lighttxt: previewHoliday !== 'none' }]">Nhỏ tỉ lệ. Lớn đam mê.</h2>
                  <p :class="[{ hc: f.contrast, lighttxt: previewHoliday !== 'none' }]">{{ activeHolidayMeta.frameDesc }}</p>
                </div>
              </div>
              <div class="pcards">
                <div v-for="(c, i) in PREVIEW_CARS" :key="c.img" class="pc">
                  <div class="thumb">
                    <img :src="c.img" :alt="c.name" />
                    <HolidayCardFrame v-if="f.holidayDecor" :holiday="previewHoliday" variant="card" />
                  </div>
                  <b>{{ c.name }}</b><small>{{ c.price }}</small>
                </div>
              </div>
              <div class="row between" style="align-items:center">
                <span :class="['pbtn', f.theme]">Mua ngay</span>
                <span v-if="f.assistant3d" class="pbot-pill"><img :src="previewCostume.avatar" class="pbot-av" alt="" /> Quýt Nhỏ: {{ previewCostume.label }}</span>
              </div>
            </div>
          </div>
          <p class="small muted" style="margin-top:8px">Trang quản trị không hiển thị ảnh nền. Khách thấy thay đổi ở lần tải trang kế tiếp.</p>
        </section>
      </div>
    </div>
  </div>
</template>
<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import api, { errMsg, uploadImage } from '../../api'
import { toast } from '../../stores/prefs'
import { FONT_STEPS, BG_DEFAULT, applyAppearance } from '../../stores/theme'
import { HOLIDAYS, getHolidayMeta, getHolidayShowcase, resolveHoliday } from '../../holidays'
import { getCostumeMeta, resolveCostumeKey } from '../../assistant/quytNhoSprites'
import HolidayEffects from '../../components/HolidayEffects.vue'
import HolidayDecorOverlay from '../../components/HolidayDecorOverlay.vue'
import HolidayArtwork from '../../components/HolidayArtwork.vue'
import HolidayCardFrame from '../../components/HolidayCardFrame.vue'
const SAMPLES = ['/images/bg-pagani.jpg', '/images/toys/traxxas-trx4-0.jpg', '/images/toys/bburago-sf90-card.jpg']
const PREVIEW_CARS = [
  { name: 'Ferrari SF90 Stradale 1:18', price: '1.890.000đ', img: '/images/toys/bburago-sf90-0.jpg' },
  { name: 'Bugatti Chiron 1:24', price: '890.000đ', img: '/images/toys/bburago-chiron-0.jpg' },
  { name: 'Ferrari F40 Competizione', price: '1.290.000đ', img: '/images/toys/bburago-f40-0.jpg' }
]
const f = ref(null), saved = ref(null), busy = ref(false), upBusy = ref(false)
const dirty = computed(() => {
  if (!f.value || !saved.value) return false
  const a = { ...f.value }; delete a.effectiveHoliday
  const b = { ...saved.value }; delete b.effectiveHoliday
  return JSON.stringify(a) !== JSON.stringify(b)
})
function selectHoliday(key) {
  f.value.holiday = key
  if (key === 'kitty') {
    f.value.theme = 'v1'
    f.value.holidayDecor = true
  }
}
const previewHoliday = computed(() => f.value ? resolveHoliday(f.value.holiday, f.value.holidayAuto) : 'none')
const activeHolidayMeta = computed(() => getHolidayMeta(previewHoliday.value))
const previewShowcase = computed(() => f.value?.theme === 'v1' && f.value.holidayDecor
  ? getHolidayShowcase(previewHoliday.value, f.value.mode)
  : '')
const previewCostume = computed(() => getCostumeMeta(resolveCostumeKey(previewHoliday.value, f.value?.mode || 'light', 'auto')))
const previewVars = computed(() => {
  const m = activeHolidayMeta.value
  const accent = previewHoliday.value === 'none' ? (f.value?.theme === 'v2' ? '#f05a1a' : '#7b1124') : m.colors[0]
  const sec = previewHoliday.value === 'none' ? accent : m.colors[1]
  return { '--pf': f.value?.fontScale || 1, '--ph-accent': accent, '--ph-sec': sec }
})
const urlErr = computed(() => { const u = f.value?.bgImage; return u && !(u.startsWith('/uploads/') || u.startsWith('/images/') || /^https:\/\/[^\s"'()<>]+$/.test(u)) ? 'Chỉ nhận ảnh đã tải lên hoặc URL bắt đầu bằng https://' : '' })
const load = async () => { const { data } = await api.get('/public/appearance'); saved.value = { ...data }; f.value = { ...data } }
async function save() {
  if (urlErr.value) return toast(urlErr.value, 'error')
  busy.value = true; try { const { data } = await api.put('/admin/appearance', f.value); saved.value = { ...data }; f.value = { ...data }; applyAppearance(data); toast('Đã áp dụng giao diện cho toàn site') } catch (e) { toast(errMsg(e), 'error') } finally { busy.value = false }
}
const revert = () => { f.value = { ...saved.value } }
async function resetAll() { if (!confirm('Khôi phục giao diện mặc định cho toàn site?')) return; busy.value = true; try { const { data } = await api.delete('/admin/appearance'); saved.value = { ...data }; f.value = { ...data }; applyAppearance(data); toast('Đã khôi phục mặc định') } catch (e) { toast(errMsg(e), 'error') } finally { busy.value = false } }
async function up(e) { const file = e.target.files[0]; if (!file) return; if (file.size > 5e6) return toast('Ảnh tối đa 5MB', 'error'); upBusy.value = true; try { f.value.bgImage = await uploadImage(file) } catch (x) { toast(errMsg(x), 'error') } finally { upBusy.value = false; e.target.value = '' } }
const leave = e => { if (dirty.value) { e.preventDefault(); e.returnValue = '' } }
onMounted(() => { load(); addEventListener('beforeunload', leave) })
onBeforeUnmount(() => removeEventListener('beforeunload', leave))
</script>
<style scoped>
.hd { gap: 12px; flex-wrap: wrap; align-items: flex-end; margin-bottom: 16px; }
.g { display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1fr); gap: 16px; align-items: start; } .col { display: flex; flex-direction: column; gap: 16px; min-width: 0; }
.fr { display: flex; justify-content: space-between; align-items: center; gap: 12px; padding: 10px 0; border-bottom: 1px solid var(--border); flex-wrap: wrap; font-size: .9rem; } .fr.col1 { flex-direction: column; align-items: flex-start; }
.fr input[type=range] { flex: 1 1 160px; max-width: 240px; accent-color: var(--primary); } .tg { width: 20px; height: 20px; accent-color: var(--primary); }
.seg { display: inline-flex; border: 1px solid var(--border); flex-wrap: wrap; } .seg button { border: none; background: var(--surface); color: var(--text); padding: 7px 12px; font: 600 .8rem inherit; font-family: inherit; cursor: pointer; } .seg button.on { background: #111; color: #fff; }
.sugg { display: flex; gap: 6px; } .sugg button { width: 64px; height: 40px; border: 1px solid var(--border); background-size: cover; background-position: center; cursor: pointer; }
.err { color: var(--danger); } .warn { color: #b26a00; margin-top: 8px; } .danger { border-color: rgba(200,0,0,.25); }
.pvw { position: sticky; top: 80px; }
.frame { position: relative; overflow: hidden; height: 470px; border: 1px solid var(--border); margin-top: 8px; --pb: #f3efe6; --pt: #111; font-size: calc(14px * var(--pf)); border-radius: 10px; }
.frame.dark { --pb: #121212; --pt: #eee; }
.frame[data-preview-holiday="halloween"] { --pb: #110a1f; --pt: #f6f1ff; }
.frame.dark[data-preview-holiday="midautumn"] { --pb: #0a1628; --pt: #f8f4e8; }
.frame.dark[data-preview-holiday="valentine"] { --pb: #260715; --pt: #fff1f5; }
.frame[data-preview-holiday="spring"] { --pb: #fff7fa; --pt: #2d1221; }
.pbg { position: absolute; inset: -10px; background-position: center; } .pov { position: absolute; inset: 0; background: var(--pb); }
.pin { position: relative; padding: 14px; color: var(--pt); display: flex; flex-direction: column; gap: 10px; }
.phd { display: flex; justify-content: space-between; gap: 8px; font-size: .78em; border-bottom: 2px solid var(--pt); padding-bottom: 6px; } .phd b.v2 { color: #ff6a00; font-style: italic; }
.pin h2 { margin: 0; color: var(--pt); font-size: 1.5em; } .pin h2.v2 { font-family: 'Oswald', 'Be Vietnam Pro', sans-serif; font-style: italic; font-weight: 700; text-transform: uppercase; } .pin h2.v1 { font-family: 'Oswald', 'Be Vietnam Pro', sans-serif; }
.pin h2.lighttxt, .pin p.lighttxt { color: #fff !important; text-shadow: 0 2px 8px rgba(0,0,0,.65); }
.pin p { margin: 0; font-size: .95em; } .pin p.hc { font-weight: 600; text-decoration: underline; }
.pcards { display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px; }
.pc { background: var(--surface); color: var(--text); padding: 6px; display: flex; flex-direction: column; font-size: .76em; border-radius: 9px; border: 1.5px solid color-mix(in srgb, var(--ph-accent, #7b1124) 36%, var(--border)); }
.frame.dark .pc { background: #1e1e1e; color: #eee; }
.pc .thumb { position: relative; overflow: hidden; border-radius: 6px; margin-bottom: 5px; aspect-ratio: 4/3; background: var(--tile); }
.pc .thumb img { width: 100%; height: 100%; object-fit: cover; display: block; }
.pc b { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.p-hero { position: relative; padding: 16px 14px; border-radius: 10px; background: color-mix(in srgb, var(--surface) 78%, transparent); background-size: cover; background-position: center; overflow: hidden; border: 1.5px solid color-mix(in srgb, var(--ph-accent, #7b1124) 45%, var(--border)); }
.p-hero:has(.p-showcase) { padding: 0; }
.p-showcase { display: block; width: 100%; height: auto; }
.p-hero-in { position: relative; z-index: 4; }
.p-hero p { font-size: .78em; color: var(--muted); }
.pbot-pill { display: inline-flex; align-items: center; gap: 6px; font-size: .68rem; font-weight: 700; padding: 3px 9px 3px 4px; border-radius: 99px; background: var(--surface); color: var(--text); border: 1px solid var(--ph-accent, #7b1124); }
.pbot-av { width: 20px; height: 20px; border-radius: 50%; object-fit: cover; background: #fff8dc; }
.pbtn { align-self: flex-start; background: var(--ph-accent, #ff6a00); color: #fff; padding: 7px 15px; font-weight: 700; font-size: .84em; border-radius: 6px; } .pbtn.v1 { border-radius: 8px; }
.phd b.v1, .phd b.v2 { color: var(--ph-accent, #ff6a00); }
.p-hbar { position: relative; z-index: 6; background-color: var(--ph-accent, #7b1124); background-size: cover; background-position: center; color: #fff; font-size: .74rem; padding: 6px 10px; font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; text-shadow: 0 1px 4px rgba(0,0,0,.7); }
.hgrid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 8px; margin-bottom: 10px; }
.hcard { display: flex; flex-direction: column; gap: 3px; text-align: left; padding: 10px; border: 1.5px solid var(--border); border-radius: 10px; background: var(--bg); color: var(--text); cursor: pointer; font-family: inherit; transition: border-color .15s, background .15s; }
.hcard:hover { border-color: var(--primary); }
.hcard.on { border-color: var(--primary); background: var(--bronze-soft); box-shadow: 0 0 0 1px var(--primary); }
.hcard-top { display: flex; justify-content: space-between; align-items: center; }
.hico { font-size: 1.25rem; line-height: 1; }
.hswatches { display: inline-flex; gap: 3px; }
.hswatches i { width: 11px; height: 11px; border-radius: 50%; border: 1px solid rgba(0,0,0,.18); }
.hcard b { font-size: .85rem; }
.hcard small { font-size: .72rem; color: var(--muted); line-height: 1.3; }
@media (max-width: 1000px) { .g { grid-template-columns: 1fr; } .pvw { position: static; } }
@media (max-width: 540px) { .hgrid { grid-template-columns: 1fr; } }
</style>
