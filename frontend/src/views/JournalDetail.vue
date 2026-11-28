<template>
  <main class="ares-paper" :class="{ 'paper-still': visitorEffectsPaused }">
    <header class="paper-masthead">
      <router-link class="paper-brand" to="/">ARES <small>CARSHOWROOM</small></router-link>
      <router-link class="paper-name" to="/journal"><strong>BÁO ARES</strong><small>Tạp chí ô tô & sưu tầm</small></router-link>
      <nav aria-label="Báo ARES"><router-link to="/journal">← Số mới</router-link><router-link to="/journal#bai-da-luu">Bài đã lưu</router-link></nav>
    </header>
    <div v-if="loading || error" class="paper-status" role="status">
      <span>{{ loading ? 'Đang mở bài viết…' : error }}</span>
      <button v-if="error" class="paper-button" @click="load">Thử lại</button>
    </div>
    <article v-else-if="article" class="paper-reading">
      <header class="paper-turn">
        <p class="paper-kicker">{{ journalCategories[article.category] || article.category }}<template v-if="article.issueNumber"> · Số {{ article.issueNumber }}</template></p>
        <h1>{{ article.title }}</h1>
        <p class="paper-deck">{{ article.excerpt }}</p>
        <p class="paper-time">{{ article.authorName }} · {{ d(article.publishedAt || article.createdAt) }} · {{ article.readingMinutes }} phút đọc</p>
      </header>
      <img class="paper-reading-cover" :src="article.coverImage || journalCover" alt="" @error="repairJournalCover">
      <div class="paper-reading-body" v-text="article.content" />
      <p v-if="videoHref" class="paper-video"><a :href="videoHref" target="_blank" rel="noopener noreferrer">Xem video tham khảo ↗</a></p>
      <div class="paper-reading-actions">
        <button class="paper-button" :aria-pressed="isSaved(article)" @click="toggleSaved(article)">{{ isSaved(article) ? 'Đã lưu bài' : 'Lưu vào sổ tay' }}</button>
        <button class="paper-button paper-outline" :disabled="liking || liked" @click="like">♥ {{ article.likesCount }} {{ liked ? '· Đã thích' : '· Thích bài' }}</button>
      </div>
      <section class="paper-discussion paper-tear">
        <h2>Bình luận</h2>
        <form v-if="auth.loggedIn" @submit.prevent="postComment">
          <label for="paper-comment">Chia sẻ góc nhìn của bạn</label>
          <textarea id="paper-comment" v-model.trim="comment" rows="3" required />
          <button class="paper-button" :disabled="busy">Gửi bình luận</button>
        </form>
        <p v-else><router-link to="/login">Đăng nhập</router-link> để tham gia bình luận.</p>
        <article v-for="entry in article.comments" :key="entry.id">
          <b>{{ entry.authorName }}</b> <small>{{ dt(entry.createdAt) }}</small>
          <p>{{ entry.content }}</p>
        </article>
      </section>
      <router-link v-if="article.nextArticle" class="paper-next" :to="journalLink(article.nextArticle)">
        <span><small>Lật trang →</small><strong>{{ article.nextArticle.title }}</strong></span>
      </router-link>
    </article>
    <footer class="paper-footer"><router-link to="/">ARES CarShowroom</router-link><router-link to="/journal">Về Báo ARES ↑</router-link></footer>
  </main>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import api, { errMsg } from '../api'
import { d, dt } from '../format'
import { journalCategories, journalCover, journalLink, repairJournalCover, useJournalBookmarks } from '../journal'
import { useAuth } from '../stores/auth'
import { toast } from '../stores/prefs'
import { visitorEffectsPaused } from '../stores/theme'
import '../journal.css'

const route = useRoute(), auth = useAuth()
const { isSaved, toggleSaved } = useJournalBookmarks()
const article = ref(null), comment = ref(''), busy = ref(false)
const loading = ref(true), error = ref(''), liking = ref(false), liked = ref(false)
let loadVersion = 0
const videoHref = computed(() => {
  try {
    const url = new URL(article.value?.videoUrl)
    return ['https:', 'http:'].includes(url.protocol) ? url.href : ''
  } catch { return '' }
})

async function load() {
  if (!route.params.slug) return
  const version = ++loadVersion
  loading.value = true
  error.value = ''
  try {
    const { data } = await api.get('/public/journal/' + encodeURIComponent(route.params.slug))
    if (version !== loadVersion) return
    article.value = data
    document.title = data.title + ' · Báo ARES'
  } catch (e) {
    if (version === loadVersion) error.value = errMsg(e)
  } finally {
    if (version === loadVersion) loading.value = false
  }
}

async function like() {
  liking.value = true
  const current = article.value
  try {
    const { data } = await api.post(journalLink(current).replace('/journal/', '/public/journal/') + '/like')
    if (article.value === current) {
      article.value.likesCount = data.likesCount
      liked.value = true
    }
  } catch (e) { toast(errMsg(e), 'error') }
  finally { liking.value = false }
}
async function postComment() {
  const current = article.value
  busy.value = true
  try {
    const { data } = await api.post(journalLink(current) + '/comments', { content: comment.value })
    if (article.value === current) {
      current.comments = [data, ...(current.comments || [])]
      comment.value = ''
    }
  } catch (e) { toast(errMsg(e), 'error') }
  finally { busy.value = false }
}
watch(() => route.params.slug, () => {
  article.value = null
  comment.value = ''
  liked.value = false
  load()
}, { immediate: true })
</script>
