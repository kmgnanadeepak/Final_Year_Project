import type { FindingSource, ReviewStatus, Severity } from '@/types/api'
import { cn, humanize } from '@/lib/utils'

const sevCls: Record<Severity, string> = {
  CRITICAL: 'bg-sev-critical/15 text-sev-critical border-sev-critical/40', HIGH: 'bg-sev-high/15 text-sev-high border-sev-high/40', MEDIUM: 'bg-sev-medium/15 text-sev-medium border-sev-medium/40',
  LOW: 'bg-sev-low/15 text-sev-low border-sev-low/40', INFO: 'bg-sev-info/15 text-sev-info border-sev-info/40',
}
const base = 'inline-flex items-center rounded-full border px-2 py-0.5 text-[11px] font-medium'

export const SeverityBadge = ({ severity }: { severity: Severity }) => <span className={cn(base, sevCls[severity])}>{severity}</span>

const srcLabel: Record<FindingSource, string> = { CROSS_FILE: 'Cross-file', JAVAPARSER: 'AST', PMD: 'PMD', CHECKSTYLE: 'Checkstyle', LLM: 'AI (potential)', HYBRID: 'Hybrid' }
export const SourceBadge = ({ source }: { source: FindingSource }) => (
  <span className={cn(base, source === 'LLM' || source === 'HYBRID' ? 'border-ai/40 bg-ai/10 text-ai' : 'border-primary/40 bg-primary/10 text-primary')}>{srcLabel[source]}</span>
)

const stCls: Record<ReviewStatus, string> = {
  COMPLETED: 'border-sev-ok/40 bg-sev-ok/10 text-sev-ok', PARTIALLY_COMPLETED: 'border-sev-medium/40 bg-sev-medium/10 text-sev-medium', FAILED: 'border-sev-high/40 bg-sev-high/10 text-sev-high',
  PENDING: 'bg-muted text-muted-foreground', PROCESSING: 'border-primary/40 bg-primary/10 text-primary',
}
export const StatusBadge = ({ status }: { status: ReviewStatus }) => <span className={cn(base, stCls[status])}>{humanize(status)}</span>
export const Pill = ({ children, className }: { children: React.ReactNode; className?: string }) => <span className={cn(base, 'bg-muted text-muted-foreground', className)}>{children}</span>
