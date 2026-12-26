import { tr } from '../composables/translations'
import http, { unwrapApiResponse } from './http'
import type { ApiResponse } from '../types/auth'

export type DashboardScope = 'organization' | 'global'
export interface DashboardDay {
  day: string
  newUsers: number
  views?: number
  visitors?: number
}

export interface Dashboard {
  users: number
  newUsers: number
  previousNewUsers: number
  views: number
  previousViews: number
  visitors: number
  firstDay?: string
  days: DashboardDay[]
}

let pendingVisit: Promise<void> = Promise.resolve()

export function recordPageView() {
  pendingVisit = http.post<ApiResponse<void>>('/auth/dashboard/visit', undefined, { timeout: 3000 })
    .then(({ data }) => unwrapApiResponse<void>(data))
    .catch(() => { console.warn('Page view could not be recorded') })
}

export async function fetchDashboard(scope: DashboardScope, days: 7 | 30, signal: AbortSignal) {
  await pendingVisit
  const { data } = await http.get<ApiResponse<Dashboard>>('/auth/dashboard/' + scope, { params: { days }, signal })
  return unwrapApiResponse(data, tr('ui.dashboard.dashboard.unavailable'), { requireData: true })
}
