import { withBase } from 'vitepress'

// 直接打开或刷新时也必须命中静态文件，避免被控制台的 SPA 回退路由接管。
export function manualLink(path: string): string {
  return withBase(path.endsWith('/') || path.endsWith('.html') ? path : path + '.html')
}
