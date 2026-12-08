import { useEffect, useRef, useState } from 'react'
import { Button } from '@/components/ui/button'
import { Input, Select } from '@/components/ui/misc'
import { request } from '@/lib/api'
import { createWorkspace, getDraft, jsonPost, updateDraft, uploadWorkspaceZip, useImportedWorkspace, type InputMode, type Workspace, type WorkspaceFile } from '@/lib/workspace'
import { samples } from '@/lib/samples'

const examples = import.meta.glob('../../../../samples/projects/**/*', {query:'?raw', import:'default', eager:true}) as Record<string,string>
const projects = Array.from(new Set(Object.keys(examples).map(path => path.split('/projects/')[1].split('/')[0])))
const ignored = /(^|\/)(target|build|node_modules|\.git|\.idea|\.vscode|dist|\.gradle|\.mvn\/wrapper|\.env[^/]*)(\/|$)/i
const eligible = /\.(java|py|js|mjs|cjs|ts|tsx|c|h|cpp|cc|cxx|hpp|cs|go|kt|kts|rs|properties|ya?ml|xml|gradle|md|json|txt)$/i

function read(file: File): Promise<string> {
  return new Promise((resolve,reject) => { const reader = new FileReader(); reader.onload = () => resolve(String(reader.result)); reader.onerror = reject; reader.readAsText(file) })
}
export async function importFiles(files: File[], mode: InputMode) {
  if (!files.length) return
  if (mode === 'ZIP Project' && files.length === 1 && /\.zip$/i.test(files[0].name)) {
    replace(await uploadWorkspaceZip(files[0])); return
  }
  if (mode === 'Single File' && (files.length !== 1 || !files[0].name.endsWith('.java'))) throw Error('Only one .java file can be opened in Single File mode.')
  const usable = files.filter((f: File) => eligible.test(f.name) && !ignored.test(f.webkitRelativePath || f.name))
  if (usable.length > 500 || usable.reduce((n,f) => n + f.size,0) > 16*1024*1024 || usable.some(f => f.size > 512*1024)) throw Error('Selection exceeds the browser import limit (500 files, 512 KiB per file, 16 MiB total).')
  const loaded: WorkspaceFile[] = await Promise.all(usable.map(async (f: File) => ({path:f.webkitRelativePath || f.name,content:await read(f)})))
  if (mode === 'Single File') {
    single(loaded[0]); return
  }
  const previous = getDraft()
  const append = mode === 'Multiple Files' && previous.files.some(f => f.content || previous.files.length > 1)
  const workspace = await createWorkspace(append ? [...previous.files,...loaded] : loaded, previous.workspace?.name ?? 'Java project')
  if (!workspace.files.some(f => f.path.endsWith('.java'))) throw Error('No Java source files were found.')
  workspace.excludedCount += files.length - usable.length
  if (append) useImportedWorkspace(workspace)
  else replace(workspace)
}
function canReplace() { return !getDraft().changed.length || window.confirm('Replace the edited workspace? Download your changes first if you want to keep them.') }
function single(file: WorkspaceFile) {
  if (!canReplace()) return
  updateDraft({workspace:null, files:[file], active:file.path, tabs:[file.path], selected:[], changed:[]})
}
function replace(workspace: Workspace) {
  if (!workspace.files.some(f => f.path.endsWith('.java'))) throw Error('No Java source files were found.')
  if (canReplace()) useImportedWorkspace(workspace)
}

export function WorkspaceImports({mode,run,busy}: {mode:InputMode;run:(op:()=>Promise<void>)=>void;busy:boolean}) {
  const [url,setUrl] = useState(''), [branch,setBranch] = useState('')
  const [metadata,setMetadata] = useState<{name:string;branches:string[];defaultBranch:string}|null>(null)
  const fileInput = useRef<HTMLInputElement>(null), directory = useRef<HTMLInputElement>(null)
  const isSingle = mode === 'Single File', zip = mode === 'ZIP Project'

  useEffect(() => {
    if (directory.current) {
      directory.current.setAttribute('webkitdirectory', '')
    }
  }, [directory])
  return <div className="flex flex-wrap items-center gap-2">
    {mode === 'GitHub Repository' ? <>
      <Input aria-label="Public GitHub repository URL" placeholder="https://github.com/owner/repository" className="w-64" value={url} onChange={e=>{setUrl(e.target.value);setMetadata(null);setBranch('')}} />
      <Button size="sm" disabled={busy || !url} onClick={()=>run(async()=>{
        const info=await request<NonNullable<typeof metadata>>('/workspaces/github/info',jsonPost({url}))
        setMetadata(info);setBranch(info.defaultBranch)
      })}>Load branches</Button>
      {metadata && <><Select aria-label="Repository branch" value={branch} onChange={e=>setBranch(e.target.value)}>{Array.from(new Set([metadata.defaultBranch,...metadata.branches])).map(b=><option key={b}>{b}</option>)}</Select>
      <Button size="sm" disabled={busy} onClick={()=>run(async()=>replace(await request<Workspace>('/workspaces/github',jsonPost({url,branch}))))}>Import repository</Button></>}
    </> : <>
      <input hidden type="file" ref={fileInput} aria-label={isSingle?'Upload Java file':zip?'Upload ZIP':'Upload Java files'} multiple={!isSingle && !zip} accept={zip?'.zip':'.java'} onChange={e=>{const files=Array.from(e.target.files ?? []);e.target.value='';run(()=>importFiles(files,mode))}} />
      <Button size="sm" disabled={busy} onClick={()=>fileInput.current?.click()}>{isSingle?'Upload file':zip?'Upload ZIP':'Add files'}</Button>
      {zip && <><input hidden type="file" multiple ref={directory} aria-label="Upload folder" onChange={e=>{const files=Array.from(e.target.files ?? []);e.target.value='';run(()=>importFiles(files,mode))}}/>
      <Button size="sm" disabled={busy} onClick={()=>directory.current?.click()}>Open folder</Button></>}
    </>}
    <Select aria-label="Load sample" className="max-w-44" value="" disabled={busy} onChange={e=>{
      const name=e.target.value
      if (isSingle) {const s=samples.find(s=>s.file===name); if(s)single({path:s.file,content:s.code});return}
      run(async()=>{const prefix='../../../../samples/projects/'+name+'/'
        replace(await createWorkspace(Object.entries(examples).filter(([p])=>p.startsWith(prefix)).map(([p,content])=>({path:p.slice(prefix.length),content})),name))})
    }}><option value="">Load sample…</option>{isSingle?samples.map(s=><option key={s.file} value={s.file}>{s.title}</option>):projects.map(p=><option key={p}>{p}</option>)}</Select>
  </div>
}

