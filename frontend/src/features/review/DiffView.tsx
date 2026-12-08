import { DiffEditor } from '@monaco-editor/react'
import { useSettings } from '@/lib/settings'

/** Monaco diff editor: original snippet vs. suggested replacement (both are line-range snippets, not whole files). */
export function DiffView({ original, modified }: { original: string; modified: string }) {
  const { settings } = useSettings()
  return (
    <div className="h-52 overflow-hidden rounded-md border" data-testid="diff-view">
      <DiffEditor original={original} modified={modified} language="java" theme={settings.theme === 'dark' ? 'vs-dark' : 'light'}
        options={{ readOnly: true, renderSideBySide: true, minimap: { enabled: false }, fontSize: 12, scrollBeyondLastLine: false, automaticLayout: true }} />
    </div>
  )
}
