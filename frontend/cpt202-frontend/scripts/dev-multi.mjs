import { spawn } from 'node:child_process'
import process from 'node:process'

const DEFAULT_INSTANCE_COUNT = 3
const INSTANCE_COUNT = Number.parseInt(process.env.FRONTEND_INSTANCE_COUNT || process.argv[2] || `${DEFAULT_INSTANCE_COUNT}`, 10)
const SAFE_INSTANCE_COUNT = Number.isFinite(INSTANCE_COUNT) && INSTANCE_COUNT > 0 ? INSTANCE_COUNT : DEFAULT_INSTANCE_COUNT
const DEV_URL = process.env.FRONTEND_DEV_URL || 'http://localhost:5173'

function openUrl(url) {
  const platform = process.platform

  if (platform === 'win32') {
    spawn('cmd.exe', ['/c', 'start', '""', url], {
      stdio: 'ignore',
      detached: true,
      windowsVerbatimArguments: true
    }).unref()
    return
  }

  if (platform === 'darwin') {
    spawn('open', [url], { stdio: 'ignore', detached: true }).unref()
    return
  }

  spawn('xdg-open', [url], { stdio: 'ignore', detached: true }).unref()
}

const nextEnv = { ...process.env }
delete nextEnv.npm_config_num

const viteProcess = process.platform === 'win32'
  ? spawn(process.env.ComSpec || 'cmd.exe', ['/d', '/s', '/c', 'npm run dev -- --host 0.0.0.0'], {
      stdio: ['inherit', 'pipe', 'pipe'],
      shell: false,
      env: nextEnv
    })
  : spawn('npm', ['run', 'dev', '--', '--host', '0.0.0.0'], {
      stdio: ['inherit', 'pipe', 'pipe'],
      shell: false,
      env: nextEnv
    })

let opened = false

function maybeOpenInstances(chunk) {
  const text = chunk.toString()
  process.stdout.write(text)

  if (opened) {
    return
  }

  if (!text.includes('Local:') && !text.includes('localhost:5173')) {
    return
  }

  opened = true
  for (let index = 1; index <= SAFE_INSTANCE_COUNT; index += 1) {
    openUrl(`${DEV_URL}/login?instance=${index}`)
  }

  process.stdout.write(`\n已打开 ${SAFE_INSTANCE_COUNT} 个前端实例。修改数量可设置 FRONTEND_INSTANCE_COUNT，或执行 npm run dev:multi -- <x>\n`)
}

viteProcess.stdout.on('data', maybeOpenInstances)
viteProcess.stderr.on('data', (chunk) => {
  process.stderr.write(chunk.toString())
})

viteProcess.on('exit', (code) => {
  process.exit(code ?? 0)
})
