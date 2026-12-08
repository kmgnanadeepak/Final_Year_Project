import Editor, { type OnMount } from '@monaco-editor/react'
import { useLayoutEffect, useRef } from 'react'
import type { Issue } from '@/types/api'
import { useSettings } from '@/lib/settings'
import { Skeleton } from '@/components/ui/misc'

type MonacoEditor = Parameters<OnMount>[0]
type MonacoApi = Parameters<OnMount>[1]

interface Props { path?: string; value: string; onChange?: (v: string) => void; readOnly?: boolean; highlight?: { start: number; end: number } | null; issues?: Issue[]; height?: string; language?: string }

const markerSeverity = (m: MonacoApi, s: Issue['severity']) => (s === 'CRITICAL' || s === 'HIGH' ? m.MarkerSeverity.Error : s === 'MEDIUM' ? m.MarkerSeverity.Warning : s === 'LOW' ? m.MarkerSeverity.Info : m.MarkerSeverity.Hint)

/** Monaco wrapper: Java highlighting, issue markers (squiggles) and a persistent highlighted line range for the selected issue. */
export function CodeEditor({ path, value, onChange, readOnly, highlight, issues = [], height = '100%', language = 'java' }: Props) {
  const { settings } = useSettings()
  const ed = useRef<MonacoEditor | null>(null)
  const mon = useRef<MonacoApi | null>(null)
  const deco = useRef<string[]>([])

  const apply = () => {
    const editor = ed.current, monaco = mon.current, model = editor?.getModel()
    if (!editor || !monaco || !model) return

    // Define custom dark theme matching reference image
    monaco.editor.defineTheme('custom-dark', {
      base: 'vs-dark',
      inherit: true,
      rules: [
        { token: 'keyword', foreground: '3B82F6' }, // Blue keywords
        { token: 'string', foreground: 'F97316' }, // Orange strings
        { token: 'number', foreground: 'F59E0B' }, // Amber numbers
        { token: 'comment', foreground: '6B7280', fontStyle: 'italic' }, // Gray comments
        { token: 'type', foreground: '60A5FA' }, // Light blue types
        { token: 'identifier', foreground: 'E5E7EB' }, // Light gray identifiers
      ],
      colors: {
        'editor.background': '#0D121C',
        'editor.foreground': '#E5E7EB',
        'editorLineNumber.foreground': '#4B5563',
        'editorLineNumber.activeForeground': '#9CA3AF',
        'editor.selectionBackground': '#2563EB33',
        'editor.lineHighlightBackground': '#1F2937',
        'editorCursor.foreground': '#3B82F6',
        'editorIndentGuide.background': '#1F2937',
        'editorIndentGuide.activeBackground': '#374151',
      }
    })

    // Apply theme
    monaco.editor.setTheme(settings.theme === 'dark' ? 'custom-dark' : 'light')

    const max = model.getLineCount()
    monaco.editor.setModelMarkers(model, 'review', issues.filter((i) => i.startLine <= max).map((i) => ({
      startLineNumber: i.startLine, endLineNumber: Math.min(i.endLine, max), startColumn: 1, endColumn: model.getLineMaxColumn(Math.min(i.endLine, max)),
      message: `[${i.severity}] ${i.title}`, severity: markerSeverity(monaco, i.severity), source: i.ruleId ?? i.source,
    })))
    deco.current = editor.deltaDecorations(deco.current, highlight && highlight.start <= max ? [{ range: new monaco.Range(highlight.start, 1, Math.min(highlight.end, max), 1), options: { isWholeLine: true, className: 'highlight-line' } }] : [])
    if (highlight && highlight.start <= max) editor.revealLineInCenter(highlight.start)
  }

  // Monaco loads asynchronously. A finding may already be selected before it mounts.
  const applyOnMount = useRef(apply)
  useLayoutEffect(() => {
    applyOnMount.current = apply
    apply()
  }, [highlight, issues, value, settings.theme])

  return (
    <Editor
      path={path}
      height={height}
      language={language}
      value={value}
      theme={settings.theme === 'dark' ? 'custom-dark' : 'light'}
      loading={<Skeleton className="h-full w-full" />}
      onChange={(v) => onChange?.(v ?? '')}
      onMount={(e, m) => { ed.current = e; mon.current = m; applyOnMount.current() }}
      options={{ readOnly, fontSize: settings.fontSize, wordWrap: settings.wordWrap ? 'on' : 'off', minimap: { enabled: false }, folding: true, lineNumbers: 'on', automaticLayout: true, bracketPairColorization: { enabled: true }, scrollBeyondLastLine: false, tabSize: 4, renderLineHighlight: 'line', fontFamily: 'JetBrains Mono, Menlo, monospace', padding: { top: 8, bottom: 8 } }}
    />
  )
}
