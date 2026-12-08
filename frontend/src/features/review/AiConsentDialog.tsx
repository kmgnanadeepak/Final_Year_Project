import { useState } from 'react'
import { Dialog } from '@/components/ui/dialog'
import { Button } from '@/components/ui/button'

export function AiConsentDialog({ open, onCancel, onConfirm }: { open: boolean; onCancel: () => void; onConfirm: () => void }) {
  const [ok, setOk] = useState(false)
  return (
    <Dialog open={open} onOpenChange={(o) => !o && onCancel()} title="Send code to an external AI provider?" description="AI and hybrid analysis transmit your source code to a third-party LLM provider (Google Gemini).">
      <ul className="mb-3 list-disc space-y-1 pl-5 text-sm text-muted-foreground">
        <li>Obvious credentials are redacted on a best-effort basis; this is not a guarantee.</li>
        <li>Do not submit confidential or proprietary code unless your policy allows it.</li>
        <li>Static-only analysis never leaves this machine.</li>
      </ul>
      <label className="flex items-start gap-2 text-sm"><input type="checkbox" className="mt-1" checked={ok} onChange={(e) => setOk(e.target.checked)} /> I understand and want to send this code to the AI provider.</label>
      <div className="mt-4 flex justify-end gap-2"><Button onClick={onCancel}>Cancel</Button><Button variant="ai" disabled={!ok} onClick={() => { onConfirm(); setOk(false) }}>Analyze with AI</Button></div>
    </Dialog>
  )
}
