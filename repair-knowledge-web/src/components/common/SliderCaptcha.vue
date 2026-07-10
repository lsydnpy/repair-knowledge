<template>
  <div class="slider-captcha-wrapper">
    <div class="captcha-title">拖动滑块完成安全验证</div>
    <div class="captcha-close" @click="handleClose">×</div>

    <div class="captcha-container" ref="containerRef">
      <canvas ref="bgCanvas" class="bg-canvas" :width="width" :height="height"></canvas>
      <canvas
        ref="puzzleCanvas"
        class="puzzle-canvas"
        :width="puzzleSize"
        :height="height"
        :style="puzzleStyle"
      ></canvas>
      <div v-if="showSuccess" class="success-overlay">
        <div class="success-text">✓ 验证成功</div>
      </div>
      <div v-if="showFail" class="fail-overlay">
        <div class="fail-text">✗ 验证失败，请重试</div>
      </div>
    </div>

    <div class="slider-track" ref="trackRef">
      <div class="slider-bg" :style="sliderBgStyle"></div>
      <div class="slider-text">{{ sliderText }}</div>
      <div
        class="slider-btn"
        :class="{ active: isDragging, success: showSuccess }"
        :style="sliderBtnStyle"
        @mousedown="handleMouseDown"
        @touchstart.prevent="handleTouchStart"
      >
        <span v-if="showSuccess">✓</span>
        <span v-else-if="showFail">✗</span>
        <span v-else>→</span>
      </div>
    </div>

    <div class="captcha-actions">
      <button class="action-btn refresh" @click="refresh" title="刷新">
        <svg viewBox="0 0 24 24" width="16" height="16">
          <path fill="currentColor" d="M17.65 6.35A7.958 7.958 0 0 0 12 4a8 8 0 0 0-8 8 8 8 0 0 0 8 8c3.73 0 6.84-2.55 7.73-6h-2.08A5.99 5.99 0 0 1 12 18a6 6 0 0 1-6-6 6 6 0 0 1 6-6c1.66 0 3.14.69 4.22 1.78L13 11h7V4l-2.35 2.35z"/>
        </svg>
      </button>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick } from 'vue'

const props = defineProps({
  width: { type: Number, default: 320 },
  height: { type: Number, default: 160 },
  tolerance: { type: Number, default: 5 }
})

const emit = defineEmits(['success', 'fail', 'close'])

const trackRef = ref(null)
const bgCanvas = ref(null)
const puzzleCanvas = ref(null)

const puzzleSize = 50
const sliderX = ref(0)
const isDragging = ref(false)
const showSuccess = ref(false)
const showFail = ref(false)
const targetX = ref(0)
const startX = ref(0)
const currentShape = ref('puzzle')
const currentBgStyle = ref(0)

const sliderText = computed(() => {
  if (showSuccess.value) return '验证成功'
  if (showFail.value) return '验证失败'
  return '拖动滑块完成拼图'
})

const puzzleStyle = computed(() => ({
  left: `${sliderX.value}px`,
  opacity: showSuccess.value ? 1 : 0.9
}))

const sliderBgStyle = computed(() => ({
  width: `${sliderX.value}px`
}))

const sliderBtnStyle = computed(() => ({
  transform: `translateX(${sliderX.value}px)`
}))

const shapes = ['puzzle', 'square', 'triangle', 'trapezoid']

const bgStyles = [
  { name: 'gradient1', colors: ['#1a1a2e', '#16213e', '#0f3460'] },
  { name: 'gradient2', colors: ['#0f2027', '#203a43', '#2c5364'] },
  { name: 'gradient3', colors: ['#232526', '#414345'] },
  { name: 'gradient4', colors: ['#1e3c72', '#2a5298'] },
  { name: 'gradient5', colors: ['#000428', '#004e92'] },
  { name: 'gradient6', colors: ['#1a1a1a', '#4a4a4a'] },
  { name: 'gradient7', colors: ['#0f0c29', '#302b63', '#24243e'] },
  { name: 'gradient8', colors: ['#141e30', '#243b55'] },
  { name: 'gradient9', colors: ['#000000', '#434343'] },
  { name: 'gradient10', colors: ['#2c3e50', '#34495e'] }
]

function random(min, max) {
  return Math.floor(Math.random() * (max - min + 1)) + min
}

function drawShape(ctx, x, y, size, shape, isClip = false) {
  ctx.beginPath()
  const half = size / 2

  switch (shape) {
    case 'puzzle':
      ctx.moveTo(x, y)
      ctx.lineTo(x + size * 0.35, y)
      ctx.arc(x + size * 0.35, y - half * 0.3, half * 0.3, Math.PI * 0.5, Math.PI * 1.5, true)
      ctx.lineTo(x + size * 0.65, y)
      ctx.lineTo(x + size, y)
      ctx.lineTo(x + size, y + size * 0.35)
      ctx.arc(x + size + half * 0.3, y + size * 0.35, half * 0.3, Math.PI, 0, true)
      ctx.lineTo(x + size, y + size * 0.65)
      ctx.lineTo(x + size, y + size)
      ctx.lineTo(x + size * 0.65, y + size)
      ctx.arc(x + size * 0.65, y + size + half * 0.3, half * 0.3, Math.PI * 1.5, Math.PI * 0.5, true)
      ctx.lineTo(x + size * 0.35, y + size)
      ctx.lineTo(x, y + size)
      ctx.lineTo(x, y + size * 0.65)
      ctx.arc(x - half * 0.3, y + size * 0.65, half * 0.3, 0, Math.PI, true)
      ctx.lineTo(x, y + size * 0.35)
      ctx.lineTo(x, y)
      break
    case 'square':
      ctx.rect(x, y, size, size)
      break
    case 'triangle':
      ctx.moveTo(x + half, y)
      ctx.lineTo(x + size, y + size)
      ctx.lineTo(x, y + size)
      ctx.closePath()
      break
    case 'trapezoid':
      ctx.moveTo(x + size * 0.2, y)
      ctx.lineTo(x + size * 0.8, y)
      ctx.lineTo(x + size, y + size)
      ctx.lineTo(x, y + size)
      ctx.closePath()
      break
  }

  if (isClip) {
    ctx.clip()
  } else {
    ctx.closePath()
  }
}

let targetY = 0
let bgImageData = null
let puzzleImageData = null

function drawBackground() {
  const canvas = bgCanvas.value
  if (!canvas) return
  const ctx = canvas.getContext('2d')
  const w = props.width
  const h = props.height

  ctx.clearRect(0, 0, w, h)

  const style = bgStyles[currentBgStyle.value]
  const gradient = ctx.createLinearGradient(0, 0, w, h)
  style.colors.forEach((color, i) => {
    gradient.addColorStop(i / (style.colors.length - 1), color)
  })
  ctx.fillStyle = gradient
  ctx.fillRect(0, 0, w, h)

  for (let i = 0; i < 30; i++) {
    ctx.beginPath()
    ctx.arc(random(0, w), random(0, h), random(1, 3), 0, Math.PI * 2)
    ctx.fillStyle = `rgba(255, 255, 255, ${random(3, 15) / 100})`
    ctx.fill()
  }

  for (let i = 0; i < 8; i++) {
    ctx.beginPath()
    ctx.moveTo(random(0, w), random(0, h))
    ctx.lineTo(random(0, w), random(0, h))
    ctx.strokeStyle = `rgba(255, 255, 255, ${random(3, 10) / 100})`
    ctx.lineWidth = random(1, 2)
    ctx.stroke()
  }

  for (let i = 0; i < 5; i++) {
    const x = random(0, w)
    const y = random(0, h)
    const r = random(20, 60)
    ctx.beginPath()
    ctx.arc(x, y, r, 0, Math.PI * 2)
    const g = ctx.createRadialGradient(x, y, 0, x, y, r)
    g.addColorStop(0, `rgba(255, 255, 255, ${random(3, 8) / 100})`)
    g.addColorStop(1, 'rgba(255, 255, 255, 0)')
    ctx.fillStyle = g
    ctx.fill()
  }

  ctx.save()
  drawShape(ctx, targetX.value, targetY, puzzleSize, currentShape.value, true)
  ctx.fillStyle = 'rgba(0, 0, 0, 0.4)'
  ctx.fillRect(0, 0, w, h)
  ctx.restore()

  ctx.save()
  drawShape(ctx, targetX.value, targetY, puzzleSize, currentShape.value)
  ctx.shadowColor = 'rgba(0, 0, 0, 0.5)'
  ctx.shadowBlur = 10
  ctx.shadowOffsetX = 3
  ctx.shadowOffsetY = 3
  ctx.strokeStyle = 'rgba(255, 255, 255, 0.6)'
  ctx.lineWidth = 2
  ctx.stroke()
  ctx.restore()

  bgImageData = ctx.getImageData(0, 0, w, h)
}

function drawPuzzlePiece() {
  const canvas = puzzleCanvas.value
  if (!canvas) return
  const ctx = canvas.getContext('2d')
  const w = puzzleSize
  const h = props.height

  ctx.clearRect(0, 0, w, h)

  ctx.save()
  drawShape(ctx, 0, targetY, puzzleSize, currentShape.value, true)

  const style = bgStyles[currentBgStyle.value]
  const gradient = ctx.createLinearGradient(0, 0, props.width, props.height)
  style.colors.forEach((color, i) => {
    gradient.addColorStop(i / (style.colors.length - 1), color)
  })
  ctx.fillStyle = gradient
  ctx.fillRect(-sliderX.value, 0, props.width, h)

  for (let i = 0; i < 30; i++) {
    ctx.beginPath()
    ctx.arc(random(0, props.width) - sliderX.value, random(0, h), random(1, 3), 0, Math.PI * 2)
    ctx.fillStyle = `rgba(255, 255, 255, ${random(3, 15) / 100})`
    ctx.fill()
  }

  for (let i = 0; i < 8; i++) {
    ctx.beginPath()
    ctx.moveTo(random(0, props.width) - sliderX.value, random(0, h))
    ctx.lineTo(random(0, props.width) - sliderX.value, random(0, h))
    ctx.strokeStyle = `rgba(255, 255, 255, ${random(3, 10) / 100})`
    ctx.lineWidth = random(1, 2)
    ctx.stroke()
  }

  for (let i = 0; i < 5; i++) {
    const x = random(0, props.width) - sliderX.value
    const y = random(0, h)
    const r = random(20, 60)
    ctx.beginPath()
    ctx.arc(x, y, r, 0, Math.PI * 2)
    const g = ctx.createRadialGradient(x, y, 0, x, y, r)
    g.addColorStop(0, `rgba(255, 255, 255, ${random(3, 8) / 100})`)
    g.addColorStop(1, 'rgba(255, 255, 255, 0)')
    ctx.fillStyle = g
    ctx.fill()
  }

  ctx.restore()

  ctx.save()
  drawShape(ctx, 0, targetY, puzzleSize, currentShape.value)
  ctx.strokeStyle = 'rgba(255, 255, 255, 0.8)'
  ctx.lineWidth = 2
  ctx.stroke()
  ctx.restore()

  puzzleImageData = ctx.getImageData(0, 0, w, h)
}

function initCaptcha() {
  currentShape.value = shapes[random(0, shapes.length - 1)]
  currentBgStyle.value = random(0, bgStyles.length - 1)
  targetX.value = random(puzzleSize + 20, props.width - puzzleSize - 20)
  targetY = random(20, props.height - puzzleSize - 20)
  sliderX.value = 0
  showSuccess.value = false
  showFail.value = false

  nextTick(() => {
    drawBackground()
    drawPuzzlePiece()
  })
}

function refresh() {
  initCaptcha()
}

let rafId = null

function handleMouseDown(e) {
  if (showSuccess.value) return
  isDragging.value = true
  startX.value = e.clientX - sliderX.value
  document.addEventListener('mousemove', handleMouseMove)
  document.addEventListener('mouseup', handleMouseUp)
}

function handleTouchStart(e) {
  if (showSuccess.value) return
  isDragging.value = true
  startX.value = e.touches[0].clientX - sliderX.value
  document.addEventListener('touchmove', handleTouchMove, { passive: false })
  document.addEventListener('touchend', handleTouchEnd)
}

function handleMouseMove(e) {
  if (!isDragging.value) return
  e.preventDefault()
  updateSliderPosition(e.clientX)
}

function handleTouchMove(e) {
  if (!isDragging.value) return
  e.preventDefault()
  updateSliderPosition(e.touches[0].clientX)
}

function updateSliderPosition(clientX) {
  const track = trackRef.value
  if (!track) return
  const rect = track.getBoundingClientRect()
  let x = clientX - startX.value
  const maxX = rect.width - 44
  x = Math.max(0, Math.min(x, maxX))
  sliderX.value = x

  if (rafId) cancelAnimationFrame(rafId)
  rafId = requestAnimationFrame(() => {
    drawPuzzlePiece()
  })
}

function handleMouseUp() {
  if (!isDragging.value) return
  isDragging.value = false
  document.removeEventListener('mousemove', handleMouseMove)
  document.removeEventListener('mouseup', handleMouseUp)
  checkResult()
}

function handleTouchEnd() {
  if (!isDragging.value) return
  isDragging.value = false
  document.removeEventListener('touchmove', handleTouchMove)
  document.removeEventListener('touchend', handleTouchEnd)
  checkResult()
}

function checkResult() {
  if (rafId) cancelAnimationFrame(rafId)
  const diff = Math.abs(sliderX.value - targetX.value)
  if (diff <= props.tolerance) {
    sliderX.value = targetX.value
    drawPuzzlePiece()
    showSuccess.value = true
    emit('success')
  } else {
    showFail.value = true
    setTimeout(() => {
      showFail.value = false
      sliderX.value = 0
      drawPuzzlePiece()
    }, 800)
    emit('fail')
  }
}

function handleClose() {
  emit('close')
}

onMounted(() => {
  initCaptcha()
})

defineExpose({ refresh })
</script>

<style scoped>
.slider-captcha-wrapper {
  position: relative;
  width: 100%;
  max-width: 360px;
  padding: 20px;
  background: linear-gradient(180deg, rgba(6,14,28,0.95), rgba(10,20,38,0.98));
  border: 1px solid rgba(125,211,252,0.2);
  border-radius: 16px;
  box-shadow: 0 24px 64px rgba(0,0,0,0.5), 0 0 40px rgba(14,165,233,0.1);
}

.captcha-title {
  font-size: 16px;
  font-weight: 600;
  color: #e2e8f0;
  margin-bottom: 16px;
  text-align: center;
}

.captcha-close {
  position: absolute;
  top: 12px;
  right: 16px;
  font-size: 22px;
  color: #64748b;
  cursor: pointer;
  transition: color 0.3s;
  line-height: 1;
}

.captcha-close:hover {
  color: #e2e8f0;
}

.captcha-container {
  position: relative;
  width: 320px;
  height: 160px;
  margin: 0 auto 16px;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid rgba(125,211,252,0.15);
}

.bg-canvas {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
}

.puzzle-canvas {
  position: absolute;
  top: 0;
  left: 0;
  height: 100%;
  pointer-events: none;
  will-change: left;
}

.success-overlay,
.fail-overlay {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 10;
}

.success-overlay {
  background: rgba(34, 197, 94, 0.2);
}

.fail-overlay {
  background: rgba(239, 68, 68, 0.2);
}

.success-text {
  color: #22c55e;
  font-size: 18px;
  font-weight: 700;
  text-shadow: 0 2px 8px rgba(34, 197, 94, 0.4);
}

.fail-text {
  color: #ef4444;
  font-size: 16px;
  font-weight: 600;
  text-shadow: 0 2px 8px rgba(239, 68, 68, 0.4);
}

.slider-track {
  position: relative;
  width: 320px;
  height: 44px;
  margin: 0 auto;
  background: rgba(15, 23, 42, 0.8);
  border-radius: 22px;
  border: 1px solid rgba(125,211,252,0.15);
  overflow: hidden;
  user-select: none;
}

.slider-bg {
  position: absolute;
  top: 0;
  left: 0;
  height: 100%;
  background: linear-gradient(90deg, rgba(14,165,233,0.3), rgba(34,211,238,0.2));
  border-radius: 22px;
}

.slider-text {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  color: #64748b;
  pointer-events: none;
  transition: color 0.3s;
}

.slider-btn {
  position: absolute;
  top: 2px;
  left: 2px;
  width: 40px;
  height: 40px;
  background: linear-gradient(135deg, #0ea5e9, #0284c7);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 16px;
  cursor: pointer;
  box-shadow: 0 4px 12px rgba(14,165,233,0.4);
  transition: background 0.3s, box-shadow 0.3s;
  user-select: none;
  touch-action: none;
  will-change: transform;
}

.slider-btn:hover {
  background: linear-gradient(135deg, #38bdf8, #0ea5e9);
  box-shadow: 0 6px 16px rgba(14,165,233,0.5);
}

.slider-btn.active {
  background: linear-gradient(135deg, #38bdf8, #0284c7);
  box-shadow: 0 6px 20px rgba(14,165,233,0.6);
}

.slider-btn.success {
  background: linear-gradient(135deg, #22c55e, #16a34a);
  box-shadow: 0 4px 12px rgba(34, 197, 94, 0.4);
}

.captcha-actions {
  display: flex;
  justify-content: center;
  margin-top: 12px;
}

.action-btn {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  border: 1px solid rgba(125,211,252,0.2);
  background: rgba(15, 23, 42, 0.6);
  color: #64748b;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.3s;
}

.action-btn:hover {
  background: rgba(14,165,233,0.15);
  color: #38bdf8;
  border-color: rgba(125,211,252,0.4);
}
</style>
