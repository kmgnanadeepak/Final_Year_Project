import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { IssueList } from '@/features/review/IssueList'
import { IssueDetail } from '@/features/review/IssueDetail'
import { ProgressStages } from '@/features/review/ProgressStages'
import { SeverityBadge } from '@/components/Badges'
import { AppShell } from '@/layouts/AppShell'
import { renderApp, issue, caps } from './helpers'

vi.mock('@monaco-editor/react', () => ({ default: () => <div data-testid="monaco" />, DiffEditor: ({ original, modified }: { original: string; modified: string }) => <div data-testid="monaco-diff">{original}=&gt;{modified}</div> }))

const issues = [issue({ id: 'a', title: 'Null deref', severity: 'HIGH', category: 'RUNTIME_ERROR', source: 'LLM', startLine: 9 }), issue({ id: 'b', title: 'Unused var', severity: 'LOW', category: 'CODE_SMELL', source: 'PMD', startLine: 3 }), issue({ id: 'c', title: 'Naming', severity: 'INFO', category: 'STYLE', source: 'CHECKSTYLE', startLine: 1, ruleId: 'MethodName' })]

describe('IssueList', () => {
  it('renders issues and reports selection', async () => {
    const u = userEvent.setup(); const onSelect = vi.fn()
    renderApp(<IssueList fileName="A.java" source="class A {}" issues={issues} selectedId={null} onSelect={onSelect} />)
    expect(screen.getAllByRole('listitem')).toHaveLength(3)
    await u.click(screen.getByText('Unused var'))
    expect(onSelect).toHaveBeenCalledWith(expect.objectContaining({ id: 'b' }))
  })
})

describe('IssueDetail', () => {
  beforeEach(() => { Object.defineProperty(navigator, 'clipboard', { value: { writeText: vi.fn().mockResolvedValue(undefined) }, configurable: true }) })
  it('shows evidence-based sections, diff, and warns about potential AI findings', () => {
    renderApp(<IssueDetail issue={issue({ source: 'LLM', evidenceStrength: 'WEAK' })} fileName="A.java" source="x" />)
    expect(screen.getByText(/Potential AI-detected issue/)).toBeInTheDocument()
    expect(screen.getByText('Root cause')).toBeInTheDocument()
    expect(screen.getByTestId('monaco-diff')).toBeInTheDocument()
  })
  it('copies suggested code and previews the corrected file without applying anything', async () => {
    const u = userEvent.setup()
    const spy = vi.spyOn(navigator.clipboard, 'writeText')
    renderApp(<IssueDetail issue={issue()} fileName="A.java" source={'class A {\n try {} catch (Exception e) {\n}\n}'} />)
    await u.click(screen.getByRole('button', { name: /^Copy/ }))
    expect(spy).toHaveBeenCalledWith(issue().suggestedCode)
    await u.click(screen.getByRole('button', { name: /Preview corrected file/ }))
    expect(screen.getByTestId('corrected-preview').textContent).toContain('log(e);')
    expect(screen.queryByRole('button', { name: /Apply to editor/ })).not.toBeInTheDocument()
  })
  it('offers Apply only when an apply handler exists and invokes it explicitly', async () => {
    const u = userEvent.setup(); const apply = vi.fn()
    renderApp(<IssueDetail issue={issue()} fileName="A.java" source="x" onApply={apply} />)
    await u.click(screen.getByRole('button', { name: /Apply to editor/ }))
    expect(apply).toHaveBeenCalledTimes(1)
  })
  it('says so when there is no suggested correction', () => {
    renderApp(<IssueDetail issue={issue({ suggestedCode: null })} fileName="A.java" source={null} />)
    expect(screen.getByText(/No automated correction/)).toBeInTheDocument()
  })
})

describe('misc components', () => {
  it('renders real stage states', () => {
    renderApp(<ProgressStages stages={[{ name: 'Parsing Java code', state: 'DONE', durationMs: 12 }, { name: 'Running static analysis', state: 'ACTIVE', durationMs: null }, { name: 'Generating review report', state: 'PENDING', durationMs: null }]} />)
    expect(screen.getAllByRole('listitem').map((l) => l.getAttribute('data-state'))).toEqual(['DONE', 'ACTIVE', 'PENDING'])
  })
  it('renders severity badge text', () => { renderApp(<SeverityBadge severity="CRITICAL" />); expect(screen.getByText('CRITICAL')).toBeInTheDocument() })
})

describe('theme switching & backend status', () => {
  it('toggles dark class and persists the choice', async () => {
    const u = userEvent.setup()
    vi.stubGlobal('fetch', vi.fn(async (url: string) => ({ ok: true, status: 200, json: async () => (String(url).includes('health') ? { status: 'UP', database: 'UP' } : caps) })))
    renderApp(<AppShell />)
    await u.click(screen.getByRole('button', { name: /Switch to dark theme/ }))
    expect(document.documentElement.classList.contains('dark')).toBe(true)
    expect(JSON.parse(localStorage.getItem('acr.settings.v1') ?? '{}').theme).toBe('dark')
    await u.click(screen.getByRole('button', { name: /Switch to light theme/ }))
    expect(document.documentElement.classList.contains('dark')).toBe(false)
    await waitFor(() => expect(screen.queryByText(/backend is unreachable/)).not.toBeInTheDocument())
    expect(screen.queryByText(/Login|Sign in|Register/i)).not.toBeInTheDocument()
  })
})
