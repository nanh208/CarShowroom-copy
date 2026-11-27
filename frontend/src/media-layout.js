import { watch } from 'vue'
import { loadMediaLayouts, mediaLayouts } from './stores/mediaLayout'

// Applies only to explicitly registered media slots, never to business data or arbitrary images.
export function installMediaLayout() {
  const originals = new WeakMap()
  let scheduled = 0
  function apply() {
    scheduled = 0
    document.querySelectorAll('img[data-media-key]').forEach(el => {
      const key = el.dataset.mediaKey, src = el.getAttribute('src') || ''
      let old = originals.get(el)
      if (!old || (src !== old.appliedSrc && src !== old.src)) {
        old = { src, appliedSrc: src, fit: el.style.objectFit, position: el.style.objectPosition, frame: el.parentElement, height: el.parentElement.style.height, ratio: el.parentElement.style.aspectRatio }
        originals.set(el, old)
      }
      const config = mediaLayouts[key]
      const next = config?.src || old.src
      if (src !== next) el.setAttribute('src', next)
      old.appliedSrc = next
      el.style.objectFit = config?.fit || old.fit
      el.style.objectPosition = config ? `${config.x ?? 50}% ${config.y ?? 50}%` : old.position
      const frame = old.frame
      if (frame) {
        frame.style.height = config?.height > 0 ? `min(${config.height}px, 80vw)` : old.height
        frame.style.aspectRatio = config?.ratio && config.ratio !== 'original' ? config.ratio : old.ratio
      }
    })
  }
  const schedule = () => { if (!scheduled) scheduled = requestAnimationFrame(apply) }
  const observer = new MutationObserver(schedule)
  observer.observe(document.getElementById('app'), { childList: true, subtree: true, attributes: true, attributeFilter: ['src', 'data-media-key'] })
  const stop = watch(mediaLayouts, schedule, { deep: true })
  loadMediaLayouts().then(schedule)
  return () => { stop(); observer.disconnect(); cancelAnimationFrame(scheduled) }
}
