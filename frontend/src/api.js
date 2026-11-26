import axios from 'axios'

const api = axios.create({ baseURL: (import.meta.env.VITE_API_URL || '') + '/api' })

api.interceptors.request.use(cfg => {
  const t = localStorage.getItem('token')
  if (t) cfg.headers.Authorization = `Bearer ${t}`
  return cfg
})

api.interceptors.response.use(r => r, err => {
  if (err.response?.status === 401 && localStorage.getItem('token')) {
    localStorage.removeItem('token')
    if (!location.pathname.startsWith('/login')) location.href = '/login?expired=1'
  }
  return Promise.reject(err)
})

export const errMsg = e => {
  if (!e) return 'Có lỗi xảy ra, vui lòng thử lại'
  if (typeof e === 'string') return e
  const data = e.response?.data
  if (typeof data === 'string' && data.trim()) return data
  return data?.message || data?.error || data?.detail || e.message || 'Có lỗi xảy ra, vui lòng thử lại'
}
export default api

/** Tải ảnh lên server, trả về URL. */
export async function uploadImage(file) {
  const fd = new FormData(); fd.append('file', file)
  return (await api.post('/uploads', fd)).data.url
}
