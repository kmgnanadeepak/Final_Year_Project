import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState, type ReactNode } from 'react'
import { api } from '@/lib/api'
import { useCapabilities } from '@/hooks/useReview'
import { useSettings } from '@/lib/settings'
import { useToast } from '@/lib/toast'
import { Card, CardBody, CardHeader } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Dialog } from '@/components/ui/dialog'
import { Select } from '@/components/ui/misc'

const Row = ({ label, hint, children }: { label: string; hint?: string; children: ReactNode }) => <div className="flex items-center justify-between gap-4 py-2"><div><p className="text-sm font-medium">{label}</p>{hint && <p className="text-xs text-muted-foreground">{hint}</p>}</div>{children}</div>

export default function SettingsPage() {
  const { settings, update } = useSettings()
  const caps = useCapabilities()
  const toast = useToast(), qc = useQueryClient()
  const [confirm, setConfirm] = useState(false)
  const clear = useMutation({ mutationFn: api.clearHistory, onSuccess: (r) => { qc.invalidateQueries(); setConfirm(false); toast('success', `Deleted ${r.deleted} review(s)`) }, onError: (e) => toast('error', (e as Error).message) })

  return (
    <div className="mx-auto max-w-3xl space-y-4 p-4 md:p-6">
      <Card><CardHeader title="Interface (stored in this browser only)" /><CardBody className="divide-y">
        <Row label="Theme"><Select aria-label="Theme" value={settings.theme} onChange={(e) => update({ theme: e.target.value as 'light' | 'dark' })}><option value="light">Light</option><option value="dark">Dark</option></Select></Row>
        <Row label="Editor font size"><input aria-label="Editor font size" type="number" min={10} max={24} className="h-9 w-20 rounded-md border bg-card px-2 text-sm" value={settings.fontSize} onChange={(e) => update({ fontSize: Math.min(24, Math.max(10, Number(e.target.value) || 14)) })} /></Row>
        <Row label="Word wrap in editor"><input aria-label="Word wrap" type="checkbox" checked={settings.wordWrap} onChange={(e) => update({ wordWrap: e.target.checked })} /></Row>
      </CardBody></Card>
      <Card><CardHeader title="Server (read-only)" /><CardBody className="space-y-2 text-sm">
        {!caps.data ? <p className="text-muted-foreground">Backend unavailable.</p> : <>
          <p>Application version <b>{caps.data.version}</b></p>
          <div><p className="text-xs font-semibold uppercase text-muted-foreground">Static analyzers</p>{caps.data.analyzers.map((a) => <p key={a.name}>{a.name} {a.version} — {a.available ? 'available' : 'unavailable'}</p>)}</div>
          <div><p className="text-xs font-semibold uppercase text-muted-foreground">AI provider</p><p>{caps.data.ai.provider} · model {caps.data.ai.model} — {caps.data.ai.available ? 'API key configured' : 'not configured (static-only works)'}</p><p className="text-xs text-muted-foreground">{caps.data.ai.notice}</p></div>
        </>}
      </CardBody></Card>
      <Card><CardHeader title="Danger zone" /><CardBody><p className="mb-3 text-sm text-muted-foreground">{caps.data?.storageNotice}</p><Button variant="danger" onClick={() => setConfirm(true)}>Clear all review history</Button></CardBody></Card>
      <Dialog open={confirm} onOpenChange={setConfirm} title="Clear all review history?" description="Every stored review, issue and retained source file will be deleted. This cannot be undone.">
        <div className="flex justify-end gap-2"><Button onClick={() => setConfirm(false)}>Cancel</Button><Button variant="danger" disabled={clear.isPending} onClick={() => clear.mutate()}>Delete everything</Button></div>
      </Dialog>
    </div>
  )
}
