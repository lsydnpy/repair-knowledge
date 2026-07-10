let recognition = null
let resolvePromise = null
let rejectPromise = null
let finalText = ''

export function startVoiceInput() {
  return new Promise((resolve, reject) => {
    const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition
    if (!SpeechRecognition) {
      reject(new Error('当前浏览器不支持语音识别，请使用Chrome或Edge'))
      return
    }
    resolvePromise = resolve
    rejectPromise = reject
    finalText = ''
    recognition = new SpeechRecognition()
    recognition.lang = 'zh-CN'
    recognition.continuous = true
    recognition.interimResults = true
    recognition.onresult = (event) => {
      for (let i = event.resultIndex; i < event.results.length; i++) {
        if (event.results[i].isFinal) {
          finalText += event.results[i][0].transcript
        }
      }
    }
    recognition.onend = () => {
      if (finalText) {
        resolve(finalText)
      } else {
        reject(new Error('未识别到语音'))
      }
    }
    recognition.onerror = (event) => {
      reject(new Error(`语音识别错误：${event.error}`))
    }
    recognition.start()
  })
}

export function stopVoiceInput() {
  if (recognition) {
    recognition.stop()
    recognition = null
  }
}
