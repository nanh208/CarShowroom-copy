import { computed, ref, watch } from 'vue'

// One gallery cursor for swatches, the sticky selector, thumbnails and arrows.
export function useProductGallery(product, variants, variant, variantId, quantity) {
  const view = ref(0)
  const imgs = computed(() => [...new Set([
    ...(product.value?.images || []), ...variants.value.map(v => v.image)
  ].filter(Boolean))])
  const curImg = computed(() => imgs.value[view.value] || imgs.value[0] || '')
  watch(imgs, images => {
    if (typeof Image === 'undefined') return
    for (const src of images) { const image = new Image(); image.src = src; image.decode?.().catch(() => {}) }
  })
  watch([() => product.value?.id, () => variant.value?.id, () => variant.value?.image], () => {
    const index = imgs.value.indexOf(variant.value?.image)
    view.value = index >= 0 ? index : 0
    quantity.value = 1
  }, { flush: 'sync' })
  function step(direction) {
    if (!imgs.value.length) return
    const next = (view.value + direction + imgs.value.length) % imgs.value.length
    selectThumb(imgs.value[next], next)
  }
  function pickVariant(choice) {
    variantId.value = choice.id
    quantity.value = 1
    const index = imgs.value.indexOf(choice.image)
    view.value = index >= 0 ? index : 0
  }
  function selectThumb(image, index) {
    // Shared photographs (e.g. a bundle) must not change the selected option.
    if (variant.value?.image !== image) {
      const matches = variants.value.filter(v => v.image === image)
      if (matches.length === 1) variantId.value = matches[0].id
    }
    view.value = index
  }
  return { view, imgs, curImg, step, pickVariant, selectThumb }
}
