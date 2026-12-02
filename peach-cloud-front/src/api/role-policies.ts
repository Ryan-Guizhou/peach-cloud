import http, { unwrapApiResponse } from './http'
import type { ApiResponse } from '../types/auth'
import type { RoleRecord } from './role-workspace'

export interface DataPolicy { businessCode: string; operationCode: string; dataScope: string; policyCode?: string; organizationIds?: string[] }
export interface FieldPolicy { businessCode: string; operationCode: string; fieldCode: string; viewMode: 'DENY' | 'MASK' | 'FULL'; editable: boolean; canDelegate: boolean; endTime?: string }
export interface ScopeAssignment { userId: string; scopeType: 'TENANT' | 'ORG' | 'ORG_SUBTREE'; scopeRef: string; startTime?: string; endTime?: string }
export interface PolicyWorkspace { role: RoleRecord & { version: number; tenantId: string }; assignments: ScopeAssignment[]; dataPolicies: DataPolicy[]; fieldPolicies: FieldPolicy[]; operations: Record<string, Record<string, string[]>>; fields: Record<string, string[]> }
export interface PolicyCommand { roleId: string; version: number; dataPolicies?: DataPolicy[]; fieldPolicies?: FieldPolicy[]; assignments?: ScopeAssignment[]; authorizationReference?: string }

export async function fetchPolicies(roleId: string, signal?: AbortSignal): Promise<PolicyWorkspace> {
  const { data } = await http.get<ApiResponse<PolicyWorkspace>>('/auth/role/policies', { params: { roleId }, signal })
  return unwrapApiResponse(data, '加载角色策略失败', { requireData: true })
}
export async function savePolicies(action: 'savePolicies' | 'saveAssignments', command: PolicyCommand): Promise<void> {
  const { data } = await http.post<ApiResponse<void>>(`/auth/role/${action}`, command)
  unwrapApiResponse(data, '保存角色策略失败')
}
export async function appointFields(command: PolicyCommand): Promise<void> {
  const { data } = await http.post<ApiResponse<void>>('/auth/platform/field/appoint', command)
  unwrapApiResponse(data, '敏感字段任命失败')
}
