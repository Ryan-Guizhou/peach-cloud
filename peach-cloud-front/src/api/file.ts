import { tr } from '../composables/translations'
import http from './http'
import { unwrapApiResponse } from './http'
import type { ApiResponse } from '../types/auth'
import type { DataRecord } from './admin'

export async function fetchStorageInstances(query: DataRecord = {}): Promise<DataRecord[]> {
  const { data } = await http.post<ApiResponse<DataRecord[]>>('/file/internal/storage/instance/list', query)
  return unwrapApiResponse(data) ?? []
}

export async function fetchEnabledStorageInstances(): Promise<DataRecord[]> {
  const { data } = await http.get<ApiResponse<DataRecord[]>>('/file/internal/storage/instance/listEnabled')
  return unwrapApiResponse(data) ?? []
}

export async function saveStorageInstance(record: DataRecord, isUpdate: boolean): Promise<DataRecord> {
  const request = isUpdate
    ? http.put<ApiResponse<DataRecord>>('/file/internal/storage/instance', record)
    : http.post<ApiResponse<DataRecord>>('/file/internal/storage/instance', record)
  const { data } = await request
  return unwrapApiResponse(data, tr('ui.file.could.not.save.storage.instance'), { requireData: true })
}

export async function deleteStorageInstance(instanceId: string): Promise<void> {
  const { data } = await http.delete<ApiResponse<void>>(`/file/internal/storage/instance/${encodeURIComponent(instanceId)}`)
  unwrapApiResponse(data, tr('ui.file.could.not.delete.storage.instance'))
}

interface ObjectPage {
  items: DataRecord[]
  nextContinuationToken?: string
  truncated: boolean
}

export async function fetchStorageObjects(instanceId: string, path: string, continuationToken?: string): Promise<ObjectPage> {
  const { data } = await http.post<ApiResponse<ObjectPage>>(
    `/file/internal/storage/browser/${encodeURIComponent(instanceId)}/list`,
    { path, continuationToken, maxKeys: 100 },
  )
  const page = unwrapApiResponse(data, tr('ui.file.unable.to.list.objects'), { requireData: true })
  if (!Array.isArray(page.items)) throw new Error(tr('ui.file.unable.to.list.objects'))
  return page
}

export async function uploadFile(file: File, target?: { instanceId: string; path: string }) {
  const form = new FormData()
  form.append('file', file)
  if (target) {
    form.append('targetPath', target.path)
  } else {
    const digest = await crypto.subtle.digest('SHA-256', await file.arrayBuffer())
    form.append('sha256', Array.from(new Uint8Array(digest), byte => byte.toString(16).padStart(2, '0')).join(''))
    form.append('fileSize', String(file.size))
    form.append('fileName', file.name)
    form.append('contentType', file.type || 'application/octet-stream')
    form.append('bizType', 'MANUAL_UPLOAD')
  }
  const path = target ? '/file/internal/storage/browser/' + encodeURIComponent(target.instanceId) + '/upload'
    : '/file/internal/upload'
  const { data } = await http.post<ApiResponse<DataRecord>>(path, form, { timeout: 120000 })
  const saved = unwrapApiResponse(data, tr('ui.file.upload.failed'), { requireData: true })
  if (!(target ? saved.objectKey : saved.fileId)) throw new Error(tr('ui.file.upload.failed'))
}

export async function createStorageDirectory(instanceId: string, path: string): Promise<void> {
  const { data } = await http.post<ApiResponse<void>>(
    `/file/internal/storage/browser/${encodeURIComponent(instanceId)}/mkdir`,
    { path },
  )
  unwrapApiResponse(data, tr('ui.file.could.not.create.directory'))
}

export async function deleteStorageObject(instanceId: string, objectKey: string): Promise<void> {
  const { data } = await http.post<ApiResponse<void>>(
    `/file/internal/storage/browser/${encodeURIComponent(instanceId)}/delete-object`,
    { objectKey },
  )
  unwrapApiResponse(data, tr('ui.file.could.not.delete.object'))
}
