<template>
  <main class="ares-paper" :class="{ 'paper-still': visitorEffectsPaused }">
    <header class="paper-masthead">
      <router-link to="/" class="paper-brand" aria-label="Về trang chủ ARES">ARES <small>CARSHOWROOM</small></router-link>
      <div class="paper-name"><strong>BÁO ARES</strong><small>Tạp chí ô tô & sưu tầm</small></div>
      <nav aria-label="Báo ARES">
        <a href="#so-moi">Số mới</a><a href="#chuyen-muc">Chuyên mục</a>
        <a href="#kho-so">Kho số</a><a href="#bai-da-luu">Bài đã lưu</a>
        <button type="button" aria-label="Tìm bài viết" :aria-expanded="searchOpen" @click="toggleSearch">⌕</button>
      </nav>
    </header>
    <form v-if="searchOpen" class="paper-search" role="search" @submit.prevent="goToArticles">
      <label for="paper-query">Tìm bài viết</label>
      <input id="paper-query" ref="searchInput" v-model="query" type="search" placeholder="Tên xe, chủ đề, tác giả…">
      <button class="paper-button">Tìm</button>
    </form>

    <section class="paper-hero" aria-labelledby="paper-title">
      <div class="paper-hero-copy">
        <h1 id="paper-title">ĐỪNG<br>CHỚP<br>MẮT.</h1>
        <p>Chuyện xe, mô hình<br>và văn hóa sưu tầm</p>
      </div>
      <div class="paper-hero-art">
        <img src="/images/journal/reference-hero.jpg" alt="Chiếc coupe xanh nhìn qua ô cắt hình bích">
      </div>
      <button v-if="lead" type="button" class="paper-pull" :class="{ 'paper-pull-away': openingLead }" :style="{ '--pull': pullDistance + 'px' }"
        @pointerdown="startPull" @pointermove="movePull" @pointerup="finishPull" @pointercancel="cancelPull"
        @click="activatePull">
        <span class="paper-ace" aria-hidden="true">A<br>♠</span>
        <span>Rút lá Át<br>để đọc</span>
      </button>
    </section>

    <div v-if="loading || error || !lead" class="paper-status" role="status">
      <span>{{ loading ? 'Đang mở số báo…' : error || 'Chưa có bài viết được phát hành.' }}</span>
      <button v-if="error" class="paper-button" @click="load">Thử lại</button>
    </div>

    <section v-if="lead" id="so-moi" class="paper-lead paper-tear">
      <article>
        <p class="paper-kicker">Bài đặc sắc</p>
        <h2><router-link :to="journalLink(lead)">{{ lead.title }}</router-link></h2>
        <p class="paper-deck">{{ lead.excerpt }}</p>
        <p class="paper-time">{{ lead.authorName }} · {{ lead.readingMinutes }} phút đọc</p>
        <router-link :to="journalLink(lead)" :aria-label="lead.title">
          <img class="paper-lead-image" :src="lead.coverImage || journalCover" alt="" @error="repairJournalCover">
        </router-link>
      </article>
      <article v-if="side" class="paper-sidebar">
        <p class="paper-kicker">{{ journalCategories[side.category] }}</p>
        <h3><router-link :to="journalLink(side)">{{ side.title }}</router-link></h3>
        <router-link :to="journalLink(side)" :aria-label="side.title">
          <img :src="side.coverImage || journalCover" alt="" loading="lazy" @error="repairJournalCover">
        </router-link>
        <p>{{ side.excerpt }}</p><p class="paper-time">{{ side.readingMinutes }} phút đọc</p>
      </article>
    </section>

    <section class="paper-index paper-tear">
      <div id="chuyen-muc">
        <h2>Chuyên mục</h2>
        <div class="paper-filters" aria-label="Lọc bài viết">
          <button type="button" :aria-pressed="category === ''" @click="category = ''">Tất cả</button>
          <button v-for="key in categories" :key="key" type="button" :aria-pressed="category === key" @click="category = key">{{ journalCategories[key] }}</button>
        </div>
        <p v-if="currentIssue !== null" class="paper-filter-note">
          Đang xem Số {{ issueLabel(currentIssue) }}
          <button type="button" @click="currentIssue = null">Xem mọi số</button>
        </p>
        <p v-if="!filtered.length && !loading">Không có bài viết phù hợp.</p>
        <div class="paper-stories">
          <article v-for="article in visibleStories.slice(0, visibleCount)" :key="article.id">
            <router-link :to="journalLink(article)" :aria-label="article.title">
              <img :src="article.coverImage || journalCover" alt="" loading="lazy" @error="repairJournalCover">
            </router-link>
            <p class="paper-kicker">{{ journalCategories[article.category] || article.category }}</p>
            <h3><router-link :to="journalLink(article)">{{ article.title }}</router-link></h3>
            <p>{{ article.excerpt }}</p><p class="paper-time">{{ article.readingMinutes }} phút đọc</p>
          </article>
        </div>
        <button v-if="visibleStories.length > visibleCount" class="paper-button paper-outline" @click="visibleCount += 6">Xem thêm bài</button>
      </div>
      <aside id="kho-so" class="paper-sidebar">
        <h2>Kho số</h2>
        <p v-if="!issues.length">Các số báo sẽ xuất hiện tại đây sau khi phát hành.</p>
        <button v-for="issue in issues" :key="issue.number" type="button" class="paper-issue" :aria-pressed="currentIssue === issue.number" @click="selectIssue(issue.number)">
          <span class="paper-issue-cover"><b>ARES</b><img :src="issue.article.coverImage || journalCover" alt="" loading="lazy" @error="repairJournalCover"></span>
          <span><b>Số {{ issueLabel(issue.number) }}</b><small>{{ issue.count }} bài · {{ issueDate(issue.article) }}</small></span>
        </button>
      </aside>
    </section>

    <section class="paper-notebook paper-tear" aria-labelledby="notebook-title">
      <div>
        <h2 id="notebook-title">Sổ tay độc giả</h2>
        <p>Rút một lá để tìm câu chuyện, kiến thức hoặc mẹo chăm sóc mô hình.</p>
        <div class="paper-deck-stack" aria-hidden="true"><span>A<br>♠</span><img src="/images/journal/reference-hero.jpg" alt=""><span class="paper-card-corner">A<br>♠</span></div>
        <button class="paper-button" :disabled="!articles.length" @click="draw">Rút một bài</button>
      </div>
      <div class="paper-draw-slot" aria-live="polite">
        <Transition name="paper-deal" mode="out-in">
          <article v-if="drawn" :key="drawKey" class="paper-drawn">
            <button class="paper-save" type="button" :aria-pressed="isSaved(drawn)" :aria-label="isSaved(drawn) ? 'Bỏ lưu bài' : 'Lưu bài'" @click="toggleSaved(drawn)">{{ isSaved(drawn) ? '◆' : '◇' }}</button>
            <img :src="drawn.coverImage || journalCover" alt="" loading="lazy" @error="repairJournalCover">
            <h3>{{ drawn.title }}</h3>
            <p>{{ drawn.excerpt }}</p>
            <div class="paper-slip-foot"><span class="paper-time">{{ drawn.readingMinutes }} phút đọc</span><router-link :to="journalLink(drawn)">Đọc bài →</router-link></div>
          </article>
        </Transition>
      </div>
      <aside id="bai-da-luu" class="paper-pocket">
        <h2>Bài đã lưu</h2>
        <p v-if="!saved.length">Những bài bạn đánh dấu sẽ nằm trong túi giấy này.</p>
        <div v-for="article in shownSaved" :key="article.id" class="paper-bookmark">
          <img :src="article.coverImage || journalCover" alt="" loading="lazy" @error="repairJournalCover">
          <router-link :to="journalLink(article)">{{ article.title }}</router-link>
          <button type="button" :aria-label="'Bỏ lưu ' + article.title" @click="toggleSaved(article)">×</button>
        </div>
        <button v-if="saved.length > 2" class="paper-button paper-outline" :aria-expanded="allSaved" @click="allSaved = !allSaved">{{ allSaved ? 'Thu gọn' : 'Mở sổ tay →' }}</button>
      </aside>
    </section>
    <footer class="paper-footer"><router-link to="/" class="paper-brand">ARES <small>CARSHOWROOM</small></router-link><span class="paper-name"><strong>BÁO ARES</strong><small>Tạp chí ô tô & sưu tầm</small></span><nav aria-label="Cuối trang"><a href="#so-moi">Số mới</a><a href="#chuyen-muc">Chuyên mục</a><a href="#kho-so">Kho số</a><a href="#bai-da-luu">Bài đã lưu</a></nav></footer>
  </main>
</template>

<script setup>
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import api from '../api'
import { journalCategories, journalCover, journalLink, repairJournalCover, useJournalBookmarks } from '../journal'
import { visitorEffectsPaused } from '../stores/theme'
import '../journal.css'

const router = useRouter()
const { bookmarks, isSaved, toggleSaved } = useJournalBookmarks()
const articles = ref([])
const loading = ref(true), error = ref('')
const category = ref(''), query = ref(''), currentIssue = ref(null)
const searchOpen = ref(false), searchInput = ref(null), visibleCount = ref(3)
const allSaved = ref(false), drawnId = ref(null), drawKey = ref(0)
const pullDistance = ref(0)
const openingLead = ref(false)
let pullStart = null
let completedDrag = false

const lead = computed(() => articles.value.find(article => article.featured) || articles.value[0])
const side = computed(() => {
  const others = articles.value.filter(article => article.id !== lead.value?.id)
  const issue = lead.value?.issueNumber
  return (issue && others.find(article => article.issueNumber === issue)) || others[0]
})
const categories = computed(() => Object.keys(journalCategories).filter(key => articles.value.some(article => article.category === key)))
const normalized = value => String(value ?? '').toLowerCase().normalize('NFD').replace(/\p{M}/gu, '').replace(/đ/g, 'd')
const filtered = computed(() => {
  const keyword = normalized(query.value.trim())
  return articles.value.filter(article =>
    (!category.value || article.category === category.value) &&
    (currentIssue.value === null || article.issueNumber === currentIssue.value) &&
    (!keyword || normalized([article.title, article.excerpt, article.authorName].join(' ')).includes(keyword)))
})
const visibleStories = computed(() => {
  if (query.value.trim() || category.value || currentIssue.value !== null) return filtered.value
  const remaining = filtered.value.filter(article => article !== lead.value && article !== side.value)
  return remaining.length ? remaining : filtered.value
})
const issues = computed(() => {
  const grouped = new Map()
  for (const article of articles.value) {
    if (!article.issueNumber) continue
    const number = article.issueNumber
    const issue = grouped.get(number)
    if (issue) issue.count++
    else grouped.set(number, { number, article, count: 1 })
  }
  return [...grouped.values()].sort((a, b) => b.number - a.number)
})
const issueLabel = number => String(number).padStart(2, '0')
const issueDate = article => article.publishedAt ? article.publishedAt.slice(0, 7).split('-').reverse().join('.') : ''
const drawn = computed(() => articles.value.find(article => article.id === drawnId.value) || side.value || lead.value)
const saved = computed(() => bookmarks.value.map(id => articles.value.find(article => article.id === id)).filter(Boolean))
const shownSaved = computed(() => allSaved.value ? saved.value : saved.value.slice(0, 2))
watch([category, query, currentIssue], () => { visibleCount.value = 3 })

async function load() {
  loading.value = true
  error.value = ''
  try {
    const { data } = await api.get('/public/journal')
    articles.value = data
  } catch {
    error.value = 'Chưa tải được Báo ARES.'
  } finally {
    loading.value = false
  }
}

async function toggleSearch() {
  searchOpen.value = !searchOpen.value
  if (searchOpen.value) {
    await nextTick()
    searchInput.value?.focus()
  } else query.value = ''
}
function goToArticles() {
  document.getElementById('chuyen-muc')?.scrollIntoView()
}
function selectIssue(number) {
  currentIssue.value = currentIssue.value === number ? null : number
  category.value = ''
  query.value = ''
  goToArticles()
}
function draw() {
  const options = articles.value.filter(article => article.id !== drawn.value?.id)
  const next = options.length ? options[Math.floor(Math.random() * options.length)] : drawn.value
  if (next) {
    drawnId.value = next.id
    drawKey.value++
  }
}
function startPull(event) {
  if (event.button !== 0 || !event.isPrimary) return
  completedDrag = false
  pullStart = event.clientX
  event.currentTarget.setPointerCapture(event.pointerId)
}
function movePull(event) {
  if (pullStart === null || !event.isPrimary) return
  pullDistance.value = Math.max(0, Math.min(80, event.clientX - pullStart))
}
function cancelPull() {
  pullStart = null
  pullDistance.value = 0
}
function finishPull(event) {
  if (pullStart === null || !event.isPrimary) return
  completedDrag = pullDistance.value >= 35
  cancelPull()
  if (completedDrag) openLead(event.currentTarget)
}
function activatePull(event) {
  if (!completedDrag || event.detail === 0) openLead(event.currentTarget)
  completedDrag = false
}
async function openLead(button) {
  if (openingLead.value || !lead.value) return
  openingLead.value = true
  const destination = journalLink(lead.value)
  try {
    if (!visitorEffectsPaused.value && !window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
      const tab = button.querySelector('.paper-ace')
      if (tab?.animate) {
        await tab.animate(
          [{ transform: getComputedStyle(tab).transform }, { transform: 'translateX(72px) rotate(19deg)', opacity: 0 }],
          { duration: 220, easing: 'ease-in', fill: 'forwards' },
        ).finished.catch(() => {})
      }
    }
    await router.push(destination)
  } finally {
    openingLead.value = false
  }
}
onMounted(load)
</script>
