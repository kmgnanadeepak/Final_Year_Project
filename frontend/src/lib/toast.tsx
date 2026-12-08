import { createContext, useCallback, useContext, useState, type ReactNode } from 'react'
import { CheckCircle2, AlertTriangle, X } from 'lucide-react'
import { cn } from './utils'

interface Toast { id: number; kind: 'success' | 'error'; text: string }
const ToastContext = createContext<{ toast: (kind: Toast['kind'], text: string) => void } | null>(null)

export function ToastProvider({ children }: { children: ReactNode }) {
  const [items, setItems] = useState<Toast[]>([])
  const toast = useCallback((kind: Toast['kind'], text: string) => {
    const id = Date.now() + Math.random()
    setItems((i) => [...i, { id, kind, text }])
    setTimeout(() => setItems((i) => i.filter((t) => t.id !== id)), 5000)
  }, [])
  return (
    <ToastContext.Provider value={{ toast }}>
      {children}
      <div className="fixed bottom-4 right-4 z-[100] flex w-80 flex-col gap-2" role="status" aria-live="polite">
        {items.map((t) => (
          <div key={t.id} className={cn('flex items-start gap-2 rounded-lg border bg-card p-3 text-sm shadow-lg', t.kind === 'error' ? 'border-sev-high/50' : 'border-sev-ok/50')}>
            {t.kind === 'error' ? <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-sev-high" /> : <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-sev-ok" />}
            <span className="flex-1">{t.text}</span>
            <button aria-label="Dismiss" onClick={() => setItems((i) => i.filter((x) => x.id !== t.id))}><X className="h-4 w-4 text-muted-foreground" /></button>
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  )
}

export function useToast() {
  const c = useContext(ToastContext)
  if (!c) throw new Error('useToast must be used inside ToastProvider')
  return c.toast
}
