import { reactive } from 'vue'
import api from '../api'

export const mediaLayouts = reactive({})
export async function loadMediaLayouts() {
  try { const { data } = await api.get('/public/media-layout'); for (const k of Object.keys(mediaLayouts)) delete mediaLayouts[k]; Object.assign(mediaLayouts, data) } catch { /* Image defaults remain usable if unavailable. */ }
}
export const defaultMediaSlots = [
 { key: 'shared:auth', label: 'Chung · Trang đăng nhập', src: '/images/catalog-v1/auth-garage.jpg' },
 { key: 'shared:support-hero', label: 'Chung · Hỗ trợ', src: '/images/catalog-v1/membership-studio.jpg' },
 { key: 'shared:membership', label: 'Chung · Thành viên', src: '/images/catalog-v1/membership-studio.jpg' },
  { key: 'shared:newsletter', label: 'Chung · Banner nhận tin', src: '/images/catalog-v1/newsletter-rear.jpg' },
  { key: 'v1:hero:left', label: 'UI 1.0 · Banner trái', src: '/images/catalog-v1/hero-rear-detail.jpg' },
  { key: 'v1:hero:drift', label: 'UI 1.0 · Banner giữa / Drift', src: '/images/catalog-v1/hero-reference-v1.jpg' },
  { key: 'v1:hero:collector', label: 'UI 1.0 · Banner giữa / Collector', src: '/images/catalog-v1/porsche-gt3rs.jpg' },
  { key: 'v1:hero:offroad', label: 'UI 1.0 · Banner giữa / Off-road', src: '/images/catalog-v1/traxxas-xmaxx.jpg' },
  { key: 'v1:hero:right', label: 'UI 1.0 · Banner phải', src: '/images/v1/hero-right-clean.jpg' },
  { key: 'v1:combo:0', label: 'UI 1.0 · Combo xe 1:64', src: '/images/catalog-v1/combo-164.jpg' },
  { key: 'v1:combo:1', label: 'UI 1.0 · Combo Crawler', src: '/images/catalog-v1/combo-crawler.jpg' },
  { key: 'v1:combo:2', label: 'UI 1.0 · Combo trưng bày', src: '/images/catalog-v1/combo-display.jpg' },
  { key: 'v2:hero', label: 'UI 2.0 · Ảnh banner chính', src: '/images/toys/cut/hw-racer.webp' }
]
