import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { FlaskConical } from 'lucide-react'
import { useEffect, useMemo, useState } from 'react'
import { Bar, BarChart, CartesianGrid, Legend, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { api } from '@/lib/api'
import { useCapabilities } from '@/hooks/useReview'
import { useToast } from '@/lib/toast'
import { Card, CardBody, CardHeader } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Dialog } from '@/components/ui/dialog'
import { EmptyState, ErrorState, Input, Select, Skeleton } from '@/components/ui/misc'
import { fmtDate, fmtMs, humanize, modeLabel, pct } from '@/lib/utils'
import type { Experiment, ReviewMode } from '@/types/api'

const ORDER: ReviewMode[] = ['STATIC_ONLY', 'AI_ONLY', 'HYBRID']

export function groupRuns(list: Experiment[]) {
  const m = new Map<string, Experiment[]>()
  list.forEach((e) => m.set(e.runGroup, [...(m.get(e.runGroup) ?? []), e]))
  return [...m.values()].map((g) => g.sort((a, b) => ORDER.indexOf(a.reviewMode) - ORDER.indexOf(b.reviewMode)))
}

function Rubric({ e }: { e: Experiment }) {
  const qc = useQueryClient(), toast = useToast()
  const [eq, setEq] = useState(e.explanationQuality?.toString() ?? ''), [cc, setCc] = useState(e.correctionCorrectness?.toString() ?? ''), [notes, setNotes] = useState(e.rubricNotes ?? '')
  const save = useMutation({ mutationFn: () => api.saveRubric(e.id, { explanationQuality: eq ? Number(eq) : null, correctionCorrectness: cc ? Number(cc) : null, notes }), onSuccess: () => { qc.invalidateQueries({ queryKey: ['experiments'] }); toast('success', 'Rubric saved') }, onError: (x) => toast('error', (x as Error).message) })
  return (
    <div className="space-y-2 rounded-md border p-3 text-sm">
      <p className="font-medium">{modeLabel[e.reviewMode]} — manual rubric</p>
      <label className="block text-xs">Explanation quality (1–5)<Input aria-label={`Explanation quality ${e.reviewMode}`} type="number" min={1} max={5} step={0.1} value={eq} onChange={(x) => setEq(x.target.value)} /></label>
      <label className="block text-xs">Correction correctness (0–1)<Input aria-label={`Correction correctness ${e.reviewMode}`} type="number" min={0} max={1} step={0.05} value={cc} onChange={(x) => setCc(x.target.value)} /></label>
      <Input aria-label={`Rubric notes ${e.reviewMode}`} placeholder="Reviewer notes" value={notes} onChange={(x) => setNotes(x.target.value)} />
      <Button size="sm" disabled={save.isPending} onClick={() => save.mutate()}>Save rubric</Button>
    </div>
  )
}

export default function EvaluationPage() {
  const toast = useToast(), qc = useQueryClient(), caps = useCapabilities()
  const list = useQuery({ queryKey: ['experiments'], queryFn: api.experiments })
  const st = useQuery({ queryKey: ['evalStatus'], queryFn: api.evaluationStatus, refetchInterval: (q) => (q.state.data?.running ? 2000 : 15000) })
  const running = st.data?.running
  useEffect(() => { if (running === false) void qc.invalidateQueries({ queryKey: ['experiments'] }) }, [running, qc])
  const [open, setOpen] = useState(false), [name, setName] = useState('experiment'), [repeats, setRepeats] = useState(1), [modes, setModes] = useState<ReviewMode[]>(ORDER), [consent, setConsent] = useState(false)
  const [group, setGroup] = useState<string>('')
  const groups = useMemo(() => groupRuns(list.data ?? []), [list.data])
  const current = groups.find((g) => g[0].runGroup === group) ?? groups[0]
  const needsAi = modes.some((m) => m !== 'STATIC_ONLY')
  const run = useMutation({ mutationFn: () => api.runEvaluation({ name, repeats, modes, externalAiConsent: consent }), onSuccess: () => { setOpen(false); qc.invalidateQueries({ queryKey: ['evalStatus'] }); toast('success', 'Experiment started. Results appear when it finishes.') }, onError: (e) => toast('error', (e as Error).message) })

  const chart = current?.map((e) => ({ name: modeLabel[e.reviewMode], Precision: +e.precision.toFixed(3), Recall: +e.recall.toFixed(3), 'F1-score': +e.f1Score.toFixed(3) }))
  const cats = current ? [...new Set(current.flatMap((e) => Object.keys(e.perCategory)))].sort() : []

  return (
    <div className="mx-auto max-w-6xl space-y-4 p-4 md:p-6">
      <div className="flex flex-wrap items-center gap-2">
        <div><h2 className="text-lg font-semibold">Academic evaluation</h2><p className="text-sm text-muted-foreground">Static-only vs AI-only vs Hybrid on the annotated Java dataset. Only measured results are shown.</p></div>
        <div className="ml-auto flex items-center gap-2">
          {groups.length > 1 && <Select aria-label="Select experiment run" value={current?.[0].runGroup ?? ''} onChange={(e) => setGroup(e.target.value)}>{groups.map((g) => <option key={g[0].runGroup} value={g[0].runGroup}>{g[0].experimentName} · {fmtDate(g[0].createdAt)}</option>)}</Select>}
          <Button variant="primary" disabled={!caps.data?.evaluationEnabled || st.data?.running} onClick={() => setOpen(true)}><FlaskConical className="h-4 w-4" />Run experiment</Button>
        </div>
      </div>
      {st.data?.running && <div role="status" className="rounded-md border border-primary/40 bg-primary/5 p-3 text-sm">Running: {st.data.progress}</div>}
      {list.isLoading ? <Skeleton className="h-64" /> : list.isError ? <ErrorState message={(list.error as Error).message} onRetry={() => list.refetch()} /> : !current ? (
        <Card><EmptyState title="No experiments have been run" text="Run an experiment to measure precision, recall and F1 for the three approaches. Static-only needs no API key; AI and hybrid need GEMINI_API_KEY. You can also run scripts/run-evaluation.sh." /></Card>
      ) : (
        <>
          <Card><CardHeader title="Precision, recall and F1" /><CardBody>
            <div style={{ height: 260 }} role="img" aria-label="Precision recall F1 comparison"><ResponsiveContainer><BarChart data={chart}><CartesianGrid strokeDasharray="3 3" /><XAxis dataKey="name" fontSize={12} /><YAxis domain={[0, 1]} fontSize={12} /><Tooltip /><Legend />
              <Bar dataKey="Precision" fill="hsl(217 85% 52%)" /><Bar dataKey="Recall" fill="hsl(24 95% 48%)" /><Bar dataKey="F1-score" fill="hsl(142 62% 34%)" /></BarChart></ResponsiveContainer></div></CardBody></Card>
          <Card className="overflow-x-auto"><CardHeader title="Results table" />
            <table className="w-full min-w-[760px] text-sm"><thead className="border-b text-left text-xs text-muted-foreground"><tr><th className="px-4 py-2">Approach</th><th>TP</th><th>FP</th><th>FN</th><th>Precision</th><th>Recall</th><th>F1</th><th>Avg time/file</th><th>Tokens in/out</th><th>Expl. quality</th><th>Correction ok</th></tr></thead>
              <tbody className="divide-y">{current.map((e) => (
                <tr key={e.id}><td className="px-4 py-2 font-medium">{modeLabel[e.reviewMode]}</td><td>{e.truePositives}</td><td>{e.falsePositives}</td><td>{e.falseNegatives}</td><td>{pct(e.precision)}</td><td>{pct(e.recall)}</td>
                  <td>{pct(e.f1Score)}{e.f1StdDev != null && <span className="text-xs text-muted-foreground"> ±{(e.f1StdDev * 100).toFixed(1)}</span>}</td><td>{fmtMs(e.avgDurationMs)}</td><td>{e.inputTokens != null ? `${e.inputTokens} / ${e.outputTokens}` : '—'}</td>
                  <td>{e.explanationQuality ?? 'not rated'}</td><td>{e.correctionCorrectness ?? 'not rated'}</td></tr>))}</tbody></table>
          </Card>
          <Card className="overflow-x-auto"><CardHeader title="Per-category TP / FP / FN" /><table className="w-full min-w-[560px] text-sm"><thead className="border-b text-left text-xs text-muted-foreground"><tr><th className="px-4 py-2">Category</th>{current.map((e) => <th key={e.id}>{modeLabel[e.reviewMode]}</th>)}</tr></thead>
            <tbody className="divide-y">{cats.map((c) => <tr key={c}><td className="px-4 py-2">{humanize(c)}</td>{current.map((e) => <td key={e.id} className="tabular-nums">{e.perCategory[c] ? e.perCategory[c].join(' / ') : '0 / 0 / 0'}</td>)}</tr>)}</tbody></table></Card>
          <div className="grid gap-3 lg:grid-cols-2">
            <Card><CardHeader title="Configuration" /><CardBody className="space-y-1 text-xs text-muted-foreground">
              <p>Dataset {current[0].datasetVersion} · {current[0].filesEvaluated} files · run {fmtDate(current[0].createdAt)}</p>
              {current.map((e) => <p key={e.id}>{modeLabel[e.reviewMode]}: repeats {e.repeats}, {e.modelName ? `model ${e.modelName}, prompt ${e.promptVersion}, ` : ''}failed files {e.filesFailed}, took {fmtMs(e.executionDurationMs)}</p>)}
              <p className="pt-1">{current[0].limitations}</p></CardBody></Card>
            <Card><CardHeader title="Manual rubric (human-entered)" /><CardBody className="space-y-2">{current.map((e) => <Rubric key={e.id} e={e} />)}</CardBody></Card>
          </div>
        </>
      )}
      <Dialog open={open} onOpenChange={setOpen} title="Run experiment" description="Runs the selected approaches over every dataset file. AI runs are billed by your provider.">
        <div className="space-y-3 text-sm">
          <label className="block">Name<Input aria-label="Experiment name" value={name} onChange={(e) => setName(e.target.value)} /></label>
          <label className="block">Repeats for AI modes (1–10)<Input aria-label="Repeats" type="number" min={1} max={10} value={repeats} onChange={(e) => setRepeats(Math.min(10, Math.max(1, Number(e.target.value) || 1)))} /></label>
          <div className="flex gap-3">{ORDER.map((m) => <label key={m} className="flex items-center gap-1"><input type="checkbox" checked={modes.includes(m)} onChange={(e) => setModes(e.target.checked ? [...modes, m] : modes.filter((x) => x !== m))} />{modeLabel[m]}</label>)}</div>
          {needsAi && <label className="flex items-start gap-2 text-xs"><input type="checkbox" className="mt-0.5" checked={consent} onChange={(e) => setConsent(e.target.checked)} />I consent to sending the dataset sources to the external AI provider.</label>}
          <div className="flex justify-end gap-2"><Button onClick={() => setOpen(false)}>Cancel</Button><Button variant="primary" disabled={run.isPending || modes.length === 0 || (needsAi && (!consent || !caps.data?.ai.available))} onClick={() => run.mutate()}>Start</Button></div>
          {needsAi && !caps.data?.ai.available && <p className="text-xs text-sev-medium">AI is not configured on the server; deselect AI modes or set GEMINI_API_KEY.</p>}
        </div>
      </Dialog>
    </div>
  )
}
