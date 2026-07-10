import request from './request'
import { getToken } from '@/utils/auth'

export function chatAi(data) {
  return request({
    url: '/chat/message',
    method: 'post',
    silent: true,
    data: { sessionId: data.sessionId, content: data.message || data.prompt || data.content }
  })
}

export function chatAiSSE(message, callbacks) {
  const baseURL = import.meta.env.VITE_API_BASE_URL || '/api'
  const { onDelta, onError, onEnd } = callbacks

  return fetch(baseURL + '/chat/message', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${getToken()}`
    },
    body: JSON.stringify({ message })
  }).then(async response => {
    if (!response.ok) throw new Error('网络异常')
    const reader = response.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''

    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })
      const lines = buffer.split('\n')
      buffer = lines.pop() || ''
      for (const line of lines) {
        if (line.startsWith('data:')) {
          const jsonStr = line.substring(5).trim()
          if (!jsonStr) continue
          try {
            const data = JSON.parse(jsonStr)
            if (data.type === 'delta') onDelta(data.content)
            else if (data.type === 'error') onError(data.message)
            else if (data.type === 'end') onEnd(data)
          } catch (e) { console.error('SSE parse error:', e) }
        }
      }
    }
  })
}
