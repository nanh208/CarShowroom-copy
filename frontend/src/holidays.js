// Danh mục giao diện ngày lễ ARES Toys: màu sắc, metadata hero, nhãn thẻ, trang trí khung UI, phụ kiện 3D & hiệu ứng đặc trưng

export const HOLIDAYS = [
  {
    key: 'none',
    name: 'Mặc định ARES',
    icon: '🏎',
    tagline: 'Showroom tiêu chuẩn v1 / v2',
    effectDesc: 'Không phủ hiệu ứng lễ hội',
    frameDesc: 'Khung hiển thị sạch chuẩn ARES',
    botCostume: 'Trang phục DRIFT 09 Gốc',
    cardBadge: '',
    cardPill: '',
    headerEmblem: '',
    heroEyebrow: 'DRIFT SERIES',
    heroScript: '',
    heroTitle: 'Đam mê,\nở một đẳng cấp khác.',
    heroSubtitle: '',
    heroCta: 'Khám phá xe RC',
    heroImage: '/images/catalog-v1/hero-reference-v1.jpg',
    heroDarkText: true,
    botGreet: 'Chào bạn! Mình là ARES-Bot 3D — nhấn vào mình hoặc gõ lệnh để mình lọc xe, thêm giỏ hoặc đưa bạn đi xem showroom nhé!',
    defaultBanner: '',
    colors: ['#7b1124', '#f05a1a', '#ffffff']
  },
  {
    key: 'christmas',
    name: 'Giáng Sinh / Noel',
    icon: '🎄',
    tagline: 'Đỏ Thông & Vàng Tuyết Trắng',
    effectDesc: 'Tuyết tinh thể 3 lớp, tuần lộc trượt tuyết & vệt sáng theo chuột',
    frameDesc: 'Tuyết đọng trên banner & thẻ ảnh, vòng lá thông + dây đèn Noel góc trang',
    botCostume: 'Đầm Noel Đỏ Chuông Vàng',
    cardBadge: '❄ NOEL',
    cardPill: 'Noel',
    headerEmblem: 'christmas',
    heroEyebrow: 'DRIFT SERIES',
    heroScript: 'Giáng sinh',
    heroTitle: '',
    heroSubtitle: 'Quà chất cho tín đồ mô hình & RC',
    heroCta: 'Xem ưu đãi Giáng sinh',
    heroImage: '/images/holidays/christmas-hero.jpg',
    heroDarkText: false,
    botGreet: 'Ho ho ho! 🎄 Mình đang đội mũ Noel đi tuần tra showroom! Bạn muốn tìm quà Giáng Sinh tầm bao nhiêu?',
    defaultBanner: 'Giáng sinh · Một chiếc xe nhỏ dành cho người bạn nhớ đến khi chọn quà.',
    colors: ['#b91c1c', '#15803d', '#f59e0b']
  },
  {
    key: 'tet',
    name: 'Tết Nguyên Đán',
    icon: '🧧',
    tagline: 'Đỏ Son & Mai Vàng Phát Lộc',
    effectDesc: 'Hoa mai vàng, đào hồng, bao lì xì bay & pháo hoa đa tầng theo chuột',
    frameDesc: 'Khung gấm vàng phát lộc trên banner/thẻ ảnh, cành mai đào & lồng đèn lụa 2 góc',
    botCostume: 'Áo Dài Tết Hoa Mai Đỏ Vàng',
    cardBadge: '🧧 TẾT',
    cardPill: 'Tết',
    headerEmblem: 'tet',
    heroEyebrow: 'DRIFT SERIES',
    heroScript: 'Tết',
    heroTitle: 'Đam mê,\nở một đẳng cấp khác.',
    heroSubtitle: '',
    heroCta: 'Khám phá xe RC',
    heroImage: '/images/holidays/tet-hero.jpg',
    heroDarkText: true,
    botGreet: 'Chúc mừng năm mới! 🧧 Cần mình lọc ngay vài siêu xe đỏ rực lấy hên đầu năm hay mở trang Flash Sale không?',
    defaultBanner: 'Tết Nguyên đán · Khai xuân bằng chiếc xe đầu tiên trong bộ sưu tập năm nay.',
    colors: ['#c81e1e', '#eab308', '#fef3c7']
  },
  {
    key: 'spring',
    name: 'Mùa Xuân / Hoa Đào',
    icon: '🌸',
    tagline: 'Hồng Anh Đào & Vàng Nhạt',
    effectDesc: 'Cánh hoa anh đào bay theo gió & ánh sáng xuân hồng phấn',
    frameDesc: 'Viền kép vàng hồng thanh mảnh, cành hoa anh đào & đèn lồng giấy dịu nhẹ',
    botCostume: 'Set Lễ Hội Đỏ Vàng DRIFT 09',
    cardBadge: '🌸 XUÂN',
    cardPill: 'Xuân',
    headerEmblem: 'spring',
    heroEyebrow: 'DRIFT SERIES',
    heroScript: 'Mùa Xuân',
    heroTitle: 'Đam mê,\nở một đẳng cấp khác.',
    heroSubtitle: '',
    heroCta: 'Khám phá xe RC',
    heroImage: '/images/holidays/spring-hero.jpg',
    heroDarkText: true,
    botGreet: 'Chào Xuân rực rỡ! 🌸 Cùng Quýt Nhỏ dạo showroom ngắm bộ sưu tập sắc Xuân mới nhất nhé!',
    defaultBanner: 'Mùa xuân · Thêm một sắc màu mới lên kệ xe của bạn.',
    colors: ['#db2777', '#f472b6', '#fdf2f8']
  },
  {
    key: 'valentine',
    name: 'Valentine 14/2',
    icon: '💝',
    tagline: 'Hồng Ruby & Cánh Hoa Hồng',
    effectDesc: 'Tim pha lê gradient, cánh hoa hồng & bokeh lấp lánh theo chuột',
    frameDesc: 'Viền ren trái tim trên khung ảnh & banner, dải ruy-băng hồng hai góc trang',
    botCostume: 'Set Lễ Hội Đỏ Vàng DRIFT 09',
    cardBadge: '💝 14/2',
    cardPill: '14/2',
    headerEmblem: 'valentine',
    heroEyebrow: 'DRIFT SERIES',
    heroScript: 'Valentine',
    heroTitle: 'Đam mê,\nở một đẳng cấp khác.',
    heroSubtitle: '',
    heroCta: 'Khám phá xe RC',
    heroImage: '/images/holidays/valentine-hero.jpg',
    heroDarkText: false,
    botGreet: 'Happy Valentine! 💝 Để mình chọn giúp bạn một chiếc mô hình làm quà thật ấn tượng hoặc gói combo đôi nhé!',
    defaultBanner: 'Valentine · Tặng người thương mẫu xe họ vẫn dừng lại ngắm.',
    colors: ['#db2777', '#fb7185', '#ffe4e6']
  },
  {
    key: 'midautumn',
    name: 'Tết Trung Thu',
    icon: '🏮',
    tagline: 'Vàng Trăng Rằm & Chàm Đêm',
    effectDesc: 'Đèn hoa đăng ánh lửa, sao lấp lánh & ánh trăng rằm ấm áp',
    frameDesc: 'Khung mây vàng cổ điển quanh banner/ảnh, đèn ông sao & vầng trăng góc trang',
    botCostume: 'Váy Thỏ Ngọc Trăng Vàng / Đêm Trăng',
    cardBadge: '🏮 TRUNG THU',
    cardPill: 'Trung Thu',
    headerEmblem: 'midautumn',
    heroEyebrow: 'DRIFT SERIES',
    heroScript: 'Bộ sưu tập Trung Thu',
    heroTitle: '',
    heroSubtitle: 'Xe mô hình dành cho người đam mê sưu tầm.',
    heroCta: 'Khám phá xe RC',
    heroImage: '/images/holidays/midautumn-hero.jpg',
    heroDarkText: false,
    botGreet: 'Đêm hội Trăng Rằm vui vẻ! 🏮 Mình gợi ý nhanh các mẫu xe RC điều khiển siêu vui cho bé và cả nhà nhé!',
    defaultBanner: 'Trung thu · Dưới ánh trăng rằm, cùng mở hộp và chạy vòng xe đầu tiên.',
    colors: ['#d97706', '#f59e0b', '#0f1e36']
  },
  {
    key: 'halloween',
    name: 'Halloween',
    icon: '🎃',
    tagline: 'Cam Bí Ngô & Tím Huyền Bí',
    effectDesc: 'Dơi vỗ cánh, ma chibi ma thuật & đom đóm phát sáng theo chuột',
    frameDesc: 'Mạng nhện SVG góc ảnh/banner, chú nhện thả tơ & bí ngô phát sáng 2 góc',
    botCostume: 'Váy Phù Thủy Bí Ngô Halloween',
    cardBadge: '🎃 SPOOKY',
    cardPill: 'Spooky',
    headerEmblem: 'halloween',
    heroEyebrow: 'DRIFT SERIES',
    heroScript: '',
    heroTitle: 'Đam mê,\nở một đẳng cấp khác.',
    heroSubtitle: '',
    heroCta: 'Khám phá xe RC',
    heroImage: '/images/catalog-v1/hero-reference-v1.jpg',
    heroBackdrop: '/images/holidays/halloween-banner.jpg',
    heroDarkText: false,
    botGreet: 'Boo! 🎃 Đêm Halloween săn ngay siêu xe bản đen huyền bí hay vào sàn Đấu giá không nào?',
    defaultBanner: 'Halloween · Khi phố lên đèn, những chiếc xe sắc tối bước ra đường đua.',
    colors: ['#ea580c', '#7c3aed', '#1f1635']
  },
  {
    key: 'national',
    name: 'Lễ 30/4 – 2/9',
    icon: '🎆',
    tagline: 'Cờ Đỏ Sao Vàng Rực Rỡ',
    effectDesc: 'Pháo hoa đại lễ liên hoàn, sao vàng & kim tuyến lấp lánh',
    frameDesc: 'Dây cờ hội & khung ruy-băng đỏ-vàng trên hero, banner và thẻ sản phẩm',
    botCostume: 'Set Lễ Hội Đỏ Vàng DRIFT 09',
    cardBadge: '★ ĐẠI LỄ',
    cardPill: '2/9',
    headerEmblem: 'national',
    heroEyebrow: 'BỘ SƯU TẬP ĐẶC BIỆT',
    heroScript: 'QUỐC KHÁNH VIỆT NAM',
    heroTitle: '2/9',
    heroSubtitle: 'Kỷ niệm Đại Lễ Dân Tộc · Tự hào Việt Nam',
    heroCta: 'Khám phá xe RC',
    heroImage: '/images/catalog-v1/hero-reference-v1.jpg',
    heroBackdrop: '/images/holidays/national-banner.jpg',
    heroDarkText: false,
    botGreet: 'Mừng Đại Lễ! 🎆 Bạn cần mình tìm mẫu xe ưu đãi freeship hay dẫn tới khu vực Flash Sale ngay không?',
    defaultBanner: 'Quốc khánh Việt Nam · Sắc đỏ sao vàng trên đường đua mô hình.',
    colors: ['#dc2626', '#facc15', '#fef9c3']
  },
  {
    key: 'blackfriday',
    name: 'Black Friday',
    icon: '⚡',
    tagline: 'Đen Carbon & Tia Lửa Neon',
    effectDesc: 'Tia sáng tốc độ neon, chớp năng lượng & tia lửa theo chuột',
    frameDesc: 'Ngàm góc HUD Cyber Neon trên mọi khung ảnh, banner & dải tốc độ flash sale',
    botCostume: 'Trang phục DRIFT 09 Đen Vàng',
    cardBadge: '⚡ SALE',
    cardPill: 'Sale',
    headerEmblem: 'blackfriday',
    heroEyebrow: 'DRIFT SERIES',
    heroScript: 'BLACK FRIDAY',
    heroTitle: 'Đam mê,\nở một đẳng cấp khác.',
    heroSubtitle: '',
    heroCta: 'Săn Flash Sale',
    heroImage: '/images/catalog-v1/hero-reference-v1.jpg',
    heroBackdrop: '/images/holidays/blackfriday-banner.jpg',
    heroDarkText: false,
    botGreet: 'BLACK FRIDAY BÙNG NỔ! ⚡ Nhấn vào mình để săn Flash Sale, lọc xe giảm sâu hoặc kiểm tra giỏ hàng ngay!',
    defaultBanner: 'Black Friday · Tìm mẫu xe trong danh sách yêu thích của bạn tại khu ưu đãi.',
    colors: ['#f97316', '#ef4444', '#18181b']
  },
  {
    key: 'kitty',
    name: 'Hello Kitty Racing',
    icon: '🎀',
    tagline: 'Showroom hồng cherry',
    effectDesc: 'Sao ánh kim và vệt cờ caro',
    frameDesc: 'Decal nơ, cờ đua và sticker theo từng khu vực',
    botCostume: '',
    cardBadge: '',
    cardPill: '',
    headerEmblem: 'kitty',
    heroEyebrow: 'Hello Kitty Racing',
    heroScript: '',
    heroTitle: 'Đam mê\nxe mô hình',
    heroSubtitle: '',
    heroCta: 'Khám phá xe RC',
    heroImage: '/images/holidays/kitty-showroom-v2.jpg',
    heroDarkText: true,
    defaultBanner: 'Hello Kitty Racing',
    colors: ['#a50931', '#ee9bb1', '#fff5f5']
  }
]

export function getHolidayMeta(key) {
  return HOLIDAYS.find(h => h.key === key) || HOLIDAYS[0]
}

const showcaseVariants = {
  christmas: false,
  tet: true,
  spring: true,
  valentine: true,
  midautumn: true,
  halloween: true,
  national: false
}

export function getHolidayShowcase(key, mode) {
  if (!Object.hasOwn(showcaseVariants, key)) return ''
  const variant = showcaseVariants[key] && mode === 'dark' ? '-dark' : ''
  return `/images/holidays/${key}${variant}-showcase.jpg`
}

export function resolveHoliday(holiday, auto) {
  if (holiday && holiday !== 'none' && HOLIDAYS.some(h => h.key === holiday)) return holiday
  if (auto) {
    const now = new Date()
    const m = now.getMonth() + 1, day = now.getDate()
    if (m === 12 && day <= 26) return 'christmas'
    if ((m === 1 && day >= 15) || (m === 2 && day <= 10)) return 'tet'
    if (m === 2 && day >= 11 && day <= 15) return 'valentine'
    if ((m === 2 && day >= 16) || (m === 3 && day <= 15)) return 'spring'
    if ((m === 4 && day >= 27) || (m === 5 && day <= 2) || (m === 8 && day >= 28) || (m === 9 && day <= 4)) return 'national'
    if (m === 9 && day >= 10) return 'midautumn'
    if (m === 10 && day >= 20) return 'halloween'
    if (m === 11 && day >= 20) return 'blackfriday'
  }
  return 'none'
}
