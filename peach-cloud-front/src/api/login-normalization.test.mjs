import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { createServer } from 'vite'

let server
let normalizeLoginInfo

before(async () => {
  server = await createServer({
    server: { middlewareMode: true, ws: false },
    optimizeDeps: { noDiscovery: true },
    appType: 'custom',
  })
  ;({ normalizeLoginInfo } = await server.ssrLoadModule('/src/api/auth.ts'))
})

after(async () => {
  await server?.close()
})

test('an unassigned login with omitted empty collections has an empty permission state', () => {
  const info = normalizeLoginInfo({ userId: 'unassigned-user', orgId: 'organization-a' })
  for (const field of ['userOrgList', 'roleList', 'menuList', 'routerList', 'resourceList', 'permissionList']) {
    assert.deepEqual(info[field], [])
  }
  assert.equal(info.roleList.length, 0)
})

test('normalization preserves granted resources and the authenticated organization', () => {
  const grants = ['GET:/api/auth/role/selectById']
  const info = normalizeLoginInfo({ userId: 'assigned-user', orgId: 'organization-a', permissionList: grants })
  assert.equal(info.orgId, 'organization-a')
  assert.deepEqual(info.permissionList, grants)
  assert.ok(!info.permissionList.includes('POST:/api/auth/role/add'))
})
