import { clsx, type ClassValue } from 'clsx'
import { twMerge } from 'tailwind-merge'
import type { Severity, ReviewMode } from '@/types/api'

export const cn = (...i: ClassValue[]) => twMerge(clsx(i))

export const SEVERITIES: Severity[] = ['CRITICAL', 'HIGH', 'MEDIUM', 'LOW', 'INFO']
export const severityRank = (s: Severity) => SEVERITIES.indexOf(s)
export const sevHex: Record<Severity, string> = { CRITICAL: 'hsl(0 75% 38%)', HIGH: 'hsl(0 78% 52%)', MEDIUM: 'hsl(32 95% 46%)', LOW: 'hsl(217 85% 52%)', INFO: 'hsl(215 12% 50%)' }
export const modeLabel: Record<ReviewMode, string> = { STATIC_ONLY: 'Static only', AI_ONLY: 'AI only', HYBRID: 'Hybrid' }
export const humanize = (s: string) => s.toLowerCase().replace(/_/g, ' ').replace(/^\w/, (c) => c.toUpperCase())
export const fmtMs = (ms: number | null | undefined) => (ms == null ? '—' : ms < 1000 ? `${Math.round(ms)} ms` : `${(ms / 1000).toFixed(1)} s`)
export const fmtDate = (iso: string | null | undefined) => (iso ? new Date(iso).toLocaleString() : '—')
export const pct = (v: number) => `${(v * 100).toFixed(1)}%`

/** Replace lines [start,end] (1-based, inclusive) of `source` with `replacement`. Returns null when the range is invalid. */
export function replaceLines(source: string, start: number, end: number, replacement: string): string | null {
  const lines = source.split('\n')
  if (start < 1 || end < start || end > lines.length) return null
  return [...lines.slice(0, start - 1), ...replacement.replace(/\n$/, '').split('\n'), ...lines.slice(end)].join('\n')
}

export function downloadText(name: string, text: string, type = 'text/plain') {
  const url = URL.createObjectURL(new Blob([text], { type }))
  const a = document.createElement('a')
  a.href = url; a.download = name; a.click()
  URL.revokeObjectURL(url)
}
