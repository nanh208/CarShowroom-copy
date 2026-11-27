// Both visual themes consume the same products and section selection rules.
export function homeSections(products) {
  const select = (skus, predicate, count) => {
    const preferred = skus.map(sku => products.find(p => p.sku === sku)).filter(Boolean)
    return [...preferred, ...products.filter(p => predicate(p) && !preferred.some(x => x.id === p.id))].slice(0, count)
  }
  return [
    { key: 'best', title: 'Bán chạy', to: '/products?sort=bestseller', items: select(['AR-HW-R34', 'AR-MINIGT-HURACAN', 'AR-MAISTO-AVENTADOR'], p => p.type === 'MODEL', 3) },
    { key: 'rc', title: 'Xe RC nổi bật', to: '/products?type=RC', items: select(['AR-TRAXXAS-XMAXX', 'AR-TRAXXAS-SLASH'], p => p.type === 'RC', 2) },
    { key: 'model', title: 'Xe Model & Trưng Bày', to: '/products?type=MODEL,DISPLAY', items: select(['AR-BBURAGO-F40', 'AR-KYOSHO-COUNTACH'], p => ['MODEL', 'DISPLAY'].includes(p.type), 2) },
    { key: 'kit', title: 'Lắp ráp LEGO & Tamiya', to: '/products?type=KIT', items: select(['AR-LEGO-911', 'AR-TAMIYA-MINI4WD'], p => p.type === 'KIT', 2) },
    { key: 'parts', title: 'Phụ kiện RC', to: '/products?grp=ACCESSORY', items: select(['AR-LIPO-2S', 'AR-FLYSKY', 'AR-CHARGER'], p => p.grp === 'ACCESSORY', 3) },
    { key: 'apparel', title: 'Trang phục đua xe ARES', to: '/products?type=APPAREL', items: products.filter(p => p.type === 'APPAREL').slice(0, 4) }
  ].filter(group => group.items.length)
}
