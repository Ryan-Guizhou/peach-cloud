import { tr } from '../composables/translations'
import http from './http'
import { unwrapApiResponse } from './http'
import type { ApiResponse, BrandPolicy } from '../types/brand'

/**
 * 品牌配置的全部参数编码。
 * 与后端 BrandOptionCodes 保持一致，用于把匿名读取接口返回的映射转成前端模型。
 */
export const BRAND_CODES = {
  logoUrl: 'BRAND_CONFIG.LOGO_URL',
  logoDarkUrl: 'BRAND_CONFIG.LOGO_DARK_URL',
  faviconUrl: 'BRAND_CONFIG.FAVICON_URL',
  copyrightText: 'BRAND_CONFIG.COPYRIGHT_TEXT',
  icpLicense: 'BRAND_CONFIG.ICP_LICENSE',
} as const

const EMPTY_BRAND: BrandPolicy = {
  logoUrl: '',
  logoDarkUrl: '',
  faviconUrl: '',
  copyrightText: '',
  icpLicense: '',
}

/**
 * 把编码到值的映射转换为品牌配置模型，缺失项补空字符串。
 *
 * @param source 匿名读取接口返回的映射
 * @returns 品牌配置模型
 */
export function normalizeBrandPolicy(source: Record<string, string> | undefined | null): BrandPolicy {
  if (!source) return { ...EMPTY_BRAND }
  return {
    logoUrl: source[BRAND_CODES.logoUrl] ?? '',
    logoDarkUrl: source[BRAND_CODES.logoDarkUrl] ?? '',
    faviconUrl: source[BRAND_CODES.faviconUrl] ?? '',
    copyrightText: source[BRAND_CODES.copyrightText] ?? '',
    icpLicense: source[BRAND_CODES.icpLicense] ?? '',
  }
}

/**
 * 管理端读取品牌配置，需要 brandSettings:view 授权。
 *
 * @returns 已保存的品牌配置
 */
export async function fetchBrandPolicy(): Promise<BrandPolicy> {
  const { data } = await http.get<ApiResponse<BrandPolicy>>('/setting/quickCode/brandPolicy')
  return unwrapApiResponse(data, tr('ui.http.request.failed'), { requireData: true })
}

/**
 * 管理端保存品牌配置，空字符串表示不展示该项。
 *
 * @param policy 完整品牌配置
 */
export async function saveBrandPolicy(policy: BrandPolicy): Promise<void> {
  const { data } = await http.post<ApiResponse<void>>('/setting/quickCode/brandPolicy', policy)
  unwrapApiResponse(data)
}

/**
 * 匿名读取品牌配置，登录页在未认证状态下使用。
 * 该接口不可用时返回空配置，不让登录页因品牌缺失而无法渲染。
 *
 * @returns 品牌配置模型
 */
export async function fetchPublicBrandConfig(): Promise<BrandPolicy> {
  try {
    const { data } = await http.get<ApiResponse<Record<string, string>>>('/setting/runtime/brandConfig')
    return normalizeBrandPolicy(unwrapApiResponse(data, tr('ui.http.request.failed')))
  } catch {
    return { ...EMPTY_BRAND }
  }
}
