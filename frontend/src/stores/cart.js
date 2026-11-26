import { defineStore } from 'pinia'

const load = (k) => { try { return JSON.parse(localStorage.getItem(k) || '[]') } catch { return [] } }

// Dòng giỏ: { key, productId, variantId, variantName, name, image, unitPrice, oldPrice, quantity, stock, flash, isBundle, bundleProducts, save }
export const useCart = defineStore('cart', {
  state: () => ({ items: load('cart'), saved: load('cart_saved'), restoreBackup: load('cart_restore_backup'), restoreAvailable: localStorage.getItem('cart_restore_backup') !== null, fly: 0 }),
  getters: {
    checkoutItems: s => s.items.filter(i => i.selected !== false && !i.unavailableReason),
    checkoutCount: s => s.items.filter(i => i.selected !== false && !i.unavailableReason).reduce((n,i) => n+i.quantity,0),
    checkoutSubtotal: s => s.items.filter(i => i.selected !== false && !i.unavailableReason).reduce((n,i) => n+i.unitPrice*i.quantity,0),
    count: s => s.items.reduce((a, i) => a + i.quantity, 0),
    subtotal: s => s.items.reduce((a, i) => a + i.unitPrice * i.quantity, 0)
  },
  actions: {
    replaceFromSaved(lines) {
      const previous = JSON.stringify(this.items)
      if (previous === JSON.stringify(lines)) return false
      this.restoreBackup = JSON.parse(previous)
      this.restoreAvailable = true
      localStorage.setItem('cart_restore_backup', previous)
      this.items = lines
      this.save()
      return true
    },
    undoRestore() { this.items=this.restoreBackup;this.restoreBackup=[];this.restoreAvailable=false;localStorage.removeItem('cart_restore_backup');this.save() },
    setSelected(key, selected) { const item=this.items.find(i=>i.key===key); if(item){item.selected=selected && !item.unavailableReason;this.save()} },
    selectAll(selected) { this.items.forEach(i=>{i.selected=selected && !i.unavailableReason});this.save() },
    clearCheckout() { this.items=this.items.filter(i=>i.selected===false || i.unavailableReason);this.save() },
    save() {
      localStorage.setItem('cart', JSON.stringify(this.items))
      localStorage.setItem('cart_saved', JSON.stringify(this.saved))
    },
    add(line) {
      const key = line.productId + '|' + (line.variantId || '')
      const ex = this.items.find(i => i.key === key)
      if (ex) ex.quantity = Math.min(ex.quantity + line.quantity, line.stock || 99)
      else this.items.push({ ...line, key })
      this.fly++
      this.save()
    },
    addBundle(pkg) {
      const key = 'bundle-' + pkg.bundleId
      const ex = this.items.find(i => i.key === key)
      if (ex) {
        ex.quantity = Math.min(ex.quantity + (pkg.quantity || 1), 10)
      } else {
        this.items.push({
          key,
          isBundle: true,
          bundleId: pkg.bundleId,
          productId: pkg.products[0]?.productId || pkg.products[0]?.id,
          name: pkg.title,
          image: pkg.products[0]?.image || '/images/toys/bundle.jpg',
          unitPrice: pkg.bundlePrice,
          oldPrice: pkg.sum,
          save: pkg.save,
          quantity: pkg.quantity || 1,
          bundleProducts: pkg.products,
          stock: 10
        })
      }
      this.fly++
      this.save()
    },
    setQty(key, q) {
      const i = this.items.find(x => x.key === key)
      if (i && !i.unavailableReason) { i.quantity = Math.max(1, Math.min(q, i.stock || 99)); this.save() }
    },
    remove(key) {
      this.items = this.items.filter(i => i.key !== key)
      this.save()
    },
    saveForLater(key) {
      const i = this.items.find(x => x.key === key); if (!i) return
      this.items = this.items.filter(x => x.key !== key)
      this.saved = [i, ...this.saved.filter(x => x.key !== key)]
      this.save()
    },
    moveToCart(key) {
      const i = this.saved.find(x => x.key === key); if (!i) return
      this.saved = this.saved.filter(x => x.key !== key)
      this.add({ ...i, quantity: 1 })
    },
    removeSaved(key) {
      this.saved = this.saved.filter(x => x.key !== key)
      this.save()
    },
    clear() {
      this.items = []
      this.save()
    }
  }
})
