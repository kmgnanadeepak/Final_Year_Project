export interface Language { id: string; name: string; editorLanguage: string; extensions: string[] }
export interface SourceFile { path: string; content: string; language: string }
export interface Translation {
  sourceLanguage: string; targetLanguage: string; originalFilename: string; translatedFilename: string
  translatedCode: string; summary: string; changes: string[]; dependencies: string[]; unsupported: string[]
  differences: string[]; warnings: string[]; limitations: string[]; identifierMap: Record<string, string>
}
export interface Job {
  id: string; status: string; total: number; processed: number; currentFile: string | null
  results: Translation[]; failures: { path: string; message: string }[]
}

const base = (import.meta.env.VITE_API_BASE ?? '') + '/api/v1/translations'
async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const res = await fetch(base + path, init)
  if (!res.ok) {
    const error = await res.json().catch(() => ({}))
    throw new Error(error.message ?? 'Translation request failed (' + res.status + ').')
  }
  return res.json()
}
export const translator = {
  languages: () => request<Language[]>('/languages'),
  start: (targetLanguage: string, files: SourceFile[]) => request<Job>('', {method: 'POST', headers: {'Content-Type':'application/json'}, body: JSON.stringify({targetLanguage, files})}),
  get: (id: string) => request<Job>('/' + id),
  cancel: (id: string) => request<Job>('/' + id, {method:'DELETE'}),
}
export const running = (status?: string) => status === 'PROCESSING' || status === 'PENDING'
export const infer = (path: string, languages: Language[]) => languages.find(l => l.extensions.includes(path.split('.').pop()?.toLowerCase() ?? ''))?.id
