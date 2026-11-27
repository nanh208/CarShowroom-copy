// Flash-sale schedules are stored as Vietnam local time by the backend.
export function saleTimestamp(value) {
  if (typeof value === 'number') return value
  if (!value) return NaN
  const text = String(value).trim()
  return Date.parse(/(?:Z|[+-]\d{2}:?\d{2})$/i.test(text) ? text : text + '+07:00')
}

export function flashPhase(entries = [], now = Date.now()) {
  const sales = entries.map(entry => entry.flash || entry)
    .filter(sale => sale.active !== false)
    .map(sale => ({ start: saleTimestamp(sale.startTime), end: saleTimestamp(sale.endTime) }))
    .filter(sale => Number.isFinite(sale.start) && Number.isFinite(sale.end) && sale.end > sale.start)
  const live = sales.filter(sale => sale.start <= now && sale.end > now).sort((a,b) => a.end-b.end)[0]
  if (live) return { status: 'live', label: 'Kết thúc sau', target: live.end }
  const upcoming = sales.filter(sale => sale.start > now).sort((a,b) => a.start-b.start)[0]
  if (upcoming) return { status: 'upcoming', label: 'Bắt đầu sau', target: upcoming.start }
  const ended = sales.filter(sale => sale.end <= now).sort((a,b) => b.end-a.end)[0]
  return ended ? { status: 'ended', label: 'Flash sale đã kết thúc', target: ended.end }
    : { status: 'empty', label: 'Chưa có lịch Flash sale', target: null }
}

export function countdownParts(target, now = Date.now()) {
  const seconds = target == null ? 0 : Math.max(0, Math.ceil((target-now)/1000))
  return [{ label: 'Giờ', value: Math.floor(seconds/3600) },
    { label: 'Phút', value: Math.floor(seconds%3600/60) },
    { label: 'Giây', value: seconds%60 }]
    .map(part => ({ ...part, value: String(part.value).padStart(2,'0') }))
}
