import { ref, watch } from 'vue'

export const journalCategories = {
  CAR_STORIES: 'Chuyện xe',
  COLLECTING: 'Góc sưu tầm',
  CARE: 'Bảo quản',
  REVIEW: 'Đánh giá',
  GUIDE: 'Hướng dẫn',
  UNBOXING: 'Mở hộp',
  NEWS: 'Tin tức',
}

export const journalCover = '/images/catalog-v1/porsche-gt3rs.jpg'
export const journalLink = article => '/journal/' + encodeURIComponent(article.slug)

export function repairJournalCover(event) {
  const image = event.currentTarget
  if (image.getAttribute('src') !== journalCover) image.src = journalCover
}

const storageKey = 'ares:journal:bookmarks'
const bookmarks = ref([])
try {
  const saved = JSON.parse(localStorage.getItem(storageKey) || '[]')
  if (Array.isArray(saved)) bookmarks.value = saved.filter(Number.isInteger)
} catch {
  // The reader can still use bookmarks for this session.
}
watch(bookmarks, value => {
  try { localStorage.setItem(storageKey, JSON.stringify(value)) } catch { /* Session only. */ }
})

export function useJournalBookmarks() {
  const isSaved = article => bookmarks.value.includes(article.id)
  function toggleSaved(article) {
    bookmarks.value = isSaved(article)
      ? bookmarks.value.filter(id => id !== article.id)
      : [article.id, ...bookmarks.value]
  }
  return { bookmarks, isSaved, toggleSaved }
}
