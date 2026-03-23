const { spawn } = require('node:child_process')
const path = require('node:path')

const rootDir = process.cwd()
const frontendDir = path.join(rootDir, 'frontend', 'cpt202-frontend')
const DEFAULT_FRONTEND_INSTANCE_COUNT = 3

function runLabeledCommand(label, color, command, args, cwd) {
  const childEnv = { ...process.env }
  delete childEnv.npm_config_num

  const commandLine = [command, ...args]
    .map((part) => (/\s/.test(part) ? `"${part}"` : part))
    .join(' ')

  const child = process.platform === 'win32'
    ? spawn(process.env.ComSpec || 'cmd.exe', ['/d', '/s', '/c', commandLine], {
        cwd,
        shell: false,
        env: childEnv
      })
    : spawn(command, args, {
        cwd,
        shell: false,
        env: childEnv
      })

  const prefix = `\u001b[${color}m[${label}]\u001b[0m `

  const writeWithPrefix = (writer, chunk) => {
    const text = chunk.toString()
    const lines = text.split(/\r?\n/)
    const endsWithNewline = /\r?\n$/.test(text)

    lines.forEach((line, index) => {
      if (line.length === 0 && index === lines.length - 1 && endsWithNewline) {
        return
      }
      writer.write(prefix + line)
      if (index < lines.length - 1 || endsWithNewline) {
        writer.write('\n')
      }
    })
  }

  child.stdout.on('data', (chunk) => writeWithPrefix(process.stdout, chunk))
  child.stderr.on('data', (chunk) => writeWithPrefix(process.stderr, chunk))

  return child
}

const npmExecutable = process.platform === 'win32' ? 'npm.cmd' : 'npm'
const frontendCommand = DEFAULT_FRONTEND_INSTANCE_COUNT > 1
  ? ['run', 'dev:multi', '--', String(DEFAULT_FRONTEND_INSTANCE_COUNT)]
  : ['run', 'dev']

const backend = runLabeledCommand('BACKEND', '44;97', npmExecutable, ['run', 'start:back'], rootDir)
const frontend = runLabeledCommand('FRONTEND', '42;97', npmExecutable, frontendCommand, frontendDir)

function shutdown() {
  backend.kill()
  frontend.kill()
}

process.on('SIGINT', shutdown)
process.on('SIGTERM', shutdown)

backend.on('exit', (code) => {
  if (code && code !== 0) {
    shutdown()
    process.exit(code)
  }
})

frontend.on('exit', (code) => {
  if (code && code !== 0) {
    shutdown()
    process.exit(code)
  }
})
