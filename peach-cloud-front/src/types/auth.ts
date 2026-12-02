export interface ApiResponse<T> {
  code: string
  msg: string
  data?: T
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

export interface CaptchaChallenge {
  token: string
  secretKey?: string
  slidingOriginalImageBase64?: string
  newSlidingBlockingImageBase64?: string
  captchaType?: string
}

export interface CaptchaRequestPayload {
  captchaType: string
  clientUid: string
  browserInfo?: string
  token?: string
  answer?: string
}

export interface CaptchaCheckResult {
  captchaVerification?: string
  result?: boolean
}

export interface LoginRequest {
  loginType?: 'USER_CODE' | 'EMAIL' | 'MOBILE_PHONE'
  username: string
  password: string
  tenantId?: string
  orgId?: string
  captchaVerification?: string
  clientUid?: string
}

export interface UserOrgInfo {
  tenantId?: string
  tenantCode?: string
  tenantName?: string
  orgId?: string
  orgCode?: string
  orgName?: string
  isDefault?: number
}

export interface RoleInfo {
  roleCode?: string
  roleName?: string
  roleScope?: string
}

export interface MenuInfo {
  isLeaf?: number
  menuSeq?: string
  sortNo?: number
  menuId?: string
  menuName?: string
  menuCode?: string
  menuUrl?: string
  menuIcon?: string
  parentMenuId?: string
  funcCode?: string
}

export interface RouterInfo {
  routerId?: string
  routerCode?: string
  routerName?: string
  routerUrl?: string
  filePath?: string
  funcCode?: string
}

export interface LoginPermissionSnapshot {
  roleList: RoleInfo[]
  menuList: MenuInfo[]
  routerList: RouterInfo[]
  resourceList: AuthResourceInfo[]
  permissionList: string[]
  apiResourceCodes?: string[]
  buttonResourceCodes?: string[]
}

export interface AuthResourceInfo {
  resourceId?: string
  tenantId?: string
  orgId?: string
  partyCode?: string
  funcCode?: string
  opType?: string
  resourceCode?: string
  resourceName?: string
}

export type AuthDomain = 'PLATFORM' | 'TENANT'

export interface LoginInfo {
  authDomain?: AuthDomain
  memberId?: string
  platformAvailable?: boolean
  defaultRoute?: string
  userId: string
  userName: string
  tenantId: string
  tenantCode?: string
  tenantName?: string
  orgId: string
  orgCode?: string
  orgName?: string
  token: string
  isDefaultPwd?: number
  userOrgList: UserOrgInfo[]
  roleList: RoleInfo[]
  menuList: MenuInfo[]
  routerList: RouterInfo[]
  resourceList?: AuthResourceInfo[]
  permissionList?: string[]
  permissionSnapshot?: LoginPermissionSnapshot
}

export interface LoginContextSelection {
  loginState: 'CONTEXT_REQUIRED'
  ticket: string
  expiresInSeconds: number
  choices: Array<{ authDomain?: AuthDomain; tenantId?: string | null; tenantName?: string; orgId?: string | null; orgName?: string; invitationId?: string; invitationVersion?: number }>
}

export type LoginResult = LoginInfo | LoginContextSelection

export interface OwnerInvitationAccepted {
  loginState: 'INVITATION_ACCEPTED'
  tenantId: string
  tenantName: string
}

export type ContextSelectionResult = LoginInfo | OwnerInvitationAccepted

export interface AuthSession {
  authDomain?: AuthDomain
  memberId?: string
  token: string
  userId: string
  userName: string
  tenantId: string
  tenantName?: string
  orgId: string
  orgName?: string
  expiresAt: number
}
