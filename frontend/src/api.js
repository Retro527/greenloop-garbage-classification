const BASE = import.meta.env.VITE_API_BASE || '/api'

function getToken() {
  return localStorage.getItem('gl_token')
}

export async function request(path, { method = 'GET', body, headers = {} } = {}) {
  const options = { method, headers: { ...headers } }
  if (body !== undefined) {
    options.headers['Content-Type'] = 'application/json'
    options.body = JSON.stringify(body)
  }
  const token = getToken()
  if (token) options.headers.Authorization = `Bearer ${token}`

  let response
  try {
    response = await fetch(BASE + path, options)
  } catch (e) {
    throw new Error('网络连接失败，请确认后端已启动')
  }
  let payload = null
  try {
    payload = await response.json()
  } catch (e) {
    // ignore non-json errors
  }
  if (response.status === 401) {
    window.dispatchEvent(new CustomEvent('gl-unauthorized'))
  }
  if (!response.ok || (payload && payload.code !== 0)) {
    throw new Error(payload?.message || `请求失败（${response.status}）`)
  }
  return payload?.data
}

export const get = (path) => request(path)
export const post = (path, body) => request(path, { method: 'POST', body })
export const put = (path, body) => request(path, { method: 'PUT', body })
export const del = (path) => request(path, { method: 'DELETE' })
