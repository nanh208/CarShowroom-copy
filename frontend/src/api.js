import axios from 'axios'
import { ref } from 'vue'

export const apiPending = ref(0)

const PUBLIC_SWR_PATHS = new Set([
  '/products',
  '/products/home',
  '/products/reviews/latest',
  '/categories',
  '/brands',
  '/options',
  '/flash-sales',
  '/banners',
  '/promotions',
  '/public/home-layout',
  '/public/bundles',
  '/public/collections',
  '/public/recent-purchases',
  '/public/journal',
  '/public/upcoming',
  '/public/rc-builder/parts',
  '/auctions'
])

const SWR_PREFIX = 'ares_swr_'
const MEM_CACHE = new Map()
const IN_FLIGHT = new Map()
const syncBus = typeof BroadcastChannel !== 'undefined' ? new BroadcastChannel('ares-api-sync') : null

export function invalidateApiCache() {
  MEM_CACHE.clear()
  try {
    for (let i = sessionStorage.length - 1; i >= 0; i--) {
      const k = sessionStorage.key(i)
      if (k && k.startsWith(SWR_PREFIX)) sessionStorage.removeItem(k)
    }
  } catch {}
  try { syncBus?.postMessage('invalidate') } catch {}
}

if (syncBus) {
  syncBus.onmessage = ev => {
    if (ev?.data === 'invalidate') MEM_CACHE.clear()
  }
}

function stableParams(params) {
  if (!params || typeof params !== 'object') return ''
  return Object.keys(params)
    .filter(k => params[k] !== undefined && params[k] !== '')
    .sort()
    .map(k => `${k}=${params[k]}`)
    .join('&')
}

function normalizeUrl(url) {
  if (!url) return ''
  return String(url).replace(/^\/api/, '')
}

function readSwr(key, ttlMs) {
  const now = Date.now()
  const mem = MEM_CACHE.get(key)
  if (mem && now - mem.ts <= ttlMs) return mem.data
  try {
    const raw = sessionStorage.getItem(SWR_PREFIX + key)
    if (raw) {
      const parsed = JSON.parse(raw)
      if (parsed && now - parsed.ts <= ttlMs) {
        MEM_CACHE.set(key, parsed)
        return parsed.data
      }
    }
  } catch {}
  return null
}

function writeSwr(key, data) {
  const entry = { ts: Date.now(), data }
  MEM_CACHE.set(key, entry)
  try {
    if (MEM_CACHE.size > 60) {
      const firstKey = MEM_CACHE.keys().next().value
      MEM_CACHE.delete(firstKey)
    }
    sessionStorage.setItem(SWR_PREFIX + key, JSON.stringify(entry))
  } catch {}
}

const api = axios.create({
  baseURL: (import.meta.env.VITE_API_URL || '') + '/api',
  timeout: 45000
})

api.interceptors.request.use(cfg => {
  apiPending.value++
  const t = localStorage.getItem('token')
  if (t) cfg.headers.Authorization = `Bearer ${t}`
  return cfg
}, err => {
  apiPending.value = Math.max(0, apiPending.value - 1)
  return Promise.reject(err)
})

api.interceptors.response.use(r => {
  apiPending.value = Math.max(0, apiPending.value - 1)
  const method = (r.config?.method || 'get').toLowerCase()
  if (method !== 'get') invalidateApiCache()
  return r
}, err => {
  apiPending.value = Math.max(0, apiPending.value - 1)
  if (err.response?.status === 401) {
    const hadToken = !!localStorage.getItem('token')
    const url = String(err.config?.url || '')
    localStorage.removeItem('token')
    if (!location.pathname.startsWith('/login') && (hadToken || url.includes('/admin') || location.pathname.startsWith('/admin'))) {
      localStorage.removeItem('user')
      location.href = '/login?expired=1'
    }
  }
  return Promise.reject(err)
})

const rawGet = api.get.bind(api)
api.get = async function smartGet(url, config = {}) {
  const norm = normalizeUrl(url)
  const isCacheable = config?.cache !== false && PUBLIC_SWR_PATHS.has(norm)
  const ttlMs = typeof config?.ttlMs === 'number' ? config.ttlMs : 20000
  const key = `${norm}?${stableParams(config?.params)}`

  if (isCacheable) {
    const cached = readSwr(key, ttlMs)
    if (cached !== null) {
      return { data: cached, status: 200, cached: true, config }
    }
  }

  if (!config?.noDedupe && IN_FLIGHT.has(key)) {
    return IN_FLIGHT.get(key)
  }

  const exec = (async () => {
    let lastErr
    for (let attempt = 0; attempt < 2; attempt++) {
      try {
        const res = await rawGet(url, config)
        if (isCacheable && res?.data !== undefined) writeSwr(key, res.data)
        return res
      } catch (e) {
        lastErr = e
        const status = e?.response?.status
        if (attempt === 0 && (!status || status >= 500)) {
          await new Promise(r => setTimeout(r, 320))
          continue
        }
        throw e
      }
    }
    throw lastErr
  })()

  if (!config?.noDedupe) {
    IN_FLIGHT.set(key, exec)
    exec.finally(() => IN_FLIGHT.delete(key))
  }
  return exec
}

export const errMsg = e => {
  if (!e) return 'Có lỗi xảy ra, vui lòng thử lại'
  if (typeof e === 'string') return e
  const data = e.response?.data
  if (typeof data === 'string' && data.trim()) return data
  return data?.message || data?.error || data?.detail || e.message || 'Có lỗi xảy ra, vui lòng thử lại'
}
export default api

/** Tải ảnh lên server, trả về URL. */
export async function uploadImage(file, meta = {}) {
  const fd = new FormData(); fd.append('file', file)
  if (meta.label) fd.append('label', meta.label)
  if (meta.category) fd.append('category', meta.category)
  return (await api.post('/uploads', fd)).data.url
}
