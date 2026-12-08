import { ChevronDown, ChevronRight, X } from 'lucide-react'
import type { Issue } from '@/types/api'
import { SeverityBadge, SourceBadge } from '@/components/Badges'
import { IssueDetail } from './IssueDetail'
import { humanize } from '@/lib/utils'

interface Props {
  issues: Issue[]
  fileName: string
  source: string | null
  selectedId: string | null
  onSelect: (i: Issue | null) => void
  onApply?: (i: Issue) => void
}

export function IssueList({ issues, fileName, source, selectedId, onSelect, onApply }: Props) {
  if (issues.length === 0) return null

  return (
    <ul className="min-h-0 flex-1 space-y-1 overflow-auto px-3 py-2" aria-label="Issues">
      {issues.map((i) => {
        const isSelected = selectedId === i.id
        return (
          <li key={i.id}>
            <div className="rounded-md border border-border bg-elevated-bg overflow-hidden">
              {/* Issue header - always visible */}
              <button
                onClick={() => onSelect(isSelected ? null : i)}
                className="w-full p-2 text-left transition-all hover:border-border/80"
              >
                <div className="flex items-center gap-2">
                  <SeverityBadge severity={i.severity} />
                  <span className="text-xs font-medium flex-1">{i.title}</span>
                  <span className="text-[11px] text-muted-foreground">L{i.startLine}</span>
                  {isSelected ? <ChevronDown className="h-3.5 w-3.5 text-muted-foreground" /> : <ChevronRight className="h-3.5 w-3.5 text-muted-foreground" />}
                </div>
                <div className="mt-1 flex items-center gap-2 text-[11px] text-muted-foreground">
                  <SourceBadge source={i.source} />
                  <span>{humanize(i.category)}</span>
                  {i.ruleId && i.source !== 'LLM' && <span>· {i.ruleId}</span>}
                </div>
              </button>

              {/* Issue detail - expanded inline when selected */}
              {isSelected && (
                <div className="border-t border-border bg-panel-bg">
                  <div className="p-3">
                    <IssueDetail
                      issue={i}
                      fileName={fileName}
                      source={source}
                      onApply={onApply}
                    />
                  </div>
                  {/* Collapse button at bottom */}
                  <button
                    onClick={(e) => { e.stopPropagation(); onSelect(null) }}
                    className="flex items-center justify-center gap-2 w-full py-1.5 text-[11px] text-muted-foreground hover:text-foreground hover:bg-elevated-bg transition-colors"
                  >
                    <X className="h-3 w-3" />
                    Collapse
                  </button>
                </div>
              )}
            </div>
          </li>
        )
      })}
    </ul>
  )
}
