import { Check, ClipboardCopy, Download, Eye, FileDown, Wand2 } from 'lucide-react'
import { useState, type ReactNode } from 'react'
import type { Issue } from '@/types/api'
import { Button } from '@/components/ui/button'
import { SeverityBadge, SourceBadge, Pill } from '@/components/Badges'
import { DiffView } from './DiffView'
import { useToast } from '@/lib/toast'
import { downloadText, humanize, replaceLines } from '@/lib/utils'

const Section = ({ title, children }: { title: string; children?: ReactNode }) => (children ? <div><h4 className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">{title}</h4><div className="mt-1 text-sm">{children}</div></div> : null)

interface Props { issue: Issue; fileName: string; source: string | null; onApply?: (issue: Issue) => void }

export function IssueDetail({ issue, fileName, source, onApply }: Props) {
  const toast = useToast()
  const [preview, setPreview] = useState(false)
  const base = fileName.replace(/\.java$/, '')
  const corrected = source && issue.suggestedCode ? replaceLines(source, issue.startLine, issue.endLine, issue.suggestedCode) : null
  const copy = async () => { try { await navigator.clipboard.writeText(issue.suggestedCode ?? ''); toast('success', 'Suggested code copied') } catch { toast('error', 'Clipboard is not available in this browser context') } }

  return (
    <article className="space-y-3" aria-label={`Issue ${issue.title}`}>
      <header className="space-y-1">
        <div className="flex flex-wrap items-center gap-1.5"><SeverityBadge severity={issue.severity} /><SourceBadge source={issue.source} /><Pill>{humanize(issue.category)}</Pill>{issue.ruleId && issue.source !== 'LLM' && <Pill>{issue.ruleId}</Pill>}<Pill>Lines {issue.startLine}–{issue.endLine}</Pill></div>
        <h3 className="text-base font-semibold">{issue.title}</h3>
        {(issue.source === 'LLM') && <p className="rounded-md border border-ai/40 bg-ai/10 p-2 text-xs">Potential AI-detected issue (evidence: {issue.evidenceStrength.toLowerCase()}). It was validated for format only, not proven. Review it before acting.</p>}
      </header>
      <Section title="Explanation">{issue.description}</Section>
      <Section title="Root cause">{issue.rootCause}</Section>
      <Section title="Potential impact">{issue.potentialImpact}</Section>
      <Section title="Supporting evidence">{issue.evidence && <p className="text-muted-foreground">{issue.evidence}</p>}</Section>
      <Section title="Recommendation">{issue.recommendation}</Section>
      {issue.assumptions.length > 0 && <Section title="Assumptions"><ul className="list-disc pl-5 text-muted-foreground">{issue.assumptions.map((a, i) => <li key={i}>{a}</li>)}</ul></Section>}
      {issue.originalCode && <Section title="Original code"><pre className="mono-pre rounded-md border bg-muted p-2">{issue.originalCode}</pre></Section>}
      {issue.suggestedCode ? (
        <Section title="Suggested correction (replaces lines above; not compiled or tested)">
          <DiffView original={issue.originalCode ?? ''} modified={issue.suggestedCode} />
          <div className="mt-2 flex flex-wrap gap-2">
            <Button size="sm" onClick={copy}><ClipboardCopy className="h-3.5 w-3.5" />Copy</Button>
            <Button size="sm" onClick={() => downloadText(`${base}-line${issue.startLine}-fix.snippet.java`, issue.suggestedCode ?? '')}><Download className="h-3.5 w-3.5" />Download snippet</Button>
            {corrected && <Button size="sm" onClick={() => setPreview((p) => !p)}><Eye className="h-3.5 w-3.5" />{preview ? 'Hide' : 'Preview'} corrected file</Button>}
            {corrected && <Button size="sm" onClick={() => downloadText(`${base}.corrected.java`, corrected)}><FileDown className="h-3.5 w-3.5" />Download corrected file</Button>}
            {onApply && <Button size="sm" variant="ai" onClick={() => onApply(issue)}><Wand2 className="h-3.5 w-3.5" />Apply to editor</Button>}
          </div>
          {preview && corrected && <pre className="mono-pre mt-2 max-h-64 overflow-auto rounded-md border bg-muted p-2" data-testid="corrected-preview">{corrected}</pre>}
          <p className="mt-1 flex items-center gap-1 text-xs text-muted-foreground"><Check className="h-3 w-3" />Corrections are never applied automatically. “Apply” asks the editor to replace exactly lines {issue.startLine}–{issue.endLine}.</p>
        </Section>
      ) : <p className="text-xs text-muted-foreground">No automated correction was suggested for this finding.</p>}
      {issue.provenance.length > 0 && <p className="text-xs text-muted-foreground">Provenance: {issue.provenance.join(' · ')}</p>}
    </article>
  )
}
