import { defineStore } from 'pinia'
import { ref, watch } from 'vue'

export const presets = [
  { hue: 268, name: '紫罗兰' }, { hue: 156, name: '活力翡翠' },
  { hue: 14, name: '炽烈珊瑚' }, { hue: 216, name: '深海钴蓝' }, { hue: 36, name: '暖阳琥珀' },
] as const
const KEY = 'fitness-center-theme'
const normalize = (h: number) => Number.isFinite(h) ? Math.min(359, Math.max(0, Math.round(h))) : presets[0].hue

export const useThemeStore = defineStore('theme', () => {
  const seedHue = ref<number>(presets[0].hue)
  const dark = ref(false)
  try {
    const saved = JSON.parse(localStorage.getItem(KEY) || '{}')
    seedHue.value = normalize(saved?.seedHue)
    dark.value = saved?.dark === true
  } catch { /* 无效缓存或禁用本地存储时使用默认主题。 */ }

  function setHue(hue: number) { seedHue.value = normalize(hue) }
  function toggleDark() { dark.value = !dark.value }

  watch([seedHue, dark], ([hue, night]) => {
    if (hue !== normalize(hue)) return setHue(hue)
    const root = document.documentElement
    root.style.setProperty('--seed-h', String(hue))
    root.dataset.theme = night ? 'dark' : 'light'
    const meta = document.querySelector<HTMLMetaElement>('meta[name="theme-color"]')
    if (meta) meta.content = getComputedStyle(root).getPropertyValue('--md-sys-color-surface')
    try {
      localStorage.setItem(KEY, JSON.stringify({ seedHue: hue, dark: night }))
    } catch { /* 隐私模式下仍允许本次会话实时换肤。 */ }
  }, { immediate: true, flush: 'sync' })

  return { seedHue, dark, setHue, toggleDark }
})
