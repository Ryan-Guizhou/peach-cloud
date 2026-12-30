import { computed, ref, watchEffect } from 'vue'
import { brandConfig } from './useBrandConfig'

export const appearances = [
  {
    id: 'cloud', accent: '#4056cf', canvas: '#f5f7fb', ink: '#19243b', line: '#e2e7f0',
    rail: '#ffffff', active: '#4056cf', radius: 8, panel: 12,
    series: ['#00766d', '#8146bc'], shadow: '0 2px 6px #19243b06, 0 1px 2px #19243b05',
  },
  {
    id: 'pine', accent: '#006e62', canvas: '#eef4f3', ink: '#172f32', line: '#d9e5e2',
    rail: '#112e32', active: '#81ecd1', radius: 5, panel: 8,
    series: ['#315cc2', '#914798'], shadow: '0 1px 2px #123e3610',
  },
  {
    id: 'peach', accent: '#a73757', canvas: '#faf4f3', ink: '#392530', line: '#efdfdf',
    rail: '#fffafa', active: '#a73757', radius: 12, panel: 20,
    series: ['#087568', '#604eba'], shadow: '0 6px 20px #6d29300b',
  },
] as const

type Appearance = typeof appearances[number]
const storageKey = 'peach.appearance'

function initialAppearance(): Appearance {
  try {
    const saved = localStorage.getItem(storageKey)
    return appearances.find(item => item.id === saved) ?? appearances[0]
  } catch {
    return appearances[0]
  }
}

export const appearance = ref<Appearance>(initialAppearance())

export function selectAppearance(item: Appearance) {
  appearance.value = item
  try {
    localStorage.setItem(storageKey, item.id)
  } catch {
    // 禁用本地存储时，当前页面仍可切换。
  }
}

// 由根组件注册，页面跳转和切换风格都保留当前组件实例。
export function useAppearance() {
  watchEffect(() => {
    const a = appearance.value
    const root = document.documentElement
    root.dataset.appearance = a.id
    // 品牌配置了页签图标时优先使用品牌图标，主题生成的图标只作兜底。
    const brandIcon = brandConfig.value?.faviconUrl
    const icon = document.querySelector<HTMLLinkElement>('link[rel="icon"]')
    if (icon && !brandIcon) {
      const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 32 32"><rect width="32" height="32" rx="9" fill="${a.accent}"/><path d="M7 10h18M7 16h18M7 22h18" stroke="white" stroke-width="2"/><circle cx="9" cy="10" r="3" fill="#ff994a"/><circle cx="16" cy="16" r="3" fill="#6dd3ff"/><circle cx="23" cy="22" r="3" fill="#ffd84d"/></svg>`
      icon.href = 'data:image/svg+xml,' + encodeURIComponent(svg)
    }
    document.querySelector('meta[name="theme-color"]')?.setAttribute('content', a.canvas)
    const tokens = {
      'color-accent': a.accent, 'color-bg-canvas': a.canvas, 'color-text-primary': a.ink,
      'color-border': a.line, 'rail': a.rail, 'rail-active': a.active,
      'radius-sm': a.radius + 'px', 'card-radius': a.panel + 'px', 'shadow-raised': a.shadow,
      'series-two': a.series[0], 'series-three': a.series[1],
    }
    for (const [key, value] of Object.entries(tokens)) root.style.setProperty('--' + key, value)
  })

  return computed(() => {
    const a = appearance.value
    return {
      token: {
        colorPrimary: a.accent, colorLink: a.accent, colorInfo: a.accent,
        colorBgLayout: a.canvas, colorText: a.ink, colorBorderSecondary: a.line,
        colorBorder: a.id === 'cloud' ? '#d4dbea' : a.line, colorTextPlaceholder: '#728097',
        colorTextSecondary: '#54627a', colorFillAlter: a.canvas,
        colorSuccess: '#08755a', colorSuccessBg: '#eaf9f2', colorSuccessBorder: '#bde9d6',
        colorError: '#bd3045', colorErrorBg: '#fff2f3', colorErrorBorder: '#facbd2',
        colorInfoBg: a.canvas, colorInfoBorder: a.line,
        borderRadius: a.radius, borderRadiusLG: a.panel, controlHeight: 38,
        fontFamily: '"Segoe UI", "PingFang SC", "Microsoft YaHei", sans-serif',
      },
    }
  })
}
