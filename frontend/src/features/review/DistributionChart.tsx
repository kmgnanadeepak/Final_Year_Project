import { Bar, BarChart, Cell, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { humanize, sevHex } from '@/lib/utils'
import type { Severity } from '@/types/api'

export function DistributionChart({ data, kind, height = 180 }: { data: Record<string, number>; kind: 'severity' | 'category' | 'mode'; height?: number }) {
  const rows = Object.entries(data).map(([k, v]) => ({ name: kind === 'severity' ? k : humanize(k), key: k, value: v }))
  if (rows.length === 0) return <p className="py-6 text-center text-sm text-muted-foreground">No data yet.</p>
  return (
    <div style={{ height }} role="img" aria-label={`${kind} distribution chart`}>
      <ResponsiveContainer>
        <BarChart data={rows} layout={kind === 'category' ? 'vertical' : 'horizontal'} margin={{ left: kind === 'category' ? 40 : 0, right: 8 }}>
          {kind === 'category' ? <><XAxis type="number" allowDecimals={false} fontSize={11} /><YAxis type="category" dataKey="name" width={110} fontSize={11} /></> : <><XAxis dataKey="name" fontSize={11} /><YAxis allowDecimals={false} fontSize={11} width={28} /></>}
          <Tooltip cursor={{ fill: 'hsl(var(--muted))' }} contentStyle={{ background: 'hsl(var(--card))', border: '1px solid hsl(var(--border))', borderRadius: 8, fontSize: 12 }} />
          <Bar dataKey="value" radius={[4, 4, 0, 0]}>{rows.map((r) => <Cell key={r.key} fill={kind === 'severity' ? sevHex[r.key as Severity] : kind === 'mode' ? 'hsl(var(--ai))' : 'hsl(var(--primary))'} />)}</Bar>
        </BarChart>
      </ResponsiveContainer>
    </div>
  )
}
