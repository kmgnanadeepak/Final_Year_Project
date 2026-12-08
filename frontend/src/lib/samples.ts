import manifest from '@/samples/manifest.json'

export interface Sample { file: string; title: string; expected: string[]; code: string }
const raw = import.meta.glob('../samples/*.java', { query: '?raw', import: 'default', eager: true }) as Record<string, string>

export const samples: Sample[] = (manifest as { file: string; title: string; expected: string[] }[]).map((m) => ({ ...m, code: raw[`../samples/${m.file}`] ?? '' }))
