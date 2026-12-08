import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render } from '@testing-library/react'
import type { ReactElement } from 'react'
import { MemoryRouter } from 'react-router-dom'
import { SettingsProvider } from '@/lib/settings'
import { ToastProvider } from '@/lib/toast'
import type { Issue, ReviewDetail } from '@/types/api'

export function renderApp(ui: ReactElement, route = '/') {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false, gcTime: 0 } } })
  return render(<SettingsProvider><QueryClientProvider client={client}><ToastProvider><MemoryRouter initialEntries={[route]}>{ui}</MemoryRouter></ToastProvider></QueryClientProvider></SettingsProvider>)
}

export const issue = (o: Partial<Issue> = {}): Issue => ({
  id: 'i1', key: 'S-001', title: 'Empty catch block', category: 'BEST_PRACTICE', severity: 'MEDIUM', evidenceStrength: 'STRONG', source: 'PMD', analyzer: 'PMD', ruleId: 'EmptyCatchBlock', startLine: 2, endLine: 3,
  startColumn: 1, endColumn: 1, description: 'Avoid empty catch blocks', rootCause: 'Exception ignored', potentialImpact: 'Failures hidden', originalCode: 'catch (Exception e) {\n}', suggestedCode: 'catch (Exception e) {\n  log(e);\n}',
  correctionScope: 'LINE_RANGE_SNIPPET', recommendation: 'Log it', evidence: 'rule', assumptions: [], provenance: ['PMD:EmptyCatchBlock'], validationStatus: 'RULE_BASED', ...o,
})

export const caps = { version: '1.0.0', languages: ['java'], modes: ['STATIC_ONLY', 'AI_ONLY', 'HYBRID'], analyzers: [{ name: 'PMD', version: '7.7.0', available: true }], ai: { available: false, provider: 'Gemini', model: 'm', transmitsSourceExternally: true, notice: 'n' },
  limits: { maxSourceBytes: 262144, maxLines: 5000, maxSourceChars: 200000 }, evaluationEnabled: true, storageNotice: 'in memory' }

export const detail = (o: Partial<ReviewDetail> = {}): ReviewDetail => ({
  id: 'r1', fileName: 'A.java', language: 'java', mode: 'STATIC_ONLY', status: 'COMPLETED', statusMessage: null, sourceCode: 'class A {\n try {} catch (Exception e) {\n}\n}', totalLines: 4, totalIssues: 1, summary: 'One issue.',
  recommendations: [], limitations: ['Single file'], analysisDurationMs: 120, modelName: null, createdAt: '2026-01-01T00:00:00Z', completedAt: '2026-01-01T00:00:01Z', severityCounts: { MEDIUM: 1 }, categoryCounts: { BEST_PRACTICE: 1 },
  sourceCounts: { PMD: 1 }, issues: [issue()], analyzers: [], ai: null, noIssuesMessage: null, ...o,
})
