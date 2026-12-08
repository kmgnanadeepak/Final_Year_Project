// Run with a packaged backend and the frontend dev server running.
const assert = require('node:assert/strict')
const { spawn, spawnSync } = require('node:child_process')
const { once } = require('node:events')
const { mkdtemp, readFile } = require('node:fs/promises')
const os = require('node:os')
const path = require('node:path')
const { chromium, expect } = require('@playwright/test')

async function main() {
  const root = path.resolve(__dirname, '../../..')
  const directory = await mkdtemp(path.join(os.tmpdir(), 'verfes-history-'))
  const frontend = process.env.E2E_BASE_URL || 'http://localhost:5173'
  const jar = path.join(root, 'backend/target/ai-code-review-1.0.0.jar')
  // Windows PATH can point at a launcher which starts a separate JVM.
  const settings = spawnSync('java', ['-XshowSettings:properties', '-version'], {encoding:'utf8', windowsHide:true})
  const home = /^\s*java\.home = (.+)$/m.exec(settings.stderr || '')?.[1].trim()
  assert.ok(home, 'Install a JDK and make java available on PATH')
  const java = path.join(home, 'bin', process.platform === 'win32' ? 'java.exe' : 'java')
  const pause = ms => new Promise(resolve => setTimeout(resolve, ms))
  let server, base, browser
  async function start() {
    server = spawn(java, ['-jar', jar, '--server.port=0', '--app.ai.enabled=false',
      '--app.history-path=' + directory, '--app.cors-allowed-origins=' + frontend],
      { cwd: directory, windowsHide: true, stdio: ['ignore', 'pipe', 'inherit'] })
    let output = ''
    server.stdout.on('data', chunk => { output = (output + chunk).slice(-20000) })
    for (let i = 0; i < 600; i++) {
      if (server.exitCode !== null) throw Error('Backend exited before startup')
      const port = /Tomcat started on port (\d+)/.exec(output)?.[1]
      if (port) {
        base = 'http://127.0.0.1:' + port
        if (await fetch(base + '/api/v1/health').then(r => r.ok).catch(() => false)) return
      }
      await pause(200)
    }
    throw Error('Backend startup timed out')
  }
  async function stop() {
    if (!server || server.exitCode !== null || server.signalCode !== null) return
    const exited = once(server, 'exit')
    server.kill()
    await exited
    if (base) assert.equal(await fetch(base + '/api/v1/health').then(r => r.ok).catch(() => false), false)
  }
  async function review(className) {
    const sourceCode = (await readFile(path.join(root, 'samples', className + '.java'), 'utf8')).replaceAll(className, 'Snapshot')
    const response = await fetch(base + '/api/v1/reviews', {method:'POST', headers:{'Content-Type':'application/json'},
      body:JSON.stringify({fileName:'Snapshot.java', language:'java', mode:'STATIC_ONLY', sourceCode})})
    assert.equal(response.status, 202)
    const {id} = await response.json()
    for (let i = 0; i < 300; i++) {
      const status = await (await fetch(base + '/api/v1/reviews/' + id + '/status')).json()
      if (status.status === 'COMPLETED') {
        const report = await (await fetch(base + '/api/v1/reviews/' + id)).json()
        assert.equal(report.sourceCode, sourceCode)
        assert.ok(report.issues.length)
        return report
      }
      assert.ok(['PENDING','PROCESSING'].includes(status.status), status.status)
      await pause(300)
    }
    throw Error('Review timed out')
  }
  try {
    await start()
    const first = await review('DivisionByZero'), second = await review('OffByOneLoop')
    assert.notEqual(first.id, second.id)
    assert.notDeepEqual(first.issues.map(i => i.ruleId), second.issues.map(i => i.ruleId))
    await stop()
    await start()
    browser = await chromium.launch({ channel: process.env.E2E_BROWSER_CHANNEL || undefined })
    const page = await browser.newPage()
    const requests = []
    await page.route('**/api/v1/**', async route => {
      const req = route.request(), url = new URL(req.url())
      requests.push(req.method())
      await route.fulfill({response: await route.fetch({url: base + url.pathname + url.search})})
    })
    await page.goto(frontend + '/history')
    const links = page.getByRole('link', {name:'Snapshot.java', exact:true})
    await expect(links).toHaveCount(2)
    await expect(links.first()).toHaveAttribute('href','/reviews/' + second.id)
    for (const report of [first, second]) {
      const detail = page.waitForResponse(r => new URL(r.url()).pathname === '/api/v1/reviews/' + report.id)
      await page.locator('a[href="/reviews/' + report.id + '"]').first().click()
      assert.deepEqual(await (await detail).json(), report)
      await page.getByRole('list', {name:'Issues'}).getByRole('button').first().click()
      await expect(page.locator('.highlight-line').first()).toBeVisible()
      await page.goto(frontend + '/history')
    }
    assert.ok(requests.every(method => method === 'GET'), 'Reopening must only read saved reviews')
    await page.getByRole('row').filter({has:page.locator('a[href="/reviews/' + first.id + '"]')}).getByRole('button', {name:'Delete Snapshot.java'}).click()
    await page.getByRole('dialog').getByRole('button', {name:'Delete', exact:true}).click()
    await expect(links).toHaveCount(1)
    await stop()
    await start()
    await page.reload()
    await expect(links).toHaveCount(1)
    await expect(links.first()).toHaveAttribute('href','/reviews/' + second.id)
    assert.equal((await fetch(base + '/api/v1/reviews/' + first.id)).status, 404)
    assert.deepEqual(await (await fetch(base + '/api/v1/reviews/' + second.id)).json(), second)
    console.log('Passed two backend restarts, two distinct saved reports and highlights, read-only reopening, and confirmed individual deletion.')
  } finally {
    if (browser) await browser.close()
    await stop()
  }
}
main().catch(error => { console.error(error); process.exitCode = 1 })
