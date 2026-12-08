import { Check, Circle, Loader2, MinusCircle } from 'lucide-react'
import type { Stage } from '@/types/api'
import { fmtMs } from '@/lib/utils'

/** Renders the real backend stage list (no simulated percentages). */
export function ProgressStages({ stages }: { stages: Stage[] }) {
  return (
    <ol className="space-y-2" aria-label="Analysis progress">
      {stages.map((s) => (
        <li key={s.name} className="flex items-center gap-2 text-sm" data-state={s.state}>
          {s.state === 'DONE' ? <Check className="h-4 w-4 text-sev-ok" /> : s.state === 'ACTIVE' ? <Loader2 className="h-4 w-4 animate-spin text-primary" /> : s.state === 'SKIPPED' ? <MinusCircle className="h-4 w-4 text-muted-foreground" /> : <Circle className="h-4 w-4 text-muted-foreground" />}
          <span className={s.state === 'PENDING' || s.state === 'SKIPPED' ? 'text-muted-foreground' : ''}>{s.name}</span>
          {s.durationMs != null && <span className="ml-auto text-xs text-muted-foreground">{fmtMs(s.durationMs)}</span>}
        </li>
      ))}
    </ol>
  )
}
