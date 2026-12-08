import type { Issue } from '@/types/api'
import { IssueList } from './IssueList'
import { EmptyState } from '@/components/ui/misc'

interface Props { issues: Issue[]; fileName: string; source: string | null; selected: Issue | null; onSelect: (i: Issue | null) => void; onApply?: (i: Issue) => void; noIssuesMessage: string | null }

/** Issue list on top, details of the selected issue below. Selecting an issue highlights its lines in the editor (via onSelect). */
export function IssuesWorkbench({ issues, fileName, source, selected, onSelect, onApply, noIssuesMessage }: Props) {
  if (issues.length === 0) return <EmptyState title="No issues reported" text={noIssuesMessage ?? 'No issues were detected by the selected analysis methods. This does not guarantee that the code is free of bugs.'} />
  return <IssueList issues={issues} fileName={fileName} source={source} selectedId={selected?.id ?? null} onSelect={onSelect} onApply={onApply} />
}
