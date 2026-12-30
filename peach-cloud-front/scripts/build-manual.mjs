import { execFileSync } from 'node:child_process'
import { existsSync } from 'node:fs'
import { fileURLToPath } from 'node:url'

const cwd = fileURLToPath(new URL('../../peach-manual/', import.meta.url))
const output = fileURLToPath(new URL('../public/manual/', import.meta.url))
const npm = process.env.npm_execpath
if (!npm) throw new Error('Run this script with npm run manual')

function run(...args) {
  execFileSync(process.execPath, [npm, ...args], { cwd, stdio: 'inherit' })
}

if (!existsSync(new URL('../../peach-manual/node_modules/vitepress/package.json', import.meta.url))) {
  run('ci')
}
run('run', 'build', '--', '--outDir', output)
