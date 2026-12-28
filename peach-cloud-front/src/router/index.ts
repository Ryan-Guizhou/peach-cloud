import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'

import { buildAdminRoutes } from './dynamic'
import pinia from '../stores'
import { useAuthStore } from '../stores/auth'
import { recordPageView } from '../api/dashboard'

function hasRoutePermission(authStore: ReturnType<typeof useAuthStore>, permissionCode?: string): boolean {
  if (!permissionCode) {
    return true
  }
  if (!authStore.isAuthenticated) {
    return false
  }
  const permissionList = authStore.loginInfo?.permissionList ?? []
  if (permissionList.length === 0) {
    return false
  }
  return permissionList.includes(permissionCode)
}

const dynamicRouteNames = new Set<string>()

const staticRoutes: RouteRecordRaw[] = [
  { path: '/', redirect: '/login' },
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/auth/login/index.vue'),
  },
  {
    path: '/forgot-password',
    name: 'forgot-password',
    component: () => import('../views/auth/forgot-password/index.vue'),
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: () => import('../views/error/not-found/index.vue'),
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes: staticRoutes,
})

export function syncDynamicRoutes(): void {
  const authStore = useAuthStore(pinia)
  clearDynamicRoutes()
  buildAdminRoutes(authStore.loginInfo).forEach((route) => {
    const name = String(route.name)
    if (!router.hasRoute(name)) {
      router.addRoute(route)
      dynamicRouteNames.add(name)
    }
  })
}

export function clearDynamicRoutes(): void {
  dynamicRouteNames.forEach((name) => {
    if (router.hasRoute(name)) {
      router.removeRoute(name)
    }
  })
  dynamicRouteNames.clear()
}

function workspaceLocation(): { name: string } | { path: string } | null {
  if (router.hasRoute('workspace-overview')) {
    return { name: 'workspace-overview' }
  }
  if (router.getRoutes().some(route => route.path === '/workspace')) {
    return { path: '/workspace' }
  }
  return null
}

router.beforeEach((to) => {
  const authStore = useAuthStore(pinia)
  const previous = authStore.session
  const hasValidSession = authStore.ensureValidSession()
  if (!authStore.loginInfo || previous?.token !== authStore.session?.token || previous?.orgId !== authStore.session?.orgId) {
    clearDynamicRoutes()
  }
  if (!hasValidSession && to.name === 'not-found') {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (hasValidSession && authStore.loginInfo && dynamicRouteNames.size === 0) {
    syncDynamicRoutes()
    if (to.name === 'not-found') {
      return to.fullPath
    }
  }
  if (to.meta.requiresAuth && !hasValidSession) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  const permissionCode = typeof to.meta.permissionCode === 'string' ? to.meta.permissionCode : undefined
  if (to.meta.requiresAuth && permissionCode && !hasRoutePermission(authStore, permissionCode)) {
    return workspaceLocation() ?? { name: 'login' }
  }
  if ((to.name === 'login' || to.path === '/') && hasValidSession) {
    return workspaceLocation() ?? true
  }
  return true
})

router.afterEach((to, from, failure) => {
  if (failure || !to.meta.requiresAuth || to.path === from.path) return
  if (to.redirectedFrom?.meta.requiresAuth && to.redirectedFrom.path !== to.path) return
  const auth = useAuthStore(pinia)
  if (auth.isAuthenticated && auth.loginInfo?.permissionList?.includes('POST:/api/auth/dashboard/visit')) {
    recordPageView()
  }
})

export default router
