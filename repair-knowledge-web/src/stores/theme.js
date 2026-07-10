import { defineStore } from 'pinia'
import { ref, computed, watch } from 'vue'
// 后端无此接口，本地处理即可
const updateThemeApi = () => Promise.resolve({ code: 200 })

export const ThemeMode = {
  LIGHT: 'light',
  DARK: 'dark',
  AUTO: 'auto'
}

function getCurrentSeason() {
  const month = new Date().getMonth() + 1
  if (month >= 3 && month <= 5) return 'spring'
  if (month >= 6 && month <= 8) return 'summer'
  if (month >= 9 && month <= 11) return 'autumn'
  return 'winter'
}

function getSunriseSunset() {
  const season = getCurrentSeason()
  switch (season) {
    case 'summer':
      return { sunrise: 6, sunset: 20 }
    case 'winter':
      return { sunrise: 7, sunset: 17 }
    case 'spring':
    case 'autumn':
    default:
      return { sunrise: 6, sunset: 18 }
  }
}

export const useThemeStore = defineStore('theme', () => {
  const themeMode = ref(localStorage.getItem('theme_mode') || ThemeMode.DARK)
  const followSystem = ref(localStorage.getItem('theme_follow_system') === 'true')

  const currentSeason = computed(() => getCurrentSeason())

  const isDark = computed(() => {
    if (followSystem.value) {
      return window.matchMedia('(prefers-color-scheme: dark)').matches
    }
    if (themeMode.value === ThemeMode.AUTO) {
      const hour = new Date().getHours()
      const { sunrise, sunset } = getSunriseSunset()
      return hour < sunrise || hour >= sunset
    }
    return themeMode.value === ThemeMode.DARK
  })

  const themeLabel = computed(() => {
    if (followSystem.value) return '跟随系统'
    const labels = {
      [ThemeMode.LIGHT]: '浅色',
      [ThemeMode.DARK]: '深色',
      [ThemeMode.AUTO]: '自动'
    }
    return labels[themeMode.value] || '深色'
  })

  const autoTimeRange = computed(() => {
    const { sunrise, sunset } = getSunriseSunset()
    return `${sunrise}:00 - ${sunset}:00 浅色，其余时间深色`
  })

  function applyTheme() {
    const html = document.documentElement
    if (isDark.value) {
      html.classList.add('dark')
      html.classList.remove('light')
      html.setAttribute('data-theme', 'dark')
    } else {
      html.classList.add('light')
      html.classList.remove('dark')
      html.setAttribute('data-theme', 'light')
    }
  }

  function setTheme(mode, syncToServer = true) {
    themeMode.value = mode
    followSystem.value = false
    localStorage.setItem('theme_mode', mode)
    localStorage.setItem('theme_follow_system', 'false')
    applyTheme()

    if (syncToServer) {
      updateThemeApi(mode).catch(() => {})
    }
  }

  function toggleTheme() {
    const newMode = isDark.value ? ThemeMode.LIGHT : ThemeMode.DARK
    setTheme(newMode)
  }

  function setFollowSystem(value) {
    followSystem.value = value
    localStorage.setItem('theme_follow_system', String(value))
    if (value) {
      localStorage.setItem('theme_mode', ThemeMode.AUTO)
    }
    applyTheme()
  }

  function syncFromUserProfile(theme) {
    if (theme && [ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.AUTO].includes(theme)) {
      themeMode.value = theme
      localStorage.setItem('theme_mode', theme)
      applyTheme()
    }
  }

  function initTheme() {
    applyTheme()

    window.matchMedia('(prefers-color-scheme: dark)').addEventListener('change', () => {
      if (followSystem.value) {
        applyTheme()
      }
    })

    if (themeMode.value === ThemeMode.AUTO && !followSystem.value) {
      setInterval(() => {
        applyTheme()
      }, 60000)
    }
  }

  watch([themeMode, followSystem], applyTheme, { immediate: true })

  return {
    themeMode,
    followSystem,
    isDark,
    currentSeason,
    themeLabel,
    autoTimeRange,
    setTheme,
    toggleTheme,
    setFollowSystem,
    syncFromUserProfile,
    initTheme,
    applyTheme
  }
})
