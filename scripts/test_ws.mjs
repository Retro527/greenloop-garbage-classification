const BASE = 'http://127.0.0.1:8081/api'

async function call(path, { method = 'GET', token, body } = {}) {
  const headers = { 'Content-Type': 'application/json' }
  if (token) headers.Authorization = `Bearer ${token}`
  const res = await fetch(BASE + path, { method, headers, body: body ? JSON.stringify(body) : undefined })
  const json = await res.json()
  if (!res.ok || json.code !== 0) throw new Error(JSON.stringify(json))
  return json.data
}

const user = await call('/auth/login', { method: 'POST', body: { username: 'user', password: 'user123' } })
const recycler = await call('/auth/login', { method: 'POST', body: { username: 'recycler', password: 'recycler123' } })
const addresses = await call('/addresses', { token: user.token })
const items = await call('/items')
const item = items.find(i => i.categoryName === '可回收物')
const tomorrow = new Date(Date.now() + 86400000).toISOString().slice(0, 10)

const received = new Promise((resolve, reject) => {
  const ws = new WebSocket(`ws://127.0.0.1:8081/ws?token=${encodeURIComponent(recycler.token)}`)
  const timer = setTimeout(() => { ws.close(); reject(new Error('WebSocket message timeout')) }, 8000)
  ws.onmessage = (event) => {
    const data = JSON.parse(event.data)
    if (data.type === 'MESSAGE' && data.message?.type === 'ORDER') {
      clearTimeout(timer)
      ws.close()
      resolve(data.message)
    }
  }
  ws.onerror = () => reject(new Error('WebSocket error'))
  ws.onopen = async () => {
    await call('/orders', {
      method: 'POST', token: user.token,
      body: {
        addressId: addresses[0].id,
        appointmentDate: tomorrow,
        timeSlot: '14:00-18:00',
        remark: 'WebSocket smoke test',
        items: [{ itemId: item.id, estimatedWeight: 1.5 }]
      }
    })
  }
})

const message = await received
console.log('WS OK:', message.title, '-', message.content)
