import { Bot, Blend, ScanSearch } from 'lucide-react'
import type { ReactNode } from 'react'
import type { ReviewMode } from '@/types/api'
import { cn } from '@/lib/utils'

const MODES: { id: ReviewMode; label: string; text: string; icon: ReactNode }[] = [
  { id: 'STATIC_ONLY', label: 'Static Analysis Only', text: 'PMD, Checkstyle and AST rules. Deterministic, offline, no AI key.', icon: <ScanSearch className="h-4 w-4 text-primary" /> },
  { id: 'AI_ONLY', label: 'AI Analysis Only', text: 'LLM review without static tools. Findings are potential issues.', icon: <Bot className="h-4 w-4 text-ai" /> },
  { id: 'HYBRID', label: 'Hybrid Analysis', text: 'Static findings explained by AI plus extra AI-found issues, deduplicated.', icon: <Blend className="h-4 w-4 text-ai" /> },
]

export function ModeSelector({ value, onChange, aiAvailable }: { value: ReviewMode; onChange: (m: ReviewMode) => void; aiAvailable: boolean }) {
  return (
    <div role="radiogroup" aria-label="Analysis mode" className="grid gap-2">
      {MODES.map((m) => {
        const disabled = m.id !== 'STATIC_ONLY' && !aiAvailable
        return (
          <button key={m.id} role="radio" aria-checked={value === m.id} disabled={disabled} onClick={() => onChange(m.id)} title={disabled ? 'No AI provider configured on the server (GEMINI_API_KEY)' : undefined}
            className={cn('flex items-start gap-2 rounded-md border p-2 text-left text-sm transition-colors disabled:opacity-50', value === m.id ? 'border-primary bg-primary/5' : 'hover:bg-muted')}>
            <span className="mt-0.5">{m.icon}</span>
            <span><span className="block font-medium">{m.label}</span><span className="block text-xs text-muted-foreground">{m.text}</span></span>
          </button>
        )
      })}
    </div>
  )
}
