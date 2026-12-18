import { ref } from 'vue'

export const token = ref(sessionStorage.getItem('token') || '')
export const isAdmin = ref(false)
export const message = ref('')
let timer: number
export function notify(text: string) {
  message.value = text
  clearTimeout(timer)
  timer = window.setTimeout(() => message.value = '', 3200)
}
export function signOut() {
  sessionStorage.removeItem('token')
  isAdmin.value = false
  token.value = ''
  location.hash = '/login'
}
export async function api<T>(path: string, method = 'GET', data?: unknown): Promise<T> {
  const auth = token.value
  const response = await fetch('/api/' + path, {
    method,
    headers: {
      ...(auth && { Authorization: 'Bearer ' + auth }),
      ...(data !== undefined && { 'Content-Type': 'application/json' })
    },
    body: JSON.stringify(data)
  })
  if (response.status === 401 && auth && token.value === auth) signOut()
  const result = await response.json().catch(() => null)
  if (!response.ok || !result) throw new Error(result?.message || '暂时无法连接服务，请稍后重试')
  return result.data
}
export function report(error: unknown) {
  notify(error instanceof Error ? error.message : '请检查网络连接')
}
