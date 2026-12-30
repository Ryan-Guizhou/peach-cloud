import { ref } from 'vue'
import { fetchPublicBrandConfig } from '../api/brand'
import type { BrandPolicy } from '../types/brand'

/**
 * 全站共享的品牌配置。
 * 登录页与控制台都从同一份状态渲染标识，避免各自请求导致闪烁或取值不一致。
 */
export const brandConfig = ref<BrandPolicy>()

let loading: Promise<void> | undefined

/**
 * 加载品牌配置；并发调用共享同一次请求，失败时保留空配置让界面回退到内置标识。
 */
export function loadBrandConfig(): Promise<void> {
  if (!loading) {
    loading = fetchPublicBrandConfig().then((value) => {
      brandConfig.value = value
    })
  }
  return loading
}
