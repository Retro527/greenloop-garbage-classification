export const STATUS = {
  PENDING_DISPATCH: { text: '待派单', cls: 'amber' },
  ACCEPTED: { text: '已接单', cls: 'blue' },
  IN_PROGRESS: { text: '服务中', cls: 'purple' },
  COMPLETED: { text: '已完成', cls: 'green' },
  CANCELLED: { text: '已取消', cls: 'gray' },
  CLOSED_TIMEOUT: { text: '已关闭', cls: 'gray' }
}

export function statusText(status) {
  return STATUS[status]?.text || status || '未知'
}

export function statusClass(status) {
  return STATUS[status]?.cls || 'gray'
}

export const ROLE_TEXT = { USER: '居民', RECYCLER: '回收员', ADMIN: '管理员' }

export function formatDate(value) {
  if (!value) return '—'
  const d = new Date(value)
  if (Number.isNaN(d.getTime())) return value
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

export function formatDateTime(value) {
  if (!value) return '—'
  const d = new Date(value)
  if (Number.isNaN(d.getTime())) return value
  return `${formatDate(value)} ${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
}

export function relativeTime(value) {
  if (!value) return ''
  const t = new Date(value).getTime()
  const diff = Math.max(0, Date.now() - t)
  const mins = Math.floor(diff / 60000)
  if (mins < 1) return '刚刚'
  if (mins < 60) return `${mins} 分钟前`
  const hours = Math.floor(mins / 60)
  if (hours < 24) return `${hours} 小时前`
  const days = Math.floor(hours / 24)
  if (days < 7) return `${days} 天前`
  return formatDate(value)
}

export function todayISO() {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

export function addDaysISO(days) {
  const d = new Date()
  d.setDate(d.getDate() + days)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

export function weekday(dateStr) {
  const d = new Date(dateStr + 'T00:00:00')
  return ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][d.getDay()]
}

export function weightText(value) {
  if (value === null || value === undefined) return '—'
  return `${Number(value).toFixed(1)} kg`
}

export function moneyText(value) {
  return Number(value || 0).toFixed(0)
}
