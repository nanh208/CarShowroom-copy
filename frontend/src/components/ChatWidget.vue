<template>
  <div class="chat">
    <transition name="cw">
      <section v-if="open" :class="['box', { wide }]" role="dialog" aria-label="ARES AI Agent">
        <header class="head">
          <span class="av" aria-hidden="true">AI<i :class="{ on: mode === 'bot' || staffOnline }" /></span>
          <div>
            <b>{{ mode === 'human' ? 'Chat với nhân viên' : 'ARES AI Agent · Trợ lý mua sắm' }}</b>
            <small>{{ mode === 'human' ? 'Thường phản hồi trong vài phút' : (currentProductId ? 'Tư vấn theo mẫu xe bạn xem · Hỗ trợ chuẩn bị đơn' : 'Tư vấn · Lọc xe · Săn mã · Hỗ trợ điền đơn') }}</small>
          </div>
          <button type="button" class="hb" :title="wide ? 'Thu gọn khung chat' : 'Mở rộng khung chat'" @click="wide = !wide">{{ wide ? '⤡' : '⤢' }}</button>
          <button v-if="mode === 'human'" class="hb" @click="mode = 'bot'">AI Agent</button>
          <button v-else class="hb" title="Xoá lịch sử trò chuyện" @click="reset">Mới</button>
          <button class="x" aria-label="Đóng" @click="open = false">✕</button>
        </header>
        <div ref="list" class="msgs" aria-live="polite">
          <template v-if="mode === 'bot'">
            <transition-group name="msg">
              <div v-for="m in bot" :key="m.k" :class="['msg', m.me ? 'me' : 'them']">
                <div v-if="m.aiPowered && !m.me" class="ai-badge">
                  <span>✨ {{ m.modelUsed || 'ARES AI Agent' }}</span>
                </div>
                <div v-if="m.selecting" class="ai-select-sweep">
                  <span class="ai-sweep-hl">{{ m.selectPreview || 'Đang bôi đen & soạn phản hồi…' }}</span>
                  <svg class="ai-mini-cursor" viewBox="0 0 20 20" width="15" height="15" aria-hidden="true">
                    <path d="M2 2L9 17L11.5 11.5L17 9L2 2Z" fill="#2563eb" stroke="#fff" stroke-width="1.5" />
                  </svg>
                </div>
                <div v-else class="msg-txt">
                  <span v-html="renderTypingMd(m.typingChars ? m.typedText : m.text, m.typingChars)" /><span v-if="m.typingChars" class="ai-caret" aria-hidden="true">|</span>
                </div>

                <!-- Tiến trình các bước Agent đã tự động thực hiện -->
                <div v-if="!m.selecting && !m.typingChars && m.executed?.length && m.visibleSteps > 0" class="agent-steps">
                  <div v-for="(ex, ei) in m.executed.slice(0, m.visibleSteps)" :key="ei" class="agent-step co-seq-in">
                    <span class="step-chk">✓</span>
                    <span>{{ ex }}</span>
                  </div>
                </div>

                <!-- Bảng so sánh cấu trúc -->
                <div v-if="!m.selecting && !m.typingChars && m.showExtras && m.comparison" class="cmp-card co-seq-in">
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
                <div v-if="!m.selecting && !m.typingChars && m.showExtras && m.highlights?.length" class="hlist co-seq-in">
                  <router-link v-for="(h, hi) in m.highlights" :key="hi" :to="h.to || '/products'" class="hlcard" @click="open = false">
                    <span class="hltag">{{ h.tag }}</span>
                    <div><b>{{ h.title }}</b><small>{{ h.sub }}</small></div>
                    <em>›</em>
                  </router-link>
                </div>

                <!-- Thẻ sản phẩm + Xem nhanh / Thêm giỏ / Đặt ngay qua Agent -->
                <div v-if="!m.selecting && !m.typingChars && m.products?.length && m.visibleProducts > 0" class="plist">
                  <div v-for="p in m.products.slice(0, m.visibleProducts)" :key="p.id" class="pc-wrap co-seq-in">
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
                      <button type="button" class="btn-buy-now" :disabled="!p.stock" title="Hỏi & hỗ trợ chuẩn bị đặt hàng" @click="quickOrderProduct(p)">⚡ Đặt</button>
                    </div>
                  </div>
                </div>

                <!-- Hỏi xác nhận trước khi AI hỗ trợ điền sẵn / chuẩn bị đơn -->
                <div
                  v-if="!m.selecting && !m.typingChars && m.orderConfirm && !m.orderConfirm.decided"
                  class="agent-confirm-card co-seq-in"
                >
                  <div class="cfm-title">🤝 Bạn có muốn AI hỗ trợ điền sẵn thông tin?</div>
                  <p class="cfm-note">Bước <strong>Đặt hàng &amp; Thanh toán</strong> cuối cùng bạn sẽ tự kiểm tra và bấm xác nhận.</p>
                  <div class="cfm-acts">
                    <button type="button" class="btn btn-sm co-submit" @click="confirmOrderAssist(m, 'assist')">✓ Có, điền sẵn giúp mình</button>
                    <button type="button" class="btn btn-sm btn-outline" @click="confirmOrderAssist(m, 'cart')">+ Chỉ thêm vào giỏ</button>
                    <button type="button" class="cfm-skip" @click="confirmOrderAssist(m, 'cancel')">Để mình tự xem</button>
                  </div>
                </div>

                <!-- Thẻ Chuẩn Bị Đơn qua AI Agent (Chỉ mở khi người dùng đồng ý) -->
                <div
                  v-if="!m.selecting && !m.typingChars && (!m.orderConfirm || m.orderConfirm.decided === 'assist') && m.checkoutDraft && (m.checkoutDraft.animStage || 0) >= 1"
                  class="agent-co-card co-seq-in"
                  @focusin="skipDraftAnim(m.checkoutDraft)"
                >
                  <div class="co-head">
                    <b>⚡ Đặt hàng qua AI Agent</b>
                    <span class="co-badge">
                      {{ m.checkoutDraft.submitting ? 'Đang tạo đơn…' : ((m.checkoutDraft.animStage || 8) < 8 ? '🖱 Đang điền…' : 'Sẵn sàng chốt đơn') }}
                    </span>
                  </div>

                  <div class="co-items">
                    <div
                      v-for="(it, ii) in m.checkoutDraft.items.slice(0, m.checkoutDraft.visibleItems ?? m.checkoutDraft.items.length)"
                      :key="ii"
                      :class="['co-item', 'co-seq-in', { 'agent-focus-row': m.checkoutDraft.activeField === 'item-' + ii }]"
                    >
                      <img :src="it.image || '/images/logo-mark.png'" alt="" />
                      <div class="co-item-info">
                        <b>{{ it.name }}</b>
                        <small v-if="it.variantName">{{ it.variantName }} · </small><small>{{ vnd(it.unitPrice) }}</small>
                      </div>
                      <div class="co-qty">
                        <button type="button" @click="adjDraftQty(m.checkoutDraft, ii, -1)">−</button>
                        <span>{{ it.quantity }}</span>
                        <button type="button" @click="adjDraftQty(m.checkoutDraft, ii, 1)">+</button>
                      </div>
                    </div>
                  </div>

                  <div v-if="(m.checkoutDraft.animStage || 8) >= 2" class="co-form">
                    <input
                      v-model="m.checkoutDraft.buyerName"
                      :class="['co-inp', 'co-seq-in', { 'agent-sel': m.checkoutDraft.selField === 'buyerName', 'agent-typing-inp': m.checkoutDraft.activeField === 'buyerName' }]"
                      placeholder="Họ tên người nhận *"
                    />
                    <div v-if="(m.checkoutDraft.animStage || 8) >= 3" class="co-row2 co-seq-in">
                      <input
                        v-model="m.checkoutDraft.phone"
                        :class="['co-inp', { 'agent-sel': m.checkoutDraft.selField === 'phone', 'agent-typing-inp': m.checkoutDraft.activeField === 'phone' }]"
                        placeholder="Số điện thoại *"
                      />
                      <select
                        v-model="m.checkoutDraft.city"
                        :class="['co-inp', { 'agent-sel': m.checkoutDraft.selField === 'city', 'agent-typing-inp': m.checkoutDraft.activeField === 'city' }]"
                        @change="refreshDraftQuote(m.checkoutDraft)"
                      >
                        <option v-for="c in citiesForDraft(m.checkoutDraft)" :key="c" :value="c">{{ c }}</option>
                      </select>
                    </div>
                    <input
                      v-if="(m.checkoutDraft.animStage || 8) >= 4"
                      v-model="m.checkoutDraft.shippingAddress"
                      :class="['co-inp', 'co-seq-in', { 'agent-sel': m.checkoutDraft.selField === 'shippingAddress', 'agent-typing-inp': m.checkoutDraft.activeField === 'shippingAddress' }]"
                      placeholder="Địa chỉ nhận hàng chi tiết (Số nhà, đường, quận) *"
                    />
                    <div v-if="(m.checkoutDraft.animStage || 8) >= 5" class="co-row2 co-seq-in">
                      <input
                        v-model="m.checkoutDraft.promoCode"
                        :class="['co-inp', { 'agent-sel': m.checkoutDraft.selField === 'promoCode', 'agent-typing-inp': m.checkoutDraft.activeField === 'promoCode' }]"
                        placeholder="Mã ưu đãi (nếu có)"
                      />
                      <select
                        v-model="m.checkoutDraft.paymentMethod"
                        :class="['co-inp', { 'agent-sel': m.checkoutDraft.selField === 'paymentMethod', 'agent-typing-inp': m.checkoutDraft.activeField === 'paymentMethod' }]"
                      >
                        <option value="COD">COD (Nhận hàng trả tiền)</option>
                        <option v-if="auth.loggedIn" value="BANK_QR">Chuyển khoản VietQR</option>
                      </select>
                    </div>
                  </div>

                  <div v-if="(m.checkoutDraft.animStage || 8) >= 6" class="co-summary">
                    <div v-if="(m.checkoutDraft.summaryStage || 4) >= 1" class="co-seq-in"><span>Tạm tính:</span><b>{{ vnd(draftSubtotal(m.checkoutDraft)) }}</b></div>
                    <div v-if="(m.checkoutDraft.summaryStage || 4) >= 2 && m.checkoutDraft.bestDiscount > 0" class="co-seq-in"><span>Ưu đãi tự áp:</span><b style="color:var(--success)">-{{ vnd(m.checkoutDraft.bestDiscount) }}</b></div>
                    <div v-if="(m.checkoutDraft.summaryStage || 4) >= 3" class="co-seq-in"><span>Phí giao hàng:</span><b>{{ m.checkoutDraft.shippingFee === 0 ? 'Miễn phí' : vnd(m.checkoutDraft.shippingFee) }}</b></div>
                    <div v-if="(m.checkoutDraft.summaryStage || 4) >= 4" class="co-total co-seq-in"><span>Tổng thanh toán:</span><b>{{ vnd(draftTotal(m.checkoutDraft)) }}</b></div>
                  </div>

                  <div v-if="m.checkoutDraft.err" class="co-err">{{ m.checkoutDraft.err }}</div>

                  <div v-if="(m.checkoutDraft.animStage || 8) >= 7" class="co-foot">
                    <button
                      v-if="(m.checkoutDraft.footStage || 2) >= 1"
                      type="button"
                      class="btn btn-sm co-submit co-seq-in"
                      :disabled="!m.checkoutDraft.items.length"
                      @click="proceedToUserCheckout(m.checkoutDraft)"
                    >
                      {{ `Mở trang Thanh toán tự bấm Đặt hàng → (${vnd(draftTotal(m.checkoutDraft))})` }}
                    </button>
                    <button
                      v-if="(m.checkoutDraft.footStage || 2) >= 2"
                      type="button"
                      class="co-watch-btn co-seq-in"
                      @click="watchOrder({ draft: m.checkoutDraft })"
                    >
                      🖱 Xem Agent điền giúp thông tin sang trang Thanh toán
                    </button>
                  </div>
                </div>

                <!-- Đơn vừa được AI Agent tạo thành công -->
                <div v-if="!m.selecting && !m.typingChars && m.showExtras && m.agentOrder" class="agent-done-card co-seq-in">
                  <div class="done-head">
                    <b>✅ Đã tạo đơn {{ m.agentOrder.code }}</b>
                    <span class="badge badge-COMPLETED">{{ ORDER_STATUS[m.agentOrder.status] || m.agentOrder.status }}</span>
                  </div>
                  <ul>
                    <li v-for="(it, idx) in m.agentOrder.items" :key="idx">{{ it }}</li>
                  </ul>
                  <div class="done-meta">
                    <span>Tổng: <b>{{ vnd(m.agentOrder.total) }}</b></span>
                    <span v-if="m.agentOrder.etaFrom">Dự kiến: {{ d(m.agentOrder.etaFrom) }} – {{ d(m.agentOrder.etaTo) }}</span>
                  </div>
                  <div v-if="m.agentOrder.bank?.qrUrl" class="done-qr">
                    <img :src="m.agentOrder.bank.qrUrl" alt="VietQR" />
                    <small>Quét VietQR để thanh toán tự động · ND: <b>{{ m.agentOrder.bank.transferContent }}</b></small>
                  </div>
                  <router-link :to="auth.loggedIn ? `/orders/${m.agentOrder.code}` : `/track/${m.agentOrder.code}`" class="actbtn" @click="open = false">Theo dõi chi tiết đơn ↗</router-link>
                </div>

                <!-- Mã giảm giá -->
                <div v-if="!m.selecting && !m.typingChars && m.coupons?.length && (m.visibleCoupons || 0) > 0" class="clist">
                  <button v-for="c in m.coupons.slice(0, m.visibleCoupons)" :key="c.code" class="cp co-seq-in" @click="copy(c.code)">
                    <b>{{ c.code }}</b>
                    <small>{{ c.value }}{{ c.minOrder ? ' · đơn từ ' + vnd(c.minOrder) : '' }}{{ c.endDate ? ' · HSD ' + d(c.endDate) : '' }}</small>
                    <em>{{ copied === c.code ? 'Đã chép' : 'Chép' }}</em>
                  </button>
                </div>

                <!-- Tra cứu đơn -->
                <div v-if="!m.selecting && !m.typingChars && m.showExtras && m.order" class="ocard co-seq-in">
                  <div class="row between"><b>{{ m.order.code }}</b><span :class="['badge', 'badge-' + m.order.status]">{{ ORDER_STATUS[m.order.status] }}</span></div>
                  <small v-if="m.order.etaFrom">Dự kiến giao {{ d(m.order.etaFrom) }} – {{ d(m.order.etaTo) }}</small>
                  <small v-if="m.order.total">Tổng {{ vnd(m.order.total) }} · {{ PAY_STATUS[m.order.paymentStatus] }}</small>
                  <ul v-if="m.order.items"><li v-for="it in m.order.items" :key="it">{{ it }}</li></ul>
                  <router-link :to="auth.loggedIn ? `/orders/${m.order.code}` : `/track/${m.order.code}`" class="small" @click="open = false">Xem chi tiết →</router-link>
                </div>
                <div v-if="!m.selecting && !m.typingChars && m.showExtras && m.orders?.length" class="olist co-seq-in">
                  <button v-for="o in m.orders" :key="o.code" class="ochip" @click="ask(o.code)"><b>{{ o.code }}</b><small>{{ ORDER_STATUS[o.status] }} · {{ vnd(o.total) }}</small></button>
                </div>

                <div v-if="!m.selecting && !m.typingChars && m.showExtras && m.actions?.length" class="actrow co-seq-in">
                  <router-link v-for="(ac, ai) in m.actions" :key="ai" :to="ac.to" class="actbtn" @click="open = false">{{ ac.label }} ↗</router-link>
                </div>

                <!-- Hành động & Feedback thật -->
                <div v-if="!m.me && m.k !== 'g' && !m.selecting && !m.typingChars && m.showExtras" class="msg-actions co-seq-in">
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
            <div v-if="typing" class="msg them typing" aria-label="AI Agent đang xử lý"><i /><i /><i /></div>
          </template>
          <template v-else>
            <div v-if="!msgs.length" class="muted small hint">Nhân viên ARES sẽ trả lời ngay. Bạn có thể mô tả vấn đề bên dưới.</div>
            <div v-for="m in msgs" :key="m.id" :class="['msg', m.fromAdmin ? 'them' : 'me']">{{ m.content }}</div>
          </template>
        </div>
        <div v-if="mode === 'bot' && !typing" class="chips">
          <button v-if="currentProductId" type="button" class="chip ctx" @click="ask('Đặt mua mẫu xe đang xem')">⚡ Đặt nhanh xe này</button>
          <button v-for="c in quick" :key="c" class="chip" @click="chip(c)">{{ c }}</button>
        </div>
        <div v-if="mode === 'human' && !auth.loggedIn && !msgs.length" class="namebox"><input v-model="name" class="input" placeholder="Tên của bạn" aria-label="Tên của bạn" /></div>
        <form class="send" @submit.prevent="mode === 'bot' ? ask() : send()">
          <button v-if="mode === 'bot' && hasVoice" type="button" :class="['mic', { rec: listening }]" :title="listening ? 'Đang nghe giọng nói...' : 'Nói tiếng Việt để ra lệnh AI Agent'" @click="toggleVoice">🎤</button>
          <input v-model="text" class="input" maxlength="500" :placeholder="mode === 'bot' ? 'Ra lệnh AI: Đặt giúp Ferrari 1:24, lọc xe RC…' : 'Nhập tin nhắn…'" aria-label="Tin nhắn" />
          <button class="btn btn-sm" :disabled="!text.trim() || typing">Gửi</button>
        </form>
        <a class="call" :href="`tel:${HOTLINE.replace(/ /g, '')}`">Gọi hotline {{ HOTLINE }}</a>
      </section>
    </transition>
    <button :class="['fab', { opened: open }]" :aria-label="open ? 'Đóng AI Agent' : 'Mở ARES AI Agent'" @click="toggle">
      <transition name="ic" mode="out-in">
        <span v-if="open" key="x">✕</span>
        <span v-else key="c" class="fab-agent-ico">
          <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 2a4 4 0 0 1 4 4v1h1a3 3 0 0 1 3 3v6a4 4 0 0 1-4 4H8a4 4 0 0 1-4-4v-6a3 3 0 0 1 3-3h1V6a4 4 0 0 1 4-4z"/><circle cx="9.5" cy="13" r="1.2" fill="currentColor"/><circle cx="14.5" cy="13" r="1.2" fill="currentColor"/></svg>
          <em>Agent</em>
        </span>
      </transition>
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
import { assistantState, setBotMood, runAgentOrderWalkthrough } from '../stores/assistant'
import { executeCommands } from '../assistant/assistantAgent'
import { HOTLINE, ORDER_STATUS, PAY_STATUS, catalog, loadCatalog, toShipCity, vnd, d } from '../format'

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
const cityOptions = computed(() => catalog.options.cities?.length ? catalog.options.cities : ['TP. Hồ Chí Minh', 'Hà Nội', 'Đà Nẵng', 'Cần Thơ', 'Bình Dương', 'Đồng Nai', 'Tỉnh khác'])
const citiesForDraft = dr => {
  const opts = [...cityOptions.value]
  if (dr?.city && !opts.includes(dr.city)) opts.unshift(dr.city)
  return opts
}

const SpeechRec = typeof window !== 'undefined' && (window.SpeechRecognition || window.webkitSpeechRecognition)
const hasVoice = !!SpeechRec
let rec = null

const GREET = { k: 'g', text: 'Xin chào! Mình là **ARES AI Agent**. Mình có thể tư vấn chọn xe, lọc danh mục, săn mã giảm giá, hoặc hỏi & hỗ trợ bạn **chuẩn bị thông tin** sang trang Thanh toán *(bước thanh toán cuối cùng bạn sẽ tự kiểm tra và bấm)*!' }
const START = ['⚡ Gợi ý xe hot dưới 1tr', '🛒 Giỏ hàng của tôi', 'So sánh tỷ lệ 1:64 và 1:18', 'Flash sale hôm nay', 'Gặp nhân viên']
const bot = ref([]), quick = ref(START)
const newSid = () => 'c' + Date.now().toString(36) + Math.random().toString(36).slice(2, 8)
let sid = localStorage.getItem('chatSession') || newSid(); localStorage.setItem('chatSession', sid)
let timer, seq = 0
const KEY = 'botHistory'
const hydrateSavedMsg = m => {
  const dr = m.checkoutDraft
    ? {
        ...m.checkoutDraft,
        visibleItems: m.checkoutDraft.items?.length || 0,
        animStage: 8,
        summaryStage: 4,
        footStage: 2,
        selField: '',
        activeField: '',
        buyerName: m.checkoutDraft.buyerName || m.checkoutDraft._target?.buyerName || '',
        phone: m.checkoutDraft.phone || m.checkoutDraft._target?.phone || '',
        shippingAddress: m.checkoutDraft.shippingAddress || m.checkoutDraft._target?.shippingAddress || '',
        promoCode: m.checkoutDraft.promoCode || m.checkoutDraft._target?.promoCode || ''
      }
    : null
  return {
    ...m,
    selecting: false,
    typingChars: false,
    visibleSteps: m.executed?.length || 0,
    visibleProducts: m.products?.length || 0,
    visibleCoupons: m.coupons?.length || 0,
    showExtras: true,
    checkoutDraft: dr
  }
}
const save = () => localStorage.setItem(KEY, JSON.stringify({
  sid,
  bot: bot.value.slice(-40).map(hydrateSavedMsg),
  quick: quick.value
}))
try {
  const h = JSON.parse(localStorage.getItem(KEY) || 'null')
  if (h?.sid === sid && h.bot?.length) {
    bot.value = h.bot.map(hydrateSavedMsg)
    quick.value = h.quick || START
    seq = h.bot.length
  }
} catch {}
if (!bot.value.length) bot.value = [GREET]
if (bot.value.length <= 1) api.get(`/public/bot/${sid}`).then(r => { if (r.data.length) bot.value = [GREET, ...r.data.flatMap(l => [{ k: 'q' + l.id, me: true, text: l.question }, { k: 'a' + l.id, logId: l.id, text: l.answer, feedback: l.feedback, modelUsed: l.modelUsed, aiPowered: l.intent === 'ai-consultant', showExtras: true }])]; seq = bot.value.length }).catch(() => {})
watch(bot, save, { deep: true })

function renderMd(raw) {
  const esc = String(raw || '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;')
  return esc
    .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
    .replace(/\*(.+?)\*/g, '<em>$1</em>')
    .replace(/\n/g, '<br>')
}

function renderTypingMd(t, isTyping) {
  if (!t) return ''
  let src = String(t)
  if (isTyping) {
    if (src.endsWith('*') && !src.endsWith('**')) src = src.slice(0, -1)
    const boldCount = (src.match(/\*\*/g) || []).length
    if (boldCount % 2 === 1) src += '**'
  }
  return renderMd(src)
}

const scroll = () => nextTick(() => { if (list.value) list.value.scrollTo({ top: list.value.scrollHeight, behavior: matchMedia('(prefers-reduced-motion: reduce)').matches ? 'auto' : 'smooth' }) })
const push = m => { bot.value.push({ k: ++seq + '-' + Date.now(), ...m }); scroll() }
const wait = ms => new Promise(r => setTimeout(r, ms))

function skipDraftAnim(dr) {
  if (!dr || !dr._target || dr._skipped) return
  dr._skipped = true
  const t = dr._target
  dr.buyerName = t.buyerName
  dr.phone = t.phone
  dr.shippingAddress = t.shippingAddress
  dr.promoCode = t.promoCode
  if (t.city) dr.city = t.city
  if (t.paymentMethod) dr.paymentMethod = t.paymentMethod
  dr.selField = ''
  dr.activeField = ''
  dr.visibleItems = (dr.items || []).length
  dr.animStage = 8
  dr.summaryStage = 4
  dr.footStage = 2
}

async function typeDraftField(dr, key, value) {
  if (dr._skipped) return
  const str = String(value || '')
  dr[key] = str
  if (str) {
    dr.selField = key
    scroll()
    await wait(160)
    if (dr._skipped) return
    dr.selField = ''
    dr.activeField = key
    dr[key] = ''
    const step = Math.max(1, Math.ceil(str.length / 18))
    for (let i = step; i <= str.length; i += step) {
      if (dr._skipped) return
      dr[key] = str.slice(0, i)
      scroll()
      await wait(18)
    }
    dr[key] = str
    dr.activeField = ''
  }
}

async function animateCheckoutDraft(dr) {
  if (!dr || !dr._target || dr._skipped) return
  const t = dr._target
  dr.animStage = 1
  dr.visibleItems = 0
  scroll()
  for (let i = 1; i <= (dr.items || []).length; i++) {
    if (dr._skipped) return
    dr.visibleItems = i
    dr.activeField = 'item-' + (i - 1)
    scroll()
    await wait(130)
  }
  dr.activeField = ''
  if (dr._skipped) return

  dr.animStage = 2
  await wait(80)
  await typeDraftField(dr, 'buyerName', t.buyerName)
  if (dr._skipped) return

  dr.animStage = 3
  await wait(80)
  await typeDraftField(dr, 'phone', t.phone)
  if (dr._skipped) return
  dr.selField = 'city'
  scroll()
  await wait(140)
  dr.city = t.city
  dr.selField = ''
  if (dr._skipped) return

  dr.animStage = 4
  await wait(80)
  await typeDraftField(dr, 'shippingAddress', t.shippingAddress)
  if (dr._skipped) return

  dr.animStage = 5
  await wait(80)
  await typeDraftField(dr, 'promoCode', t.promoCode)
  if (dr._skipped) return
  dr.selField = 'paymentMethod'
  scroll()
  await wait(130)
  dr.paymentMethod = t.paymentMethod
  dr.selField = ''
  if (dr._skipped) return

  dr.animStage = 6
  for (let s = 1; s <= 4; s++) {
    if (dr._skipped) return
    dr.summaryStage = s
    scroll()
    await wait(95)
  }

  dr.animStage = 7
  dr.footStage = 1
  scroll()
  await wait(110)
  if (dr._skipped) return
  dr.footStage = 2
  scroll()
  await wait(90)
  if (dr._skipped) return
  dr.animStage = 8
}

async function pushAgentReply(m) {
  const full = String(m.text || '')
  const reduced = typeof window !== 'undefined' && window.matchMedia?.('(prefers-reduced-motion: reduce)').matches
  if (!full || reduced) {
    if (m.checkoutDraft) skipDraftAnim(m.checkoutDraft)
    push({
      ...m,
      selecting: false,
      typingChars: false,
      visibleSteps: m.executed?.length || 0,
      visibleProducts: m.products?.length || 0,
      visibleCoupons: m.coupons?.length || 0,
      showExtras: true
    })
    return bot.value[bot.value.length - 1]
  }
  const cleanPreview = full.replace(/\*\*/g, '').replace(/\*/g, '').replace(/\n+/g, ' ').slice(0, 68)
  const entry = {
    k: ++seq + '-' + Date.now(),
    ...m,
    selecting: true,
    selectPreview: cleanPreview + (full.length > 68 ? '…' : ''),
    typingChars: false,
    typedText: '',
    visibleSteps: 0,
    visibleProducts: 0,
    visibleCoupons: 0,
    showExtras: false
  }
  bot.value.push(entry)
  const target = bot.value[bot.value.length - 1]
  scroll()
  await wait(480)
  target.selecting = false
  target.typingChars = true
  const step = Math.max(1, Math.ceil(full.length / 55))
  for (let i = step; i < full.length; i += step) {
    target.typedText = full.slice(0, i)
    scroll()
    await wait(14)
  }
  target.typedText = full
  target.typingChars = false
  scroll()

  if (target.executed?.length) {
    for (let i = 1; i <= target.executed.length; i++) {
      target.visibleSteps = i
      scroll()
      await wait(85)
    }
  }
  if (target.products?.length) {
    for (let i = 1; i <= target.products.length; i++) {
      target.visibleProducts = i
      scroll()
      await wait(95)
    }
  }
  if (target.coupons?.length) {
    for (let i = 1; i <= target.coupons.length; i++) {
      target.visibleCoupons = i
      scroll()
      await wait(85)
    }
  }
  if (target.checkoutDraft && (!target.orderConfirm || target.orderConfirm.decided === 'assist')) {
    await animateCheckoutDraft(target.checkoutDraft)
  }
  target.showExtras = true
  scroll()
  return target
}

function watchOrder(opts = {}) {
  if (opts?.draft) skipDraftAnim(opts.draft)
  runAgentOrderWalkthrough({ router, cart, auth, toast, ...opts })
}

const draftSubtotal = dr => (dr.items || []).reduce((s, it) => s + Number(it.unitPrice || 0) * Number(it.quantity || 1), 0)
const draftTotal = dr => Math.max(0, draftSubtotal(dr) - Number(dr.bestDiscount || 0) + Number(dr.shippingFee || 0))

async function refreshDraftQuote(dr) {
  const sub = draftSubtotal(dr)
  try {
    const { data } = await api.get('/shipping/quote', { params: { city: dr.city, amount: Math.max(0, sub - (dr.bestDiscount || 0)) } })
    dr.shippingFee = Number(data.fee || 0)
  } catch {
    dr.shippingFee = sub >= 500000 ? 0 : 30000
  }
}

async function adjDraftQty(dr, idx, delta) {
  const it = dr.items[idx]
  if (!it) return
  const next = it.quantity + delta
  if (next <= 0) dr.items.splice(idx, 1)
  else it.quantity = Math.min(it.stock || 20, next)
  await refreshDraftQuote(dr)
}

async function buildCheckoutDraft(cmd = {}) {
  loadCatalog()
  const items = []
  if (cmd.product?.id) {
    items.push({
      productId: cmd.product.id,
      variantId: cmd.product.variantId || null,
      variantName: cmd.product.variantName || '',
      name: cmd.product.name,
      image: cmd.product.image,
      unitPrice: cmd.product.price,
      quantity: Math.max(1, Number(cmd.quantity || 1)),
      stock: cmd.product.stock || 99
    })
  } else if (cart.checkoutItems.length) {
    cart.checkoutItems.forEach(ci => {
      if (!ci.isBundle) {
        items.push({
          productId: ci.productId,
          variantId: ci.variantId || null,
          variantName: ci.variantName || '',
          name: ci.name,
          image: ci.image,
          unitPrice: ci.unitPrice,
          quantity: ci.quantity,
          stock: ci.stock || 99
        })
      }
    })
  }
  const sub = items.reduce((s, x) => s + Number(x.unitPrice || 0) * Number(x.quantity || 1), 0)
  let pre = {}
  try {
    pre = (await api.get(`/public/bot/${sid}/agent-prefill`, { params: { subtotal: sub } })).data || {}
  } catch {}
  const parsed = cmd.parsed || {}
  const rawCity = parsed.city || pre.city || ''
  const matchedCity = toShipCity(rawCity, cityOptions.value) || rawCity || cityOptions.value[0] || 'TP. Hồ Chí Minh'
  const initName = parsed.buyerName || pre.buyerName || ''
  const initPhone = parsed.phone || pre.phone || ''
  const initAddr = parsed.shippingAddress || pre.shippingAddress || ''
  const initPromo = pre.bestPromoCode || ''
  const initPay = auth.loggedIn ? (parsed.paymentMethod || 'COD') : 'COD'
  const draft = {
    items,
    visibleItems: 0,
    buyerName: '',
    phone: '',
    email: parsed.email || pre.email || '',
    shippingAddress: '',
    city: matchedCity,
    promoCode: '',
    bestDiscount: Number(pre.bestDiscount || 0),
    paymentMethod: initPay,
    shippingFee: sub >= (pre.freeShipFrom || 500000) ? 0 : 25000,
    submitting: false,
    err: '',
    autoSubmit: !!parsed.autoSubmit,
    animStage: 0,
    summaryStage: 0,
    footStage: 0,
    selField: '',
    activeField: '',
    _skipped: false,
    _target: {
      buyerName: initName,
      phone: initPhone,
      shippingAddress: initAddr,
      promoCode: initPromo,
      city: matchedCity,
      paymentMethod: initPay
    }
  }
  await refreshDraftQuote(draft)
  return draft
}

async function confirmOrderAssist(msg, choice) {
  if (!msg.orderConfirm) return
  msg.orderConfirm.decided = choice
  if (choice === 'cart') {
    const p = msg.orderConfirm.product
    if (p) addProduct(p)
    await pushAgentReply({
      text: p ? `Đã thêm **${p.name}** vào giỏ hàng để bạn tự kiểm tra và đặt đơn khi sẵn sàng nhé.` : 'Giỏ hàng của bạn đã sẵn sàng, bạn có thể vào Giỏ hàng để tự thanh toán bất cứ lúc nào.',
      actions: [{ label: 'Mở giỏ hàng', to: '/cart' }],
      aiPowered: true,
      modelUsed: 'ARES Shopping Agent'
    })
    return
  }
  if (choice === 'cancel') {
    await pushAgentReply({
      text: 'Okie nhé! Bạn cứ xem thêm thông tin, khi nào cần hỗ trợ chuẩn bị đơn cứ nhắn mình.',
      aiPowered: true,
      modelUsed: 'ARES Shopping Agent'
    })
    return
  }
  if (choice === 'assist') {
    if (!msg.checkoutDraft) {
      msg.checkoutDraft = await buildCheckoutDraft(msg.orderConfirm.product ? { product: msg.orderConfirm.product, quantity: 1 } : {})
    }
    if (msg.checkoutDraft) {
      await animateCheckoutDraft(msg.checkoutDraft)
      scroll()
    }
  }
}

function proceedToUserCheckout(dr) {
  if (!dr) return
  skipDraftAnim(dr)
  ;(dr.items || []).forEach(it => {
    const k = `${it.productId}|${it.variantId || ''}`
    if (!cart.items.some(ci => ci.key === k)) {
      cart.add({
        productId: it.productId,
        variantId: it.variantId || null,
        variantName: it.variantName || '',
        name: it.name,
        image: it.image,
        unitPrice: it.unitPrice,
        quantity: it.quantity || 1,
        stock: it.stock || 99
      })
    }
  })
  open.value = false
  router.push('/checkout')
  toast('Đã chuẩn bị sản phẩm sang trang Thanh toán. Mời bạn tự kiểm tra và bấm Đặt hàng!')
}

async function quickOrderProduct(p) {
  if (!p?.stock) return
  await pushAgentReply({
    text: `Mình tìm thấy **${p.name}** (${vnd(p.price)}). Bạn có muốn mình **hỗ trợ điền sẵn thông tin giao hàng** không? *(AI không thể tự đặt/thanh toán — bước cuối bạn cần tự bấm nhé)*`,
    orderConfirm: { product: p, decided: null },
    aiPowered: true,
    modelUsed: 'ARES Shopping Agent'
  })
}

async function checkBestPromo() {
  const sub = cart.subtotal || 500000
  try {
    const { data } = await api.get(`/public/bot/${sid}/agent-prefill`, { params: { subtotal: sub } })
    if (data.bestPromoCode) {
      toast(`Mã tốt nhất cho đơn hiện tại: ${data.bestPromoCode} (giảm ${vnd(data.bestDiscount)})`)
    } else {
      toast('Đơn hàng sẽ tự áp ưu đãi tốt nhất ở bước thanh toán')
    }
  } catch {}
}

async function ask(q) {
  q = (q ?? text.value).trim(); if (!q || typing.value) return; text.value = ''; push({ me: true, text: q })
  typing.value = true; setBotMood('think'); scroll(); const t0 = Date.now()
  let pendingDraft = null
  try {
    const { data } = await api.post(`/public/bot/${sid}`, { text: q, productId: currentProductId.value, page: route.path })
    await wait(Math.max(0, Math.min(480, 180 + (data.text?.length || 0) * 1.5) - (Date.now() - t0)))
    let executed = []
    if (data.commands?.length) {
      executed = await executeCommands(data.commands, {
        router, cart, prefs, toast,
        onPromoCheck: checkBestPromo,
        onCheckout: async cmd => {
          pendingDraft = await buildCheckoutDraft(cmd)
        }
      })
    } else {
      setBotMood('happy', 1800)
    }
    const confirmPrompt = pendingDraft && pendingDraft.items.length
      ? { product: pendingDraft.items[0] ? { id: pendingDraft.items[0].productId, name: pendingDraft.items[0].name, price: pendingDraft.items[0].unitPrice, image: pendingDraft.items[0].image, stock: pendingDraft.items[0].stock } : null, decided: null }
      : null
    const m = {
      logId: data.id,
      text: confirmPrompt
        ? `${data.text || 'Mình đã chuẩn bị sẵn danh sách cho bạn.'}\nBạn có muốn mình **hỗ trợ điền sẵn thông tin** trước khi bạn tự bấm Thanh toán không?`
        : data.text,
      products: data.products,
      coupons: data.coupons,
      order: data.order,
      handoff: data.handoff,
      comparison: data.comparison,
      highlights: data.highlights,
      actions: data.actions,
      executed,
      orderConfirm: confirmPrompt,
      checkoutDraft: pendingDraft && pendingDraft.items.length ? pendingDraft : null,
      aiPowered: !!data.aiPowered,
      modelUsed: data.modelUsed,
      feedback: null
    }
    if (data.askOrder && auth.loggedIn) { try { m.orders = (await api.get('/account/orders')).data.slice(0, 4) } catch {} }
    typing.value = false
    await pushAgentReply(m)
    const serverQuick = data.quick?.length ? data.quick : START
    quick.value = serverQuick.filter(x => !String(x).includes('Theo dõi'))
  } catch (e) { setBotMood('idle'); typing.value = false; await pushAgentReply({ text: 'Có lỗi kết nối (' + errMsg(e) + '). Thử lại hoặc gọi hotline nhé.', handoff: true }) }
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
async function chip(c) {
  if (c === 'Gặp nhân viên') { push({ me: true, text: c }); return handoff() }
  if (c === '⚡ Gợi ý xe hot dưới 1tr' || c === '⚡ Đặt nhanh xe dưới 1tr') return ask('Gợi ý giúp mình mẫu xe hot dưới 1 triệu')
  if (c === '🛒 Giỏ hàng của tôi' || c === '🛒 Thanh toán giỏ hàng') {
    if (!cart.checkoutItems.length) return ask('Gợi ý giúp mình 1 mẫu xe bán chạy')
    const draft = await buildCheckoutDraft({})
    return pushAgentReply({
      text: `Bạn đang có **${cart.checkoutItems.length} mẫu xe** trong giỏ. Bạn có muốn mình hỗ trợ **điền sẵn thông tin** trước khi bạn tự sang trang Thanh toán bấm Đặt hàng không?`,
      orderConfirm: { decided: null },
      checkoutDraft: draft,
      aiPowered: true,
      modelUsed: 'ARES Shopping Agent'
    })
  }
  if (LINKS[c]) { open.value = false; return router.push(LINKS[c]) }
  ask(c)
}
async function copy(code) { try { await navigator.clipboard.writeText(code) } catch {} copied.value = code; setTimeout(() => (copied.value = ''), 1500) }
async function handoff() {
  busy.value = true
  try {
    const { data } = await api.post(`/public/bot/${sid}/handoff`, { name: name.value || auth.user?.fullName })
    if (data.mode === 'ticket') await pushAgentReply({ text: `Đã tạo phiếu hỗ trợ ${data.ticket} kèm nội dung trò chuyện. Nhân viên sẽ phản hồi trong giờ làm việc (8:00–22:00).`, ticket: data.ticket })
    else { mode.value = 'human'; await poll(true) }
  } catch (e) { await pushAgentReply({ text: errMsg(e) }) } finally { busy.value = false; scroll() }
}
function reset() { bot.value = [GREET]; quick.value = START; sid = newSid(); localStorage.setItem('chatSession', sid); msgs.value = []; save() }

const lastId = () => msgs.value.length ? msgs.value[msgs.value.length - 1].id : 0
async function poll(force = false) {
  if (!force && (document.hidden || (!open.value && mode.value !== 'human'))) return
  try {
    const { data } = await api.get(`/chat/${sid}`, { params: { after: lastId() }, cache: false })
    if (data.length) { msgs.value.push(...data); if (data.some(m => m.fromAdmin)) { if (!open.value) unread.value = true; mode.value = 'human' } scroll() }
  } catch {}
}
async function send() {
  if (!text.value.trim()) return
  try { await api.post(`/chat/${sid}`, { content: text.value, customerName: name.value }); text.value = ''; await poll(true) } catch (e) { msgs.value.push({ id: Date.now(), fromAdmin: true, content: 'Không gửi được: ' + errMsg(e) }) }
}
const toggle = () => { open.value = !open.value; unread.value = false; scroll() }
const openEv = e => { if (!open.value) toggle(); if (e?.detail === 'human') handoff() }
const onAskAi = e => { if (!open.value) open.value = true; mode.value = 'bot'; if (e?.detail?.prompt) nextTick(() => ask(e.detail.prompt)) }

onMounted(() => {
  timer = setInterval(() => poll(false), 6000)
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
.chat { position: fixed; right: 20px; bottom: 20px; z-index: 110; transition: bottom .2s ease; }
:global(body:has(.buybar)) .chat { bottom: 88px; }
.fab { width: 62px; height: 62px; border-radius: 50%; border: 2px solid rgba(255,255,255,.3); background: linear-gradient(135deg, var(--primary) 0%, #991b1b 100%); color: #fff; font-size: 1.3rem; cursor: pointer; box-shadow: 0 12px 30px rgba(110,28,36,.4); position: relative; display: grid; place-items: center; transition: transform .2s cubic-bezier(.22,1,.36,1), background .2s ease-out; }
.fab:hover { transform: translateY(-2px) scale(1.04); }
.fab:active { transform: scale(.9); } .fab.opened { background: #111; }
.fab-agent-ico { display: flex; flex-direction: column; align-items: center; gap: 1px; line-height: 1; }
.fab-agent-ico em { font-style: normal; font-size: .56rem; font-weight: 800; letter-spacing: .06em; text-transform: uppercase; }
.dot { position: absolute; top: 4px; right: 4px; width: 12px; height: 12px; border-radius: 50%; background: var(--danger); animation: pop .3s ease-out; }
.box { position: absolute; right: 0; bottom: 74px; width: min(430px, calc(100vw - 24px)); height: min(670px, calc(100vh - 110px)); background: var(--surface); color: var(--text); border: 1px solid var(--border); overflow: hidden; box-shadow: 0 24px 60px -16px rgba(0,0,0,.4); display: flex; flex-direction: column; transform-origin: bottom right; border-radius: 14px; transition: width .2s ease; }
.box.wide { width: min(620px, calc(100vw - 24px)); }
.head { display: flex; align-items: center; gap: 8px; background: #111; color: #fff; padding: 12px 14px; border-bottom: 3px solid var(--primary); }
.av { position: relative; width: 34px; height: 34px; flex-shrink: 0; display: grid; place-items: center; background: var(--primary); font: 700 .86rem 'Oswald', sans-serif; border-radius: 8px; }
.av i { position: absolute; right: -2px; bottom: -2px; width: 10px; height: 10px; border-radius: 50%; background: #777; border: 2px solid #111; } .av i.on { background: #2ecc71; }
.head > div { flex: 1; min-width: 0; } .head b { display: block; font-family: 'Oswald', sans-serif; letter-spacing: .03em; } .head small { color: #bbb; font-size: .72rem; display: block; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.hb { background: none; border: 1px solid #555; color: #fff; padding: 4px 8px; font: 600 .74rem inherit; font-family: inherit; cursor: pointer; border-radius: 4px; }
.hb-follow { border-color: rgba(251,191,36,.6); color: #fde68a; background: rgba(251,191,36,.12); }
.hb-follow:hover { background: rgba(251,191,36,.24); color: #fff; }
.x { background: none; border: none; color: #fff; font-size: 1.1rem; cursor: pointer; width: 32px; height: 32px; }
.msgs { flex: 1; min-height: 0; overflow-y: auto; padding: 12px; display: flex; flex-direction: column; gap: 9px; overscroll-behavior: contain; }
.msgs > span { display: contents; }
.hint { text-align: center; margin-top: 30px; }
.msg { max-width: 92%; padding: 9px 12px; font-size: .88rem; line-height: 1.5; display: flex; flex-direction: column; gap: 7px; border-radius: 10px; }
.me { align-self: flex-end; background: var(--primary); color: #fff; } .them { align-self: flex-start; background: var(--bg-2); color: var(--text); }
.msg-txt { white-space: normal; word-break: break-word; }
.ai-select-sweep { position: relative; display: flex; align-items: center; gap: 6px; padding: 5px 8px; border-radius: 6px; overflow: hidden; border: 1px dashed rgba(37,99,235,.55); background: rgba(37,99,235,.08); }
.ai-sweep-hl { flex: 1; position: relative; font-size: .82rem; font-weight: 600; color: var(--text); background: linear-gradient(90deg, rgba(37,99,235,.42), rgba(37,99,235,.28)); background-size: 0% 100%; background-repeat: no-repeat; animation: cw-sweep .54s cubic-bezier(.22,1,.36,1) forwards; padding: 2px 5px; border-radius: 3px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.ai-mini-cursor { position: relative; animation: cw-cursor-sweep .54s cubic-bezier(.22,1,.36,1) forwards; flex-shrink: 0; }
.ai-caret { display: inline-block; margin-left: 1px; font-weight: 700; color: var(--primary); animation: cw-caret .6s infinite; }
@keyframes cw-sweep { from { background-size: 0% 100%; } to { background-size: 100% 100%; } }
@keyframes cw-cursor-sweep { from { transform: translateX(-140px); opacity: .75; } to { transform: translateX(0); opacity: 1; } }
@keyframes cw-caret { 0%, 49% { opacity: 1; } 50%, 100% { opacity: 0; } }
.ai-badge { font-size: .68rem; font-weight: 700; color: var(--primary); text-transform: uppercase; letter-spacing: .04em; }
.agent-steps { display: flex; flex-direction: column; gap: 4px; background: color-mix(in srgb, var(--primary) 6%, var(--surface)); border-left: 3px solid var(--primary); padding: 6px 9px; border-radius: 6px; }
.agent-step { display: flex; align-items: center; gap: 6px; font-size: .74rem; font-weight: 600; color: var(--text); }
.step-chk { width: 16px; height: 16px; border-radius: 50%; background: #16a34a; color: #fff; font-size: .64rem; display: grid; place-items: center; flex-shrink: 0; }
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
.pc-wrap { display: flex; flex-direction: column; align-items: stretch; gap: 6px; background: var(--surface); padding: 7px 8px; border: 1px solid var(--border); border-radius: 8px; }
.pc { width: 100%; min-width: 0; display: flex; gap: 8px; align-items: center; color: var(--text); text-decoration: none; }
.pc img { width: 48px; height: 36px; object-fit: cover; flex-shrink: 0; border-radius: 4px; } .pc span { flex: 1; min-width: 0; display: flex; flex-direction: column; } .pc b { font-size: .78rem; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; } .pc small, .cp small, .ochip small, .ocard small { color: var(--muted); font-size: .7rem; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.pc-acts { display: flex; flex-wrap: wrap; justify-content: flex-end; gap: 5px; }
.pc-acts button { border: 1px solid var(--border); background: var(--bg); color: var(--text); padding: 4px 6px; border-radius: 6px; font-size: .7rem; font-weight: 700; cursor: pointer; }
.pc-acts button:hover:not(:disabled) { border-color: var(--primary); color: var(--primary); }
.pc-acts button.btn-buy-now { background: var(--primary); border-color: var(--primary); color: #fff; }
.pc-acts button.btn-buy-now:hover:not(:disabled) { filter: brightness(1.08); color: #fff; }
.pc-acts button.btn-follow-mini { border-color: color-mix(in srgb, var(--primary) 55%, var(--border)); background: var(--bronze-soft); color: var(--primary); }
.pc-acts button:disabled { opacity: .45; cursor: not-allowed; }
.agent-co-card, .agent-done-card { background: var(--surface); border: 1.5px solid var(--primary); border-radius: 10px; padding: 10px; display: flex; flex-direction: column; gap: 8px; }
.co-head, .done-head { display: flex; justify-content: space-between; align-items: center; gap: 6px; font-size: .8rem; }
.co-head b { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.co-badge { font-size: .66rem; font-weight: 700; padding: 3px 8px; border-radius: 99px; background: var(--bronze-soft); color: var(--primary); white-space: nowrap; flex-shrink: 0; }
.co-items { display: flex; flex-direction: column; gap: 6px; }
.co-item { display: flex; align-items: center; gap: 8px; background: var(--bg-2); padding: 5px 7px; border-radius: 6px; transition: box-shadow .18s ease, border-color .18s ease; }
.co-item.agent-focus-row { box-shadow: 0 0 0 2px var(--primary); }
.co-seq-in { animation: co-seq-enter .24s cubic-bezier(.22,1,.36,1) both; }
@keyframes co-seq-enter { from { opacity: 0; transform: translateY(6px) scale(.985); } to { opacity: 1; transform: translateY(0) scale(1); } }
.co-inp.agent-sel { background: color-mix(in srgb, #2563eb 24%, var(--input, var(--surface))) !important; border-color: #2563eb !important; box-shadow: 0 0 0 2px rgba(37,99,235,.22); }
.co-inp.agent-typing-inp { border-color: var(--primary) !important; box-shadow: 0 0 0 2px color-mix(in srgb, var(--primary) 24%, transparent); }
.co-item img { width: 38px; height: 28px; object-fit: cover; border-radius: 4px; }
.co-item-info { flex: 1; min-width: 0; }
.co-item-info b { display: block; font-size: .75rem; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.co-item-info small { color: var(--muted); font-size: .68rem; }
.co-qty { display: inline-flex; align-items: center; gap: 5px; font-size: .76rem; font-weight: 700; }
.co-qty button { width: 20px; height: 20px; border: 1px solid var(--border); background: var(--surface); color: var(--text); border-radius: 4px; cursor: pointer; }
.co-form { display: flex; flex-direction: column; gap: 5px; }
.co-row2 { display: grid; grid-template-columns: 1fr 1fr; gap: 5px; }
.co-inp { width: 100%; padding: 6px 8px; border: 1px solid var(--border); border-radius: 6px; background: var(--input, var(--bg)); color: var(--input-text, var(--text)); font: 500 .76rem inherit; }
.co-inp option { background: var(--surface); color: var(--text); }
.co-summary { border-top: 1px dashed var(--border); padding-top: 6px; font-size: .75rem; display: flex; flex-direction: column; gap: 3px; }
.co-summary > div { display: flex; justify-content: space-between; }
.co-total { font-size: .84rem; color: var(--primary); padding-top: 3px; border-top: 1px solid var(--border); }
.co-err { background: color-mix(in srgb, #ef4444 14%, var(--surface)); color: #ef4444; border: 1px solid color-mix(in srgb, #ef4444 35%, transparent); font-size: .74rem; padding: 5px 8px; border-radius: 6px; }
.co-foot { display: flex; flex-direction: column; gap: 6px; }
.agent-confirm-card { background: var(--surface); border: 1.5px solid var(--primary); border-radius: 10px; padding: 10px; display: flex; flex-direction: column; gap: 7px; }
.cfm-title { font-size: .82rem; font-weight: 700; color: var(--text); }
.cfm-note { margin: 0; font-size: .74rem; line-height: 1.45; color: var(--text-2); }
.cfm-acts { display: flex; flex-wrap: wrap; gap: 6px; }
.cfm-acts .co-submit { flex: 1 1 100%; }
.cfm-acts .btn-outline { flex: 1 1 auto; font-size: .73rem; padding: 6px 8px; }
.cfm-skip { background: none; border: 1px solid var(--border); color: var(--muted); border-radius: 6px; padding: 5px 9px; font: 600 .72rem inherit; cursor: pointer; }
.cfm-skip:hover { color: var(--text); border-color: var(--text); }
.co-submit { width: 100%; font-weight: 700; border-radius: 7px; }
.co-watch-btn { width: 100%; padding: 7px 10px; border-radius: 7px; border: 1px solid var(--primary); background: var(--bronze-soft); color: var(--primary); font: 700 .74rem inherit; cursor: pointer; transition: background .16s ease, color .16s ease; }
.co-watch-btn:hover:not(:disabled) { background: var(--primary); color: #fff; }
.co-watch-btn:disabled { opacity: .5; cursor: not-allowed; }
.agent-done-card ul { margin: 0; padding-left: 16px; font-size: .78rem; }
.done-meta { display: flex; justify-content: space-between; font-size: .76rem; color: var(--text-2); }
.done-qr { display: flex; align-items: center; gap: 8px; background: var(--bg-2); padding: 6px; border-radius: 6px; }
.done-qr img { width: 72px; height: 72px; object-fit: contain; background: #fff; border-radius: 4px; }
.done-qr small { font-size: .7rem; color: var(--text-2); }
.actrow { display: flex; gap: 6px; flex-wrap: wrap; }
.actbtn { font-size: .75rem; font-weight: 700; padding: 5px 10px; border-radius: 6px; background: var(--primary); color: #fff; text-decoration: none; display: inline-block; text-align: center; }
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
.chip { flex-shrink: 0; border: 1px solid var(--primary); background: transparent; color: var(--text); padding: 5px 10px; font: 600 .75rem inherit; font-family: inherit; cursor: pointer; white-space: nowrap; border-radius: 99px; transition: transform .12s, background-color .15s; }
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
@media (max-width: 899px) { :global(body:has(.mbar, .buybar)) .chat { bottom: calc(140px + env(safe-area-inset-bottom)); } .chat { right: 14px; bottom: calc(72px + env(safe-area-inset-bottom)); } .fab { width: 52px; height: 52px; } .box, .box.wide { position: fixed; left: 8px; right: 8px; width: auto; bottom: calc(132px + env(safe-area-inset-bottom)); height: calc(100vh - 210px); max-height: 620px; } }
@media (prefers-reduced-motion: reduce) { .cw-enter-active, .cw-leave-active, .msg-enter-active, .ic-enter-active, .ic-leave-active { transition: none; } .typing i, .dot, .mic.rec { animation: none; } }
</style>
