// Build a fresh cart before changing the current one. Never fall back to another color.
export async function prepareSavedCart(items, { getProduct, getBundles }) {
 const bundles=await getBundles(),lines=[],warnings=[]
 for(const saved of items){
  const quantity=Math.max(1,Math.floor(Number(saved.quantity)||1))
  const bundle=bundles.find(b=>b.bundle.kind==='FIXED' && (saved.isBundle ? b.bundle.id===saved.bundleId : b.bundle.title===saved.name && b.products.some(p=>p.id===saved.productId)))
  if(bundle){
   const members=[];let stock=Infinity
   for(const id of (bundle.bundle.productIds || bundle.products.map(p=>p.id))){const member=bundle.products.find(p=>p.id===id)||saved.bundleProducts?.find(p=>p.productId===id)||{};let data;try{data=await getProduct(id)}catch(e){if(e.response?.status!==404)throw e;data={}}const p=data.product;stock=Math.min(stock,p?.active?Math.max(0,Number(p.stock)||0):0);members.push({productId:id,name:p?.name||member.name||("Sản phẩm #"+id),image:p?.images?.[0]||member.image,price:p?.price||member.price||0,stock:p?.stock||0})}
   const available=stock>0&&members.length>0,reason=available?'':'Combo có sản phẩm hết hàng hoặc ngừng bán'
   lines.push({key:'bundle-'+bundle.bundle.id,isBundle:true,bundleId:bundle.bundle.id,productId:members[0]?.productId,name:bundle.bundle.title,image:members[0]?.image||saved.image,unitPrice:bundle.bundle.bundlePrice,oldPrice:bundle.sum,save:bundle.save,bundleProducts:members,quantity:available?Math.min(quantity,stock):quantity,stock:Number.isFinite(stock)?stock:0,selected:available&&saved.selected!==false,unavailableReason:reason})
   if(reason)warnings.push(saved.name+': '+reason);else if(quantity>stock)warnings.push(saved.name+': chỉ còn '+stock+' bộ')
   continue
  }
  if(saved.isBundle){lines.push({...saved,key:'bundle-'+saved.bundleId,quantity,selected:false,stock:0,unavailableReason:'Combo không còn được bán'});warnings.push(saved.name+': combo không còn được bán');continue}
  let data
  try{data=await getProduct(saved.productId)}catch(e){if(e.response?.status!==404)throw e;data={}}
  const p=data.product,variants=data.variants||[],variant=saved.variantId?variants.find(v=>String(v.id)===String(saved.variantId)):null
  let reason=''
  if(!p?.active)reason=p?'Sản phẩm đã ngừng bán':'Sản phẩm không còn trong danh mục'
  else if(saved.variantId&&!variant)reason='Biến thể đã lưu không còn được bán'
  else if(variant?.active===false)reason='Biến thể đã lưu đã ngừng bán'
  else if((variant?.stock??p.stock)<=0)reason='Sản phẩm / biến thể đã hết hàng'
  else if(p.hasVariants&&!variant)reason='Vui lòng chọn lại biến thể trước khi thanh toán'
  const stock=Math.max(0,Number(variant?.stock??p?.stock)||0)
  const flash=(Array.isArray(data.flash)?data.flash:data.flash?[data.flash]:[]).find(f=>f.live!==false && (!f.variantId||String(f.variantId)===String(variant?.id)) && new Date(f.startTime)<=new Date() && new Date(f.endTime)>new Date())
  lines.push({...saved,key:saved.productId+'|'+(saved.variantId||''),name:p?.name||saved.name,variantName:variant?.name||saved.variantName||'',image:variant?.image||p?.images?.[0]||saved.image,unitPrice:flash?.salePrice??variant?.price??p?.price??saved.unitPrice,oldPrice:flash?(variant?.price??p.price):(variant?.oldPrice??p?.oldPrice),flash:!!flash,quantity:reason?quantity:Math.min(quantity,stock),stock,selected:!reason&&saved.selected!==false,unavailableReason:reason})
  if(reason)warnings.push(saved.name+': '+reason);else if(quantity>stock)warnings.push(saved.name+': chỉ còn '+stock+' sản phẩm')
 }
 return{lines,warnings}
}
