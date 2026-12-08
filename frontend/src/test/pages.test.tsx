import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'
import EvaluationPage from '@/pages/EvaluationPage'
import HelpPage from '@/pages/HelpPage'
import WorkspacePage from '@/pages/WorkspacePage'
import { routes } from '@/routes'
import { renderApp, caps, detail } from './helpers'

vi.mock('@monaco-editor/react', () => ({ default: ({ value, onChange }: { value: string; onChange?: (v: string) => void }) => <textarea aria-label="code" value={value} onChange={(e) => onChange?.(e.target.value)} />, DiffEditor: () => <div data-testid="monaco-diff" /> }))

type Route = (url: string, init?: RequestInit) => unknown
function mockApi(routes: Record<string, Route>, calls: { key: string; body?: string }[] = []) {
  vi.stubGlobal('fetch', vi.fn(async (url: string, init?: RequestInit) => {
    const path = String(url).replace('/api/v1', '')
    calls.push({ key: `${init?.method ?? 'GET'} ${path}`, body: init?.body as string | undefined })
    const key = Object.keys(routes).find((k) => path.startsWith(k.split(' ')[1]) && (init?.method ?? 'GET') === k.split(' ')[0])
    if (!key) return { ok: false, status: 404, json: async () => ({ code: 'NOT_FOUND', message: 'nf' }) }
    const r = routes[key](path, init) as { status?: number; body?: unknown }
    return { ok: (r.status ?? 200) < 400, status: r.status ?? 200, json: async () => r.body ?? r }
  }))
  return calls
}
const ok = (body: unknown) => () => ({ body })
const posts = (c: { key: string; body?: string }[]) => c.filter((x) => x.key.startsWith('POST'))
afterEach(() => vi.unstubAllGlobals())

describe('routes', () => {
  it('exposes history and saved reports alongside the workspace', () => {
    const paths = (routes[0].children ?? []).map((c) => c.path ?? '(index)')
    expect(paths).toEqual(['(index)', 'translator', 'history', 'reviews/:id', 'evaluation', 'help', '*'])
  })
})

describe('Workspace', () => {
  const statusDone = { id: 'r1', status: 'COMPLETED', currentStage: null, statusMessage: null, stages: [{ name: 'Running static analysis', state: 'DONE', durationMs: 5 }], createdAt: '', completedAt: '' }
  const submitted = () => ({ status: 202, body: { id: 'r1', status: 'PENDING', createdAt: '', deduplicated: false } })
  const aiCaps = { ...caps, ai: { ...caps.ai, available: true } }

  it('validates empty input client-side and does not call the API', async () => {
    const u = userEvent.setup(); const calls = mockApi({ 'GET /system/capabilities': ok(caps) })
    renderApp(<WorkspacePage />)
    await u.click(screen.getByRole('button', { name: 'Analyze code' }))
    expect(await screen.findByText('Enter or upload some Java code first.')).toBeInTheDocument()
    expect(posts(calls)).toHaveLength(0)
  })
  it('rejects non-Java uploads', async () => {
    const u = userEvent.setup({ applyAccept: false })
    mockApi({ 'GET /system/capabilities': ok(caps) })
    renderApp(<WorkspacePage />)
    await u.upload(screen.getByLabelText('Upload Java file'), new File(['x'], 'notes.txt', { type: 'text/plain' }))
    expect(await screen.findByText('Only one .java file can be opened in Single File mode.')).toBeInTheDocument()
  })
  it('uploads a .java file, runs static analysis (no consent needed) and shows backend issues, summary and export links', async () => {
    const u = userEvent.setup(); const calls = mockApi({ 'GET /system/capabilities': ok(caps), 'POST /reviews': submitted, 'GET /reviews/r1/status': ok(statusDone), 'GET /reviews/r1': ok(detail()) })
    renderApp(<WorkspacePage />)
    await u.upload(screen.getByLabelText('Upload Java file'), new File(['class A {}'], 'A.java'))
    await waitFor(() => expect((screen.getByLabelText('code') as HTMLTextAreaElement).value).toBe('class A {}'))
    await u.click(screen.getByRole('button', { name: 'Analyze code' }))
    expect(await screen.findByText('Empty catch block')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /JSON/ })).toHaveAttribute('href', '/api/v1/reviews/r1/export/json')
    expect(screen.getByRole('link', { name: /PDF/ })).toHaveAttribute('href', '/api/v1/reviews/r1/export/pdf')
    expect(JSON.parse(posts(calls)[0].body ?? '{}')).toMatchObject({ mode: 'STATIC_ONLY', externalAiConsent: false })
    await u.click(screen.getByRole('tab', { name: 'Summary' }))
    expect(screen.getByText('One issue.')).toBeInTheDocument()
  })
  it('shows the Gemini disclosure before the user starts hybrid review', async () => {
    const u=userEvent.setup()
    const calls=mockApi({ 'GET /system/capabilities':ok(aiCaps) })
    renderApp(<WorkspacePage/>)
    await waitFor(()=>expect(screen.getByRole('option',{name:'Hybrid'})).toBeEnabled())
    await u.selectOptions(screen.getByLabelText('Analysis mode'),'HYBRID')
    expect(screen.getByText(/relevant project context to Gemini/)).toBeVisible()
    expect(posts(calls)).toHaveLength(0)
  })
  it('disables AI modes when the backend has no key', async () => {
    mockApi({ 'GET /system/capabilities':ok(caps) })
    renderApp(<WorkspacePage/>)
    expect(screen.getByRole('option',{name:'Hybrid'})).toBeDisabled()
    expect(screen.getByLabelText('Analysis mode')).toHaveValue('STATIC_ONLY')
  })
  it('shows the server error message when submission is rejected', async () => {
    const u = userEvent.setup()
    mockApi({ 'GET /system/capabilities': ok(caps), 'POST /reviews': () => ({ status: 413, body: { code: 'SOURCE_TOO_LARGE', message: 'Source code exceeds the configured size limit.' } }) })
    renderApp(<WorkspacePage />)
    await u.selectOptions(screen.getByLabelText('Load sample'), 'CleanCode.java')
    await u.click(screen.getByRole('button', { name: 'Analyze code' }))
    expect((await screen.findAllByText(/exceeds the configured size limit/)).length).toBeGreaterThan(0)
  })
  it('shows a failed review with its message and a retry option', async () => {
    const u = userEvent.setup()
    mockApi({ 'GET /system/capabilities': ok(caps), 'POST /reviews': submitted, 'GET /reviews/r1/status': ok({ ...statusDone, status: 'FAILED' }), 'GET /reviews/r1': ok(detail({ status: 'FAILED', issues: [], totalIssues: 0, statusMessage: 'AI analysis failed: down', summary: null })) })
    renderApp(<WorkspacePage />)
    await u.selectOptions(screen.getByLabelText('Load sample'), 'CleanCode.java')
    await u.click(screen.getByRole('button', { name: 'Analyze code' }))
    expect(await screen.findByText('AI analysis failed: down')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Analyze code' })).toBeInTheDocument()
  })
  it('applies a correction only when the editor still matches the analysed lines', async () => {
    const u = userEvent.setup()
    mockApi({ 'GET /system/capabilities': ok(caps), 'POST /reviews': submitted, 'GET /reviews/r1/status': ok(statusDone), 'GET /reviews/r1': ok(detail()) })
    renderApp(<WorkspacePage />)
    await u.upload(screen.getByLabelText('Upload Java file'), new File(['class A {\n catch (Exception e) {\n}\n}'], 'A.java'))
    await waitFor(() => expect((screen.getByLabelText('code') as HTMLTextAreaElement).value).toContain('catch'))
    await u.click(screen.getByRole('button', { name: 'Analyze code' }))
    await u.click(await screen.findByText('Empty catch block'))
    await u.click(screen.getByRole('button', { name: /Apply to editor/ }))
    expect(await screen.findByText(/Applied correction/)).toBeInTheDocument()
  })
})

describe('Evaluation (separate from the review workspace)', () => {
  it('shows an empty state instead of fabricated results', async () => {
    mockApi({ 'GET /evaluation/experiments': ok([]), 'GET /evaluation/status': ok({ running: false, progress: 'idle' }), 'GET /system/capabilities': ok(caps) })
    renderApp(<EvaluationPage />)
    expect(await screen.findByText('No experiments have been run')).toBeInTheDocument()
  })
  it('requires consent before AI experiments can start', async () => {
    const u = userEvent.setup()
    mockApi({ 'GET /evaluation/experiments': ok([]), 'GET /evaluation/status': ok({ running: false, progress: 'idle' }), 'GET /system/capabilities': ok({ ...caps, ai: { ...caps.ai, available: true } }) })
    renderApp(<EvaluationPage />)
    await waitFor(() => expect(screen.getByRole('button', { name: /Run experiment/ })).toBeEnabled())
    await u.click(screen.getByRole('button', { name: /Run experiment/ }))
    expect(within(screen.getByRole('dialog')).getByRole('button', { name: 'Start' })).toBeDisabled()
  })
})

describe('Help', () => { it('renders without network access', () => { renderApp(<HelpPage />); expect(screen.getByText('Analysis modes')).toBeInTheDocument() }) })
