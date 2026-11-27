import { nextTick } from 'vue'

// Presentation only. Never prevents clicks, changes API calls, or delays routing.
export function installV1Motion(router) {
  const enabled = () => document.documentElement.dataset.theme === 'v1' && !matchMedia('(prefers-reduced-motion: reduce)').matches
  const running = new Set(), sliders = new Map(), revealed = new WeakSet()
  const reveal = new IntersectionObserver(entries => {
    for (const entry of entries) if (entry.isIntersecting) {
      reveal.unobserve(entry.target)
      animate(entry.target, [{ opacity: .15, transform: 'translateY(24px)' }, { opacity: 1, transform: 'translateY(0)' }], { duration: 760 })
    }
  }, { threshold: .12 })
  let frame = 0, heroOrigin = null, observer, fieldId = 0
  const animate = (el, frames, options = {}) => {
    if (!enabled() || !el?.isConnected || typeof el.animate !== 'function') return
    const a = el.animate(frames, { duration: 570, easing: 'cubic-bezier(.22,1,.36,1)', ...options })
    running.add(a); a.finished.catch(() => {}).finally(() => running.delete(a)); return a
  }
  function updateRoute(route) {
    const path = route.path
    document.documentElement.dataset.v1Page = path === '/' ? 'home' : /^\/products\/[^/]+/.test(path) ? 'product' : /^\/auctions\/[^/]+/.test(path) ? 'auction' : path.split('/')[1] || 'home'
  }
  function glider(group) {
    if (!enabled() || !group.isConnected || group.closest('[data-no-motion]')) return
    let selected = group.querySelector(':scope > .active,:scope > .on,:scope > [aria-selected="true"],:scope > [aria-pressed="true"]')
    if (!selected || selected.tagName !== 'BUTTON') return
    if (group.clientHeight > selected.offsetHeight * 1.8) return
    let entry = sliders.get(group)
    if (!entry) {
      const line = document.createElement('i'); line.className = 'v1-tab-glider'; line.setAttribute('aria-hidden', 'true')
      if (getComputedStyle(group).position === 'static') group.style.position = 'relative'
      group.appendChild(line)
      const resize = new ResizeObserver(() => glider(group)); resize.observe(group)
      entry = { line, resize }; sliders.set(group, entry)
    }
    entry.line.style.width = selected.offsetWidth + 'px'
    entry.line.style.transform = `translate3d(${selected.offsetLeft}px,0,0)`
  }
  function refresh() {
    frame = 0
    if (!enabled()) return
    document.querySelectorAll('main .field,.journal-auth-panel .field').forEach(field => {
      const label = field.querySelector('label'), input = field.querySelector('input:not([type="hidden"]),select,textarea')
      if (!label || !input || label.htmlFor || label.contains(input)) return
      if (!input.id) input.id = `ares-field-${++fieldId}`
      label.htmlFor = input.id
    })
    for (const [group, entry] of sliders) if (!group.isConnected) { entry.resize.disconnect(); sliders.delete(group) }
    document.querySelectorAll('main .jh-section,main .jh-flash,main .pcard,main .panel,main .card,main .journal-order-card').forEach(el => {
      if (revealed.has(el)) return
      revealed.add(el)
      // Existing content stays visible even if motion is disabled or interrupted.
      reveal.observe(el)
    })
    document.querySelectorAll('main .tabs,main .chips,main .filters,.v1-shop-filters').forEach(group => {
      if (group.matches('.filters') && !group.querySelector(':scope > button')) return
      glider(group)
    })
  }
  const schedule = () => { if (!frame) frame = requestAnimationFrame(refresh) }
  function enter(el) {
    if (!enabled() || el.nodeType !== 1 || el.closest('.v1-tab-glider') || el.matches('.v1-tab-glider,.rpl,.fly-img,.fly-trail')) return
    if (el.matches('.pcard,.line,.cc,.journal-review,.ni,.qa,.rv,.v1-card,.alert')) {
      const r = el.getBoundingClientRect()
      if (r.top < innerHeight + 80 && r.bottom > 0) animate(el, [{ opacity: .25, transform: 'translateY(24px)' }, { opacity: 1, transform: 'translateY(0)' }])
    }
    const photo = el.matches('.pd .photo') ? el : el.querySelector?.('.pd .photo')
    if (photo && heroOrigin) {
      const origin = heroOrigin; heroOrigin = null
      const play = () => {
        const rect = photo.getBoundingClientRect()
        if (!rect.width || !rect.height) return
        animate(photo, [{ transformOrigin: 'top left', transform: `translate(${origin.left - rect.left}px,${origin.top - rect.top}px) scale(${origin.width / rect.width},${origin.height / rect.height})`, opacity: .55 }, { transformOrigin: 'top left', transform: 'translate(0,0) scale(1)', opacity: 1 }], { duration: 710 })
      }
      if (photo.complete) requestAnimationFrame(play); else photo.addEventListener('load', play, { once: true })
    }
  }
  function pointer(e) {
    if (!enabled()) return
    const imageLink = e.target.closest?.('.pcard .thumb,.v1-card-image-wrap')
    if (imageLink) { const image = imageLink.querySelector('img'); if (image) heroOrigin = image.getBoundingClientRect() }
    const button = e.target.closest?.('button')
    if (button?.disabled) return
    if (button?.closest('.qty,.quantity')) {
      const value = button.parentElement.querySelector('span,output,input')
      if (value) requestAnimationFrame(() => animate(value, [{ transform: 'translateY(-7px)', opacity: .3 }, { transform: 'translateY(0)', opacity: 1 }], { duration: 320 }))
    }
    if (button?.matches('.v1-card-buy-btn,.v1-filter-tab,.v1-slide-dot')) {
      animate(button, [{ transform: 'scale(1)' }, { transform: 'scale(.93)', offset: .4 }, { transform: 'scale(1)' }], { duration: 350 })
    }
    schedule()
  }
  const click = e => {
    const choice = e.target.closest?.('.vbtn,.pay,.addr,.jh-category-rail>button')
    if (choice && !choice.disabled) animate(choice, [{ transform: 'translateY(0)' }, { transform: 'translateY(-3px)', offset: .4 }, { transform: 'translateY(0)' }], { duration: 430 })
    nextTick(schedule)
  }
  const changed = e => {
    if (!enabled()) return
    const choice = e.target.closest?.('.pay,.addr,.vbtn')
    if (choice) animate(choice, [{ transform: 'translateY(5px)' }, { transform: 'translateY(0)' }], { duration: 380 })
    schedule()
  }
  updateRoute(router.currentRoute.value)
  const removeRoute = router.afterEach(async to => { updateRoute(to); heroOrigin = to.path.startsWith('/products/') ? heroOrigin : null; await nextTick(); schedule() })
  document.addEventListener('pointerdown', pointer, { passive: true })
  document.addEventListener('click', click, { passive: true })
  document.addEventListener('change', changed, { passive: true })
  observer = new MutationObserver(records => {
    if (!enabled()) return
    for (const record of records) {
      if (record.type === 'childList') record.addedNodes.forEach(enter)
      if (record.type === 'characterData') {
        const value = record.target.parentElement
        if (value?.matches('.sum,.price-lg,.big-cd,.bb-price b,.journal-checkout .total .price')) animate(value, [{ opacity: .4, transform: 'translateY(7px)' }, { opacity: 1, transform: 'translateY(0)' }], { duration: 380 })
      }
    }
    schedule()
  })
  observer.observe(document.getElementById('app'), { childList: true, subtree: true, characterData: true, attributes: true, attributeFilter: ['class', 'aria-selected', 'aria-pressed'] })
  schedule()
  return () => { removeRoute(); observer.disconnect(); reveal.disconnect(); cancelAnimationFrame(frame); document.removeEventListener('pointerdown', pointer); document.removeEventListener('click', click); document.removeEventListener('change', changed); for (const a of running) a.cancel(); for (const { resize, line } of sliders.values()) { resize.disconnect(); line.remove() } sliders.clear() }
}
