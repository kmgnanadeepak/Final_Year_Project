import { BASE, request } from './api'

export interface WorkspaceFile { path: string; content: string }
export interface Workspace { id: string; name: string; files: WorkspaceFile[]; excludedCount: number; buildSystems: string[]; sourceRoots: string[]; branch?: string; commit?: string }
export type InputMode = 'Single File' | 'Multiple Files' | 'ZIP Project' | 'GitHub Repository'
export interface Draft {
  workspace: Workspace | null
  input: InputMode
  files: WorkspaceFile[]
  tabs: string[]
  active: string
  selected: string[]
  changed: string[]
}
const initial = 'Main.java'
let draft: Draft = { workspace: null, input: 'Single File', files: [{ path: initial, content: '' }], active: initial, tabs: [initial], selected: [], changed: [] }
const listeners = new Set<() => void>()
export const getDraft = () => draft
export function updateDraft(change: Partial<Draft>) {
  draft = { ...draft, ...change }
  listeners.forEach(listener => listener())
}
export function subscribeDraft(listener: () => void) {
  listeners.add(listener)
  return () => { listeners.delete(listener) }
}
export const getReviewFiles = () => draft.files.map(file => ({ ...file }))
export function openFile(path: string) {
  updateDraft({ active: path, tabs: Array.from(new Set([...draft.tabs, path])) })
}
export function editFile(path: string, content: string) {
  updateDraft({ files: draft.files.map((f: WorkspaceFile) => f.path === path ? {path, content} : f), changed: Array.from(new Set([...draft.changed, path])) })
}
export function useImportedWorkspace(workspace: Workspace) {
  const active = (workspace.files.find(f => f.path.endsWith('.java')) ?? workspace.files[0])?.path ?? ''
  updateDraft({ workspace, files: workspace.files, changed: [], active, tabs: active ? [active] : [], selected: [] })
}
export const jsonPost = (body: unknown): RequestInit => ({ method: 'POST', body: JSON.stringify(body) })
export const createWorkspace = (files: WorkspaceFile[], name: string) => request<Workspace>('/workspaces', jsonPost({files, name}))
export async function syncWorkspace() {
  const {workspace, files} = draft
  const fresh = workspace
    ? await request<Workspace>(`/workspaces/${workspace.id}`, {method: 'PUT', body: JSON.stringify({files, name: workspace.name})})
          .catch(e => { if (e.status === 404 || e.status === 410) return createWorkspace(files, workspace.name); throw e })
    : await createWorkspace(files, 'Review workspace')
  updateDraft({workspace: fresh})
  return fresh
}
export async function uploadWorkspaceZip(file: File) {
  const body = new FormData()
  body.append('file', file)
  return request<Workspace>('/workspaces/zip', {method: 'POST', body})
}
export async function downloadWorkspaceZip(files: WorkspaceFile[], name: string) {
  const res = await fetch(BASE + '/api/v1/workspaces/export', {method: 'POST', headers: {'Content-Type':'application/json'}, body: JSON.stringify({files})})
  if (!res.ok) throw new Error((await res.json()).message ?? 'ZIP export failed')
  const url = URL.createObjectURL(await res.blob())
  const a = document.createElement('a')
  a.href = url; a.download = name.endsWith('.zip') ? name : name + '.zip'; a.click()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}

