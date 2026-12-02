import assert from 'node:assert/strict'
import { afterEach, beforeEach, test } from 'node:test'
import { readAuthLoginInfo, writeAuthLoginInfo, writeAuthSession } from './auth-storage.ts'

function memoryStorage() {
  const values = new Map()
  return {
    getItem: key => values.get(key) ?? null,
    setItem: (key, value) => values.set(key, value),
    removeItem: key => values.delete(key),
  }
}

beforeEach(() => {
  globalThis.window = { localStorage: memoryStorage(), sessionStorage: memoryStorage() }
})

afterEach(() => {
  delete globalThis.window
})

const active = {
  token: 'fixture-session-a',
  userId: 'user',
  userName: 'User',
  tenantId: 'tenant-a',
  orgId: 'org-a',
  expiresAt: Date.now() + 60000,
}

test('only the permission snapshot of the active token and scope is restored', () => {
  writeAuthSession(active, false)
  writeAuthLoginInfo({ ...active, permissionList: ['workspace:view'] }, false)
  assert.deepEqual(readAuthLoginInfo()?.permissionList, ['workspace:view'])
})

test('a different token cannot restore the old permission snapshot', () => {
  writeAuthSession(active, false)
  writeAuthLoginInfo({ ...active, token: 'fixture-session-b' }, false)
  assert.equal(readAuthLoginInfo(), null)
})

test('mismatched tenant or organization cannot restore an otherwise identical token snapshot', () => {
  writeAuthSession(active, false)
  writeAuthLoginInfo({ ...active, tenantId: 'tenant-b' }, false)
  assert.equal(readAuthLoginInfo(), null)
  writeAuthLoginInfo({ ...active, orgId: 'org-b' }, false)
  assert.equal(readAuthLoginInfo(), null)
})
