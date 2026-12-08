import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { api } from '@/lib/api'
import { useCapabilities } from '@/hooks/useReview'
import { Card, CardBody, CardHeader } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { EmptyState, ErrorState, Skeleton } from '@/components/ui/misc'
import { SeverityBadge, StatusBadge } from '@/components/Badges'
import { DistributionChart } from '@/features/review/DistributionChart'
import { fmtDate, fmtMs, modeLabel } from '@/lib/utils'

const Stat = ({ label, value }: { label: string; value: string | number }) => <Card><CardBody><p className="text-xs text-muted-foreground">{label}</p><p className="mt-1 text-2xl font-semibold tabular-nums">{value}</p></CardBody></Card>

export default function DashboardPage() {
  const summary = useQuery({ queryKey: ['summary'], queryFn: api.summary }), stats = useQuery({ queryKey: ['stats'], queryFn: api.stats }), caps = useCapabilities()
  const recent = useQuery({ queryKey: ['history', 'recent'], queryFn: () => api.reviews({ size: 6 }) })
  if (summary.isError) return <ErrorState message={(summary.error as Error).message} onRetry={() => { summary.refetch(); stats.refetch() }} />
  const s = summary.data, st = stats.data
  return (
    <div className="mx-auto max-w-6xl space-y-4 p-4 md:p-6">
      <div className="flex flex-wrap items-center justify-between gap-2"><div><h2 className="text-lg font-semibold">Welcome back</h2><p className="text-sm text-muted-foreground">Hybrid static-analysis + LLM review for Java. All numbers below come from your stored reviews.</p></div><Link to="/review"><Button variant="primary">New review</Button></Link></div>
      <div className="grid grid-cols-2 gap-3 lg:grid-cols-5">
        {!s ? Array.from({ length: 5 }, (_, i) => <Skeleton key={i} className="h-20" />) : <>
          <Stat label="Completed reviews" value={s.completedReviews} /><Stat label="Issues detected" value={s.totalIssues} /><Stat label="Critical issues" value={s.criticalIssues} /><Stat label="High-severity issues" value={s.highIssues} /><Stat label="Avg. analysis time" value={fmtMs(s.averageDurationMs)} /></>}
      </div>
      {s && s.completedReviews === 0 ? <Card><EmptyState title="No reviews yet" text="Submit your first Java file in New Review. Try one of the bundled samples with known bugs." action={<Link to="/review"><Button variant="primary" size="sm">Start a review</Button></Link>} /></Card> : (
        <>
          <div className="grid gap-3 lg:grid-cols-3">
            <Card><CardHeader title="Severity distribution" /><CardBody>{st ? <DistributionChart data={st.severityDistribution} kind="severity" /> : <Skeleton className="h-44" />}</CardBody></Card>
            <Card><CardHeader title="Issue categories" /><CardBody>{st ? <DistributionChart data={st.categoryDistribution} kind="category" height={220} /> : <Skeleton className="h-44" />}</CardBody></Card>
            <Card><CardHeader title="Analysis modes" /><CardBody>{st ? <DistributionChart data={st.modeDistribution} kind="mode" /> : <Skeleton className="h-44" />}</CardBody></Card>
          </div>
          {st && st.trend.length > 1 && <Card><CardHeader title="Reviews per day (last 30 days)" /><CardBody className="flex flex-wrap gap-3 text-sm">{st.trend.map((t) => <span key={t.date}><span className="text-muted-foreground">{t.date}:</span> {t.reviews}</span>)}</CardBody></Card>}
        </>
      )}
      <div className="grid gap-3 lg:grid-cols-3">
        <Card className="lg:col-span-2"><CardHeader title="Recent reviews" action={<Link to="/history" className="text-xs text-primary hover:underline">View all</Link>} />
          {!s ? <CardBody><Skeleton className="h-24" /></CardBody> : (recent.data?.items ?? []).length === 0 ? <EmptyState title="Nothing here yet" /> : (
            <ul className="divide-y">{(recent.data?.items ?? []).map((r) => (
              <li key={r.id}><Link to={`/reviews/${r.id}`} className="flex items-center gap-3 px-4 py-2.5 text-sm hover:bg-muted"><span className="font-medium">{r.fileName}</span><span className="text-xs text-muted-foreground">{modeLabel[r.mode]}</span>{r.highestSeverity && <SeverityBadge severity={r.highestSeverity} />}<span className="ml-auto flex items-center gap-2"><StatusBadge status={r.status} /><span className="hidden text-xs text-muted-foreground sm:inline">{fmtDate(r.createdAt)}</span></span></Link></li>
            ))}</ul>)}
        </Card>
        <Card><CardHeader title="Engine availability" /><CardBody className="space-y-2 text-sm">
          {caps.data ? <>
            {caps.data.analyzers.map((a) => <div key={a.name} className="flex justify-between"><span>{a.name}</span><span className="text-xs text-muted-foreground">{a.available ? `v${a.version} · ready` : 'unavailable'}</span></div>)}
            <div className="flex justify-between border-t pt-2"><span>AI provider</span><span className={caps.data.ai.available ? 'text-xs text-sev-ok' : 'text-xs text-sev-medium'}>{caps.data.ai.available ? `${caps.data.ai.model}` : 'not configured'}</span></div>
          </> : <Skeleton className="h-20" />}
        </CardBody></Card>
      </div>
    </div>
  )
}
