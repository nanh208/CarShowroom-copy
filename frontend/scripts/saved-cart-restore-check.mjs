import assert from 'node:assert/strict'
import{prepareSavedCart}from'../src/saved-cart-restore.js'
import{createPinia,setActivePinia}from'pinia'
const memory=new Map();globalThis.localStorage={getItem:k=>memory.get(k)??null,setItem:(k,v)=>memory.set(k,String(v)),removeItem:k=>memory.delete(k)}
const{useCart}=await import('../src/stores/cart.js');setActivePinia(createPinia());const cart=useCart()
const products={31:{id:31,name:'Crawler',price:100,stock:5,active:true,images:['crawler.jpg']},42:{id:42,name:'Battery',price:20,stock:7,active:true,images:['battery.jpg']},43:{id:43,name:'Charger',price:30,stock:8,active:true,images:['charger.jpg']},14:{id:14,name:'Countach',price:300,stock:0,active:true,images:['countach.jpg']}}
const bundles=[{bundle:{id:2,title:'Combo Crawler sẵn sàng chạy',kind:'FIXED',bundlePrice:140},products:[products[31],products[42],products[43]],sum:150,save:10}]
const deps={getProduct:async id=>({product:products[id],variants:[],flash:[]}),getBundles:async()=>bundles}
const snapshot=[{productId:31,name:bundles[0].bundle.title,quantity:1,unitPrice:140},{productId:14,name:'Countach',quantity:2,unitPrice:300}]
const result=await prepareSavedCart(snapshot,deps)
assert.equal(result.lines.length,2);assert.equal(result.lines[0].isBundle,true);assert.equal(result.lines[0].bundleProducts.length,3)
assert.equal(result.lines[1].quantity,2);assert.equal(result.lines[1].selected,false);assert.match(result.lines[1].unavailableReason,/hết hàng/)
cart.add({productId:31,name:'Crawler',unitPrice:100,quantity:2,stock:5});cart.replaceFromSaved(result.lines);cart.replaceFromSaved(result.lines)
assert.equal(cart.items.length,2);assert.equal(cart.items[0].quantity,1);assert.equal(cart.checkoutItems.length,1);assert.equal(cart.checkoutSubtotal,140)
cart.selectAll(true);assert.equal(cart.checkoutItems.length,1);cart.undoRestore();assert.equal(cart.items.length,1);assert.equal(cart.items[0].quantity,2)
const variantResult=await prepareSavedCart([{productId:31,name:'Crawler',quantity:1,variantId:9}],{...deps,getProduct:async()=>({product:{...products[31],hasVariants:true},variants:[{id:9,name:'Red',stock:0,price:100},{id:10,name:'Blue',stock:4,price:100}]})})
assert.equal(variantResult.lines[0].variantId,9);assert.equal(variantResult.lines[0].selected,false)
await assert.rejects(()=>prepareSavedCart(snapshot,{...deps,getProduct:async()=>{throw Error('network failure')}}));assert.equal(cart.items[0].quantity,2)
console.log('PASS: legacy bundle repair, unavailable items retained, no variant switching, exact quantities, repeat restore, undo, checkout exclusion and network failure')
