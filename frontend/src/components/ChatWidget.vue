<template>
  <div class="chat">
    <transition name="cw">
      <section v-if="open" :class="['box', { wide }]" role="dialog" aria-label="Trợ lý AI ARES 2.0">
        <header class="head">
          <span class="av" aria-hidden="true">A<i :class="{ on: mode === 'bot' || staffOnline }" /></span>
          <div>
            <b>{{ mode === 'human' ? 'Chat với nhân viên' : 'Chuyên gia AI ARES 2.0' }}</b>
            <small>{{ mode === 'human' ? 'Thường phản hồi trong vài phút' : (currentProductId ? 'Đang tư vấn theo mẫu xe bạn xem' : 'Tư vấn mô hình, so sánh, Flash Sale 24/7') }}</small>
          </div>
          <button type="button" class="hb" :title="wide ? 'Thu gọn khung chat' : 'Mở rộng khung chat'" @click="wide = !wide">{{ wide ? '⤡' : '⤢' }}</button>
          <button v-if="mode === 'human'" class="hb" @click="mode = 'bot'">Trợ lý</button>
          <button v-else class="hb" title="Xoá lịch sử trò chuyện" @click="reset">Mới</button>
          <button class="x" aria-label="Đóng" @click="open = false">✕</button>
        </header>
        <div ref="list" class="msgs" aria-live="polite">
          <template v-if="mode === 'bot'">
            <transition-group name="msg">
              <div v-for="m in bot" :key="m.k" :class="['msg', m.me ? 'me' : 'them']">
                <div v-if="m.aiPowered && !m.me" class="ai-badge">
                  <span>✨ {{ m.modelUsed || 'ARES AI 2.0' }}</span>
                </div>
                <div class="msg-txt" v-html="renderMd(m.text)" />

                <!-- Bảng so sánh cấu trúc -->
                <div v-if="m.comparison" class="cmp-card">
                  <b>{{ m.comparison.title }}</b>
                  <div class="cmp-wrap">
                    <table>
                      <thead>
                        <tr><th v-for="(col, ci) in m.comparison.columns" :key="ci">{{ col }}</th></tr>
                      </thead>
                      <tbody>
                        <tr v-for="(row, ri) in m.comparison.rows" :key="ri">
                          <td v-for="(cell, ci) in row" :key="ci">{{ cell }}</td>
                        </tr>
                      </tbody>
                    </table>
                  </div>
                </div>

                <!-- Highlights: Flash Sale / Đấu giá / Combo / Đơn -->
                <div v-if="m.highlights?.length" class="hlist">
                  <router-link v-for="(h, hi) in m.highlights" :key="hi" :to="h.to || '/products'" class="hlcard" @click="open = false">
                    <span class="hltag">{{ h.tag }}</span>
                    <div><b>{{ h.title }}</b><small>{{ h.sub }}</small></div>
                    <em>›</em>
                  </router-link>
                </div>

                <!-- Thẻ sản phẩm + Giỏ hàng & Xem nhanh ngay trong chat -->
                <div v-if="m.products?.length" class="plist">
                  <div v-for="p in m.products" :key="p.id" class="pc-wrap">
                    <router-link :to="`/products/${p.id}`" class="pc" @click="open = false">
                      <img :src="p.image || '/images/logo-mark.png'" alt="" loading="lazy" />
                      <span>
                        <b>{{ p.name }}</b>
                        <small>{{ vnd(p.price) }} · {{ p.stock ? 'Còn hàng' : 'Hết hàng' }}<template v-if="p.scale"> · {{ p.scale }}</template></small>
                      </span>
                    </router-link>
                    <div class="pc-acts">
                      <button type="button" title="Xem nhanh" @click="quickViewId = p.id">👁</button>
                      <button type="button" :disabled="!p.stock" title="Thêm vào giỏ" @click="addProduct(p)">+ Giỏ</button>
                    </div>
                  </div>
                </div>

                <!-- Mã giảm giá -->
                <div v-if="m.coupons?.length" class="clist">
                  <button v-for="c in m.coupons" :key="c.code" class="cp" @click="copy(c.code)">
                    <b>{{ c.code }}</b>
                    <small>{{ c.value }}{{ c.minOrder ? ' · đơn từ ' + vnd(c.minOrder) : '' }}{{ c.endDate ? ' · HSD ' + d(c.endDate) : '' }}</small>
                    <em>{{ copied === c.code ? 'Đã chép' : 'Chép' }}</em>
                  </button>
                </div>

                <!-- Tra cứu đơn -->
                <div v-if="m.order" class="ocard">
                  <div class="row between"><b>{{ m.order.code }}</b><span :class="['badge', 'badge-' + m.order.status]">{{ ORDER_STATUS[m.order.status] }}</span></div>
                  <small v-if="m.order.etaFrom">Dự kiến giao {{ d(m.order.etaFrom) }} – {{ d(m.order.etaTo) }}</small>
                  <small v-if="m.order.total">Tổng {{ vnd(m.order.total) }} · {{ PAY_STATUS[m.order.paymentStatus] }}</small>
                  <ul v-if="m.order.items"><li v-for="it in m.order.items" :key="it">{{ it }}</li></ul>
                  <router-link :to="auth.loggedIn ? `/orders/${m.order.code}` : `/track/${m.order.code}`" class="small" @click="open = false">Xem chi tiết →</router-link>
                </div>
                <div v-if="m.orders?.length" class="olist">
                  <button v-for="o in m.orders" :key="o.code" class="ochip" @click="ask(o.code)"><b>{{ o.code }}</b><small>{{ ORDER_STATUS[o.status] }} · {{ vnd(o.total) }}</small></button>
                </div>

                <!-- Nút điều hướng nhanh & thao tác đã thực hiện -->
                <div v-if="m.executed?.length" class="exec-row">
                  <span v-for="(ex, ei) in m.executed" :key="ei">⚡ {{ ex }}</span>
                </div>
                <div v-if="m.actions?.length" class="actrow">
                  <router-link v-for="(ac, ai) in m.actions" :key="ai" :to="ac.to" class="actbtn" @click="open = false">{{ ac.label }} ↗</router-link>
                </div>

                <!-- Hành động & Feedback thật -->
                <div v-if="!m.me && m.k !== 'g'" class="msg-actions">
                  <button type="button" class="btn-copy" @click="copy(m.text)">
                    {{ copied === m.text ? '✓ Đã chép' : 'Sao chép' }}
                  </button>
                  <button type="button" :class="['btn-thumb', { on: m.feedback === 1 }]" @click="sendFeedback(m, 1)">
                    👍 {{ m.feedback === 1 ? 'Hữu ích' : 'Tốt' }}
                  </button>
                  <button type="button" :class="['btn-thumb', { bad: m.feedback === -1 }]" @click="sendFeedback(m, -1)">
                    👎 {{ m.feedback === -1 ? 'Đã ghi nhận' : 'Chưa ổn' }}
                  </button>
                </div>
                <button v-if="m.handoff" class="btn btn-sm hand" :disabled="busy" @click="handoff">Chuyển nhân viên</button>
                <router-link v-if="m.ticket" :to="`/support/tickets/${m.ticket}`" class="small" @click="open = false">Mở phiếu {{ m.ticket }} →</router-link>
              </div>
            </transition-group>
            <div v-if="typing" class="msg them typing" aria-label="Trợ lý đang soạn"><i /><i /><i /></div>
          </template>
          <template v-else>
            <div v-if="!msgs.length" class="muted small hint">Nhân viên ARES sẽ trả lời ngay. Bạn có thể mô tả vấn đề bên dưới.</div>
            <div v-for="m in msgs" :key="m.id" :class="['msg', m.fromAdmin ? 'them' : 'me']">{{ m.content }}</div>
          </template>
        </div>
        <div v-if="mode === 'bot' && !typing" class="chips">
          <button v-if="currentProductId" type="button" class="chip ctx" @click="ask('Tư vấn mẫu xe đang xem')">✨ Hỏi về xe đang xem</button>
          <button v-for="c in quick" :key="c" class="chip" @click="chip(c)">{{ c }}</button>
        </div>
        <div v-if="mode === 'human' && !auth.loggedIn && !msgs.length" class="namebox"><input v-model="name" class="input" placeholder="Tên của bạn" aria-label="Tên của bạn" /></div>
        <form class="send" @submit.prevent="mode === 'bot' ? ask() : send()">
          <button v-if="mode === 'bot' && hasVoice" type="button" :class="['mic', { rec: listening }]" :title="listening ? 'Đang nghe giọng nói...' : 'Nói tiếng Việt để hỏi AI'" @click="toggleVoice">🎤</button>
          <input v-model="text" class="input" maxlength="500" :placeholder="mode === 'bot' ? 'Hỏi AI: so sánh, chọn quà, xe dưới 1tr…' : 'Nhập tin nhắn…'" aria-label="Tin nhắn" />
          <button class="btn btn-sm" :disabled="!text.trim() || typing">Gửi</button>
        </form>
        <a class="call" :href="`tel:${HOTLINE.replace(/ /g, '')}`">Gọi hotline {{ HOTLINE }}</a>
      </section>
    </transition>
    <button v-if="open || !showAssistant3d || route.path.startsWith('/admin')" :class="['fab', { opened: open }]" :aria-label="open ? 'Đóng hỗ trợ' : 'Mở trợ lý hỗ trợ'" @click="toggle">
      <transition name="ic" mode="out-in"><span v-if="open" key="x">✕</span><svg v-else key="c" viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 12a8 8 0 0 1-11.6 7.1L4 20l1-4.6A8 8 0 1 1 21 12z"/></svg></transition>
      <span v-if="unread && !open" class="dot" />
    </button>
  </div>
</template>

<script setup>
import { ref, computed, nextTick, onMounted, onUnmounted, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import api, { errMsg } from '../api'
import { useAuth } from '../stores/auth'
import { useCart } from '../stores/cart'
import { quickViewId } from '../stores/ui'
import { toast, usePrefs } from '../stores/prefs'
import { assistantState, setBotMood, triggerBotTalk } from '../stores/assistant'
import { showAssistant3d } from '../stores/theme'
import { executeCommands } from '../assistant/assistantAgent'
import { HOTLINE, ORDER_STATUS, PAY_STATUS, vnd, d } from '../format'

const auth = useAuth(), cart = useCart(), prefs = usePrefs(), router = useRouter(), route = useRoute()
const open = ref(false), wide = ref(false), text = ref(''), name = ref(''), msgs = ref([]), unread = ref(false), list = ref(), mode = ref('bot'), busy = ref(false), typing = ref(false), copied = ref('')
watch(open, v => { assistantState.chatOpen = v })
watch(() => assistantState.chatOpen, v => { if (v !== open.value) open.value = v })
const listening = ref(false)
const staffOnline = ref(true)
const currentProductId = computed(() => {
  const m = route.path.match(/^\/products\/(\d+)/)
  return m ? Number(m[1]) : null
})

const SpeechRec = typeof window !== 'undefined' && (window.SpeechRecognition || window.webkitSpeechRecognition)
const hasVoice = !!SpeechRec
let rec = null

const GREET = { k: 'g', text: 'Xin chào! Mình là **Chuyên gia AI ARES 2.0**. Bạn có thể hỏi mình tư vấn chọn xe theo ngân sách (*dưới 500k*, *500k - 1.5tr*), **so sánh tỷ lệ / mẫu xe**, xem **Flash Sale**, **Đấu giá**, hoặc hỏi trực tiếp về mẫu xe bạn đang mở!' }
const START = ['Gợi ý quà tặng dưới 1tr', 'So sánh tỷ lệ 1:64 và 1:18', 'Flash sale hôm nay', 'Phiên đấu giá đang mở', 'Garage & Kệ Ảo', 'Gặp nhân viên']
const bot = ref([]), quick = ref(START)
const newSid = () => 'c' + Date.now().toString(36) + Math.random().toString(36).slice(2, 8)
let sid = localStorage.getItem('chatSession') || newSid(); localStorage.setItem('chatSession', sid)
let timer, seq = 0
const KEY = 'botHistory'
const save = () => localStorage.setItem(KEY, JSON.stringify({ sid, bot: bot.value.slice(-40), quick: quick.value }))
try { const h = JSON.parse(localStorage.getItem(KEY) || 'null'); if (h?.sid === sid && h.bot?.length) { bot.value = h.bot; quick.value = h.quick || START; seq = h.bot.length } } catch {}
if (!bot.value.length) bot.value = [GREET]
if (bot.value.length <= 1) api.get(`/public/bot/${sid}`).then(r => { if (r.data.length) bot.value = [GREET, ...r.data.flatMap(l => [{ k: 'q' + l.id, me: true, text: l.question }, { k: 'a' + l.id, logId: l.id, text: l.answer, feedback: l.feedback, modelUsed: l.modelUsed, aiPowered: l.intent === 'ai-consultant' }])]; seq = bot.value.length }).catch(() => {})
watch(bot, save, { deep: true })

function renderMd(raw) {
  const esc = String(raw || '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;')
  return esc
    .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
    .replace(/\*(.+?)\*/g, '<em>$1</em>')
    .replace(/\n/g, '<br>')
}

const scroll = () => nextTick(() => { if (list.value) list.value.scrollTo({ top: list.value.scrollHeight, behavior: matchMedia('(prefers-reduced-motion: reduce)').matches ? 'auto' : 'smooth' }) })
const push = m => { bot.value.push({ k: ++seq + '-' + Date.now(), ...m }); scroll() }
const wait = ms => new Promise(r => setTimeout(r, ms))

async function ask(q) {
  q = (q ?? text.value).trim(); if (!q || typing.value) return; text.value = ''; push({ me: true, text: q })
  typing.value = true; setBotMood('think'); scroll(); const t0 = Date.now()
  try {
    const { data } = await api.post(`/public/bot/${sid}`, { text: q, productId: currentProductId.value, page: route.path })
    await wait(Math.max(0, Math.min(700, 260 + (data.text?.length || 0) * 2) - (Date.now() - t0)))
    let executed = []
    if (data.commands?.length) {
      executed = await executeCommands(data.commands, { router, cart, prefs, toast })
    } else {
      setBotMood('happy', 2200)
    }
    triggerBotTalk(2800)
    const m = {
      logId: data.id,
      text: data.text,
      products: data.products,
      coupons: data.coupons,
      order: data.order,
      handoff: data.handoff,
      comparison: data.comparison,
      highlights: data.highlights,
      actions: data.actions,
      executed,
      aiPowered: !!data.aiPowered,
      modelUsed: data.modelUsed,
      feedback: null
    }
    if (data.askOrder && auth.loggedIn) { try { m.orders = (await api.get('/account/orders')).data.slice(0, 4) } catch {} }
    push(m); quick.value = data.quick?.length ? data.quick : START
  } catch (e) { setBotMood('idle'); push({ text: 'Có lỗi kết nối (' + errMsg(e) + '). Thử lại hoặc gọi hotline nhé.', handoff: true }) }
  finally { typing.value = false; scroll() }
}

function addProduct(p) {
  if (!p.stock) return
  cart.add({ productId: p.id, name: p.name, image: p.image, unitPrice: p.price, quantity: 1, stock: p.stock })
  toast(`Đã thêm “${p.name}” vào giỏ hàng`)
}

async function sendFeedback(m, val) {
  m.feedback = val
  if (!m.logId) return
  try { await api.post(`/public/bot/${sid}/feedback/${m.logId}`, { feedback: val }) } catch {}
}

function toggleVoice() {
  if (!SpeechRec) return
  if (listening.value) { rec?.stop(); listening.value = false; return }
  rec = new SpeechRec()
  rec.lang = 'vi-VN'
  rec.interimResults = false
  rec.onresult = e => {
    const t = e.results?.[0]?.[0]?.transcript || ''
    if (t.trim()) { text.value = t.trim(); ask(t.trim()) }
    listening.value = false
  }
  rec.onerror = () => { listening.value = false }
  rec.onend = () => { listening.value = false }
  listening.value = true
  rec.start()
}

const LINKS = { 'Thẻ quà tặng': '/gift-cards', 'Bộ sưu tập': '/collections', 'Sắp ra mắt': '/upcoming', 'Thiết kế Kệ Ảo': '/shelf-studio' }
function chip(c) {
  if (c === 'Gặp nhân viên') { push({ me: true, text: c }); return handoff() }
  if (LINKS[c]) { open.value = false; return router.push(LINKS[c]) }
  ask(c)
}
async function copy(code) { try { await navigator.clipboard.writeText(code) } catch {} copied.value = code; setTimeout(() => (copied.value = ''), 1500) }
async function handoff() {
  busy.value = true
  try {
    const { data } = await api.post(`/public/bot/${sid}/handoff`, { name: name.value || auth.user?.fullName })
    if (data.mode === 'ticket') push({ text: `Đã tạo phiếu hỗ trợ ${data.ticket} kèm nội dung trò chuyện. Nhân viên sẽ phản hồi trong giờ làm việc (8:00–22:00).`, ticket: data.ticket })
    else { mode.value = 'human'; await poll() }
  } catch (e) { push({ text: errMsg(e) }) } finally { busy.value = false; scroll() }
}
function reset() { bot.value = [GREET]; quick.value = START; sid = newSid(); localStorage.setItem('chatSession', sid); msgs.value = []; save() }

const lastId = () => msgs.value.length ? msgs.value[msgs.value.length - 1].id : 0
async function poll() {
  try {
    const { data } = await api.get(`/chat/${sid}`, { params: { after: lastId() } })
    if (data.length) { msgs.value.push(...data); if (data.some(m => m.fromAdmin)) { if (!open.value) unread.value = true; mode.value = 'human' } scroll() }
  } catch {}
}
async function send() {
  if (!text.value.trim()) return
  try { await api.post(`/chat/${sid}`, { content: text.value, customerName: name.value }); text.value = ''; await poll() } catch (e) { msgs.value.push({ id: Date.now(), fromAdmin: true, content: 'Không gửi được: ' + errMsg(e) }) }
}
const toggle = () => { open.value = !open.value; unread.value = false; scroll() }
const openEv = e => { if (!open.value) toggle(); if (e?.detail === 'human') handoff() }
const onAskAi = e => { if (!open.value) open.value = true; mode.value = 'bot'; if (e?.detail?.prompt) nextTick(() => ask(e.detail.prompt)) }

onMounted(() => {
  timer = setInterval(poll, 6000)
  window.addEventListener('ares:open-chat', openEv)
  window.addEventListener('ares:ask-ai', onAskAi)
})
onUnmounted(() => {
  clearInterval(timer)
  window.removeEventListener('ares:open-chat', openEv)
  window.removeEventListener('ares:ask-ai', onAskAi)
  rec?.stop()
})
</script>

<style scoped>
.chat { position: fixed; right: 20px; bottom: 20px; z-index: 110; }
.fab { width: 56px; height: 56px; border-radius: 50%; border: none; background: var(--primary); color: #fff; font-size: 1.3rem; cursor: pointer; box-shadow: 0 8px 24px rgba(0,0,0,.25); position: relative; display: grid; place-items: center; transition: transform .2s ease-out, background .2s ease-out; }
.fab:active { transform: scale(.9); } .fab.opened { background: #111; }
.dot { position: absolute; top: 6px; right: 6px; width: 12px; height: 12px; border-radius: 50%; background: var(--danger); animation: pop .3s ease-out; }
.box { position: absolute; right: 0; bottom: 70px; width: min(410px, calc(100vw - 24px)); height: min(650px, calc(100vh - 110px)); background: var(--surface); color: var(--text); border: 1px solid var(--border); overflow: hidden; box-shadow: 0 24px 60px -16px rgba(0,0,0,.4); display: flex; flex-direction: column; transform-origin: bottom right; border-radius: 14px; transition: width .2s ease; }
.box.wide { width: min(600px, calc(100vw - 24px)); }
.head { display: flex; align-items: center; gap: 8px; background: #111; color: #fff; padding: 12px 14px; border-bottom: 3px solid var(--primary); }
.av { position: relative; width: 34px; height: 34px; flex-shrink: 0; display: grid; place-items: center; background: var(--primary); font: 700 1rem 'Oswald', sans-serif; border-radius: 8px; }
.av i { position: absolute; right: -2px; bottom: -2px; width: 10px; height: 10px; border-radius: 50%; background: #777; border: 2px solid #111; } .av i.on { background: #2ecc71; }
.head > div { flex: 1; min-width: 0; } .head b { display: block; font-family: 'Oswald', sans-serif; letter-spacing: .03em; } .head small { color: #bbb; font-size: .72rem; display: block; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.hb { background: none; border: 1px solid #555; color: #fff; padding: 4px 8px; font: 600 .74rem inherit; font-family: inherit; cursor: pointer; border-radius: 4px; }
.x { background: none; border: none; color: #fff; font-size: 1.1rem; cursor: pointer; width: 32px; height: 32px; }
.msgs { flex: 1; min-height: 0; overflow-y: auto; padding: 12px; display: flex; flex-direction: column; gap: 9px; overscroll-behavior: contain; }
.msgs > span { display: contents; }
.hint { text-align: center; margin-top: 30px; }
.msg { max-width: 90%; padding: 9px 12px; font-size: .88rem; line-height: 1.5; display: flex; flex-direction: column; gap: 7px; border-radius: 10px; }
.me { align-self: flex-end; background: var(--primary); color: #fff; } .them { align-self: flex-start; background: var(--bg-2); }
.msg-txt { white-space: normal; word-break: break-word; }
.ai-badge { font-size: .68rem; font-weight: 700; color: var(--primary); text-transform: uppercase; letter-spacing: .04em; }
.cmp-card { background: var(--surface); border: 1px solid var(--border); border-radius: 8px; padding: 8px; }
.cmp-card b { display: block; font-size: .8rem; margin-bottom: 6px; }
.cmp-wrap { overflow-x: auto; }
.cmp-card table { width: 100%; border-collapse: collapse; font-size: .74rem; }
.cmp-card th, .cmp-card td { border: 1px solid var(--border); padding: 4px 6px; text-align: left; }
.cmp-card th { background: var(--bg-2); font-weight: 700; }
.hlist { display: flex; flex-direction: column; gap: 5px; }
.hlcard { display: flex; align-items: center; gap: 8px; padding: 6px 8px; background: var(--surface); border: 1px solid var(--border); border-radius: 8px; color: var(--text); text-decoration: none; }
.hlcard:hover { border-color: var(--primary); }
.hltag { background: var(--primary); color: #fff; font-size: .64rem; font-weight: 800; padding: 2px 6px; border-radius: 4px; flex-shrink: 0; }
.hlcard > div { flex: 1; min-width: 0; } .hlcard b { display: block; font-size: .78rem; } .hlcard small { color: var(--muted); font-size: .72rem; }
.plist, .clist, .olist { display: flex; flex-direction: column; gap: 6px; }
.pc-wrap { display: flex; align-items: center; gap: 6px; background: var(--surface); padding: 6px; border: 1px solid var(--border); border-radius: 8px; }
.pc { flex: 1; min-width: 0; display: flex; gap: 8px; align-items: center; color: var(--text); text-decoration: none; }
.pc img { width: 52px; height: 38px; object-fit: cover; flex-shrink: 0; border-radius: 4px; } .pc span { min-width: 0; display: flex; flex-direction: column; } .pc b { font-size: .8rem; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; } .pc small, .cp small, .ochip small, .ocard small { color: var(--muted); font-size: .72rem; }
.pc-acts { display: flex; gap: 4px; flex-shrink: 0; }
.pc-acts button { border: 1px solid var(--border); background: var(--bg); color: var(--text); padding: 4px 7px; border-radius: 6px; font-size: .72rem; font-weight: 700; cursor: pointer; }
.pc-acts button:hover:not(:disabled) { border-color: var(--primary); color: var(--primary); }
.pc-acts button:disabled { opacity: .45; cursor: not-allowed; }
.exec-row { display: flex; gap: 5px; flex-wrap: wrap; }
.exec-row span { font-size: .7rem; font-weight: 700; padding: 2px 8px; border-radius: 99px; background: var(--bronze-soft); color: var(--primary); border: 1px solid var(--primary); }
.actrow { display: flex; gap: 6px; flex-wrap: wrap; }
.actbtn { font-size: .75rem; font-weight: 700; padding: 4px 9px; border-radius: 6px; background: var(--primary); color: #fff; text-decoration: none; }
.msg-actions { display: flex; gap: 8px; align-items: center; margin-top: 2px; border-top: 1px dashed var(--border); padding-top: 5px; }
.btn-copy, .btn-thumb { background: transparent; border: none; color: var(--muted); cursor: pointer; padding: 2px 4px; font-size: .72rem; font-family: inherit; }
.btn-copy:hover, .btn-thumb:hover, .btn-thumb.on { color: var(--primary); font-weight: 700; }
.btn-thumb.bad { color: var(--danger); font-weight: 700; }
.cp { display: grid; grid-template-columns: 1fr auto; text-align: left; gap: 0 8px; padding: 8px 10px; border: 1px dashed var(--primary); background: var(--surface); color: var(--text); cursor: pointer; font-family: inherit; border-radius: 6px; }
.cp b { font-family: 'Be Vietnam Pro', monospace; letter-spacing: .05em; } .cp em { grid-row: 1 / 3; grid-column: 2; align-self: center; font-style: normal; font-size: .74rem; color: var(--primary); font-weight: 700; }
.ocard { background: var(--surface); border: 1px solid var(--border); padding: 8px 10px; display: flex; flex-direction: column; gap: 3px; border-radius: 8px; } .ocard ul { margin: 2px 0; padding-left: 16px; font-size: .8rem; }
.ochip { display: flex; flex-direction: column; text-align: left; padding: 8px 10px; border: 1px solid var(--border); background: var(--surface); color: var(--text); cursor: pointer; font-family: inherit; border-radius: 6px; }
.hand { align-self: flex-start; }
.typing { flex-direction: row; gap: 4px; padding: 12px 14px; } .typing i { width: 7px; height: 7px; border-radius: 50%; background: var(--muted); animation: blink 1s infinite ease-in-out; } .typing i:nth-child(2) { animation-delay: .15s; } .typing i:nth-child(3) { animation-delay: .3s; }
.chips { display: flex; flex-wrap: wrap; gap: 6px; max-height: 78px; overflow-y: auto; padding: 8px 12px; border-top: 1px solid var(--border); scrollbar-width: thin; }
.chip { flex-shrink: 0; border: 1px solid var(--primary); background: transparent; color: var(--text); padding: 5px 10px; font: 600 .76rem inherit; font-family: inherit; cursor: pointer; white-space: nowrap; border-radius: 99px; }
.chip.ctx { background: var(--bronze-soft); }
.chip:active { transform: scale(.94); background: var(--primary); color: #fff; }
.namebox { padding: 0 12px 8px; }
.send { display: flex; gap: 6px; padding: 8px 12px 10px; align-items: center; } .send .input { flex: 1; min-width: 0; padding: 8px 12px; }
.mic { width: 34px; height: 34px; border-radius: 8px; border: 1px solid var(--border); background: var(--bg); cursor: pointer; flex-shrink: 0; }
.mic.rec { border-color: var(--danger); background: #fee2e2; animation: blink 1s infinite; }
.call { text-align: center; padding: 8px; font-size: .85rem; border-top: 1px solid var(--border); }
.cw-enter-active { transition: opacity .22s ease-out, transform .22s cubic-bezier(.2,.8,.2,1); } .cw-leave-active { transition: opacity .15s ease-out, transform .15s ease-out; }
.cw-enter-from, .cw-leave-to { opacity: 0; transform: translateY(14px) scale(.96); }
.msg-enter-active { transition: opacity .2s ease-out, transform .2s ease-out; } .msg-enter-from { opacity: 0; transform: translateY(8px); }
.ic-enter-active, .ic-leave-active { transition: opacity .12s, transform .12s ease-out; } .ic-enter-from { opacity: 0; transform: rotate(-60deg) scale(.6); } .ic-leave-to { opacity: 0; transform: rotate(60deg) scale(.6); }
@keyframes blink { 0%, 80%, 100% { opacity: .3; transform: translateY(0); } 40% { opacity: 1; transform: translateY(-3px); } }
@keyframes pop { from { transform: scale(0); } }
@media (max-width: 899px) { :global(body:has(.mbar, .buybar)) .chat { bottom: calc(140px + env(safe-area-inset-bottom)); } .chat { right: 14px; bottom: calc(72px + env(safe-area-inset-bottom)); } .fab { width: 50px; height: 50px; } .box, .box.wide { position: fixed; left: 8px; right: 8px; width: auto; bottom: calc(132px + env(safe-area-inset-bottom)); height: calc(100vh - 210px); max-height: 620px; } }
@media (prefers-reduced-motion: reduce) { .cw-enter-active, .cw-leave-active, .msg-enter-active, .ic-enter-active, .ic-leave-active { transition: none; } .typing i, .dot, .mic.rec { animation: none; } }
</style>
