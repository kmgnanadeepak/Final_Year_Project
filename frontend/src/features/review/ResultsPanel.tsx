import { CheckCircle2, FileJson, FileText, Loader2, Search, XCircle } from 'lucide-react'
import { useState } from 'react'
import type { UseQueryResult } from '@tanstack/react-query'
import type { Issue, ReviewDetail, ReviewStatusInfo } from '@/types/api'
import { ProgressStages } from './ProgressStages'
import { IssueList } from './IssueList'
import { Button } from '@/components/ui/button'
import { ErrorState, EmptyState, Skeleton } from '@/components/ui/misc'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { Input, Select } from '@/components/ui/misc'
import { exportUrl } from '@/lib/api'
import { SEVERITIES, fmtMs, modeLabel } from '@/lib/utils'
import { cn } from '@/lib/utils'

interface Props {
  reviewId: string | null; status: UseQueryResult<ReviewStatusInfo>; detail: UseQueryResult<ReviewDetail>; done: boolean
  selected: Issue | null; onSelect: (i: Issue | null) => void; onApply?: (i: Issue) => void; sourceOverride?: string | null
}

/** Right-hand panel of the workspace: real stage progress while running, then severity cards, tabs, filters and issues for the CURRENT review. */
export function ResultsPanel({ reviewId, status, detail, done, selected, onSelect, onApply, sourceOverride }: Props) {
  const [searchQuery, setSearchQuery] = useState('')
  const [severityFilter, setSeverityFilter] = useState('all')
  const [categoryFilter, setCategoryFilter] = useState('all')
  const [sourceFilter, setSourceFilter] = useState('all')

  if (!reviewId) return <EmptyState title="No analysis yet" text="Choose an analysis mode and press 'Analyze code'. Real backend stages and findings will appear here." />
  if (status.isError) return <ErrorState message={(status.error as Error).message} onRetry={() => status.refetch()} />
  if (!done) return (
    <div className="flex h-full flex-col items-center justify-center p-6" aria-busy="true">
      <Loader2 className="mb-4 h-8 w-8 animate-spin text-primary" />
      <h3 className="text-sm font-semibold">Analyzing…</h3>
      {status.data ? <ProgressStages stages={status.data.stages} /> : <Skeleton className="h-24" />}
    </div>
  )
  if (detail.isLoading) return <Skeleton className="h-full" />
  if (detail.isError || !detail.data) return <ErrorState message={(detail.error as Error | null)?.message ?? 'Could not load the report.'} onRetry={() => detail.refetch()} />
  const d = detail.data

  // Filter issues
  const filteredIssues = d.issues.filter((issue) => {
    if (searchQuery && !issue.title.toLowerCase().includes(searchQuery.toLowerCase())) return false
    if (severityFilter !== 'all' && issue.severity !== severityFilter) return false
    if (categoryFilter !== 'all' && issue.category !== categoryFilter) return false
    if (sourceFilter !== 'all' && issue.source !== sourceFilter) return false
    return true
  })

  const statusIcon = d.status === 'COMPLETED' ? <CheckCircle2 className="h-5 w-5 text-sev-ok" /> : d.status === 'FAILED' ? <XCircle className="h-5 w-5 text-sev-high" /> : <Loader2 className="h-5 w-5 animate-spin text-sev-medium" />

  return (
    <div className="flex h-full flex-col">
      {/* Results header */}
      <div className="flex items-center justify-between border-b border-border bg-elevated-bg px-3 py-2 shrink-0">
        <div className="flex items-center gap-2">
          {statusIcon}
          <div>
            <h2 className="text-sm font-semibold">Analysis Results</h2>
            <p className="text-[11px] text-muted-foreground">{modeLabel[d.mode]} · {fmtMs(d.analysisDurationMs)}</p>
          </div>
        </div>
        <div className="flex items-center gap-1">
          <a href={exportUrl(d.id, 'json')} download>
            <Button size="sm" variant="ghost" className="h-7 px-2"><FileJson className="h-3 w-3" />JSON</Button>
          </a>
          <a href={exportUrl(d.id, 'pdf')} download>
            <Button size="sm" variant="ghost" className="h-7 px-2"><FileText className="h-3 w-3" />PDF</Button>
          </a>
        </div>
      </div>

      {/* Status message warning */}
      {d.statusMessage && (
        <div role="alert" className="border-b border-sev-medium/30 bg-sev-medium/10 px-3 py-1.5 text-[11px] text-sev-medium shrink-0">
          {d.statusMessage}
        </div>
      )}

      {/* Severity summary cards */}
      <div className="grid grid-cols-5 gap-1.5 border-b border-border bg-elevated-bg px-3 py-2 shrink-0">
        <SeverityCard label="Total" count={d.totalIssues} color="primary" icon={CheckCircle2} />
        <SeverityCard label="High" count={d.severityCounts.HIGH || 0} color="high" icon={XCircle} />
        <SeverityCard label="Medium" count={d.severityCounts.MEDIUM || 0} color="medium" icon={Loader2} />
        <SeverityCard label="Low" count={d.severityCounts.LOW || 0} color="low" icon={CheckCircle2} />
        <SeverityCard label="Info" count={d.severityCounts.INFO || 0} color="info" icon={CheckCircle2} />
      </div>

      {/* Tabs */}
      <Tabs defaultValue="issues" className="flex min-h-0 flex-1 flex-col">
        <div className="border-b border-border bg-elevated-bg px-3 shrink-0">
          <TabsList className="h-9 bg-transparent">
            <TabsTrigger value="issues" className="data-[state=active]:border-b-2 data-[state=active]:border-primary">
              Issues ({d.issues.length})
            </TabsTrigger>
            <TabsTrigger value="summary" className="data-[state=active]:border-b-2 data-[state=active]:border-primary">
              Summary
            </TabsTrigger>
            <TabsTrigger value="details" className="data-[state=active]:border-b-2 data-[state=active]:border-primary">
              Details
            </TabsTrigger>
          </TabsList>
        </div>

        <TabsContent value="issues" className="flex min-h-0 flex-1 flex-col overflow-hidden p-0">
          {/* Search and filter toolbar */}
          <div className="flex items-center gap-2 border-b border-border bg-elevated-bg px-3 py-1.5 shrink-0">
            <div className="relative flex-1">
              <Search className="absolute left-2 top-1/2 h-3 w-3 -translate-y-1/2 text-muted-foreground" />
              <Input
                placeholder="Search issues..."
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                className="h-7 pl-7 text-xs"
              />
            </div>
            <Select
              className="h-7 w-24 text-xs"
              value={severityFilter}
              onChange={(e) => setSeverityFilter(e.target.value)}
            >
              <option value="all">All Severities</option>
              {SEVERITIES.map((s) => <option key={s} value={s}>{s}</option>)}
            </Select>
            <Select
              className="h-7 w-28 text-xs"
              value={categoryFilter}
              onChange={(e) => setCategoryFilter(e.target.value)}
            >
              <option value="all">All Categories</option>
              {[...new Set(d.issues.map((i) => i.category))].map((c) => <option key={c} value={c}>{c}</option>)}
            </Select>
            <Select
              className="h-7 w-24 text-xs"
              value={sourceFilter}
              onChange={(e) => setSourceFilter(e.target.value)}
            >
              <option value="all">All Sources</option>
              {[...new Set(d.issues.map((i) => i.source))].map((s) => <option key={s} value={s}>{s}</option>)}
            </Select>
          </div>

          {/* Issue list with inline accordion */}
          {filteredIssues.length === 0 ? (
            <EmptyState
              title="No matching issues"
              text={searchQuery || severityFilter !== 'all' || categoryFilter !== 'all' || sourceFilter !== 'all'
                ? 'Try adjusting your filters or search query.'
                : d.noIssuesMessage ?? 'No issues were detected by the selected analysis methods.'}
            />
          ) : (
            <IssueList
              issues={filteredIssues}
              fileName={d.fileName}
              source={sourceOverride ?? d.sourceCode}
              selectedId={selected?.id ?? null}
              onSelect={onSelect}
              onApply={onApply}
            />
          )}
        </TabsContent>

        <TabsContent value="summary" className="flex-1 overflow-auto p-3">
          <div className="space-y-3 text-sm">
            {d.summary && <div><h4 className="mb-1 text-[11px] font-semibold uppercase text-muted-foreground">Summary</h4><p>{d.summary}</p></div>}
            {d.noIssuesMessage && <p className="text-muted-foreground">{d.noIssuesMessage}</p>}
            {d.recommendations.length > 0 && <div><h4 className="mb-1 text-[11px] font-semibold uppercase text-muted-foreground">Recommendations</h4><ul className="list-disc pl-5">{d.recommendations.map((r, i) => <li key={i}>{r}</li>)}</ul></div>}
          </div>
        </TabsContent>

        <TabsContent value="details" className="flex-1 overflow-auto p-3">
          <div className="space-y-3 text-sm">
            <div><h4 className="mb-1 text-[11px] font-semibold uppercase text-muted-foreground">Static analyzers</h4>{d.analyzers.length === 0 ? <p className="text-muted-foreground">Not run in this mode.</p> : d.analyzers.map((a) => <p key={a.name} className="flex items-center justify-between"><span><b>{a.name}</b> <span className="text-xs text-muted-foreground">{a.version}</span></span><span className="text-xs text-muted-foreground">{a.status} · {a.issueCount} issues · {fmtMs(a.durationMs)}{a.errorMessage ? ` · ${a.errorMessage}` : ''}</span></p>)}</div>
            <div><h4 className="mb-1 text-[11px] font-semibold uppercase text-muted-foreground">AI analysis</h4>{!d.ai ? <p className="text-muted-foreground">Not used in this mode.</p> : <>
              <p>{d.ai.provider} · {d.ai.model} · prompt {d.ai.promptVersion ?? '—'}</p><p className="text-xs text-muted-foreground">{d.ai.status} · {fmtMs(d.ai.durationMs)} · tokens in {d.ai.inputTokens ?? '—'} / out {d.ai.outputTokens ?? '—'}</p>
              {d.ai.errorMessage && <p className="text-sev-high">{d.ai.errorMessage}</p>}{d.ai.redactions > 0 && <p className="text-xs">{d.ai.redactions} credential-like value(s) redacted before sending.</p>}
              {d.ai.warnings.length > 0 && <details className="text-xs"><summary className="cursor-pointer">{d.ai.warnings.length} validation warning(s)</summary><ul className="list-disc pl-5">{d.ai.warnings.map((w, i) => <li key={i}>{w}</li>)}</ul></details>}</>}</div>
            <div><h4 className="mb-1 text-[11px] font-semibold uppercase text-muted-foreground">Limitations</h4><ul className="list-disc pl-5">{d.limitations.map((l, i) => <li key={i}>{l}</li>)}</ul></div>
          </div>
        </TabsContent>
      </Tabs>
    </div>
  )
}

interface SeverityCardProps {
  label: string
  count: number
  color: 'primary' | 'high' | 'medium' | 'low' | 'info'
  icon: any
}

function SeverityCard({ label, count, color, icon: Icon }: SeverityCardProps) {
  const colorClasses = {
    primary: 'border-primary/30 bg-primary/10 text-primary',
    high: 'border-sev-high/30 bg-sev-high/10 text-sev-high',
    medium: 'border-sev-medium/30 bg-sev-medium/10 text-sev-medium',
    low: 'border-sev-low/30 bg-sev-low/10 text-sev-low',
    info: 'border-sev-info/30 bg-sev-info/10 text-sev-info',
  }

  return (
    <div className={cn('flex flex-col items-center justify-center rounded-md border p-1.5', colorClasses[color])}>
      <Icon className="mb-0.5 h-3 w-3 opacity-70" />
      <span className="text-base font-semibold">{count}</span>
      <span className="text-[9px] uppercase opacity-80">{label}</span>
    </div>
  )
}
