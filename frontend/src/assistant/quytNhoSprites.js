// HD 2x Retina Costume Manifest for Quýt Nhỏ (DRIFT 09 + Holiday Costumes)

function buildCostume(key, meta) {
  const base = `/images/quytnho/costumes/${key}`
  return {
    key,
    ...meta,
    avatar: `${base}/avatar.png`,
    views: {
      front: `${base}/front.png`,
      frontLeft: `${base}/front-left.png`,
      left: `${base}/left.png`,
      back: `${base}/back.png`,
      right: `${base}/right.png`,
      frontRight: `${base}/front-right.png`
    }
  }
}

export const QUYTNHO_COSTUMES = {
  default: buildCostume('default', {
    label: 'DRIFT 09 Gốc',
    shortLabel: 'DRIFT 09',
    icon: '09',
    badgeBg: 'linear-gradient(135deg, #ffd83d, #facc15)',
    badgeColor: '#1f2937',
    borderColor: '#eab308',
    headBg: '#1c1917',
    greeting: 'Chào bạn! Mình là Quýt Nhỏ. Nhấn vào mình hoặc gõ lệnh để mình lọc xe, thêm giỏ hoặc dẫn bạn đi xem showroom nhé!'
  }),
  tet: buildCostume('tet', {
    label: 'Tết Áo Dài Hoa Mai',
    shortLabel: 'Tết Áo Dài',
    icon: 'Tết',
    badgeBg: 'linear-gradient(135deg, #dc2626, #b91c1c)',
    badgeColor: '#fef08a',
    borderColor: '#f59e0b',
    headBg: '#7f1d1d',
    greeting: 'Chúc mừng năm mới! Quýt Nhỏ đã diện Áo Dài Hoa Mai rồi nè! Để mình lọc ngay vài siêu xe đỏ rực lấy hên đầu năm nhé?'
  }),
  tet_drift: buildCostume('tet_drift', {
    label: 'Lễ Hội Đỏ Vàng DRIFT 09',
    shortLabel: 'Lễ Hội 09',
    icon: 'Lễ',
    badgeBg: 'linear-gradient(135deg, #be123c, #e11d48)',
    badgeColor: '#fde047',
    borderColor: '#f43f5e',
    headBg: '#881337',
    greeting: 'Rực rỡ ngày hội! Quýt Nhỏ mặc set Đỏ Vàng DRIFT 09 sẵn sàng săn quà & ưu đãi sưu tầm cùng bạn đây!'
  }),
  christmas: buildCostume('christmas', {
    label: 'Giáng Sinh Noel',
    shortLabel: 'Noel',
    icon: 'Noel',
    badgeBg: 'linear-gradient(135deg, #b91c1c, #15803d)',
    badgeColor: '#ffffff',
    borderColor: '#dc2626',
    headBg: '#7f1d1d',
    greeting: 'Merry Christmas! Quýt Nhỏ đã lên đồ Noel chuông vàng đây! Bạn muốn tìm quà Giáng Sinh tầm bao nhiêu nè?'
  }),
  halloween: buildCostume('halloween', {
    label: 'Phù Thủy Halloween',
    shortLabel: 'Halloween',
    icon: 'HW',
    badgeBg: 'linear-gradient(135deg, #5b21b6, #ea580c)',
    badgeColor: '#fef3c7',
    borderColor: '#f97316',
    headBg: '#3b0764',
    greeting: 'Trick or Treat! Phù thủy Quýt Nhỏ mời bạn săn siêu xe bản giới hạn hoặc ghé sàn Đấu giá đêm nay nhé!'
  }),
  midautumn: buildCostume('midautumn', {
    label: 'Trung Thu Trăng Vàng',
    shortLabel: 'Trung Thu',
    icon: 'TT',
    badgeBg: 'linear-gradient(135deg, #f59e0b, #d97706)',
    badgeColor: '#1f2937',
    borderColor: '#fbbf24',
    headBg: '#78350f',
    greeting: 'Đêm hội Trăng Rằm vui vẻ! Quýt Nhỏ Thỏ Ngọc Trăng Vàng gợi ý nhanh mấy mẫu xe RC siêu vui cho cả nhà nhé!'
  }),
  midautumn_night: buildCostume('midautumn_night', {
    label: 'Trung Thu Đêm Trăng',
    shortLabel: 'Đêm Trăng',
    icon: 'Đêm',
    badgeBg: 'linear-gradient(135deg, #312e81, #4338ca)',
    badgeColor: '#fde047',
    borderColor: '#818cf8',
    headBg: '#1e1b4b',
    greeting: 'Trăng rằm lung linh! Quýt Nhỏ bản Đêm Trăng đã sẵn sàng tìm mô hình phát sáng & sưu tầm cực đẹp cho bạn!'
  })
}

export const QUYTNHO_COSTUME_LIST = Object.values(QUYTNHO_COSTUMES)

export function resolveCostumeKey(holiday, mode = 'light', override = 'auto') {
  if (override && override !== 'auto' && QUYTNHO_COSTUMES[override]) return override
  switch (holiday) {
    case 'tet':
      return 'tet'
    case 'christmas':
      return 'christmas'
    case 'halloween':
      return 'halloween'
    case 'midautumn':
      return mode === 'dark' ? 'midautumn_night' : 'midautumn'
    case 'national':
    case 'valentine':
    case 'spring':
    case 'kitty':
      return 'tet_drift'
    default:
      return 'default'
  }
}

export function getCostumeMeta(key) {
  return QUYTNHO_COSTUMES[key] || QUYTNHO_COSTUMES.default
}

const preloadedCostumes = new Set()
export function preloadCostume(key) {
  const c = getCostumeMeta(key)
  if (preloadedCostumes.has(c.key) || typeof Image === 'undefined') return
  preloadedCostumes.add(c.key)
  const urls = [c.avatar, ...Object.values(c.views)]
  urls.forEach(src => {
    const img = new Image()
    img.src = src
    if (typeof img.decode === 'function') img.decode().catch(() => {})
  })
}
