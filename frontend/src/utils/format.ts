const zone = 'Asia/Shanghai'
const currency = new Intl.NumberFormat('zh-CN', { style: 'currency', currency: 'CNY' })
const shortDate = new Intl.DateTimeFormat('sv-SE', { timeZone: zone, year: 'numeric', month: '2-digit', day: '2-digit' })
const dateTime = new Intl.DateTimeFormat('sv-SE', { timeZone: zone, year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' })

export const money = (value?: number | null) => value == null ? '—' : currency.format(value)
export const today = () => shortDate.format(new Date())
export const timeLabel = (value?: string | null) => value?.slice(0, 5) || '—'
export function timestamp(value?: string | null) {
  if (!value) return '—'
  if (!/(?:Z|[+-]\d{2}:\d{2})$/.test(value)) return value.replace('T', ' ').slice(0, 16)
  return dateTime.format(new Date(value))
}
export function addDays(date: string, days: number) {
  const day = new Date(date + 'T00:00:00Z')
  day.setUTCDate(day.getUTCDate() + days)
  return day.toISOString().slice(0, 10)
}
export function monday(date = today()) {
  const weekday = new Date(date + 'T00:00:00Z').getUTCDay()
  return addDays(date, -((weekday + 6) % 7))
}
export const isUpcoming = (date: string, time: string) => Date.parse(date + 'T' + time + '+08:00') > Date.now()
