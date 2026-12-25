import { ref } from 'vue'
import http, { unwrapApiResponse } from '../api/http'
import type { ApiResponse } from '../types/auth'
import { readLocale, saveLocale } from '../utils/locale-preference'

interface Translations {
  revision: number
  defaultLocale: string
  locales: string[]
  resources: Record<string, Record<string, string>>
}
const locale = ref(readLocale())
const revision = ref(0)
const languages = ref(['zh_CN', 'en_US'])
const resources = ref<Record<string, Record<string, string>>>({})
const fallbackLocale = ref('zh_CN')
const builtin: Record<string, string> = {
  '主导航': 'Main navigation',
  '功能导航': 'Navigation',
  '搜索菜单': 'Search menus',
  '搜索结果': 'Search results',
  '没有匹配的菜单': 'No matching menus',
  '全部收起': 'Collapse all',
  '全部展开': 'Expand all',
  '收起': 'Collapse',
  '展开': 'Expand',
  '当前机构': 'Current organization',
  'common.clear': 'Clear',
  'notice.browseRoleOrg': 'Browse roles in an organization',
  'notice.searchRoles': 'Search by role name or code',
  'notice.noSnapshot': 'No recipient snapshot for a new publication',
  "字典项": "Dictionary items",
  "值集项": "Value-set items",
  "文案翻译": "Translation resources",
  "查询": "Search",
  "白名单开关": "IP policy",
  "快捷入口": "Shortcuts",
  "系统设置": "System settings",
  "用户手册": "User guide",
  "退出": "Sign out",
  "实时通知已连接": "Notifications connected",
  "实时通知未连接": "Notifications disconnected",
  "维护稳定业务编码；程序依赖的编码受保护，展示文案可以调整。": "Maintain stable business codes and their display labels.",
  "字典项用于固定业务分类，国际化Key关联公共翻译。": "Maintain fixed business classifications and link their translated labels.",
  "快码管理全平台业务参数；修改成功后后续请求立即生效。": "Manage platform-wide business parameters. Successful changes apply to subsequent requests.",
  "静态项使用CUSTOM；引用字典使用DICT与字典编码；动态来源使用DYNAMIC与ORGANIZATION、ROLE或USER。": "Choose static items, a referenced dictionary, or a controlled organization, role or user query.",
  "只维护自定义静态来源的候选项。": "Maintain options for custom static value sets.",
  "支持IPv4、IPv6单地址和CIDR网段；保存成功后立即应用到网关。": "Allow IPv4/IPv6 addresses and CIDR networks. Successful changes apply to the gateway immediately.",
  "全平台公共语言，缺失翻译回退默认语言。": "Manage platform languages. Missing translations fall back to the default language.",
  "按前端、后端和共用分类维护；保存成功后在线页面重新加载翻译。": "Classify translations as frontend, backend or shared. Online pages reload successful changes.",
  "ui.ready": "Platform ready",
  "ui.permissions": "Permissions managed by the server",
  "ui.org": "Choose organization",
  "ui.manualHint": "Open the user guide in a new tab",
  "notice.selectOrgs": "Select target organizations",
  "notice.selectRoles": "Select target roles",
  "notice.unique": "Unique users",
  "notice.code": "Announcement code",
  "notice.required": "Enter an announcement code, Chinese title and content",
  "ip.confirm": "Change the IP policy now? Make sure your current address is allowed.",
  "ip.enable": "Enable",
  "ip.disable": "Disable",
  "ip.enabled": "IP allowlist enabled. Empty rules deny access.",
  "ip.disabled": "IP allowlist disabled",
  "common.create": "Create",
  "common.edit": "Edit",
  "common.noData": "No records",
  "common.deleteConfirm": "Delete this record?",
  "common.loadError": "Unable to load records",
  "common.required": "Complete the required field",
  "common.generated": "Generated after saving",
  "common.saveSuccess": "Saved",
  "common.deleteSuccess": "Deleted",
  '公告管理': 'Announcements', '值集管理': 'Value sets', '字典管理': 'Dictionaries', '多语言管理': 'Translations',
  'IP 白名单': 'IP allowlist', '消息中心': 'Message center', '业务参数': 'Business parameters',
  '刷新': 'Refresh', '新增': 'Create', '编辑': 'Edit', '删除': 'Delete', '保存': 'Save', '取消': 'Cancel',
  '操作': 'Actions', '状态': 'Status', '名称': 'Name', '编码': 'Code', '描述': 'Description',
  '模块编码': 'Module', '排序': 'Order', '字典编码': 'Dictionary code', '字典名称': 'Dictionary name',
  '值集编码': 'Value set code', '值集名称': 'Value set name', '来源类型': 'Source type', '来源编码': 'Source code',
  '项编码': 'Item code', '项值': 'Item value', '国际化Key': 'Translation key', '是否可见': 'Visible',
  '语言编码': 'Locale', '语言名称': 'Language', '本地名称': 'Native name', '默认': 'Default',
  '默认标识': 'Default', '图标': 'Icon', '消息Key': 'Message key', '使用范围': 'Usage scope',
  '文案类型': 'Message type', '文案内容': 'Translation', '语言': 'Language', '参数编码': 'Parameter code',
  '参数名称': 'Parameter name', '值类型': 'Value type', '参数值': 'Value', '默认值': 'Default value',
  '最小值': 'Minimum', '最大值': 'Maximum', '允许公开读取': 'Publicly readable', 'IP地址或网段': 'IP address or CIDR',
  '说明': 'Description', '工作台': 'Workspace', '用户管理': 'Users', '角色管理': 'Roles',
  '菜单管理': 'Menus', '功能定义': 'Functions', '路由管理': 'Routes', '机构管理': 'Organizations',
  '资源管理': 'Resources', '角色授权': 'Authorization', '刷新权限': 'Refresh permissions',
  '系统管理': 'System', '退出登录': 'Sign out', '个人中心': 'Profile',
  'notice.create': 'Create announcement', 'notice.publish': 'Publish', 'notice.revoke': 'Revoke',
  'notice.stats': 'Read statistics', 'notice.empty': 'No announcements', 'notice.detail': 'Announcement details',
  'notice.read': 'Read', 'notice.unread': 'Unread', 'notice.allOrgs': 'All authorized organizations',
  'notice.orgs': 'Selected organizations', 'notice.roles': 'Roles in organizations',
  'notice.recipients': 'Recipients', 'notice.readers': 'Readers', 'notice.rate': 'Read rate',
  'notice.history': 'Publication history', 'notice.titleZh': 'Title (Chinese)', 'notice.contentZh': 'Content (Chinese)',
  'notice.titleEn': 'Title (English)', 'notice.contentEn': 'Content (English)',
  'notice.type': 'Type', 'notice.priority': 'Priority', 'notice.from': 'Effective from', 'notice.to': 'Effective to',
  'notice.audience': 'Audience', 'notice.organization': 'Organizations', 'notice.role': 'Roles',
  'notice.revokeConfirm': 'Revoke this announcement? Readers will lose access to its content.',
  'notice.readTime': 'First read', 'notice.user': 'User', 'notice.org': 'Organization',
  'notice.version': 'Version', 'notice.status.PUBLISHED': 'Published', 'notice.status.DRAFT': 'Draft',
  'notice.status.REVOKED': 'Revoked', 'notice.status.OFFLINE': 'Expired',
  'common.retry': 'Retry', 'common.loadingError': 'Unable to load data', 'common.saved': 'Saved',
}
let pending: Promise<void> | undefined
let refreshAgain = false
let versionCheck: Promise<void> | undefined
const aliases: Record<string, string> = {
  '公告管理': 'notice.manage', 'IP 白名单': 'ip.manage',
  '字典管理': 'catalog.dictionary.title', '字典项': 'catalog.dictionary.items',
  '值集管理': 'catalog.values.title', '值集项': 'catalog.values.items',
  '业务参数': 'catalog.parameters.title', '多语言管理': 'catalog.language.title',
  '文案翻译': 'catalog.translations.title', '消息中心': 'message.center.title',
}
export function useLocale() {
  function t(key: string, fallback = key): string {
    const resourceKey = aliases[key] ?? key
    return resources.value[locale.value]?.[resourceKey]
      ?? resources.value[fallbackLocale.value]?.[resourceKey]
      ?? (locale.value.startsWith('en') ? builtin[resourceKey] ?? builtin[key] : undefined)
      ?? fallback
  }
  function setLocale(value: unknown) {
    const next = String(value)
    if (!languages.value.includes(next)) return
    locale.value = next
    saveLocale(next)
    document.documentElement.lang = next.replace('_', '-')
    window.dispatchEvent(new Event('peach:locale-changed'))
  }
  async function refresh() {
    refreshAgain = true
    if (pending) return pending
    pending = (async () => {
      do {
        refreshAgain = false
        const { data } = await http.get<ApiResponse<Translations>>('/setting/runtime/frontend')
        const bundle = unwrapApiResponse(data, '无法加载语言资源', { requireData: true })
        resources.value = bundle.resources
        languages.value = bundle.locales.length ? bundle.locales : ['zh_CN', 'en_US']
        fallbackLocale.value = bundle.defaultLocale
        revision.value = bundle.revision
        if (!languages.value.includes(locale.value)) setLocale(bundle.defaultLocale)
      } while (refreshAgain)
    })().finally(() => { pending = undefined })
    return pending
  }
  async function checkVersion() {
    if (pending) return pending
    if (versionCheck) return versionCheck
    versionCheck = (async () => {
      const { data } = await http.get<ApiResponse<number>>('/setting/runtime/version')
      const current = unwrapApiResponse(data, '无法核对语言版本', { requireData: true })
      if (current !== revision.value) await refresh()
    })().finally(() => { versionCheck = undefined })
    return versionCheck
  }
  return { locale, revision, languages, t, setLocale, refresh, checkVersion }
}
