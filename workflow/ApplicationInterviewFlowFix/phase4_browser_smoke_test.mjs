import { execFileSync, spawn } from 'node:child_process'
import fs from 'node:fs/promises'
import path from 'node:path'

const EDGE_PATH = 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe'
const FRONTEND_URL = process.env.SMOKE_FRONTEND_URL || 'http://127.0.0.1:5174'
const ACCEPTED_USER = process.env.SMOKE_ACCEPTED_USER || 'kanon.zhang24'
const ACCEPTED_PASSWORD = process.env.SMOKE_ACCEPTED_PASSWORD || 'Password123!'
const INTERVIEW_USER = process.env.SMOKE_INTERVIEW_USER || 'yuki.chen24'
const INTERVIEW_PASSWORD = process.env.SMOKE_INTERVIEW_PASSWORD || 'Password123!'
const TEACHER_USER = process.env.SMOKE_TEACHER_USER || 'prof.sun'
const TEACHER_PASSWORD = process.env.SMOKE_TEACHER_PASSWORD || 'Password123!'
const INTERVIEW_PROJECT_TITLE = process.env.SMOKE_INTERVIEW_PROJECT_TITLE || 'Digital Twin and Path Planning for Cooperative Robotics'
const INTERVIEW_STUDENT_NAME = process.env.SMOKE_INTERVIEW_STUDENT_NAME || 'Yuki Chen'
const ACCEPTED_STUDENT_NAME = process.env.SMOKE_ACCEPTED_STUDENT_NAME || 'Kanon Zhang'
const INTERVIEW_LINK = process.env.SMOKE_INTERVIEW_LINK || 'https://meeting.example/ui-smoke'
const INTERVIEW_SLOT_ONE_DISPLAY = process.env.SMOKE_INTERVIEW_SLOT_ONE_DISPLAY || '03/05/2026 10:00'
const INTERVIEW_SLOT_TWO_DISPLAY = process.env.SMOKE_INTERVIEW_SLOT_TWO_DISPLAY || '03/05/2026 10:30'
const RUN_ID = `${Date.now()}-${process.pid}`
const CDP_PORT = 9224 + Math.floor(Math.random() * 100)
const PROFILE_DIR = path.join(process.cwd(), 'workflow', 'ApplicationInterviewFlowFix', '.tmp', `edge-profile-${RUN_ID}`)

function sleep(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms))
}

async function waitFor(fn, { timeoutMs = 20000, intervalMs = 200, label = 'condition' } = {}) {
  const start = Date.now()
  while (Date.now() - start < timeoutMs) {
    try {
      const result = await fn()
      if (result) return result
    } catch {
      // Ignore and retry while the page is still settling.
    }
    await sleep(intervalMs)
  }
  throw new Error(`Timed out waiting for ${label}`)
}

async function fetchJson(url, options) {
  const response = await fetch(url, options)
  if (!response.ok) {
    throw new Error(`HTTP ${response.status} for ${url}`)
  }
  return response.json()
}

class CdpClient {
  constructor(wsUrl) {
    this.ws = new WebSocket(wsUrl)
    this.nextId = 1
    this.pending = new Map()
    this.events = []
    this.waiters = []
    this.ready = new Promise((resolve, reject) => {
      this.ws.addEventListener('open', resolve, { once: true })
      this.ws.addEventListener('error', reject, { once: true })
    })
    this.ws.addEventListener('message', (event) => {
      const message = JSON.parse(event.data)
      if (message.id) {
        const pending = this.pending.get(message.id)
        if (!pending) return
        this.pending.delete(message.id)
        if (message.error) pending.reject(new Error(message.error.message))
        else pending.resolve(message.result)
        return
      }
      this.events.push(message)
      this.waiters = this.waiters.filter((waiter) => {
        if (waiter.predicate(message)) {
          waiter.resolve(message)
          return false
        }
        return true
      })
    })
  }

  async send(method, params = {}) {
    await this.ready
    const id = this.nextId++
    const payload = JSON.stringify({ id, method, params })
    const promise = new Promise((resolve, reject) => {
      this.pending.set(id, { resolve, reject })
    })
    this.ws.send(payload)
    return promise
  }

  waitForEvent(predicate, label = 'event', timeoutMs = 15000) {
    const existing = this.events.find(predicate)
    if (existing) return Promise.resolve(existing)
    return new Promise((resolve, reject) => {
      const timer = setTimeout(() => {
        this.waiters = this.waiters.filter((item) => item.resolve !== resolve)
        reject(new Error(`Timed out waiting for ${label}`))
      }, timeoutMs)
      this.waiters.push({
        predicate,
        resolve: (message) => {
          clearTimeout(timer)
          resolve(message)
        },
      })
    })
  }

  async evaluate(expression) {
    const result = await this.send('Runtime.evaluate', {
      expression,
      awaitPromise: true,
      returnByValue: true,
    })
    if (result.exceptionDetails) {
      throw new Error(`Evaluation failed: ${JSON.stringify(result.exceptionDetails)}`)
    }
    return result.result?.value
  }

  async close() {
    if (this.ws.readyState === WebSocket.OPEN || this.ws.readyState === WebSocket.CONNECTING) {
      this.ws.close()
    }
  }
}

async function launchBrowser() {
  await fs.rm(PROFILE_DIR, { recursive: true, force: true })
  await fs.mkdir(PROFILE_DIR, { recursive: true })
  const child = spawn(
    EDGE_PATH,
    [
      `--remote-debugging-port=${CDP_PORT}`,
      '--headless=new',
      '--disable-gpu',
      '--no-first-run',
      '--no-default-browser-check',
      `--user-data-dir=${PROFILE_DIR}`,
      'about:blank',
    ],
    {
      stdio: 'ignore',
      detached: false,
    }
  )

  await waitFor(
    async () => {
      try {
        return await fetchJson(`http://127.0.0.1:${CDP_PORT}/json/version`)
      } catch {
        return null
      }
    },
    { timeoutMs: 15000, intervalMs: 300, label: 'Edge remote debugging endpoint' }
  )

  return child
}

async function connectPage() {
  const target = await fetchJson(`${`http://127.0.0.1:${CDP_PORT}`}/json/new?${encodeURIComponent('about:blank')}`, {
    method: 'PUT',
  })
  const client = new CdpClient(target.webSocketDebuggerUrl)
  await client.send('Page.enable')
  await client.send('Runtime.enable')
  await client.send('DOM.enable')
  return { client, targetId: target.id }
}

async function navigate(client, url) {
  const loadEvent = client.waitForEvent(
    (event) => event.method === 'Page.loadEventFired',
    `load of ${url}`,
    20000
  )
  await client.send('Page.navigate', { url })
  await loadEvent
}

async function setInputValue(client, selector, value) {
  const script = `
    (() => {
      const element = document.querySelector(${JSON.stringify(selector)})
      if (!element) return false
      element.focus()
      element.value = ${JSON.stringify(value)}
      element.dispatchEvent(new Event('input', { bubbles: true }))
      element.dispatchEvent(new Event('change', { bubbles: true }))
      return true
    })()
  `
  const ok = await client.evaluate(script)
  if (!ok) {
    throw new Error(`Input not found: ${selector}`)
  }
}

async function clickElement(client, selector) {
  const script = `
    (() => {
      const element = document.querySelector(${JSON.stringify(selector)})
      if (!element) return false
      element.click()
      return true
    })()
  `
  const ok = await client.evaluate(script)
  if (!ok) {
    throw new Error(`Element not found: ${selector}`)
  }
}

async function clickByText(client, selector, text) {
  const script = `
    (() => {
      const elements = Array.from(document.querySelectorAll(${JSON.stringify(selector)}))
      const target = elements.find((element) => element.textContent && element.textContent.includes(${JSON.stringify(text)}))
      if (!target) return false
      target.click()
      return true
    })()
  `
  const ok = await client.evaluate(script)
  if (!ok) {
    throw new Error(`Element with text "${text}" not found for selector ${selector}`)
  }
}

async function waitForText(client, text, timeoutMs = 15000) {
  return waitFor(
    () => client.evaluate(`document.body && document.body.innerText.includes(${JSON.stringify(text)})`),
    { timeoutMs, intervalMs: 200, label: `text "${text}"` }
  )
}

async function waitForPath(client, pathname, timeoutMs = 15000) {
  return waitFor(
    () => client.evaluate(`window.location.pathname === ${JSON.stringify(pathname)}`),
    { timeoutMs, intervalMs: 200, label: `path ${pathname}` }
  )
}

async function waitForSelector(client, selector, timeoutMs = 15000) {
  return waitFor(
    () => client.evaluate(`!!document.querySelector(${JSON.stringify(selector)})`),
    { timeoutMs, intervalMs: 200, label: `selector ${selector}` }
  )
}

async function getBodyText(client) {
  return client.evaluate('document.body ? document.body.innerText : ""')
}

async function getMessages(client) {
  return client.evaluate(`
    Array.from(document.querySelectorAll('.el-message')).map((item) => item.innerText.trim()).filter(Boolean)
  `)
}

async function login(client, { username, password, expectedPath }) {
  await navigate(client, `${FRONTEND_URL}/login`)
  await waitForText(client, 'Sign In')
  await setInputValue(client, 'input[placeholder="Username / Email / Phone"]', username)
  await setInputValue(client, 'input[placeholder="Password"]', password)
  await clickElement(client, '.primary-action')
  await waitForPath(client, expectedPath)
}

async function logout(client) {
  await client.evaluate(`
    localStorage.removeItem('user-token');
    localStorage.removeItem('user-info');
    sessionStorage.clear();
    true;
  `)
}

async function forceProfileComplete(client) {
  const ok = await client.evaluate(`
    (() => {
      const raw = localStorage.getItem('user-info')
      if (!raw) return false
      const parsed = JSON.parse(raw)
      parsed.isProfileComplete = true
      localStorage.setItem('user-info', JSON.stringify(parsed))
      return true
    })()
  `)
  if (!ok) {
    throw new Error('Unable to force isProfileComplete for the current user')
  }
}

function assertIncludes(text, expected, label) {
  if (!text.includes(expected)) {
    throw new Error(`${label} missing expected text: ${expected}`)
  }
}

function assertExcludes(text, unexpected, label) {
  if (text.includes(unexpected)) {
    throw new Error(`${label} unexpectedly contained text: ${unexpected}`)
  }
}

async function waitForAcceptedState(client, pageLabel) {
  try {
    await waitFor(
      () => client.evaluate(`
        !!document.querySelector('.accepted-banner')
          || (document.body && document.body.innerText.includes('你已接受录取'))
      `),
      { timeoutMs: 30000, intervalMs: 200, label: `${pageLabel} accepted state` }
    )
  } catch (error) {
    const pathname = await client.evaluate('window.location.pathname')
    const bodyText = await getBodyText(client)
    throw new Error(`${error.message}\nPath: ${pathname}\nBody:\n${bodyText}`)
  }
}

async function run() {
  const results = []
  let browser
  let client
  let targetId
  try {
    browser = await launchBrowser()
    const page = await connectPage()
    client = page.client
    targetId = page.targetId

    await login(client, {
      username: ACCEPTED_USER,
      password: ACCEPTED_PASSWORD,
      expectedPath: '/student/dashboard',
    })
    await forceProfileComplete(client)

    await forceProfileComplete(client)
    await navigate(client, `${FRONTEND_URL}/student/hall`)
    await waitForPath(client, '/student/hall')
    await waitForAcceptedState(client, 'student hall')
    let bodyText = await getBodyText(client)
    assertIncludes(bodyText, '你已接受录取', 'student hall accepted state')
    results.push('PASS student hall accepted-offer banner')

    await forceProfileComplete(client)
    await navigate(client, `${FRONTEND_URL}/student/favorites`)
    await waitForPath(client, '/student/favorites')
    await waitForAcceptedState(client, 'student favorites')
    bodyText = await getBodyText(client)
    assertIncludes(bodyText, '你已接受录取', 'student favorites accepted state')
    results.push('PASS student favorites accepted-offer banner')

    await logout(client)
    await login(client, {
      username: INTERVIEW_USER,
      password: INTERVIEW_PASSWORD,
      expectedPath: '/student/dashboard',
    })
    await forceProfileComplete(client)
    await forceProfileComplete(client)
    await navigate(client, `${FRONTEND_URL}/student/offer`)
    await waitForPath(client, '/student/offer')
    await waitForText(client, 'Meeting Link')
    bodyText = await getBodyText(client)
    assertIncludes(bodyText, 'Interview Invitations', 'student offer interview section')
    assertIncludes(bodyText, INTERVIEW_PROJECT_TITLE, 'student offer project title')
    assertIncludes(bodyText, 'Action Required', 'student offer invitation state')
    assertIncludes(bodyText, 'Online', 'student offer interview mode')
    assertIncludes(bodyText, 'Meeting Link', 'student offer interview access label')
    assertIncludes(bodyText, INTERVIEW_SLOT_ONE_DISPLAY, 'student offer first interview slot')
    assertIncludes(bodyText, INTERVIEW_SLOT_TWO_DISPLAY, 'student offer second interview slot')
    assertIncludes(bodyText, INTERVIEW_LINK, 'student offer meeting link')
    assertExcludes(bodyText, 'To be confirmed', 'student offer should not show placeholder link text')
    results.push('PASS student offer page shows real interview mode/link/slots')

    await logout(client)
    await login(client, {
      username: TEACHER_USER,
      password: TEACHER_PASSWORD,
      expectedPath: '/teacher/dashboard',
    })

    await navigate(client, `${FRONTEND_URL}/teacher/applications`)
    await waitForPath(client, '/teacher/applications')
    await waitForText(client, INTERVIEW_STUDENT_NAME)
    bodyText = await getBodyText(client)
    assertIncludes(bodyText, INTERVIEW_STUDENT_NAME, 'teacher applications list')
    assertExcludes(bodyText, ACCEPTED_STUDENT_NAME, 'teacher processing list should hide accepted student')
    results.push('PASS teacher processing list hides terminal applications')

    await clickElement(client, 'tbody .el-checkbox')
    await sleep(300)
    await clickByText(client, 'button', '安排面试')
    await waitForText(client, '安排面试')

    await clickByText(client, 'button', '本周五 14:00')
    await sleep(200)
    await clickByText(client, 'button', '本周五 14:00')
    await sleep(300)
    let messages = await getMessages(client)
    if (!messages.some((item) => item.includes('相同候选时段不能重复添加'))) {
      throw new Error(`Missing duplicate-slot warning. Messages: ${JSON.stringify(messages)}`)
    }
    results.push('PASS teacher schedule UI blocks duplicate shortcut slot')

    for (let index = 0; index < 3; index += 1) {
      await clickByText(client, 'button', '添加备选时段')
      await sleep(100)
    }
    await clickByText(client, 'button', '添加备选时段')
    await sleep(300)
    messages = await getMessages(client)
    if (!messages.some((item) => item.includes('候选时段最多保留 5 个'))) {
      throw new Error(`Missing max-slot warning. Messages: ${JSON.stringify(messages)}`)
    }
    results.push('PASS teacher schedule UI blocks sixth slot')

    await setInputValue(client, 'input[placeholder="备选时段 2"]', '下周一 10:00-10:45')
    await setInputValue(client, 'input[placeholder="请输入会议链接"]', '')
    await clickByText(client, 'button', '发送排期邀请')
    await sleep(300)
    messages = await getMessages(client)
    if (!messages.some((item) => item.includes('线上面试必须填写会议链接'))) {
      throw new Error(`Missing online-link warning. Messages: ${JSON.stringify(messages)}`)
    }
    results.push('PASS teacher schedule UI requires online meeting link')

    await clickByText(client, 'button', '线下模式')
    await sleep(200)
    await clickByText(client, 'button', '发送排期邀请')
    await sleep(300)
    messages = await getMessages(client)
    if (!messages.some((item) => item.includes('线下面试必须填写地点'))) {
      throw new Error(`Missing offline-location warning. Messages: ${JSON.stringify(messages)}`)
    }
    results.push('PASS teacher schedule UI requires offline location')

    console.log(results.join('\n'))
  } finally {
    if (client) {
      await client.close()
    }
    try {
      if (targetId) {
        await fetch(`http://127.0.0.1:${CDP_PORT}/json/close/${targetId}`)
      }
    } catch {
      // Ignore cleanup failure.
    }
    if (browser && !browser.killed) {
      try {
        execFileSync('taskkill', ['/PID', String(browser.pid), '/T', '/F'])
      } catch {
        browser.kill('SIGTERM')
      }
    }
    try {
      await fs.rm(PROFILE_DIR, { recursive: true, force: true })
    } catch {
      // Edge may keep Crashpad files locked briefly after process teardown.
    }
  }
}

run().catch((error) => {
  console.error(error.stack || error.message)
  process.exitCode = 1
})
