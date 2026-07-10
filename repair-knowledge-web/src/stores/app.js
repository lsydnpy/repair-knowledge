import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useAppStore = defineStore('app', () => {
  const sidebarCollapsed = ref(false)
  const searchHistory = ref(JSON.parse(localStorage.getItem('searchHistory') || '[]'))

  function toggleSidebar() {
    sidebarCollapsed.value = !sidebarCollapsed.value
  }

  function addSearchHistory(keyword) {
    if (!keyword) return
    const list = searchHistory.value.filter(k => k !== keyword)
    list.unshift(keyword)
    if (list.length > 10) list.pop()
    searchHistory.value = list
    localStorage.setItem('searchHistory', JSON.stringify(list))
  }

  function clearSearchHistory() {
    searchHistory.value = []
    localStorage.removeItem('searchHistory')
  }

  return { sidebarCollapsed, searchHistory, toggleSidebar, addSearchHistory, clearSearchHistory }
})
