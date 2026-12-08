import { Download, FileJson, FileText, Trash2 } from 'lucide-react'
import { useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { api, exportUrl } from '@/lib/api'
import { useReviewResult } from '@/hooks/useReview'
import { useToast } from '@/lib/toast'
import { CodeEditor } from '@/features/review/CodeEditor'
import { DistributionChart } from '@/features/review/DistributionChart'
import { IssuesWorkbench } from '@/features/review/IssuesWorkbench'
import { ProgressStages } from '@/features/review/ProgressStages'
import { Card, CardBody, CardHeader } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Dialog } from '@/components/ui/dialog'
import { ErrorState, Skeleton } from '@/components/ui/misc'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { Pill, StatusBadge } from '@/components/Badges'
import { ApiError } from '@/lib/api'
import { downloadText, fmtDate, fmtMs, modeLabel } from '@/lib/utils'
import type { Issue } from '@/types/api'

export default function ReviewPage() {
  const { id = '' } = useParams()
  const nav = useNavigate(), toast = useToast(), qc = useQueryClient()
  const res = useReviewResult(id)
  const [selected, setSelected] = useState<Issue | null>(null)
  const [confirm, setConfirm] = useState(false)
  const del = useMutation({ mutationFn: () => api.deleteReview(id), onSuccess: () => { qc.invalidateQueries(); toast('success', 'Review deleted'); nav('/history') }, onError: (e) => toast('error', (e as Error).message) })

  if (res.status.isError) return <ErrorState message={res.status.error instanceof ApiError && res.status.error.status === 404 ? 'This review no longer exists. It may have been deleted.' : (res.status.error as Error).message} onRetry={() => res.status.refetch()} />
  if (!res.done) return <div className="mx-auto max-w-md space-y-3 p-6"><h2 className="font-semibold">Analysis in progress</h2>{res.status.data ? <ProgressStages stages={res.status.data.stages} /> : <Skeleton className="h-28" />}</div>
  if (res.detail.isLoading) return <div className="p-6"><Skeleton className="h-64" /></div>
  if (res.detail.isError || !res.detail.data) return <ErrorState message={(res.detail.error as Error | null)?.message ?? 'Could not load this report.'} onRetry={() => res.detail.refetch()} />
  const d = res.detail.data

  return (
    <div className="mx-auto flex h-full max-w-7xl flex-col gap-3 p-4 md:p-6">
      <div className="flex flex-wrap items-center gap-2">
        <h2 className="text-lg font-semibold">{d.fileName}</h2><StatusBadge status={d.status} /><Pill>{modeLabel[d.mode]}</Pill><Pill>{d.totalLines} lines</Pill><Pill>{fmtMs(d.analysisDurationMs)}</Pill>
        <div className="ml-auto flex gap-2">
          <a href={exportUrl(d.id, 'json')}><Button size="sm"><FileJson className="h-3.5 w-3.5" />JSON</Button></a>
          <a href={exportUrl(d.id, 'pdf')}><Button size="sm"><FileText className="h-3.5 w-3.5" />PDF</Button></a>
          {d.sourceCode && <Button size="sm" onClick={() => downloadText(d.fileName, d.sourceCode ?? '')}><Download className="h-3.5 w-3.5" />Source</Button>}
          <Button size="sm" variant="danger" onClick={() => setConfirm(true)}><Trash2 className="h-3.5 w-3.5" />Delete</Button>
        </div>
      </div>
      {d.statusMessage && <p role="alert" className="rounded-md border border-sev-medium/40 bg-sev-medium/10 p-2 text-sm">{d.statusMessage}</p>}
      <Tabs defaultValue="issues" className="flex min-h-0 flex-1 flex-col">
        <TabsList className="self-start"><TabsTrigger value="issues">Code & issues</TabsTrigger><TabsTrigger value="overview">Overview</TabsTrigger><TabsTrigger value="engine">Analysis details</TabsTrigger></TabsList>
        <TabsContent value="issues" className="min-h-0 flex-1">
          <div className="grid h-[70vh] min-h-[420px] gap-3 lg:grid-cols-2">
            <Card className="min-h-[300px] overflow-hidden">
              {d.sourceCode ? <CodeEditor key={d.id} path={'history/' + d.id + '/' + d.fileName} value={d.sourceCode} readOnly issues={d.issues} highlight={selected ? { start: selected.startLine, end: selected.endLine } : null} />
                : <p className="p-4 text-sm text-muted-foreground">The source code was not retained for this review (retention preference). Issues and original snippets are still shown.</p>}
            </Card>
            <div className="flex min-h-0 flex-col">
              <IssuesWorkbench issues={d.issues} fileName={d.fileName} source={d.sourceCode} selected={selected} onSelect={setSelected} noIssuesMessage={d.noIssuesMessage} />
            </div>
          </div>
        </TabsContent>
        <TabsContent value="overview">
          <div className="grid gap-3 lg:grid-cols-3">
            <Card className="lg:col-span-3"><CardHeader title="Summary" /><CardBody className="space-y-2 text-sm"><p>{d.summary ?? 'No summary available.'}</p>{d.noIssuesMessage && <p className="text-muted-foreground">{d.noIssuesMessage}</p>}
              {d.recommendations.length > 0 && <><h4 className="pt-2 text-xs font-semibold uppercase text-muted-foreground">Recommendations</h4><ul className="list-disc pl-5">{d.recommendations.map((r, i) => <li key={i}>{r}</li>)}</ul></>}</CardBody></Card>
            <Card><CardHeader title="Severity" /><CardBody><DistributionChart data={d.severityCounts} kind="severity" /></CardBody></Card>
            <Card><CardHeader title="Category" /><CardBody><DistributionChart data={d.categoryCounts} kind="category" height={220} /></CardBody></Card>
            <Card><CardHeader title="Detection source" /><CardBody><DistributionChart data={d.sourceCounts} kind="mode" /></CardBody></Card>
          </div>
        </TabsContent>
        <TabsContent value="engine">
          <div className="grid gap-3 lg:grid-cols-2">
            <Card><CardHeader title="Static analyzers" /><CardBody className="space-y-2 text-sm">{d.analyzers.length === 0 ? <p className="text-muted-foreground">Static analyzers were not run in this mode.</p> : d.analyzers.map((a) => (
              <div key={a.name} className="flex flex-wrap items-center justify-between gap-2"><span className="font-medium">{a.name} <span className="text-xs text-muted-foreground">{a.version}</span></span><span className="text-xs text-muted-foreground">{a.status} · {a.issueCount} issues · {fmtMs(a.durationMs)}{a.errorMessage ? ` · ${a.errorMessage}` : ''}</span></div>))}</CardBody></Card>
            <Card><CardHeader title="AI analysis" /><CardBody className="space-y-1 text-sm">{!d.ai ? <p className="text-muted-foreground">AI was not used in this mode.</p> : <>
              <p>{d.ai.provider} · {d.ai.model} · prompt {d.ai.promptVersion ?? '—'}</p><p className="text-muted-foreground">Status {d.ai.status} · {fmtMs(d.ai.durationMs)} · tokens in {d.ai.inputTokens ?? '—'} / out {d.ai.outputTokens ?? '—'}</p>
              {d.ai.errorMessage && <p className="text-sev-high">{d.ai.errorMessage}</p>}{d.ai.redactions > 0 && <p className="text-xs">{d.ai.redactions} credential-like value(s) redacted before sending.</p>}
              {d.ai.warnings.length > 0 && <details className="text-xs"><summary className="cursor-pointer">{d.ai.warnings.length} validation warning(s)</summary><ul className="list-disc pl-5">{d.ai.warnings.map((w, i) => <li key={i}>{w}</li>)}</ul></details>}</>}</CardBody></Card>
            <Card className="lg:col-span-2"><CardHeader title="Review limitations" /><CardBody><ul className="list-disc space-y-1 pl-5 text-sm">{d.limitations.map((l, i) => <li key={i}>{l}</li>)}</ul><p className="mt-3 text-xs text-muted-foreground">Submitted {fmtDate(d.createdAt)} · completed {fmtDate(d.completedAt)}</p></CardBody></Card>
          </div>
        </TabsContent>
      </Tabs>
      <Dialog open={confirm} onOpenChange={setConfirm} title="Delete this review?" description="This permanently deletes the saved source and report for this review.">
        <div className="flex justify-end gap-2"><Button onClick={() => setConfirm(false)}>Cancel</Button><Button variant="danger" disabled={del.isPending} onClick={() => del.mutate()}>Delete</Button></div>
      </Dialog>
    </div>
  )
}
