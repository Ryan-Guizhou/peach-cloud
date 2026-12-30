export interface ApiResponse<T> {
  code: string
  msg: string
  data?: T
}

/**
 * 品牌与版权配置。
 * 后端返回全部编码，未配置项为空字符串，表示不展示该项。
 */
export interface BrandPolicy {
  logoUrl: string
  logoDarkUrl: string
  faviconUrl: string
  copyrightText: string
  icpLicense: string
}

export interface LoginInitInfo {
  systemName: string
  systemDescription: string
  publicKey: string
  encryptionAlgorithm: string
  captchaType?: string
  captchaRequired?: boolean
  loginConfig?: Record<string, string>
}
