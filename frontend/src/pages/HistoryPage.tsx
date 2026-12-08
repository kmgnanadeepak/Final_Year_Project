import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { FileJson, FileText, Trash2 } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api, exportUrl } from '@/lib/api'
import { useToast } from '@/lib/toast'
import { Card } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Dialog } from '@/components/ui/dialog'
import { EmptyState, ErrorState, Input, Select, Skeleton } from '@/components/ui/misc'
import { SeverityBadge, StatusBadge } from '@/components/Badges'
import { fmtDate, fmtMs, modeLabel } from '@/lib/utils'
import type { ReviewListItem } from '@/types/api'

export default function HistoryPage() {
  const [q, setQ] = useState(''), [dq, setDq] = useState('')
  const [status, setStatus] = useState(''), [mode, setMode] = useState('')
  const [sort, setSort] = useState('createdAt'), [dir, setDir] = useState('desc'), [page, setPage] = useState(0)
  const [target, setTarget] = useState<ReviewListItem | null>(null)
  const [clearAll, setClearAll] = useState(false)
  const qc = useQueryClient(), toast = useToast()
  useEffect(() => { const t = setTimeout(() => { setDq(q); setPage(0) }, 300); return () => clearTimeout(t) }, [q])
  const list = useQuery({ staleTime: 0, queryKey: ['history', dq, status, mode, sort, dir, page], queryFn: () => api.reviews({ q: dq, status, mode, sort, dir, page, size: 10 }), placeholderData: keepPreviousData })
  const del = useMutation({ mutationFn: (id: string) => api.deleteReview(id), onSuccess: () => { qc.invalidateQueries(); setTarget(null); setPage(0); toast('success', 'Review deleted') }, onError: (e) => toast('error', (e as Error).message) })
  const clear = useMutation({ mutationFn: api.clearHistory, onSuccess: () => {
    setClearAll(false); setPage(0); qc.invalidateQueries(); toast('success', 'History cleared')
  }, onError: (e) => toast('error', (e as Error).message) })
  const d = list.data

  return (
    <div className="mx-auto max-w-6xl space-y-3 p-4 md:p-6">
      <div className="flex flex-wrap items-center gap-2">
        <Input aria-label="Search by file name" placeholder="Search file name…" className="w-56" value={q} onChange={(e) => setQ(e.target.value)} />
        <Select aria-label="Filter by status" value={status} onChange={(e) => { setStatus(e.target.value); setPage(0) }}><option value="">All statuses</option>{['COMPLETED', 'PARTIALLY_COMPLETED', 'FAILED'].map((s) => <option key={s}>{s}</option>)}</Select>
        <Select aria-label="Filter by mode" value={mode} onChange={(e) => { setMode(e.target.value); setPage(0) }}><option value="">All modes</option><option value="STATIC_ONLY">Static only</option><option value="AI_ONLY">AI only</option><option value="HYBRID">Hybrid</option></Select>
        <Select aria-label="Sort by" value={sort} onChange={(e) => setSort(e.target.value)}><option value="createdAt">Date</option><option value="fileName">File name</option><option value="totalIssues">Issues</option><option value="analysisDurationMs">Duration</option></Select>
        <Button size="sm" onClick={() => setDir(dir === 'desc' ? 'asc' : 'desc')} aria-label="Toggle sort direction">{dir === 'desc' ? '↓ Desc' : '↑ Asc'}</Button>
        <Button className="ml-auto" size="sm" variant="danger" onClick={() => setClearAll(true)}>Clear all history</Button>
      </div>
      <Card className="overflow-x-auto">
        {list.isLoading ? <div className="p-4"><Skeleton className="h-40" /></div> : list.isError ? <ErrorState message={(list.error as Error).message} onRetry={() => list.refetch()} /> : !d || d.items.length === 0 ? (
          <EmptyState title={dq || status || mode ? 'No reviews match your filters' : 'No review history yet'} text={dq || status || mode ? undefined : 'Completed reviews are stored here so you can reopen and export them.'} action={!dq && !status && !mode ? <Link to="/"><Button variant="primary" size="sm">New review</Button></Link> : undefined} />
        ) : (
          <table className="w-full min-w-[720px] text-sm">
            <thead className="border-b text-left text-xs text-muted-foreground"><tr><th className="px-4 py-2">File</th><th>Mode</th><th>Status</th><th>Issues</th><th>Highest</th><th>Date</th><th>Duration</th><th className="pr-4 text-right">Actions</th></tr></thead>
            <tbody className="divide-y">{d.items.map((r) => (
              <tr key={r.id} className="hover:bg-muted/50">
                <td className="px-4 py-2 font-medium"><Link className="hover:underline" to={`/reviews/${r.id}`}>{r.fileName}</Link></td>
                <td>{modeLabel[r.mode]}</td><td><StatusBadge status={r.status} /></td><td className="tabular-nums">{r.totalIssues}</td><td>{r.highestSeverity ? <SeverityBadge severity={r.highestSeverity} /> : '—'}</td>
                <td className="text-xs text-muted-foreground">{fmtDate(r.createdAt)}</td><td className="text-xs">{fmtMs(r.analysisDurationMs)}</td>
                <td className="pr-4 text-right"><span className="inline-flex gap-1">
                  <Link to={`/reviews/${r.id}`}><Button size="sm">View</Button></Link>
                  <a href={exportUrl(r.id, 'json')} aria-label={`Export ${r.fileName} as JSON`}><Button size="icon" aria-hidden tabIndex={-1}><FileJson className="h-3.5 w-3.5" /></Button></a>
                  <a href={exportUrl(r.id, 'pdf')} aria-label={`Export ${r.fileName} as PDF`}><Button size="icon" aria-hidden tabIndex={-1}><FileText className="h-3.5 w-3.5" /></Button></a>
                  <Button size="icon" aria-label={`Delete ${r.fileName}`} onClick={() => setTarget(r)}><Trash2 className="h-3.5 w-3.5 text-sev-high" /></Button></span></td>
              </tr>))}</tbody>
          </table>)}
      </Card>
      {d && d.totalPages > 1 && <div className="flex items-center justify-between text-sm"><span className="text-muted-foreground">Page {d.page + 1} of {d.totalPages} · {d.totalItems} reviews</span><span className="flex gap-2"><Button size="sm" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</Button><Button size="sm" disabled={page + 1 >= d.totalPages} onClick={() => setPage(page + 1)}>Next</Button></span></div>}
      <Dialog open={clearAll} onOpenChange={setClearAll} title="Clear all history?" description="This permanently deletes every saved review, including its source and findings.">
        <div className="flex justify-end gap-2"><Button onClick={() => setClearAll(false)}>Cancel</Button><Button variant="danger" disabled={clear.isPending} onClick={() => clear.mutate()}>Delete all reviews</Button></div>
      </Dialog>
      <Dialog open={!!target} onOpenChange={(o) => !o && setTarget(null)} title="Delete review?" description={`“${target?.fileName ?? ''}” reviewed ${target ? fmtDate(target.createdAt) : ''} and its report will be permanently deleted.`}>
        <div className="flex justify-end gap-2"><Button onClick={() => setTarget(null)}>Cancel</Button><Button variant="danger" disabled={del.isPending} onClick={() => target && del.mutate(target.id)}>Delete</Button></div>
      </Dialog>
    </div>
  )
}
